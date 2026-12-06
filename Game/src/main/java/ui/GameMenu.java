package ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import static ui.MenuPanel.*;

public final class GameMenu {
    private GameMenu() {}
    private static final Color INK = new Color(0x101D20);
    private static final Color EDGE = new Color(0x789388);
    private static final Color LIGHT = new Color(0xFFE7A6);
    private static final String[] PAUSE = {"Tiếp tục", "Thoát về màn hình chính"};
    public static final int PAUSE_COUNT = PAUSE.length;

    static void center(Graphics2D g, String label, int cx, int baseline, int size, Color color) {
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, size));
        g.setColor(color);
        g.drawString(label, cx - g.getFontMetrics().stringWidth(label) / 2, baseline);
    }

    private static void cut(Graphics2D g, Rectangle r, int inset, Color color) {
        int x = r.x + inset, y = r.y + inset;
        int w = r.width - 2 * inset, h = r.height - 2 * inset;
        fill(g, x + 6, y, w - 12, h, color);
        fill(g, x + 3, y + 3, w - 6, h - 6, color);
        fill(g, x, y + 6, w, h - 12, color);
    }

    static void button(Graphics2D g, Rectangle r, String label, boolean active) {
        cut(g, new Rectangle(r.x, r.y + 4, r.width, r.height), 0, INK);
        cut(g, r, 0, INK);
        cut(g, r, 2, active ? LIGHT : EDGE);
        cut(g, r, 4, active ? GOLD : PANEL);
        fill(g, r.x + 8, r.y + r.height - 7, r.width - 16, 3,
                active ? new Color(0xCD803C) : INK);
        center(g, label, r.x + r.width / 2, r.y + r.height / 2 + 6, 19, active ? INK : TEXT);
    }

    public static Rectangle row(int width, int height, int index, boolean result) {
        return new Rectangle(width / 2 - 160, height / 2 + (result ? -4 : -30) + 62 * index, 320, 50);
    }

    public static void pause(Graphics2D source, int width, int height, int selected) {
        draw(source, width, height, selected, "TẠM DỪNG", LIGHT, null, PAUSE[0]);
    }

    public static void result(Graphics2D source, int width, int height, int selected,
                              boolean victory, String title, String score, String restart) {
        Color accent = victory ? new Color(0x60DC84) : new Color(0xFF7878);
        draw(source, width, height, selected, title, accent, score, restart);
    }

    private static void draw(Graphics2D source, int width, int height, int selected,
                             String title, Color accent, String score, String firstOption) {
        boolean result = score != null;
        Graphics2D g = (Graphics2D) source.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        fill(g, 0, 0, width, height, new Color(5, 13, 16, 165));
        int cx = width / 2, cy = height / 2;
        int halfWidth = result ? 240 : 186;
        int halfHeight = result ? 146 : 120;
        Rectangle panel = new Rectangle(cx - halfWidth, cy - halfHeight, halfWidth * 2, halfHeight * 2);
        cut(g, panel, 0, INK);
        cut(g, panel, 3, EDGE);
        cut(g, panel, 5, new Color(0x17272A));
        int baseline = cy - halfHeight + 59;
        int size = 28;
        while (size > 16 && g.getFontMetrics(new Font(Font.SANS_SERIF, Font.BOLD, size))
                .stringWidth(title) > panel.width - 120) size--;
        center(g, title, cx, baseline, size, accent);
        int line = Math.min(56, halfWidth - 44 - g.getFontMetrics().stringWidth(title) / 2);
        fill(g, panel.x + 30, baseline - 12, line, 3, GOLD);
        fill(g, panel.x + panel.width - 30 - line, baseline - 12, line, 3, GOLD);
        if (result) center(g, score, cx, cy - 41, 18, LIGHT);
        for (int i = 0; i < PAUSE_COUNT; i++)
            button(g, row(width, height, i, result), i == 0 ? firstOption : PAUSE[i], selected == i);
        g.dispose();
    }
}
