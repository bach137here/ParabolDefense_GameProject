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

    public static Rectangle pauseRow(int width, int height, int index) {
        return new Rectangle(width / 2 - 160, height / 2 - 30 + 62 * index, 320, 50);
    }

    public static void pause(Graphics2D source, int width, int height, int selected) {
        Graphics2D g = (Graphics2D) source.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        fill(g, 0, 0, width, height, new Color(5, 13, 16, 165));
        int cx = width / 2, cy = height / 2;
        Rectangle panel = new Rectangle(cx - 186, cy - 120, 372, 240);
        cut(g, panel, 0, INK);
        cut(g, panel, 3, EDGE);
        cut(g, panel, 5, new Color(0x17272A));
        center(g, "TẠM DỪNG", cx, cy - 61, 28, LIGHT);
        for (int x : new int[]{cx - 156, cx + 100}) fill(g, x, cy - 73, 56, 3, GOLD);
        for (int i = 0; i < PAUSE_COUNT; i++)
            button(g, pauseRow(width, height, i), PAUSE[i], selected == i);
        g.dispose();
    }
}
