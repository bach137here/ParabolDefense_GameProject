package ui;


import view.Viewport;
import game.GamePanel;
import java.awt.*;
import java.util.Locale;

/** Shared pixel-art frame, slots, keycaps and palette matching the Pause pop-up. */
final class MenuPanel {
    static final Color INK = new Color(0x101D20);
    static final Color EDGE = new Color(0x789388);
    static final Color BG = new Color(0x17272A);
    static final Color DIVIDER = new Color(0x23383B);
    static final Color LIGHT = new Color(0xFFE7A6);
    static final Color BEVEL = new Color(0xCD803C);
    static final Color PANEL = new Color(29, 41, 43);
    static final Color SURFACE = new Color(43, 57, 58);
    static final Color LINE = new Color(77, 93, 90);
    static final Color TEXT = new Color(247, 241, 221);
    static final Color MUTED = new Color(183, 198, 189);
    static final Color GOLD = new Color(249, 201, 118);
    static final Color SHORT = new Color(255, 158, 139);

    private MenuPanel() { }

    static void cut(Graphics2D g, int x, int y, int w, int h, int inset, Color color) {
        int rx = x + inset, ry = y + inset;
        int rw = w - 2 * inset, rh = h - 2 * inset;
        fill(g, rx + 6, ry, rw - 12, rh, color);
        fill(g, rx + 3, ry + 3, rw - 6, rh - 6, color);
        fill(g, rx, ry + 6, rw, rh - 12, color);
    }

    static void cutSmall(Graphics2D g, int x, int y, int w, int h, Color color) {
        fill(g, x + 2, y, w - 4, h, color);
        fill(g, x, y + 2, w, h - 4, color);
    }

    /** Vẽ khung pixel-art vát góc nhỏ (2px) có bóng đổ, đồng bộ với pop-up Pause. */
    static void smallFrame(Graphics2D g, int x, int y, int w, int h, Color border, Color fillColor) {
        cutSmall(g, x, y + 2, w, h, INK);
        cutSmall(g, x, y, w, h, INK);
        cutSmall(g, x + 1, y + 1, w - 2, h - 2, border);
        cutSmall(g, x + 2, y + 2, w - 4, h - 4, fillColor);
    }

    /** Vẽ nút bấm pixel-art gọn (vát góc 2px) giữ nguyên font chữ thường dễ đọc. */
    static void smallButton(Graphics2D g, int x, int y, int w, int h, String label,
                            int fontSize, boolean active, boolean enabled) {
        if (enabled) {
            cutSmall(g, x, y + 3, w, h, INK);
        }
        cutSmall(g, x, y, w, h, INK);
        Color border = !enabled ? DIVIDER : active ? LIGHT : EDGE;
        Color body = !enabled ? BG : active ? GOLD : PANEL;
        cutSmall(g, x + 2, y + 2, w - 4, h - 4, border);
        cutSmall(g, x + 3, y + 3, w - 6, h - 6, body);
        if (enabled && h >= 22) {
            fill(g, x + 5, y + h - 6, w - 10, 3, active ? BEVEL : INK);
        }
        if (label != null && !label.isEmpty()) {
            int size = fontSize;
            while (size > 10 && UIFont.stringWidth(g, label, Font.BOLD, size) > w - 16) {
                size--;
            }
            g.setColor(!enabled ? new Color(104, 120, 116) : active ? INK : TEXT);
            UIFont.drawCentered(g, label, x + w / 2, y + h / 2 + size / 3, Font.BOLD, size);
        }
    }

    static void popupFrame(Graphics2D g, int x, int y, int w, int h) {
        cut(g, x, y, w, h, 0, INK);
        cut(g, x, y, w, h, 3, EDGE);
        cut(g, x, y, w, h, 5, BG);
    }

    static void popupHeader(Graphics2D g, int x, int w, int baseline, int maxFontSize, String title, Color accent) {
        int size = maxFontSize;
        while (size > 16 && UIFont.stringWidth(g, title, Font.BOLD, size) > w - 120) size--;
        int titleW = UIFont.stringWidth(g, title, Font.BOLD, size);
        int cx = x + w / 2;
        g.setColor(accent);
        UIFont.draw(g, title, cx - titleW / 2, baseline, Font.BOLD, size);
        int gap = 18;
        int line = Math.min(56, w / 2 - titleW / 2 - gap - 28);
        if (line > 0) {
            int barY = baseline - Math.max(9, size * 2 / 5);
            fill(g, cx - titleW / 2 - gap - line, barY, line, 3, GOLD);
            fill(g, cx + titleW / 2 + gap, barY, line, 3, GOLD);
        }
    }

    static void keycap(Graphics2D g, int x, int y, int w, int h, String label) {
        cutSmall(g, x, y + 2, w, h, INK);
        cutSmall(g, x, y, w, h, INK);
        cutSmall(g, x + 1, y + 1, w - 2, h - 2, EDGE);
        cutSmall(g, x + 2, y + 2, w - 4, h - 4, PANEL);
        fill(g, x + 4, y + h - 4, w - 8, 2, INK);
        g.setColor(GOLD);
        UIFont.drawCentered(g, label, x + w / 2, y + h / 2 + 4, Font.BOLD, 13);
    }

    // Vẽ một khung menu pixel-art đồng bộ với pop-up Pause
    static Graphics2D open(Graphics2D source, GamePanel game, int width, int height, String title) {
        return open(source, game, width, height, title, true);
    }

    static Graphics2D open(Graphics2D source, GamePanel game, int width, int height, String title, boolean footer) {
        Graphics2D g = (Graphics2D) source.create();
        fill(g, 0, 0, Viewport.WIDTH, Viewport.HEIGHT, new Color(5, 13, 16, 165));
        g.translate((Viewport.WIDTH - width) / 2, (Viewport.HEIGHT - height) / 2);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        popupFrame(g, 0, 0, width, height);
        popupHeader(g, 0, width, 44, 24, title.toUpperCase(Locale.ROOT), LIGHT);
        fill(g, 24, 60, width - 48, 1, DIVIDER);
        if (footer) fill(g, 24, height - 49, width - 48, 1, DIVIDER);
        return g;
    }

    static void fill(Graphics2D g, int x, int y, int w, int h, Color color) {
        g.setColor(color);
        g.fillRect(x, y, w, h);
    }

    static void text(Graphics2D g, String value, int x, int baseline, int size, boolean bold, Color color) {
        g.setColor(color);
        UIFont.draw(g, value, x, baseline, bold ? Font.BOLD : Font.PLAIN, size);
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

    // Vẽ một slot pixel-art vát góc, nổi bật khi được chọn
    static void slot(Graphics2D g, int x, int y, int w, int h, boolean selected) {
        cutSmall(g, x, y + 3, w, h, INK);
        cutSmall(g, x, y, w, h, INK);
        cutSmall(g, x + 2, y + 2, w - 4, h - 4, selected ? LIGHT : EDGE);
        cutSmall(g, x + 3, y + 3, w - 6, h - 6, selected ? new Color(56, 61, 46) : PANEL);
        fill(g, x + 5, y + h - 6, w - 10, 3, selected ? GOLD : INK);
    }

    static void icon(Graphics2D g, GamePanel game, String asset, int x, int y, int size) {
        g.drawImage(game.assets.getImage(asset), x, y, size, size, null);
    }

    // Vẽ một phím vát góc và hành động tương ứng trong thanh hướng dẫn
    static int key(Graphics2D g, int x, int baseline, String key, String action) {
        int width = Math.max(26, UIFont.stringWidth(g, key, Font.BOLD, 13) + 16);
        keycap(g, x, baseline - 16, width, 22, key);
        text(g, action, x + width + 8, baseline, 14, false, TEXT);
        return x + width + 8 + UIFont.stringWidth(g, action, Font.PLAIN, 14) + 20;
    }
}
