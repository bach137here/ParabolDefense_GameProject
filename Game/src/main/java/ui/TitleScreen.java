package ui;

import game.GamePanel;
import game.SoundEffect;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.Polygon;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.List;
import story.StoryRegistry;

/** Màn hình chính Parabol Defense với key art chủ đề đa vũ trụ. */
public final class TitleScreen {

    private static final List<String> ITEMS = List.of(
            "Chế độ cốt truyện", "Chế độ vô tận", "Hướng dẫn chơi", "Thoát game");

    private static final int MENU_X = 64;
    private static final int MENU_Y = 236;
    private static final int MENU_W = 340;
    private static final int ROW_H = 52;
    private static final int ROW_GAP = 12;

    private final GamePanel gp;
    private int selectedIndex;
    private boolean guideOpen;
    private boolean chapterSelectOpen;
    private int chapterSelectedIndex;
    private boolean optionsOpen;
    private boolean draggingVolume;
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
        chapterSelectOpen = false;
        chapterSelectedIndex = 0;
        optionsOpen = false;
        draggingVolume = false;
        tick = 0;
    }

    public int getSelectedIndex() {
        return selectedIndex;
    }

    public boolean isGuideOpen() {
        return guideOpen;
    }

    public boolean isChapterSelectOpen() {
        return chapterSelectOpen;
    }

    public int getChapterSelectedIndex() {
        return chapterSelectedIndex;
    }

    public Rectangle getChapterOptionBounds(int index) {
        if (index < 0 || index >= StoryRegistry.catalog().size()) {
            return new Rectangle();
        }
        return GameMenu.chapterRow(gp.screenWidth, gp.screenHeight, index);
    }

    public boolean isOptionsOpen() {
        return optionsOpen;
    }

    public void openOptions() {
        optionsOpen = true;
    }

    public void updateOptions() {
        tick++;
        int mx = (int) Math.round(gp.mouseH.mouseX);
        int my = (int) Math.round(gp.mouseH.mouseY);
        boolean clicked = gp.mouseH.leftClicked;
        Rectangle slider = getVolumeSliderBounds();
        if (gp.mouseH.leftPressed && (draggingVolume || slider.contains(mx, my))) {
            draggingVolume = true;
            gp.setAudioVolume(Math.clamp((mx - slider.x) / (float) slider.width, 0f, 1f));
        }
        if (!gp.mouseH.leftPressed) draggingVolume = false;
        if (gp.keyH.navLeftPressed || gp.keyH.navRightPressed) {
            float volume = gp.getAudioVolume() + (gp.keyH.navRightPressed ? 0.05f : -0.05f);
            gp.setAudioVolume(Math.clamp(volume, 0f, 1f));
        }
        if (gp.keyH.escapePressed || gp.keyH.optionsPressed
                || (clicked && !slider.contains(mx, my))) {
            optionsOpen = false;
            draggingVolume = false;
            SoundEffect.play("ui_click");
        }
        prevMouseX = mx;
        prevMouseY = my;
    }

    public Rectangle getButtonBounds(int index) {
        if (index < 0 || index >= ITEMS.size()) {
            return new Rectangle();
        }
        return new Rectangle(MENU_X, MENU_Y + index * (ROW_H + ROW_GAP), MENU_W, ROW_H);
    }

    public void update() {
        tick++;
        int mx = (int) Math.round(gp.mouseH.mouseX);
        int my = (int) Math.round(gp.mouseH.mouseY);
        boolean clicked = gp.mouseH.leftClicked;

        if (optionsOpen) {
            updateOptions();
            return;
        }

        Rectangle optionsButton = getOptionsButtonBounds();
        if (gp.keyH.optionsPressed || (clicked && optionsButton.contains(mx, my))) {
            optionsOpen = true;
            SoundEffect.play("ui_click");
            return;
        }

        if (guideOpen) {
            boolean closeClicked = clicked && (GameMenu.guideCloseButton(gp.screenWidth, gp.screenHeight).contains(mx, my)
                    || !GameMenu.guidePanel(gp.screenWidth, gp.screenHeight).contains(mx, my));
            if (gp.keyH.escapePressed || gp.keyH.restartPressed || gp.keyH.attackTapped
                    || gp.keyH.interactPressed || closeClicked) {
                guideOpen = false;
                SoundEffect.play("ui_click");
            }
            prevMouseX = mx;
            prevMouseY = my;
            return;
        }

        if (chapterSelectOpen) {
            List<StoryRegistry.ChapterMeta> chapters = StoryRegistry.catalog();
            boolean closeClicked = clicked && (GameMenu.chapterCloseButton(gp.screenWidth, gp.screenHeight).contains(mx, my)
                    || !GameMenu.chapterPanel(gp.screenWidth, gp.screenHeight).contains(mx, my));
            if (gp.keyH.escapePressed || closeClicked) {
                chapterSelectOpen = false;
                SoundEffect.play("ui_click");
                prevMouseX = mx;
                prevMouseY = my;
                return;
            }
            if (gp.keyH.navUpPressed) {
                chapterSelectedIndex = Math.floorMod(chapterSelectedIndex - 1, chapters.size());
                SoundEffect.play("ui_click");
            } else if (gp.keyH.navDownPressed) {
                chapterSelectedIndex = Math.floorMod(chapterSelectedIndex + 1, chapters.size());
                SoundEffect.play("ui_click");
            }
            if (gp.keyH.slotPressed >= 0 && gp.keyH.slotPressed < chapters.size()) {
                chapterSelectedIndex = gp.keyH.slotPressed;
                launchSelectedChapter(chapters);
                prevMouseX = mx;
                prevMouseY = my;
                return;
            }
            for (int i = 0; i < chapters.size(); i++) {
                if (getChapterOptionBounds(i).contains(mx, my)) {
                    if (clicked) {
                        chapterSelectedIndex = i;
                        launchSelectedChapter(chapters);
                        return;
                    }
                    if (hasMovedMouse(mx, my)) {
                        chapterSelectedIndex = i;
                    }
                }
            }
            prevMouseX = mx;
            prevMouseY = my;
            if (gp.keyH.restartPressed || gp.keyH.interactPressed || (!clicked && gp.keyH.attackTapped)) {
                launchSelectedChapter(chapters);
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

    private void launchSelectedChapter(List<StoryRegistry.ChapterMeta> chapters) {
        if (chapterSelectedIndex < 0 || chapterSelectedIndex >= chapters.size()) {
            return;
        }
        StoryRegistry.ChapterMeta meta = chapters.get(chapterSelectedIndex);
        if (!gp.getStoryProgress().isUnlocked(meta.id())) {
            SoundEffect.play("ui_error");
            return;
        }
        chapterSelectOpen = false;
        SoundEffect.play("ui_click");
        gp.startStoryIntro(meta.id());
    }
    private void activateSelected() {
        SoundEffect.play("ui_click");
        switch (selectedIndex) {
            case 0 -> {
                chapterSelectOpen = true;
                chapterSelectedIndex = 0;
            }
            case 1 -> gp.startGameplay();
            case 2 -> guideOpen = true;
            case 3 -> gp.exitGame();
            default -> { /* no-op */ }
        }
    }

    public void draw(Graphics2D source) {
        Graphics2D g = (Graphics2D) source.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawAnimatedBackdrop(g);
        if (!guideOpen) {
            drawHeroHeader(g);
            drawMenuCard(g);
            drawOptionsButton(g);
        }

        if (guideOpen) {
            drawGuideModal(g);
        } else if (chapterSelectOpen) {
            GameMenu.chapterSelect(g, gp.screenWidth, gp.screenHeight,
                    StoryRegistry.catalog(), gp.getStoryProgress(), chapterSelectedIndex);
        } else if (optionsOpen) {
            drawOptionsModal(g);
        }
        g.dispose();
    }

    private void drawAnimatedBackdrop(Graphics2D source) {
        Graphics2D g = (Graphics2D) source.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        int w = gp.screenWidth;
        int h = gp.screenHeight;

        // Nền đa vũ trụ đứng yên hoàn toàn
        BufferedImage portalBg = gp.assets.getImage("ui/title_bg_portal");
        g.drawImage(portalBg, 0, 0, w, h, null);

        // Nhân vật Sanbaka tách lớp đứng yên cố định trên khung hình
        drawFloatingSanbakaLayer(g, h);

        drawGraphicAccentsAndScrim(g, w, h);
        drawForegroundEffects(g, w, h);

        if (!guideOpen) {
            drawControlBar(g, w, h);
        }
        g.dispose();
    }

    private void drawFloatingSanbakaLayer(Graphics2D g, int h) {
        BufferedImage charImg = gp.assets.getImage("ui/sanbaka_title_char");
        int charH = 544;
        int charW = (int) Math.round(charImg.getWidth() * (charH / (double) charImg.getHeight()));

        int px = 486;
        int py = h - charH + 10;

        // Vầng sáng hào quang cố định phía sau nhân vật
        int glowAlpha = 76;
        g.setPaint(new RadialGradientPaint(
                new Point2D.Float(px + charW * 0.48f, py + charH * 0.44f), 220f,
                new float[]{0f, 0.55f, 1f},
                new Color[]{
                        new Color(145, 238, 255, glowAlpha),
                        new Color(244, 148, 222, glowAlpha / 2),
                        new Color(16, 20, 48, 0)
                }
        ));
        g.fillOval(px + charW / 2 - 220, py + (int) (charH * 0.44) - 220, 440, 440);

        g.drawImage(charImg, px, py, charW, charH, null);

        // Hòa tan nhẹ phần chân sát cạnh dưới
        g.setPaint(new LinearGradientPaint(
                0, h - 54, 0, h,
                new float[]{0f, 1f},
                new Color[]{new Color(8, 12, 26, 0), new Color(8, 12, 26, 170)}
        ));
        g.fillRect(px, h - 54, charW, 54);
    }

    /** Dải vát đồ họa hero-shooter bên trái & lớp phủ dịu đảm bảo độ tương phản menu. */
    private void drawGraphicAccentsAndScrim(Graphics2D g, int w, int h) {
        g.setPaint(new LinearGradientPaint(
                0, 0, 480, 0,
                new float[]{0f, 0.65f, 1f},
                new Color[]{new Color(6, 10, 22, 165), new Color(8, 14, 30, 85), new Color(8, 14, 30, 0)}
        ));
        g.fillRect(0, 0, 480, h);

        Polygon slash = new Polygon(new int[]{0, 30, 12, 0}, new int[]{0, 0, h, h}, 4);
        g.setPaint(new LinearGradientPaint(
                0, 0, 0, h,
                new float[]{0f, 0.55f, 1f},
                new Color[]{new Color(255, 190, 46), new Color(240, 106, 40), new Color(200, 35, 63)}
        ));
        g.fillPolygon(slash);

        Polygon topFacet = new Polygon(new int[]{0, 30, 23, 0}, new int[]{0, 0, 185, 225}, 4);
        g.setColor(new Color(255, 242, 192, 65));
        g.fillPolygon(topFacet);

        Graphics2D lineG = (Graphics2D) g.create();
        lineG.setStroke(new BasicStroke(2f));
        lineG.setColor(new Color(255, 215, 118, 155));
        lineG.drawLine(38, 0, 20, h);
        lineG.dispose();

        g.setPaint(new LinearGradientPaint(0, 0, 0, 64, new float[]{0f, 1f},
                new Color[]{new Color(6, 10, 20, 115), new Color(6, 10, 20, 0)}));
        g.fillRect(0, 0, w, 64);
    }

    /** Lớp 7: Bokeh lớn tiền cảnh, cánh hoa ánh sáng rơi & tia sao 4 cánh lấp lánh. */
    private void drawForegroundEffects(Graphics2D g, int w, int h) {
        // 14 đốm bokeh lớn mềm mại (kiểu Special Week / Suisui)
        int[][] bokehs = {
                {468, 492, 54, 0}, {885, 488, 66, 1}, {962, 112, 48, 2}, {445, 76, 38, 0},
                {932, 368, 44, 0}, {520, 162, 34, 1}, {378, 520, 42, 2}, {660, 525, 46, 0},
                {814, 72, 32, 1}, {996, 260, 38, 2}, {574, 46, 30, 0}, {774, 468, 36, 1},
                {298, 540, 34, 0}, {915, 550, 52, 2}
        };
        for (int i = 0; i < bokehs.length; i++) {
            int bx = bokehs[i][0];
            int by = bokehs[i][1];
            int r = bokehs[i][2];
            Color c = switch (bokehs[i][3]) {
                case 0 -> new Color(255, 222, 142, 42);
                case 1 -> new Color(255, 166, 214, 38);
                default -> new Color(118, 232, 255, 36);
            };
            g.setPaint(new RadialGradientPaint(
                    new Point2D.Float(bx, by), r,
                    new float[]{0f, 0.75f, 1f},
                    new Color[]{new Color(c.getRed(), c.getGreen(), c.getBlue(), 16), c, new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)}
            ));
            g.fillOval(bx - r, by - r, r * 2, r * 2);
        }

        // 18 cánh hoa ánh sáng tĩnh trên khung hình
        for (int i = 0; i < 18; i++) {
            int px = (w + 40 - ((i * 97) % (w + 80)));
            int py = ((i * 63) % (h + 40)) - 20;
            double rot = i * 0.8;
            Graphics2D pG = (Graphics2D) g.create();
            pG.translate(px, py);
            pG.rotate(rot);
            pG.setColor(i % 3 == 0 ? new Color(255, 232, 170, 145) : new Color(255, 208, 232, 155));
            pG.fillOval(-6, -3, 12, 6);
            pG.setColor(new Color(255, 255, 255, 120));
            pG.fillOval(-3, -1, 6, 3);
            pG.dispose();
        }

        // 16 tia sao 4 cánh lấp lánh quanh Sanbaka, dải năng lượng và tiêu đề
        int[][] stars = {
                {584, 154, 11}, {664, 112, 8}, {868, 128, 12}, {954, 214, 9},
                {708, 398, 10}, {896, 386, 13}, {538, 344, 8}, {458, 198, 10},
                {386, 86, 9}, {72, 168, 8}, {612, 266, 15}, {784, 204, 8},
                {964, 434, 11}, {484, 432, 9}, {824, 492, 8}, {322, 134, 7}
        };
        for (int i = 0; i < stars.length; i++) {
            double pulse = 0.85;
            int r = (int) Math.max(4, Math.round(stars[i][2] * pulse));
            int alpha = Math.clamp(Math.round(235 * pulse), 70, 245);
            drawStarburst(g, stars[i][0], stars[i][1], r,
                    i % 3 == 0 ? new Color(175, 248, 255, alpha) : new Color(255, 244, 205, alpha));
        }
    }

    private void drawDiamond(Graphics2D g, int cx, int cy, int r, Color c) {
        Polygon d = new Polygon(new int[]{cx, cx + r, cx, cx - r}, new int[]{cy - r, cy, cy + r, cy}, 4);
        g.setColor(c);
        g.fillPolygon(d);
    }

    private void drawStarburst(Graphics2D g, int cx, int cy, int r, Color c) {
        int inner = Math.max(1, r / 5);
        Polygon star = new Polygon(
                new int[]{cx, cx + inner, cx + r, cx + inner, cx, cx - inner, cx - r, cx - inner},
                new int[]{cy - r, cy - inner, cy, cy + inner, cy + r, cy + inner, cy, cy - inner},
                8
        );
        g.setColor(c);
        g.fillPolygon(star);
    }

    private void drawControlBar(Graphics2D g, int w, int h) {
        int y = h - 32;
        int x = MENU_X;
        x = drawKeyBadge(g, x, y, "W / S · ↑ / ↓", "CHỌN");
        x = drawKeyBadge(g, x + 14, y, "ENTER / CLICK", "XÁC NHẬN");
        drawKeyBadge(g, x + 14, y, "ESC", "ĐÓNG");

        String tag = "PARABOL DEFENSE · HUST";
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        int tw = g.getFontMetrics().stringWidth(tag);
        g.setColor(new Color(205, 224, 238, 145));
        g.drawString(tag, w - tw - 28, y + 15);
    }

    private int drawKeyBadge(Graphics2D g, int x, int y, String keyText, String label) {
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        int kw = g.getFontMetrics().stringWidth(keyText) + 16;
        g.setColor(new Color(14, 24, 42, 205));
        g.fillRoundRect(x, y, kw, 22, 6, 6);
        g.setColor(new Color(255, 215, 118, 130));
        g.drawRoundRect(x, y, kw, 22, 6, 6);
        g.setColor(new Color(255, 228, 152));
        g.drawString(keyText, x + 8, y + 15);

        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        g.setColor(new Color(214, 228, 240, 195));
        g.drawString(label, x + kw + 8, y + 15);
        return x + kw + 8 + g.getFontMetrics().stringWidth(label);
    }

    private void drawHeroHeader(Graphics2D g) {
        int x = MENU_X;

        // Nhãn phụ & kim cương phát sáng phía trên tiêu đề
        drawDiamond(g, x + 5, 63, 5, new Color(255, 215, 118));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        g.setColor(new Color(138, 228, 255, 225));
        g.drawString("HUST  ·  23:59 MULTIVERSE", x + 18, 67);

        // Quầng sáng ấm phía sau tên game
        g.setPaint(new RadialGradientPaint(
                new Point2D.Float(x + 135, 112), 165f,
                new float[]{0f, 1f},
                new Color[]{new Color(255, 215, 118, 56), new Color(255, 215, 118, 0)}
        ));
        g.fillOval(x - 30, 112 - 165, 330, 330);

        // Tên game hiển thị lớn, căn trái
        String title = "PARABOL";
        Font font = new Font("Segoe UI", Font.BOLD, 56);
        if (font.canDisplayUpTo(title) != -1) font = new Font("Arial", Font.BOLD, 56);
        g.setFont(font);
        g.setColor(new Color(6, 12, 24, 220));
        g.drawString(title, x + 3, 137);
        g.setPaint(new GradientPaint(
                0, 82, new Color(255, 255, 255),
                0, 134, new Color(242, 178, 72)
        ));
        g.drawString(title, x, 133);

        // Phụ đề + 4 kim cương hạng mục kiểu splash art
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        String sub = "DEFENSE  ·  CỔNG PARABOL";
        g.setColor(new Color(230, 238, 246, 225));
        g.drawString(sub, x, 165);

        int starX = x + g.getFontMetrics().stringWidth(sub) + 18;
        for (int i = 0; i < 4; i++) {
            int sx = starX + i * 16;
            g.setPaint(new RadialGradientPaint(
                    new Point2D.Float(sx, 160), 9f,
                    new float[]{0f, 1f},
                    new Color[]{new Color(255, 226, 138, 110), new Color(255, 226, 138, 0)}
            ));
            g.fillOval(sx - 9, 151, 18, 18);
            drawDiamond(g, sx, 160, 5, new Color(255, 226, 132));
        }

        // Đường gạch chuyển sắc vàng -> lam
        g.setPaint(new LinearGradientPaint(
                x, 184, x + MENU_W, 184,
                new float[]{0f, 0.58f, 1f},
                new Color[]{new Color(255, 212, 108), new Color(103, 232, 249, 175), new Color(103, 232, 249, 0)}
        ));
        g.fillRect(x, 184, MENU_W, 3);
    }

    private void drawMenuCard(Graphics2D g) {
        for (int i = 0; i < ITEMS.size(); i++) {
            drawChamferedMenuButton(g, getButtonBounds(i), ITEMS.get(i), i, selectedIndex == i);
        }
    }

    /** Nút menu vát góc kiểu AAA hiện đại (kính tối viền kim loại / ánh vàng-san hô khi chọn). */
    private void drawChamferedMenuButton(Graphics2D source, Rectangle r, String label, int index, boolean active) {
        Graphics2D g = (Graphics2D) source.create();
        int cut = 12;
        Polygon poly = new Polygon(
                new int[]{r.x, r.x + r.width - cut, r.x + r.width, r.x + r.width, r.x + cut, r.x},
                new int[]{r.y, r.y, r.y + cut, r.y + r.height, r.y + r.height, r.y + r.height - cut},
                6
        );

        if (active) {
            g.setPaint(new RadialGradientPaint(
                    new Point2D.Float(r.x + r.width / 2f, r.y + r.height / 2f), r.width * 0.62f,
                    new float[]{0f, 1f},
                    new Color[]{new Color(255, 196, 76, 82), new Color(255, 196, 76, 0)}
            ));
            g.fillRect(r.x - 16, r.y - 12, r.width + 32, r.height + 24);

            g.setPaint(new GradientPaint(
                    r.x, r.y, new Color(255, 229, 143),
                    r.x + r.width, r.y + r.height, new Color(235, 102, 74)
            ));
            g.fillPolygon(poly);

            // Vệt sáng chéo lướt ngang trên nút đang chọn
            Shape prevClip = g.getClip();
            g.setClip(poly);
            int sheenX = r.x - 60 + ((tick * 4) % (r.width + 120));
            Polygon sheen = new Polygon(
                    new int[]{sheenX, sheenX + 34, sheenX + 12, sheenX - 22},
                    new int[]{r.y, r.y, r.y + r.height, r.y + r.height},
                    4
            );
            g.setColor(new Color(255, 255, 255, 58));
            g.fillPolygon(sheen);
            g.setClip(prevClip);

            g.setStroke(new BasicStroke(2f));
            g.setColor(new Color(255, 248, 224));
            g.drawPolygon(poly);

            drawDiamond(g, r.x + 22, r.y + r.height / 2, 5, new Color(18, 26, 44));
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
            g.setColor(new Color(14, 22, 38));
            g.drawString(label, r.x + 38, r.y + r.height / 2 + 6);

            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
            g.drawString("▸", r.x + r.width - 28, r.y + r.height / 2 + 6);
        } else {
            g.setColor(new Color(11, 20, 34, 196));
            g.fillPolygon(poly);

            g.setColor(new Color(103, 212, 240, 145));
            g.fillRect(r.x, r.y + 6, 4, r.height - cut - 6);

            g.setStroke(new BasicStroke(1.3f));
            g.setColor(new Color(170, 205, 230, 95));
            g.drawPolygon(poly);

            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 17));
            g.setColor(new Color(234, 242, 250));
            g.drawString(label, r.x + 22, r.y + r.height / 2 + 6);

            String num = String.format("0%d", index + 1);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
            g.setColor(new Color(138, 206, 230, 145));
            g.drawString(num, r.x + r.width - 34, r.y + r.height / 2 + 5);
        }
        g.dispose();
    }

    private Rectangle getOptionsButtonBounds() {
        return new Rectangle(gp.screenWidth - 174, 24, 150, 42);
    }

    private void drawOptionsButton(Graphics2D g) {
        Rectangle r = getOptionsButtonBounds();
        g.setColor(new Color(8, 20, 36, 220));
        g.fillRoundRect(r.x, r.y, r.width, r.height, 12, 12);
        g.setColor(new Color(103, 212, 240, 170));
        g.drawRoundRect(r.x, r.y, r.width, r.height, 12, 12);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        g.setColor(new Color(234, 242, 250));
        g.drawString("⚙ Tùy chọn", r.x + 14, r.y + 27);
    }

    private Rectangle getVolumeSliderBounds() {
        return new Rectangle(gp.screenWidth / 2 - 150, gp.screenHeight / 2 + 8, 300, 16);
    }

    public void drawOptionsModal(Graphics2D source) {
        Graphics2D g = (Graphics2D) source.create();
        int x = gp.screenWidth / 2 - 210;
        int y = gp.screenHeight / 2 - 100;
        g.setColor(new Color(5, 14, 28, 238));
        g.fillRoundRect(x, y, 420, 200, 18, 18);
        g.setStroke(new BasicStroke(2f));
        g.setColor(new Color(103, 212, 240, 190));
        g.drawRoundRect(x, y, 420, 200, 18, 18);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 25));
        g.setColor(new Color(255, 220, 140));
        g.drawString("TÙY CHỌN", x + 28, y + 42);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 17));
        g.setColor(new Color(234, 242, 250));
        g.drawString("Âm lượng", x + 32, y + 92);

        Rectangle slider = getVolumeSliderBounds();
        int filled = Math.round(slider.width * gp.getAudioVolume());
        g.setColor(new Color(55, 71, 88));
        g.fillRoundRect(slider.x, slider.y, slider.width, slider.height, 10, 10);
        g.setColor(new Color(255, 190, 91));
        g.fillRoundRect(slider.x, slider.y, filled, slider.height, 10, 10);
        g.setColor(Color.WHITE);
        g.fillOval(slider.x + filled - 8, slider.y - 4, 24, 24);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        g.drawString(Math.round(gp.getAudioVolume() * 100) + "%", x + 350, y + 92);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        g.setColor(new Color(173, 194, 212));
        g.drawString("Kéo thanh hoặc dùng phím ← / → · O hoặc Esc để đóng", x + 28, y + 158);
        g.dispose();
    }

    private void drawGuideModal(Graphics2D source) {
        GameMenu.guide(source, gp.screenWidth, gp.screenHeight);
    }
}
