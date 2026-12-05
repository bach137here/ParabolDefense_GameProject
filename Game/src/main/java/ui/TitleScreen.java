package ui;

import game.GamePanel;
import game.SoundEffect;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.QuadCurve2D;
import java.util.List;
import static ui.MenuPanel.*;

/** Màn hình chính vào game mang chủ đề Đại học Bách khoa Hà Nội (HUST) và Cổng Parabol. */
public final class TitleScreen {

    private static final Color HUST_CRIMSON = new Color(184, 41, 47);
    private static final Color HUST_CRIMSON_DARK = new Color(118, 25, 31);

    private record MenuItem(String label, String subtitle, String icon) { }

    private static final List<MenuItem> ITEMS = List.of(
            new MenuItem("Cốt truyện (14 Wave)", "Chiến dịch cùng Sanbaka · 5 hồi cốt truyện", "ui/play_btn"),
            new MenuItem("Vào trận tự do (Endless)", "Chế độ vô tận · Đầy đủ Boss & Siêu Boss 23:59", "ui/arrow_right"),
            new MenuItem("Hướng dẫn chơi", "Phím điều khiển, Xưởng Bách Khoa & mẹo sinh tồn", "items/magic_notebook"),
            new MenuItem("Thoát game", "Đóng trò chơi", "ui/key_esc")
    );

    private static final int MENU_X = 342;
    private static final int MENU_Y = 206;
    private static final int MENU_W = 410;
    private static final int ROW_H = 56;
    private static final int ROW_GAP = 10;
    private static final Rectangle GUIDE_CLOSE_BUTTON = new Rectangle(692, 456, 180, 34);

    private final GamePanel gp;
    private int selectedIndex;
    private boolean guideOpen;
    private int tick;
    private int prevMouseX = -1;
    private int prevMouseY = -1;

    private boolean hasMovedMouse(int mx, int my) {
        return prevMouseX >= 0 && (mx != prevMouseX || my != prevMouseY);
    }

    public TitleScreen(GamePanel gp) {
        this.gp = gp;
    }

    public void reset() {
        selectedIndex = 0;
        guideOpen = false;
        tick = 0;
    }

    public int getSelectedIndex() {
        return selectedIndex;
    }

    public boolean isGuideOpen() {
        return guideOpen;
    }

    public Rectangle getButtonBounds(int index) {
        if (index < 0 || index >= ITEMS.size()) {
            return new Rectangle();
        }
        return new Rectangle(MENU_X + 18, MENU_Y + 18 + index * (ROW_H + ROW_GAP), MENU_W - 36, ROW_H);
    }

    public void update() {
        tick++;
        int mx = (int) Math.round(gp.mouseH.mouseX);
        int my = (int) Math.round(gp.mouseH.mouseY);
        boolean clicked = gp.mouseH.leftClicked;

        if (guideOpen) {
            if (gp.keyH.escapePressed || gp.keyH.restartPressed || gp.keyH.attackTapped
                    || gp.keyH.interactPressed || clicked) {
                guideOpen = false;
                SoundEffect.play("ui_click");
            }
            return;
        }

        if (gp.keyH.navUpPressed) {
            selectedIndex = Math.floorMod(selectedIndex - 1, ITEMS.size());
            SoundEffect.play("ui_click");
        } else if (gp.keyH.navDownPressed) {
            selectedIndex = Math.floorMod(selectedIndex + 1, ITEMS.size());
            SoundEffect.play("ui_click");
        }

        int lastMx = mx;
        for (int i = 0; i < ITEMS.size(); i++) {
            if (getButtonBounds(i).contains(mx, my)) {
                if (clicked) {
                    selectedIndex = i;
                    activateSelected();
                    return;
                }
                if (hasMovedMouse(mx, my)) {
                    selectedIndex = i;
                }
            }
        }
        prevMouseX = mx;
        prevMouseY = my;

        if (gp.keyH.restartPressed || gp.keyH.attackTapped || gp.keyH.interactPressed) {
            activateSelected();
        }
    }

    private void activateSelected() {
        SoundEffect.play("ui_click");
        switch (selectedIndex) {
            case 0 -> gp.startStoryIntro();
            case 1 -> gp.startGameplay();
            case 2 -> guideOpen = true;
            case 3 -> gp.exitGame();
            default -> { }
        }
    }

    public void draw(Graphics2D source) {
        Graphics2D g = (Graphics2D) source.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawAnimatedBackdrop(g);
        drawHeroHeader(g);
        drawMenuCard(g);
        drawFooterBar(g);

        if (guideOpen) {
            drawGuideModal(g);
        }
        g.dispose();
    }

    private void drawAnimatedBackdrop(Graphics2D source) {
        Graphics2D g = (Graphics2D) source.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        // Sân trường làm nền chính
        g.drawImage(gp.assets.getImage("maps/Yard"), 0, 0, gp.screenWidth, gp.screenHeight, null);

        // Lớp phủ hoàng hôn nhẹ giúp nổi bật chữ và menu
        g.setPaint(new GradientPaint(0, 0, new Color(12, 18, 22, 155),
                gp.screenWidth, gp.screenHeight, new Color(16, 12, 16, 205)));
        g.fillRect(0, 0, gp.screenWidth, gp.screenHeight);

        // Cổng Parabol bên trái vẫn hiện rõ
        g.drawImage(gp.assets.getImage("gate/Gate_1"), -5, -40, 200, 630, null);

        // Người chơi và công trình phòng thủ đứng canh cổng
        int pFrame = (tick / 14) % 4 + 1;
        int bob = (int) Math.round(Math.sin(tick * 0.08) * 2);
        g.drawImage(gp.assets.getImage("defense/sandbag_1"), 272, 224, 48, 48, null);
        g.drawImage(gp.assets.getImage("defense/sandbag_1"), 272, 290, 48, 48, null);
        int tFrame = ((tick / 16) % 2) + 1;
        g.drawImage(gp.assets.getImage("defense/turret_right_" + tFrame), 214, 240, 48, 48, null);
        g.drawImage(gp.assets.getImage("player/player_right_" + pFrame), 184, 286 + bob, 48, 48, null);

        // Bóng quái tuần tra phía xa bên phải
        int mFrame = ((tick / 15) % 2) + 1;
        int ghostFloat = (int) Math.round(Math.sin(tick * 0.07) * 5);
        g.drawImage(gp.assets.getImage("monster/ghost_left_" + mFrame), 842, 212 + ghostFloat, 48, 48, null);
        g.drawImage(gp.assets.getImage("monster/giaitich1_left_" + mFrame), 896, 286 - ghostFloat / 2, 48, 48, null);
        g.drawImage(gp.assets.getImage("monster/pointf_left_" + mFrame), 810, 344 + ghostFloat / 2, 48, 48, null);

        // Hạt sáng trôi nhẹ trong không khí
        for (int i = 0; i < 24; i++) {
            int px = (i * 53 + tick * (1 + i % 2)) % gp.screenWidth;
            int py = (i * 37 + (int) Math.round(Math.sin(tick * 0.03 + i) * 18) + gp.screenHeight) % gp.screenHeight;
            g.setColor(i % 3 == 0 ? new Color(249, 201, 118, 125) : new Color(215, 86, 86, 95));
            int size = 3 + (i % 3);
            g.fillOval(px, py, size, size);
        }
        g.dispose();
    }

    private void drawHeroHeader(Graphics2D g) {
        int centerX = MENU_X + MENU_W / 2;

        // Vòm Parabol trang trí phía sau tiêu đề
        g.setColor(new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), 145));
        g.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new QuadCurve2D.Float(centerX - 188, 128, centerX, 44, centerX + 188, 128));
        g.setColor(new Color(HUST_CRIMSON.getRed(), HUST_CRIMSON.getGreen(), HUST_CRIMSON.getBlue(), 180));
        g.setStroke(new BasicStroke(1.6f));
        g.draw(new QuadCurve2D.Float(centerX - 168, 134, centerX, 58, centerX + 168, 134));

        // Badge HUST đỏ son
        String badge = "CỔNG PARABOL · HUST TOWER DEFENSE";
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        int bw = g.getFontMetrics().stringWidth(badge) + 28;
        int bx = centerX - bw / 2;
        fill(g, bx, 26, bw, 26, HUST_CRIMSON_DARK);
        g.setColor(HUST_CRIMSON);
        g.drawRect(bx, 26, bw, 26);
        text(g, badge, bx + 14, 44, 12, true, GOLD);

        // Tiêu đề chính
        String title = "CỔNG PARABOL";
        Font titleFont = new Font(Font.SANS_SERIF, Font.BOLD, 46);
        g.setFont(titleFont);
        FontMetrics fm = g.getFontMetrics();
        int tx = centerX - fm.stringWidth(title) / 2;
        int ty = 132;
        g.setColor(new Color(0, 0, 0, 175));
        g.drawString(title, tx + 3, ty + 3);
        g.setPaint(new GradientPaint(0, ty - 38, new Color(255, 244, 214), 0, ty + 6, GOLD));
        g.drawString(title, tx, ty);

        // Dòng mô tả ngắn
        String subtitle = "Bảo vệ cổng trường qua 14 đợt — Đừng để kẹt lại lúc 23:59!";
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
        int sw = g.getFontMetrics().stringWidth(subtitle);
        g.setColor(new Color(224, 232, 226));
        g.drawString(subtitle, centerX - sw / 2, 166);
    }

    private void drawMenuCard(Graphics2D g) {
        int cardH = ITEMS.size() * ROW_H + (ITEMS.size() - 1) * ROW_GAP + 36;
        fill(g, MENU_X + 5, MENU_Y + 6, MENU_W, cardH, new Color(0, 0, 0, 130));
        fill(g, MENU_X, MENU_Y, MENU_W, cardH, LINE);
        fill(g, MENU_X + 1, MENU_Y + 1, MENU_W - 2, cardH - 2, new Color(25, 35, 38, 240));
        fill(g, MENU_X + 1, MENU_Y + 1, MENU_W - 2, 4, HUST_CRIMSON);

        for (int i = 0; i < ITEMS.size(); i++) {
            MenuItem item = ITEMS.get(i);
            Rectangle r = getButtonBounds(i);
            boolean selected = i == selectedIndex;

            if (selected) {
                glow(g, r.x, r.y, r.width, r.height);
            }
            slot(g, r.x, r.y, r.width, r.height, selected);

            if (selected) {
                fill(g, r.x + 2, r.y + 6, 4, r.height - 12, HUST_CRIMSON);
            }

            icon(g, gp, item.icon(), r.x + 14, r.y + 11, 34);
            text(g, item.label(), r.x + 60, r.y + 25, 16, true, selected ? GOLD : TEXT);
            text(g, item.subtitle(), r.x + 60, r.y + 44, 12, false, selected ? TEXT : MUTED);

            if (selected) {
                text(g, "▶", r.x + r.width - 24, r.y + 34, 14, true, GOLD);
            }
        }
    }

    private void drawFooterBar(Graphics2D g) {
        fill(g, 0, gp.screenHeight - 40, gp.screenWidth, 40, new Color(14, 20, 22, 220));
        fill(g, 0, gp.screenHeight - 40, gp.screenWidth, 1, LINE);

        int x = 28;
        int base = gp.screenHeight - 14;
        x = key(g, x, base, "W/S · ↑↓", "Chọn mục");
        x = key(g, x, base, "ENTER / Chuột trái", "Xác nhận");
        key(g, x, base, "F11", "Toàn màn hình");

        String version = "v1.0 · HUST OOP";
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        int vw = g.getFontMetrics().stringWidth(version);
        text(g, version, gp.screenWidth - vw - 24, base, 12, true, MUTED);
    }

    private void drawGuideModal(Graphics2D source) {
        Graphics2D g = MenuPanel.open(source, gp, 780, 440, "Hướng dẫn chơi");
        fill(g, 20, 68, 355, 304, SURFACE);
        fill(g, 395, 68, 365, 304, SURFACE);
        g.setColor(LINE);
        g.drawRect(20, 68, 355, 304);
        g.drawRect(395, 68, 365, 304);

        text(g, "Điều khiển cơ bản", 36, 95, 16, true, GOLD);
        String[][] controls = {
                {"W A S D", "Di chuyển nhân vật"},
                {"SPACE", "Bắn súng / Chém kiếm"},
                {"1 - 3", "Đổi nhanh ô vũ khí"},
                {"E", "Mở túi đồ / Đặt tháp / Vào bàn"},
                {"G", "Đặt Súng máy xuống sân"},
                {"R / U / T / X", "Sửa / Nâng cấp / Đổi ngắm / Tháo"},
                {"ESC", "Tạm dừng trò chơi"},
                {"F11", "Bật / tắt toàn màn hình"}
        };
        for (int i = 0; i < controls.length; i++) {
            int ry = 122 + i * 31;
            fill(g, 34, ry - 15, 96, 22, new Color(28, 38, 40));
            g.setColor(LINE);
            g.drawRect(34, ry - 15, 96, 22);
            text(g, controls[i][0], 41, ry, 12, true, GOLD);
            text(g, controls[i][1], 140, ry, 13, false, TEXT);
        }

        text(g, "Mẹo sinh tồn Bách Khoa", 411, 95, 16, true, GOLD);
        String[] tips = {
                "• Bảo vệ Cổng Parabol qua trọn 10 đợt quái.",
                "• Đi qua khe cổng bên trái để vào Xưởng.",
                "• Ở Xưởng: chế tạo tháp, mua vũ khí, ăn Bún Bò.",
                "• Bún Bò giá 50 điểm: giữ SPACE để hồi máu.",
                "• Quái ngoài sân vẫn tấn công khi ở Xưởng!",
                "• Gấu Băng ra ở Đợt 4 & 8; Đạn Vòng ở Đợt 5.",
                "• Trùm cuối Giáo Trình Giải Tích I xuất hiện Đợt 10.",
                "• Nhặt Giấy nháp, Bút đỏ, Bê tông để chế & nâng cấp."
        };
        for (int i = 0; i < tips.length; i++) {
            text(g, tips[i], 411, 124 + i * 30, 13, false, i == 4 ? SHORT : TEXT);
        }

        text(g, "Credit: Nhân vật Sanbaka — Cốt truyện hoàn toàn hư cấu, không liên hệ tổ chức hay cá nhân có thật.",
                24, 386, 11, false, MUTED);

        // Nút Đóng ở thanh chân modal (trong hệ tọa độ gốc panel 780x440)
        int x = key(g, 22, 422, "ESC / ENTER / Click", "Đóng hướng dẫn");
        fill(g, Math.max(x + 20, 588), 399, 172, 32, HUST_CRIMSON);
        g.setColor(GOLD);
        g.drawRect(Math.max(x + 20, 588), 399, 172, 32);
        text(g, "Đã hiểu · Đóng", Math.max(x + 20, 588) + 34, 420, 13, true, TEXT);
        g.dispose();
    }
}
