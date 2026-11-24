package game;

import entity.ParabolGate;
import entity.Player;
import entity.Projectile;
import entity.defense.Defense;
import entity.monster.Monster;
import wave.WaveManager;
import ui.HUD;
import item.ItemManager;

import java.awt.Rectangle;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;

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
    private final GameMap courtyard = GameMap.courtyard();
    private final GameMap workshop = GameMap.workshop();
    private GameMap activeMap = courtyard;
    public CollisionChecker cChecker = new CollisionChecker(this);

    public Player player = new Player(this, keyH);
    public ParabolGate gate = new ParabolGate(this);
    public WaveManager waveManager = new WaveManager(this);
    public ItemManager items = new ItemManager(this);

    public List<Projectile> projectiles =
            new CopyOnWriteArrayList<>();

    public List<Defense> defenses =
            new CopyOnWriteArrayList<>();

    private final HUD hud = new HUD(this);

    public GamePanel() {
        this.setPreferredSize(
            new Dimension(screenWidth, screenHeight)
        );

        this.setBackground(Color.BLACK);
        this.setDoubleBuffered(true);
        this.addKeyListener(keyH);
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

    // Cập nhật trạng thái game
    public synchronized void update() {

        // Xử lý phím Pause
        if (keyH.pausePressed) {

            if (gameState == GameState.PLAYING || gameState == GameState.WORKSHOP) {
                gameState = GameState.PAUSED;

            } else if (gameState == GameState.PAUSED) {
                gameState = isInCourtyard() ? GameState.PLAYING : GameState.WORKSHOP;
            }
        }

        if (isWorldRunning()) {

            // Cập nhật người chơi và kiểm tra chuyển khu vực (Sân <-> Xưởng)
            Rectangle startingHitbox = new Rectangle(player.solidArea);
            startingHitbox.translate(player.x, player.y);
            player.update();
            int horizontalStep = (int) Math.round(player.dx * player.speed);
            if (activeMap.reachesExit(startingHitbox, horizontalStep)) {
                changeArea();
            }

            // Cập nhật cổng
            gate.update();

            // Cập nhật hệ thống quái và wave
            waveManager.update();
            items.update();

            // Cập nhật các công trình phòng thủ
            updateDefenses();

            // Cập nhật đạn và kiểm tra va chạm
            updateProjectiles();

            // Kiểm tra điều kiện kết thúc
            if (!gate.alive || waveManager.isCompleted()) {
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

        for (Projectile p : projectiles) {
            p.update();
        }

        // Xóa những viên đạn không còn tồn tại
        projectiles.removeIf(p -> !p.alive);
    }

    public boolean placeDefense(Defense defense) {
        Rectangle hitbox = defense.getHitbox();

        if (!isInCourtyard() || !courtyard.contains(hitbox)) {
            return false;
        }
        if(gate.collidesWithPillars(hitbox)){
            return false;
        }
        for(Defense existing : defenses){
            if(cChecker.isColliding(defense, existing)){
               return false;
            }
        }
        defenses.add(defense);
        return true;
    }

    private void updateDefenses() {
        for (Defense defense : defenses) {
            defense.update();
        }

        defenses.removeIf(d -> !d.alive);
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
    }

    // Hiển thị các vùng va chạm để kiểm tra lỗi
    private void drawDebug(Graphics2D g2) {

        player.drawDebugHitbox(g2);

        if (isInCourtyard()) {
            gate.drawDebugHitbox(g2);

            for (Monster monster : waveManager.getMonsters()) {
                if (monster.alive) {
                    monster.drawDebugHitbox(g2);
                }
            }

            // Vẽ hitbox của các công trình phòng thủ
            for (Defense defense : defenses) {
                if (defense.alive) {
                    defense.drawDebugHitbox(g2);
                }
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
        activeMap.drawWalkableBoundary(g2);
    }

    GameMap activeMap() {
        return activeMap;
    }

    boolean isInCourtyard() {
        return activeMap == courtyard;
    }

    private void changeArea() {
        if (activeMap == courtyard) {
            activeMap = workshop;
            gameState = GameState.WORKSHOP;
            player.x = 867;
            player.y = 291;
        } else {
            activeMap = courtyard;
            gameState = GameState.PLAYING;
            player.x = 128;
            player.y = 255;
        }
        player.collisionOn = false;
    }

    // Vẽ toàn bộ màn hình game
    @Override
    public synchronized void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();

        // Vẽ bản đồ hiện tại (Sân hoặc Xưởng)
        activeMap.draw(g2);

        if (isInCourtyard()) {
            // Vẽ cổng Parabol và vật phẩm rơi
            gate.draw(g2);
            items.drawDrops(g2);

            // Vẽ người chơi
            player.draw(g2);

            // Vẽ toàn bộ quái vật
            waveManager.draw(g2);

            // Vẽ đạn
            for (Projectile p : projectiles) {
                if (p.alive) {
                    p.draw(g2);
                }
            }
        } else {
            // Trong xưởng chỉ vẽ người chơi trên nền xưởng
            player.draw(g2);
        }

        // Vẽ giao diện
        hud.draw(g2);
        items.drawOverlay(g2);

        if (debugMode) {
            drawDebug(g2);
        }

        if (gameState == GameState.PAUSED) {
            drawPauseScreen(g2);
        } else if (gameState == GameState.GAME_OVER) {
            drawGameOverScreen(g2);
        }

        g2.dispose();
    }
}
