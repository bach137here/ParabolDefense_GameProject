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
        ui.UIFont.enableTextAntialiasing(g2);
        String text = nearPlayer() ? "[E] Bàn chế tạo" : "Bàn chế tạo";
        int textWidth = ui.UIFont.stringWidth(g2, text, java.awt.Font.BOLD, 13);
        int boxW = textWidth + 20;
        int boxH = 24;
        int cx = x + WIDTH / 2;
        ui.GameMenu.tooltipBox(g2, cx - boxW / 2, y - 22, boxW, boxH, false);
        g2.setColor(new java.awt.Color(249, 201, 118));
        ui.UIFont.draw(g2, text, cx - textWidth / 2, y - 5, java.awt.Font.BOLD, 13);
        g2.dispose();
    }

    public boolean nearPlayer() {
        return gp.cChecker.isNear(gp.player, this, 20);
    }
}
