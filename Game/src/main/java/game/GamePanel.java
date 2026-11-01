package game;

import entity.Player;
import tile.TileManager;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.util.List;

import javax.swing.JPanel;

public class GamePanel extends JPanel implements Runnable {

    public final int originalTileSize = 16;
    public final int scale = 3;
    public final int tileSize = originalTileSize * scale;

    public int maxScreenCol = 16;
    public int maxScreenRow = 12;
    public int screenWidth = tileSize * maxScreenCol;
    public int screenHeight = tileSize * maxScreenRow;

    public KeyHandler keyH = new KeyHandler();
    public Thread gameThread;

    public int FPS = 60;

    /** Bật để vẽ hitbox và HP lên màn hình (F1 để bật/tắt). */
    public boolean debugMode = true;

    public Player player = new Player(this, keyH);
    public TileManager tileM = new TileManager(this);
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

    public void update() {
        player.update();

        if (keyH.debugTogglePressed) {
            debugMode = !debugMode;
        }

        // Phải đặt cuối frame, sau khi mọi nơi đã đọc phím one-shot
        keyH.resetOneShotKeys();
    }

    @Override
    public void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        tileM.draw(g2);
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

            // Tô đỏ các ô tile đang chặn người chơi
            List<Point> blocked = cChecker.collidedTiles(player, player.dx * player.speed, player.dy * player.speed);
            g2.setColor(new Color(255, 0, 0, 90));
            for (Point center : blocked) {
                g2.fillRect(center.x - tileSize / 2, center.y - tileSize / 2, tileSize, tileSize);
            }
        }

        g2.dispose();
    }
}
