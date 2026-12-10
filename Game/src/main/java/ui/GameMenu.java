package ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.util.List;
import java.util.Locale;
import story.StoryCampaignProgress;
import story.StoryRegistry;
import static ui.MenuPanel.*;

public final class GameMenu {
    private GameMenu() {}
    private static final String[] PAUSE = {
            "Tiếp tục", "Hướng dẫn chơi", "Tùy chọn âm lượng", "Thoát về màn hình chính"
    };
    public static final int PAUSE_COUNT = PAUSE.length;
    public static final int RESULT_COUNT = 2;

    private static final int PAUSE_HALF_W = 186;
    private static final int PAUSE_FIRST_ROW_OFFSET = 96;
    private static final int PAUSE_BOTTOM_PADDING = 40;
    private static final int RESULT_HALF_W = 256;
    private static final int RESULT_HALF_H = 146;
    private static final int ROW_W = 320;
    private static final int ROW_H = 50;
    private static final int ROW_PITCH = 62;
    private static final int GUIDE_HALF_W = 228;
    private static final int GUIDE_HALF_H = 240;
    private static final int CHAPTER_HALF_W = 280;
    private static final int CHAPTER_HALF_H = 196;
    private static final int DEFENSE_HALF_W = 224;
    private static final String[][] GUIDE_CONTROLS = {
            {"WASD / ↑↓←→", "Di chuyển và điều hướng"},
            {"SPACE", "Bắn / Chém / Đặt súng máy"},
            {"1 - 6", "Đổi nhanh ô vũ khí / vật phẩm"},
            {"SHIFT", "Lướt né"},
            {"E", "Tương tác / Quản lý công trình"},
            {"B", "Mở túi đồ"},
            {"Q", "Thả vũ khí / vật phẩm đang chọn"},
            {"F", "Kích hoạt chiêu cuối (Ulti)"},
            {"X", "Hủy đặt công trình"},
            {"ESC", "Tạm dừng trò chơi"},
            {"F11", "Bật / tắt toàn màn hình"}
    };

    static void center(Graphics2D g, String label, int cx, int baseline, int size, Color color) {
        g.setColor(color);
        UIFont.drawCentered(g, label, cx, baseline, Font.BOLD, size);
    }

    static void button(Graphics2D g, Rectangle r, String label, boolean active) {
        cut(g, r.x, r.y + 4, r.width, r.height, 0, INK);
        cut(g, r.x, r.y, r.width, r.height, 0, INK);
        cut(g, r.x, r.y, r.width, r.height, 2, active ? LIGHT : EDGE);
        cut(g, r.x, r.y, r.width, r.height, 4, active ? GOLD : PANEL);
        fill(g, r.x + 8, r.y + r.height - 7, r.width - 16, 3, active ? BEVEL : INK);
        int size = 19;
        while (size > 14 && UIFont.stringWidth(g, label, Font.BOLD, size) > r.width - 28) size--;
        center(g, label, r.x + r.width / 2, r.y + r.height / 2 + size / 3, size, active ? INK : TEXT);
    }

    public static void tooltipBox(Graphics2D g, int x, int y, int w, int h, boolean alert) {
        cutSmall(g, x, y + 2, w, h, INK);
        cutSmall(g, x, y, w, h, INK);
        cutSmall(g, x + 1, y + 1, w - 2, h - 2, alert ? SHORT : EDGE);
        cutSmall(g, x + 2, y + 2, w - 4, h - 4, BG);
    }

    /** Vẽ khung pixel vát góc 2px có bóng đổ (dùng chung cho HUD boss, banner, nhãn ngoài gói ui). */
    public static void pixelBox(Graphics2D g, int x, int y, int w, int h, Color border, Color fillColor) {
        smallFrame(g, x, y, w, h, border, fillColor);
    }

    /** Vẽ khung pixel vát góc 2px không bóng đổ (dùng cho thẻ nhỏ nằm trên nền sẵn). */
    public static void pixelBoxFlat(Graphics2D g, int x, int y, int w, int h, Color border, Color fillColor) {
        cutSmall(g, x, y, w, h, INK);
        cutSmall(g, x + 1, y + 1, w - 2, h - 2, border);
        cutSmall(g, x + 2, y + 2, w - 4, h - 4, fillColor);
    }

    /** Vẽ bong bóng thoại pixel vát góc có mũi tên trỏ xuống cho quái trên sân. */
    public static void pixelSpeechBubble(Graphics2D g, int x, int y, int w, int h, int tailCenterX) {
        int tx = Math.clamp(tailCenterX, x + 10, x + w - 10);
        cutSmall(g, x, y + 2, w, h, INK);
        cutSmall(g, x, y, w, h, INK);
        cutSmall(g, x + 1, y + 1, w - 2, h - 2, EDGE);
        cutSmall(g, x + 2, y + 2, w - 4, h - 4, new Color(255, 249, 222));
        // Đuôi trỏ pixel bậc thang
        fill(g, tx - 4, y + h - 2, 9, 4, INK);
        fill(g, tx - 2, y + h + 2, 5, 2, INK);
        fill(g, tx - 1, y + h + 4, 3, 2, INK);
        fill(g, tx - 3, y + h - 3, 7, 3, new Color(255, 249, 222));
        fill(g, tx - 1, y + h, 3, 2, new Color(255, 249, 222));
    }

    private static int pauseHalfHeight() {
        int buttonsHeight = (PAUSE_COUNT - 1) * ROW_PITCH + ROW_H;
        return (PAUSE_FIRST_ROW_OFFSET + buttonsHeight + PAUSE_BOTTOM_PADDING + 1) / 2;
    }

    public static Rectangle pausePanel(int width, int height) {
        int halfH = pauseHalfHeight();
        return new Rectangle(width / 2 - PAUSE_HALF_W, height / 2 - halfH,
                PAUSE_HALF_W * 2, halfH * 2);
    }

    public static Rectangle row(int width, int height, int index, boolean result) {
        int y = result
                ? height / 2 - 4 + ROW_PITCH * index
                : pausePanel(width, height).y + PAUSE_FIRST_ROW_OFFSET + ROW_PITCH * index;
        return new Rectangle(width / 2 - ROW_W / 2, y, ROW_W, ROW_H);
    }

    public static Rectangle guidePanel(int width, int height) {
        return new Rectangle(width / 2 - GUIDE_HALF_W, height / 2 - GUIDE_HALF_H,
                GUIDE_HALF_W * 2, GUIDE_HALF_H * 2);
    }

    public static Rectangle guideCloseButton(int width, int height) {
        Rectangle panel = guidePanel(width, height);
        int bw = 240, bh = 48;
        return new Rectangle(width / 2 - bw / 2, panel.y + panel.height - 28 - bh, bw, bh);
    }

    public static Rectangle chapterPanel(int width, int height) {
        return new Rectangle(width / 2 - CHAPTER_HALF_W, height / 2 - CHAPTER_HALF_H,
                CHAPTER_HALF_W * 2, CHAPTER_HALF_H * 2);
    }

    public static Rectangle chapterRow(int width, int height, int index) {
        Rectangle panel = chapterPanel(width, height);
        int bw = panel.width - 56;
        int bh = 68;
        int gap = 12;
        return new Rectangle(panel.x + 28, panel.y + 76 + index * (bh + gap), bw, bh);
    }

    public static Rectangle chapterCloseButton(int width, int height) {
        Rectangle panel = chapterPanel(width, height);
        int bw = 200, bh = 42;
        return new Rectangle(width / 2 - bw / 2, panel.y + panel.height - 26 - bh, bw, bh);
    }

    public static void chapterSelect(Graphics2D source, int width, int height,
                                     List<StoryRegistry.ChapterMeta> chapters,
                                     StoryCampaignProgress progress, int selected) {
        chapterSelect(source, width, height, chapters, progress, selected, false);
    }

    public static void chapterSelect(Graphics2D source, int width, int height,
                                     List<StoryRegistry.ChapterMeta> chapters,
                                     StoryCampaignProgress progress, int selected,
                                     boolean closeHovered) {
        Graphics2D g = (Graphics2D) source.create();
        openPopup(g, width, height, CHAPTER_HALF_W, CHAPTER_HALF_H, 48,
                "CHỌN CHƯƠNG CỐT TRUYỆN", LIGHT);

        for (int i = 0; i < chapters.size(); i++) {
            StoryRegistry.ChapterMeta meta = chapters.get(i);
            Rectangle r = chapterRow(width, height, i);
            boolean active = !closeHovered && i == selected;
            boolean unlocked = progress != null ? progress.isUnlocked(meta.id()) : meta.unlocked();
            boolean done = progress != null && progress.isCompleted(meta.id());

            cut(g, r.x, r.y + 4, r.width, r.height, 0, INK);
            cut(g, r.x, r.y, r.width, r.height, 0, INK);
            if (unlocked) {
                cut(g, r.x, r.y, r.width, r.height, 2, active ? LIGHT : EDGE);
                cut(g, r.x, r.y, r.width, r.height, 4, active ? GOLD : PANEL);
                fill(g, r.x + 8, r.y + r.height - 7, r.width - 16, 3, active ? BEVEL : INK);

                String heading = "Chương " + meta.number() + " · " + meta.title();
                text(g, heading, r.x + 18, r.y + 28, 17, true, active ? INK : LIGHT);
                text(g, meta.subtitle(), r.x + 18, r.y + 50, 13, false, active ? new Color(0x302B20) : MUTED);

                if (done) {
                    String tag = "✓ ĐÃ HOÀN THÀNH";
                    int tw = UIFont.stringWidth(g, tag, Font.BOLD, 11) + 18;
                    int tx = r.x + r.width - tw - 14;
                    int ty = r.y + 12;
                    pixelBoxFlat(g, tx, ty, tw, 22,
                            active ? BEVEL : new Color(0x52B778),
                            active ? INK : new Color(34, 72, 48));
                    text(g, tag, tx + 9, ty + 15, 11, true, active ? GOLD : new Color(0x78E89A));
                }
            } else {
                cut(g, r.x, r.y, r.width, r.height, 2, active ? MUTED : new Color(0x2E3B42));
                cut(g, r.x, r.y, r.width, r.height, 4, active ? new Color(0x283238) : new Color(0x161D21));
                fill(g, r.x + 8, r.y + r.height - 7, r.width - 16, 3, INK);

                String heading = "Chương " + meta.number() + " · " + meta.title();
                text(g, heading, r.x + 18, r.y + 28, 17, true, active ? TEXT : MUTED);
                text(g, meta.subtitle(), r.x + 18, r.y + 50, 13, false, new Color(0x6D7C84));

                String lockTag = "KHÓA · XONG CHƯƠNG " + (meta.number() - 1);
                int tw = UIFont.stringWidth(g, lockTag, Font.BOLD, 11) + 18;
                int tx = r.x + r.width - tw - 14;
                int ty = r.y + 12;
                pixelBoxFlat(g, tx, ty, tw, 22, new Color(0x8E565E), new Color(44, 30, 34));
                text(g, lockTag, tx + 9, ty + 15, 11, true, new Color(0xE0A0A0));
            }
        }

        button(g, chapterCloseButton(width, height), "Đóng", closeHovered);
        g.dispose();
    }

    public static Rectangle defensePanel(int width, int height, int optionCount) {
        int panelH = 98 + optionCount * 54 + 54;
        return new Rectangle(width / 2 - DEFENSE_HALF_W, (height - panelH) / 2, DEFENSE_HALF_W * 2, panelH);
    }

    public static Rectangle defenseRow(int width, int height, int optionCount, int index) {
        Rectangle panel = defensePanel(width, height, optionCount);
        int bw = 384, bh = 44;
        return new Rectangle(width / 2 - bw / 2, panel.y + 96 + index * 54, bw, bh);
    }

    public static void pause(Graphics2D source, int width, int height, int selected) {
        draw(source, width, height, selected, "TẠM DỪNG", LIGHT, null, PAUSE[0]);
    }

    public static void result(Graphics2D source, int width, int height, int selected,
                              boolean victory, String title, String score, String restart) {
        Color accent = victory ? new Color(0x60DC84) : new Color(0xFF7878);
        draw(source, width, height, selected, title, accent, score, restart);
    }

    public static void defenseMenu(Graphics2D source, int width, int height,
                                   String title, String status, List<String> options, int selected) {
        Graphics2D g = (Graphics2D) source.create();
        Rectangle panel = defensePanel(width, height, options.size());
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        fill(g, 0, 0, width, height, new Color(5, 13, 16, 165));
        popupFrame(g, panel.x, panel.y, panel.width, panel.height);
        popupHeader(g, panel.x, panel.width, panel.y + 52, 26, title.toUpperCase(Locale.ROOT), LIGHT);

        int subSize = 14;
        while (subSize > 10 && UIFont.stringWidth(g, status, Font.PLAIN, subSize) > panel.width - 44) subSize--;
        g.setColor(MUTED);
        UIFont.drawCentered(g, status, width / 2, panel.y + 78, Font.PLAIN, subSize);

        for (int i = 0; i < options.size(); i++) {
            button(g, defenseRow(width, height, options.size(), i), options.get(i), selected == i);
        }

        int footerY = panel.y + panel.height - 46;
        fill(g, panel.x + 28, footerY, panel.width - 56, 1, DIVIDER);
        String[][] hints = {{"W/S", "Chọn"}, {"E", "Xác nhận"}, {"ESC", "Đóng"}};
        int totalW = 0;
        for (int i = 0; i < hints.length; i++) {
            int kw = Math.max(26, UIFont.stringWidth(g, hints[i][0], Font.BOLD, 13) + 16);
            int aw = UIFont.stringWidth(g, hints[i][1], Font.PLAIN, 14);
            totalW += kw + 8 + aw + (i < hints.length - 1 ? 20 : 0);
        }
        int kx = width / 2 - totalW / 2;
        int baseline = panel.y + panel.height - 19;
        for (String[] hint : hints) {
            kx = key(g, kx, baseline, hint[0], hint[1]);
        }
        g.dispose();
    }

    public static void guide(Graphics2D source, int width, int height) {
        guide(source, width, height, false);
    }

    public static void guide(Graphics2D source, int width, int height, boolean closeHovered) {
        Graphics2D g = (Graphics2D) source.create();
        Rectangle panel = openPopup(g, width, height, GUIDE_HALF_W, GUIDE_HALF_H, 54, "HƯỚNG DẪN CHƠI", LIGHT);

        int badgeX = panel.x + 36;
        int badgeW = 122;
        int badgeH = 22;
        int descX = badgeX + badgeW + 18;
        int rowPitch = 29;
        int startY = panel.y + 72;

        for (int i = 0; i < GUIDE_CONTROLS.length; i++) {
            int ry = startY + i * rowPitch;
            if (i > 0) {
                fill(g, panel.x + 30, ry - 4, panel.width - 60, 1, DIVIDER);
            }
            keycap(g, badgeX, ry, badgeW, badgeH, GUIDE_CONTROLS[i][0]);
            text(g, GUIDE_CONTROLS[i][1], descX, ry + badgeH / 2 + 4, 15, false, TEXT);
        }

        button(g, guideCloseButton(width, height), "Đóng", closeHovered);
        g.dispose();
    }

    private static Rectangle openPopup(Graphics2D g, int width, int height, int halfWidth, int halfHeight,
                                       int titleOffset, String title, Color accent) {
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        fill(g, 0, 0, width, height, new Color(5, 13, 16, 165));
        int cx = width / 2, cy = height / 2;
        Rectangle panel = new Rectangle(cx - halfWidth, cy - halfHeight, halfWidth * 2, halfHeight * 2);
        popupFrame(g, panel.x, panel.y, panel.width, panel.height);
        popupHeader(g, panel.x, panel.width, panel.y + titleOffset, 28, title, accent);
        return panel;
    }

    private static void draw(Graphics2D source, int width, int height, int selected,
                             String title, Color accent, String score, String firstOption) {
        boolean result = score != null;
        Graphics2D g = (Graphics2D) source.create();
        int cx = width / 2, cy = height / 2;
        int halfWidth = result ? RESULT_HALF_W : PAUSE_HALF_W;
        int halfHeight = result ? RESULT_HALF_H : pauseHalfHeight();
        openPopup(g, width, height, halfWidth, halfHeight, 59, title, accent);
        if (result) {
            int subSize = 17;
            while (subSize > 12 && UIFont.stringWidth(g, score, Font.BOLD, subSize) > halfWidth * 2 - 48) {
                subSize--;
            }
            center(g, score, cx, cy - 41, subSize, LIGHT);
        }
        int optionCount = result ? RESULT_COUNT : PAUSE_COUNT;
        for (int i = 0; i < optionCount; i++) {
            String label = i == 0 ? firstOption
                    : result ? "Thoát về màn hình chính" : PAUSE[i];
            button(g, row(width, height, i, result), label, selected == i);
        }
        g.dispose();
    }
}
