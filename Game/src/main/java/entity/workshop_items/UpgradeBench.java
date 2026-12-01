package entity.workshop_items;

import game.GamePanel;

import java.awt.Graphics2D;
import java.awt.Rectangle;

public class UpgradeBench extends Items {
    private static final int X = 365;
    private static final int Y = 147;
    private static final int WIDTH = 122;
    private static final int HEIGHT = 81;

    public UpgradeBench(GamePanel gp) {
        super(gp, X, Y, WIDTH, HEIGHT);
    }

    public static Rectangle footprint() {
        return new Rectangle(X, Y, WIDTH, HEIGHT);
    }

    @Override
    public void draw(Graphics2D g2) {
        g2.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, 14));
        String text = nearPlayer() ? "[E] Bàn chế tạo" : "Bàn chế tạo";
        int textWidth = g2.getFontMetrics().stringWidth(text);
        g2.setColor(new java.awt.Color(26, 34, 32, 220));
        g2.fillRoundRect(x + WIDTH / 2 - textWidth / 2 - 7, y - 17, textWidth + 14, 20, 6, 6);
        g2.setColor(java.awt.Color.WHITE);
        g2.drawString(text, x + WIDTH / 2 - textWidth / 2, y - 3);
    }

    public boolean nearPlayer() {
        return gp.cChecker.isNear(gp.player, this, 20);
    }
}
