package game;

import entity.Player;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;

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

    /** Bật để vẽ hitbox và HP lên màn hình (F1 để bật/tắt). */
    public boolean debugMode;

<<<<<<< Updated upstream
    public Player player = new Player(this, keyH);
    private final GameMap courtyard = GameMap.courtyard();
=======
    public GameState gameState = GameState.PLAYING;

    // Khởi tạo các thành phần của game
    public AssetManager assets = new AssetManager();
    public final ParabolGate gate = new ParabolGate(this);
    private final GameMap courtyard = GameMap.courtyard(gate.getInteractZone());
>>>>>>> Stashed changes
    private final GameMap workshop = GameMap.workshop();
    private GameMap activeMap = courtyard;
    public CollisionChecker cChecker = new CollisionChecker(this);

<<<<<<< Updated upstream
=======
    public Player player = new Player(this, keyH);
    public WaveManager waveManager = new WaveManager(this);
    public ItemManager items = new ItemManager(this);

    public List<Projectile> projectiles =
            new CopyOnWriteArrayList<>();

    public List<Defense> defenses =
            new CopyOnWriteArrayList<>();

    private final HUD hud = new HUD(this);

>>>>>>> Stashed changes
    public GamePanel() {
        this.setPreferredSize(new Dimension(screenWidth, screenHeight));
        this.setBackground(Color.black);
        this.setDoubleBuffered(true);
        this.addKeyListener(keyH);
        this.setFocusable(true);
    }

    public void startGameThread() {
        player.setDefaultValue();
        gameThread = new Thread(this);
        gameThread.start();
    }

    @Override
    public void run() {
        double paintInterval = 1000000000 / FPS;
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
                e.printStackTrace();
            }
        }
    }

    public synchronized void update() {
        Rectangle startingHitbox = new Rectangle(player.solidArea);
        startingHitbox.translate(player.x, player.y);
        player.update();
        int horizontalStep = (int) Math.round(player.dx * player.speed);
        if (activeMap.reachesExit(startingHitbox, horizontalStep)) {
            changeArea();
        }

        if (keyH.debugTogglePressed) {
            debugMode = !debugMode;
        }

        // Phải đặt cuối frame, sau khi mọi nơi đã đọc phím one-shot
        keyH.resetOneShotKeys();
    }

<<<<<<< Updated upstream
=======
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
        if (gate.collidesWithStructure(hitbox)) {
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

>>>>>>> Stashed changes
    GameMap activeMap() {
        return activeMap;
    }

    private void changeArea() {
        if (activeMap == courtyard) {
            activeMap = workshop;
            player.x = 867;
            player.y = 291;
        } else {
            activeMap = courtyard;
<<<<<<< Updated upstream
            player.x = 128;
            player.y = 255;
=======
            gameState = GameState.PLAYING;
            Rectangle opening = gate.getInteractZone();
            player.x = opening.x + player.solidArea.width - player.solidArea.x;
            player.y = opening.y + (opening.height - player.solidArea.height) / 2 - player.solidArea.y;
>>>>>>> Stashed changes
        }
        player.collisionOn = false;
    }

    @Override
    public synchronized void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        activeMap.draw(g2);
        player.paintComponent(g2);

        if (debugMode) {
            player.drawDebugHitbox(g2);
            g2.setColor(Color.white);
            g2.setFont(g2.getFont().deriveFont(20f));
            g2.drawString("HP: " + player.hp + "/" + player.maxHp, 10, 25);

            // Hitbox "bóng": vị trí hitbox ở frame sau. Vàng = bị chặn, cyan = đi được
            int stepX = (int) Math.round(player.dx * player.speed);
            int stepY = (int) Math.round(player.dy * player.speed);
            g2.setColor(player.collisionOn ? Color.yellow : Color.cyan);
            g2.drawRect(player.x + stepX + player.solidArea.x,
                        player.y + stepY + player.solidArea.y,
                        player.solidArea.width, player.solidArea.height);

            g2.setColor(Color.cyan);
            activeMap.drawWalkableBoundary(g2);
        }

        g2.dispose();
    }
}
