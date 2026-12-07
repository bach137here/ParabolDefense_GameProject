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
    public void draw(Graphics2D source) {
        Graphics2D g2 = (Graphics2D) source.create();
        g2.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING,
                java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, 13));
        String text = nearPlayer() ? "[E] Bàn chế tạo" : "Bàn chế tạo";
        int textWidth = g2.getFontMetrics().stringWidth(text);
        int boxW = textWidth + 20;
        int boxH = 24;
        int cx = x + WIDTH / 2;
        ui.GameMenu.tooltipBox(g2, cx - boxW / 2, y - 22, boxW, boxH, false);
        g2.setColor(new java.awt.Color(249, 201, 118));
        g2.drawString(text, cx - textWidth / 2, y - 5);
        g2.dispose();
    }

    public boolean nearPlayer() {
        return gp.cChecker.isNear(gp.player, this, 20);
    }
}
