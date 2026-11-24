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

    public Player player = new Player(this, keyH);
    private final GameMap courtyard = GameMap.courtyard();
    private final GameMap workshop = GameMap.workshop();
    private GameMap activeMap = courtyard;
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
            player.x = 128;
            player.y = 255;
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
