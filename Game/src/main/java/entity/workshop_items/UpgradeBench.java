package entity.workshop_items;

import entity.Player;
import ui.GameMenu;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

/** Điểm tương tác chế tạo trong xưởng. */
public final class UpgradeBench {
    private static final int X = 365;
    private static final int Y = 147;
    private static final int WIDTH = 122;
    private static final int HEIGHT = 81;
    private static final int INTERACTION_RANGE = 20;

    private final Rectangle bounds = footprint();

    public static Rectangle footprint() {
        return new Rectangle(X, Y, WIDTH, HEIGHT);
    }

    public boolean nearPlayer(Player player) {
        Rectangle interactionArea = new Rectangle(bounds);
        interactionArea.grow(INTERACTION_RANGE, INTERACTION_RANGE);
        return interactionArea.intersects(player.getHitbox());
    }

    public void draw(Graphics2D source, Player player) {
        Graphics2D g2 = (Graphics2D) source.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        String text = nearPlayer(player) ? "[E] Bàn chế tạo" : "Bàn chế tạo";
        int textWidth = g2.getFontMetrics().stringWidth(text);
        int boxWidth = textWidth + 20;
        int centerX = bounds.x + bounds.width / 2;
        GameMenu.tooltipBox(g2, centerX - boxWidth / 2, bounds.y - 22, boxWidth, 24, false);
        g2.setColor(new Color(249, 201, 118));
        g2.drawString(text, centerX - textWidth / 2, bounds.y - 5);
        g2.dispose();
    }
}
