package ui;

import game.GamePanel;
import game.SoundEffect;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.util.List;
import static ui.MenuPanel.*;

/** Màn hình chính vào game mang chủ đề Đại học Bách khoa Hà Nội (HUST) và Cổng Parabol. */
public final class TitleScreen {

    private static final Color HUST_CRIMSON = new Color(184, 41, 47);
    private static final List<String> ITEMS = List.of(
            "Chế độ cốt truyện", "Chế độ vô tận", "Hướng dẫn chơi", "Thoát game");

    private static final int MENU_X = 322;
    private static final int MENU_Y = 174;
    private static final int MENU_W = 380;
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
        int cx = gp.screenWidth / 2;
        String title = "CỔNG PARABOL";
        java.awt.Font font = new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 54);
        if (font.canDisplayUpTo(title) != -1) font = new java.awt.Font("Arial", java.awt.Font.BOLD, 54);
        g.setFont(font);
        int x = cx - g.getFontMetrics().stringWidth(title) / 2;
        g.setColor(new Color(0x101D20));
        g.drawString(title, x + 3, 130);
        g.setColor(GOLD);
        g.drawString(title, x, 126);
        fill(g, cx - 84, 160, 168, 3, GOLD);
    }

    private void drawMenuCard(Graphics2D g) {
        for (int i = 0; i < ITEMS.size(); i++)
            GameMenu.button(g, getButtonBounds(i), ITEMS.get(i), selectedIndex == i);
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
                {"WASD / ↑↓←→", "Di chuyển và điều hướng"},
                {"SPACE", "Bắn / Chém / Đặt súng máy"},
                {"1 - 6", "Đổi nhanh ô vũ khí"},
                {"B / E", "Túi đồ / Tương tác"},
                {"F / X", "Kích hoạt Ulti / Hủy đặt trụ"},
                {"Shift / E", "Lướt né / Quản lý công trình"},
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
