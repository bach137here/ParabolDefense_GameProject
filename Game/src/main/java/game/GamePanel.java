package game;

import entity.Player;
import entity.defense.Defense;
import entity.Projectile;
import entity.ParabolGate;

import entity.workshop_items.UpgradeBench;
import entity.monster.Monster;
import wave.WaveManager;
import ui.HUD;
import item.ItemManager;
import item.CraftingManager;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import javax.swing.JPanel;

public class GamePanel extends JPanel implements Runnable {

    public final int originalTileSize = 16;
    public final int scale = 3;
    public final int tileSize = originalTileSize * scale;

    public final int screenWidth = GameMap.WIDTH;
    public final int screenHeight = GameMap.HEIGHT;

    public KeyHandler keyH = new KeyHandler();
    public Thread gameThread;

    public int FPS = 60;
    public boolean debugMode;

    public GameState gameState = GameState.PLAYING;

    // Khởi tạo các thành phần của game
    public AssetManager assets = new AssetManager();
    public final ParabolGate gate = new ParabolGate(this);
    private final GameMap courtyard = GameMap.courtyard(gate.getInteractZone());
    private final GameMap workshop = GameMap.workshop();

    private final UpgradeBench bench = new UpgradeBench(this);
    private GameState stateBeforePause = GameState.PLAYING;

    GameMap activeMap() {
        return gameState == GameState.WORKSHOP
                || (gameState == GameState.PAUSED && stateBeforePause == GameState.WORKSHOP)
                ? workshop : courtyard;
    }

    GameMap workshopMap() {
        return workshop;
    }

    GameMap courtyardMap() {
        return courtyard;
    }
    public CollisionChecker cChecker = new CollisionChecker(this);

    public Player player = new Player(this, keyH);

    public WaveManager waveManager = new WaveManager(this);
    public ItemManager items = new ItemManager(this);
    public CraftingManager crafting = new CraftingManager(this);

    public final List<Defense> defenses = new CopyOnWriteArrayList<>();

    public List<Projectile> projectiles =
            new CopyOnWriteArrayList<>();

    private final HUD hud = new HUD(this);

    public GamePanel() {
        this.setPreferredSize(
            new Dimension(screenWidth, screenHeight)
        );

        this.setBackground(Color.BLACK);
        this.setDoubleBuffered(true);
        this.addKeyListener(keyH);
        MouseAdapter mouse = crafting.screen().mouse();
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(mouse);
        this.setFocusable(true);
        setFocusTraversalKeysEnabled(false);
    }

    // Khởi động game
    public void startGameThread() {
        player.setDefaultValue();

        gameThread = new Thread(this);
        gameThread.start();
    }

    // Kiểm tra thế giới game có đang hoạt động không
    private boolean isWorldRunning() {
        return gameState == GameState.PLAYING
                || gameState == GameState.WORKSHOP;
    }

    // Vòng lặp chính của game
    @Override
    public void run() {

        double paintInterval = 1000000000.0 / FPS;
        double delta = 0;

        long lastTime = System.nanoTime();
        long currentTime;

        while (gameThread != null) {

            currentTime = System.nanoTime();

            delta += (currentTime - lastTime) / paintInterval;
            lastTime = currentTime;

            if (delta >= 1) {
                update();
                repaint();
                delta--;
            }

            try {
                Thread.sleep(1000 / FPS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    private void restartGame() {
        crafting.reset();
        player.setDefaultValue();
        player.dx=0;
        player.dy=0;
        player.moving=false;
        player.invincibleCounter=0;
        gate.hp = gate.maxHp;
        gate.alive = true;
        projectiles.clear();
        defenses.clear();
        waveManager = new WaveManager(this);
        player.inventory.clear();
        items = new ItemManager(this);
        keyH.upPressed = false;
        keyH.downPressed = false;
        keyH.leftPressed = false;
        keyH.rightPressed = false;
        keyH.shootPressed = false;
        keyH.resetOneShotKeys();
        gameState = GameState.PLAYING;
    }

    private void enterWorkshop(){
        gameState = GameState.WORKSHOP;
        player.x = 867;
        player.y = 291;
    }
    private void leaveWorkshop(){
        gameState = GameState.PLAYING;
        Rectangle opening = gate.getInteractZone();
        player.x = opening.x + player.solidArea.width - player.solidArea.x;
        player.y = opening.y + (opening.height - player.solidArea.height) / 2 - player.solidArea.y;
    }
    // Cập nhật trạng thái game
    public void update() {
        if (keyH.interactPressed && gameState == GameState.WORKSHOP
                && (crafting.isOpen() || cChecker.isNear(player, bench, 20))) {
            crafting.toggle();
        }
        if (keyH.restartPressed && gameState == GameState.GAME_OVER) {
            restartGame();
        }

        // Xử lý phím Pause
        if (keyH.pausePressed) {

            if (gameState == GameState.PLAYING || gameState == GameState.WORKSHOP) {
                stateBeforePause = gameState;
                gameState = GameState.PAUSED;

            } else if (gameState == GameState.PAUSED) {
                gameState = stateBeforePause;
            }
        }

        if (isWorldRunning()) {

            // Cập nhật người chơi
            GameMap map = activeMap();
            Rectangle startingHitbox = new Rectangle(player.solidArea);
            startingHitbox.translate(player.x, player.y);
            player.update();
            int horizontalStep = (int) Math.round(player.dx * player.speed);
            if (map.reachesExit(startingHitbox, horizontalStep)) {
                if (map == courtyard) {
                    enterWorkshop();
                } else {
                    leaveWorkshop();
                }
                player.collisionOn = false;
            }

            // Cập nhật cổng
            gate.update();

            // Cập nhật hệ thống quái và wave
            waveManager.update();
            items.update();
            if (gameState == GameState.WORKSHOP) crafting.update();

            // Cập nhật đạn và kiểm tra va chạm
            if (gameState == GameState.PLAYING && keyH.buildType != null && !items.isInventoryOpen()
                    && !crafting.isOpen()) {
                    Defense d = keyH.buildType.createDefense(this,
                            player.x + (int)Math.round(player.facingX * tileSize),
                            player.y + (int)Math.round(player.facingY * tileSize));
                    if (courtyard.contains(d.getHitbox()) && !gate.collidesWithStructure(d.getHitbox())
                            && defenses.stream().noneMatch(e -> cChecker.isColliding(d, e))
                            && waveManager.spendScore(d.getCost())) defenses.add(d);
            }
            for (Defense d : defenses) if (d.alive) d.update();
            defenses.removeIf(d -> !d.alive);
            updateProjectiles();

            // Kiểm tra điều kiện kết thúc
            if (!gate.alive || !player.alive || waveManager.isCompleted()) {
                gameState = GameState.GAME_OVER;
            }
        }
        // Bật hoặc tắt chế độ Debug
        if (keyH.debugTogglePressed) {
            debugMode = !debugMode;
        }

        keyH.resetOneShotKeys();
    }

    // Quản lý đạn và va chạm với quái
    private void updateProjectiles() {

        for (Projectile p : projectiles) p.update();
        projectiles.removeIf(p -> !p.alive);
    }

    // Hiển thị màn hình Pause
    private void drawPauseScreen(Graphics2D g2) {

        g2.setColor(new Color(0, 0, 0, 150));
        g2.fillRect(0, 0, screenWidth, screenHeight);

        g2.setColor(Color.WHITE);
        g2.setFont(g2.getFont().deriveFont(48f));

        String text = "PAUSED";

        int width = g2.getFontMetrics().stringWidth(text);

        g2.drawString(
            text,
            (screenWidth - width) / 2,
            screenHeight / 2
        );
    }

    // Hiển thị màn hình kết thúc
    private void drawGameOverScreen(Graphics2D g2) {

        g2.setColor(new Color(0, 0, 0, 180));
        g2.fillRect(0, 0, screenWidth, screenHeight);

        String text;

        if (waveManager.isCompleted() && gate.alive) {

            text = "VICTORY!";
            g2.setColor(Color.GREEN);

        } else {

            text = "GAME OVER";
            g2.setColor(Color.RED);
        }

        g2.setFont(g2.getFont().deriveFont(48f));

        int width = g2.getFontMetrics().stringWidth(text);

        g2.drawString(
            text,
            (screenWidth - width) / 2,
            screenHeight / 2
        );

        // Hiển thị điểm cuối cùng
        g2.setColor(Color.WHITE);
        g2.setFont(g2.getFont().deriveFont(20f));

        String scoreText =
                "FINAL SCORE: " + waveManager.getScore();

        int scoreWidth =
                g2.getFontMetrics().stringWidth(scoreText);

        g2.drawString(
            scoreText,
            (screenWidth - scoreWidth) / 2,
            screenHeight / 2 + 40
        );

        String restartText = "Press ENTER to play again";
        int restartWidth = g2.getFontMetrics().stringWidth(restartText);
        g2.drawString(restartText, (screenWidth - restartWidth) / 2,
                screenHeight / 2 + 75);
    }

    // Hiển thị các vùng va chạm để kiểm tra lỗi
    private void drawDebug(Graphics2D g2) {

        player.drawDebugHitbox(g2);
        gate.drawDebugHitbox(g2);

        for (Monster monster : waveManager.getMonsters()) {
            if (monster.alive) {
                monster.drawDebugHitbox(g2);
            }
        }

        g2.setColor(Color.WHITE);
        g2.setFont(g2.getFont().deriveFont(20f));

        g2.drawString(
            "HP: " + player.hp + "/" + player.maxHp,
            10, 25
        );

        int stepX = (int) Math.round(
            player.dx * player.speed
        );

        int stepY = (int) Math.round(
            player.dy * player.speed
        );

        g2.setColor(
            player.collisionOn ? Color.YELLOW : Color.CYAN
        );

        g2.drawRect(
            player.x + stepX + player.solidArea.x,
            player.y + stepY + player.solidArea.y,
            player.solidArea.width,
            player.solidArea.height
        );

        g2.setColor(Color.CYAN);
        activeMap().drawWalkableBoundary(g2);
    }

    // Vẽ toàn bộ màn hình game
    @Override
    public void paintComponent(Graphics g) {

        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();

        // Vẽ bản đồ
        activeMap().draw(g2);

        boolean inWorkshop = activeMap() == workshop;
        if (!inWorkshop) {
            items.drawDrops(g2);
        }

        boolean gateBehindPlayer = !inWorkshop
                && player.y + player.solidArea.y + player.solidArea.height >= gate.getRenderBaselineY();
        if (gateBehindPlayer) {
            gate.draw(g2);
        }
        player.draw(g2);

        // Vẽ toàn bộ quái vật
        if (!inWorkshop) {
            for (Defense d : defenses) d.draw(g2);
            waveManager.draw(g2);
        }
        for (Projectile p : projectiles) {
            if (p.alive && p.inWorkshop == inWorkshop) {
                p.draw(g2);
            }
        }

        if (!inWorkshop && !gateBehindPlayer) {
            gate.draw(g2);
        }

        // Vẽ giao diện
        hud.draw(g2);
        items.drawOverlay(g2);
        crafting.drawOverlay(g2);
        if (inWorkshop) {
            g2.setColor(Color.WHITE);
            g2.setFont(g2.getFont().deriveFont(18f));
            g2.drawString("WORKSHOP - Walk through the right exit to return", 16, screenHeight - 18);
        }

        if (debugMode) {
            drawDebug(g2);
        }

        if (gameState == GameState.PAUSED) {
            drawPauseScreen(g2);
        }

        if (gameState == GameState.GAME_OVER) {
            drawGameOverScreen(g2);
        }

        g2.dispose();
    }

    /** Kiểm tra người chơi có đứng trong khoảng tương tác với bàn Xưởng không. */
    public boolean isNearUpgradeBench(int range) {
        return cChecker.isNear(player, bench, range);
    }
}
