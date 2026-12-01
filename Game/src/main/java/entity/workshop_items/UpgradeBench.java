package entity.workshop_items;

import game.GamePanel;

import java.awt.Graphics2D;
import java.awt.Rectangle;

public class UpgradeBench extends Items {
    private static final int X = 330;
    private static final int Y = 72;
    private static final int WIDTH = 176;
    private static final int HEIGHT = 86;

    public UpgradeBench(GamePanel gp) {
        super(gp, X, Y, WIDTH, HEIGHT);
    }

    public static Rectangle footprint() {
        return new Rectangle(X, Y, WIDTH, HEIGHT);
    }

    @Override
    public void draw(Graphics2D g2) {
        g2.setColor(new java.awt.Color(39, 34, 29));
        g2.fillRoundRect(x + 8, y + 13, width - 2, height - 13, 10, 10);
        g2.setColor(new java.awt.Color(99, 67, 44));
        g2.fillRoundRect(x + 9, y + 46, width - 18, 27, 6, 6);
        g2.fillRoundRect(x + 20, y + 68, 12, 18, 4, 4);
        g2.fillRoundRect(x + width - 32, y + 68, 12, 18, 4, 4);
        g2.setColor(new java.awt.Color(153, 102, 61));
        g2.fillRoundRect(x, y + 4, width, 44, 10, 10);
        g2.setColor(new java.awt.Color(207, 155, 91));
        g2.fillRoundRect(x + 5, y + 8, width - 10, 8, 5, 5);
        g2.drawImage(gp.assets.getImage("items/magic_notebook"), x + 20, y + 17, 29, 29, null);
        g2.drawImage(gp.assets.getImage("items/circuit"), x + 72, y + 18, 27, 27, null);
        g2.drawImage(gp.assets.getImage("items/concrete"), x + 124, y + 18, 27, 27, null);
        g2.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, 14));
        String text = nearPlayer() ? "[E] Bàn chế tạo" : "Bàn chế tạo";
        int textWidth = g2.getFontMetrics().stringWidth(text);
        g2.setColor(new java.awt.Color(26, 34, 32, 220));
        g2.fillRoundRect(x + WIDTH / 2 - textWidth / 2 - 7, y - 17, textWidth + 14, 20, 6, 6);
        g2.setColor(java.awt.Color.WHITE);
        g2.drawString(text, x + WIDTH / 2 - textWidth / 2, y - 3);
    }

    private boolean nearPlayer() {
        Rectangle reach = footprint();
        reach.grow(30, 32);
        return reach.intersects(gp.player.getHitbox());
    }
}
