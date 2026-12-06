package ui;

import game.GamePanel;
import java.awt.*;

/** Shared frame, pixel-art slots and keyboard legend for the in-game menus. */
final class MenuPanel {
    static final Color PANEL = new Color(29, 41, 43);
    static final Color SURFACE = new Color(43, 57, 58);
    static final Color LINE = new Color(77, 93, 90);
    static final Color TEXT = new Color(247, 241, 221);
    static final Color MUTED = new Color(183, 198, 189);
    static final Color GOLD = new Color(249, 201, 118);
    static final Color SHORT = new Color(255, 158, 139);

    private MenuPanel() { }

    // Vẽ một khung menu pixel-art, với tiêu đề và nền mờ
    static Graphics2D open(Graphics2D source, GamePanel game, int width, int height, String title) {
        return open(source, game, width, height, title, true);
    }

    static Graphics2D open(Graphics2D source, GamePanel game, int width, int height, String title, boolean footer) {
        Graphics2D g = (Graphics2D) source.create();
        fill(g, 0, 0, game.screenWidth, game.screenHeight, new Color(10, 16, 18, 170));
        g.translate((game.screenWidth - width) / 2, (game.screenHeight - height) / 2);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        fill(g, 5, 6, width, height, new Color(0, 0, 0, 115));
        fill(g, 0, 0, width, height, LINE);
        fill(g, 1, 1, width - 2, height - 2, PANEL);
        fill(g, 21, 21, 5, 23, GOLD);
        text(g, title, 37, 42, 25, true, TEXT);
        fill(g, 20, 59, width - 40, 1, LINE);
        if (footer) fill(g, 1, height - 49, width - 2, 48, new Color(22, 32, 34));
        return g;
    }

    static void fill(Graphics2D g, int x, int y, int w, int h, Color color) {
        g.setColor(color);
        g.fillRect(x, y, w, h);
    }

    static void text(Graphics2D g, String value, int x, int baseline, int size, boolean bold, Color color) {
        g.setFont(new Font(Font.SANS_SERIF, bold ? Font.BOLD : Font.PLAIN, size));
        g.setColor(color);
        g.drawString(value, x, baseline);
    }

    // Glow effect for selected slot
    static void glow(Graphics2D source, int x, int y, int w, int h) {
        Graphics2D g = (Graphics2D) source.create();
        g.setColor(new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), 95));
        g.setStroke(new BasicStroke(8f));
        g.drawRoundRect(x - 2, y - 2, w + 4, h + 4, 12, 12);
        g.setColor(new Color(255, 230, 156, 230));
        g.setStroke(new BasicStroke(1.5f));
        g.drawRoundRect(x - 1, y - 1, w + 2, h + 2, 10, 10);
        g.dispose();
    }

    // Vẽ một slot pixel-art, với màu sắc khác nhau nếu được chọn
    static void slot(Graphics2D g, int x, int y, int w, int h, boolean selected) {
        fill(g, x, y, w, h, selected ? GOLD : LINE);
        int edge = selected ? 2 : 1;
        fill(g, x + edge, y + edge, w - 2 * edge, h - 2 * edge,
                selected ? new Color(68, 70, 54) : SURFACE);
        if (selected) fill(g, x + 2, y + h - 5, w - 4, 3, GOLD);
    }

    static void icon(Graphics2D g, GamePanel game, String asset, int x, int y, int size) {
        g.drawImage(game.assets.getImage(asset), x, y, size, size, null);
    }

    // Vẽ một phím và hành động tương ứng trong hướng dẫn bàn phím
    static int key(Graphics2D g, int x, int baseline, String key, String action) {
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        int width = g.getFontMetrics().stringWidth(key) + 14;
        fill(g, x, baseline - 17, width, 23, new Color(206, 215, 198));
        text(g, key, x + 7, baseline, 13, true, PANEL);
        text(g, action, x + width + 7, baseline, 14, false, TEXT);
        return x + width + 7 + g.getFontMetrics().stringWidth(action) + 19;
    }
}
