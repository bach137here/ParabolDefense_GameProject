package game;

import entity.Player;
import entity.Projectile;
import ui.HUD;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;

import java.util.ArrayList;
import java.util.List;

import javax.swing.JPanel;

public class GamePanel extends JPanel implements Runnable {

    public final int originalTileSize = 16;
    public final int scale = 3;
    public final int tileSize = originalTileSize * scale;

    public final int screenWidth = CampusMap.WIDTH;
    public final int screenHeight = CampusMap.HEIGHT;

    public KeyHandler keyH = new KeyHandler();
    public Thread gameThread;

    public int FPS = 60;

    /** Bật để vẽ hitbox và HP lên màn hình (F1 để bật/tắt). */
    public boolean debugMode;

    public GameState gameState = GameState.PLAYING;

    public AssetManager assets = new AssetManager();
    public Player player = new Player(this, keyH);
    public List<Projectile> projectiles = new ArrayList<>();
    private final HUD hud = new HUD(this);
    final CampusMap campus = new CampusMap();
    public CollisionChecker cChecker = new CollisionChecker(this);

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

    private boolean isWorldRunning(){
        return gameState == GameState.PLAYING || gameState == GameState.WORKSHOP;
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

    public void update() {
        if(keyH.pausePressed){
            if(gameState == GameState.PLAYING){
                gameState = GameState.PAUSED;
            }else if(gameState == GameState.PAUSED){
                gameState = GameState.PLAYING;
            }
            System.out.println(gameState);
        }
        if(isWorldRunning()){
            player.update();

            for(Projectile p: projectiles){
                p.update();
            }
            projectiles.removeIf(p -> !p.alive);
        }


        if (keyH.debugTogglePressed) {
            debugMode = !debugMode;
        }

        // Phải đặt cuối frame, sau khi mọi nơi đã đọc phím one-shot
        keyH.resetOneShotKeys();
    }

    /** Màn hình pause: lớp đen mờ phủ toàn màn hình + chữ PAUSED căn giữa. */
    private void drawPauseScreen(Graphics2D g2) {
        g2.setColor(new Color(0, 0, 0, 150));   // alpha 150/255: đen bán trong suốt
        g2.fillRect(0, 0, screenWidth, screenHeight);

        g2.setColor(Color.white);
        g2.setFont(g2.getFont().deriveFont(48f));
        String text = "PAUSED";
        int width = g2.getFontMetrics().stringWidth(text);   // đo SAU khi setFont
        g2.drawString(text, (screenWidth - width) / 2, screenHeight / 2);
    }

    @Override
    public void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        campus.draw(g2);
        player.draw(g2);
        for (Projectile p : projectiles) {
            p.draw(g2);
        }
        hud.draw(g2);

        if (gameState == GameState.PAUSED) {
            drawPauseScreen(g2);
        }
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
            campus.drawPavementBoundary(g2);
        }

        g2.dispose();
    }
}
