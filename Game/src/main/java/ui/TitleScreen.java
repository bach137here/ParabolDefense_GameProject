package ui;


import view.Viewport;
import game.AssetManager;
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
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.List;
import story.StoryRegistry;
import static ui.MenuPanel.*;

/** Màn hình chính Parabol Defense với key art chủ đề đa vũ trụ. */
public final class TitleScreen {

    private static final List<String> ITEMS = List.of(
            "Chế độ cốt truyện", "Chế độ vô tận", "Hướng dẫn", "Cài đặt", "Thoát game");

    private static final int MENU_X = 64;
    private static final int MENU_Y = 216;
    private static final int MENU_W = 340;
    private static final int ROW_H = 50;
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
    private BufferedImage staticBackdrop;
    private int cachedBackdropW;
    private int cachedBackdropH;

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
        return GameMenu.chapterRow(Viewport.WIDTH, Viewport.HEIGHT, index);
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
        Rectangle panel = getOptionsPanelBounds();
        Rectangle slider = getVolumeSliderBounds();
        Rectangle sliderHit = new Rectangle(slider.x - 10, slider.y - 8, slider.width + 20, slider.height + 16);
        Rectangle closeBtn = getOptionsCloseButtonBounds();
        if (gp.mouseH.leftPressed && (draggingVolume || sliderHit.contains(mx, my))) {
            draggingVolume = true;
            float innerX = slider.x + 5f;
            float innerW = Math.max(1f, slider.width - 10f);
            gp.setAudioVolume(Math.clamp((mx - innerX) / innerW, 0f, 1f));
        }
        if (!gp.mouseH.leftPressed) draggingVolume = false;
        if (gp.keyH.navLeftPressed || gp.keyH.navRightPressed) {
            float volume = gp.getAudioVolume() + (gp.keyH.navRightPressed ? 0.05f : -0.05f);
            gp.setAudioVolume(Math.clamp(volume, 0f, 1f));
        }
        boolean closeTriggered = gp.keyH.escapePressed || gp.keyH.optionsPressed || gp.keyH.restartPressed
                || (clicked && !sliderHit.contains(mx, my) && (closeBtn.contains(mx, my) || !panel.contains(mx, my)));
        if (closeTriggered) {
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

        if (gp.keyH.optionsPressed && !guideOpen && !chapterSelectOpen) {
            optionsOpen = true;
            SoundEffect.play("ui_click");
            return;
        }

        if (guideOpen) {
            boolean closeClicked = clicked && (GameMenu.guideCloseButton(Viewport.WIDTH, Viewport.HEIGHT).contains(mx, my)
                    || !GameMenu.guidePanel(Viewport.WIDTH, Viewport.HEIGHT).contains(mx, my));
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
            boolean closeClicked = clicked && (GameMenu.chapterCloseButton(Viewport.WIDTH, Viewport.HEIGHT).contains(mx, my)
                    || !GameMenu.chapterPanel(Viewport.WIDTH, Viewport.HEIGHT).contains(mx, my));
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
            case 3 -> optionsOpen = true;
            case 4 -> gp.exitGame();
            default -> { /* no-op */ }
        }
    }

    public void draw(Graphics2D source) {
        Graphics2D g = (Graphics2D) source.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g.drawImage(getStaticBackdrop(), 0, 0, null);
        drawMenuCard(g);

        if (guideOpen) {
            drawGuideModal(g);
        } else if (chapterSelectOpen) {
            boolean closeHovered = GameMenu.chapterCloseButton(Viewport.WIDTH, Viewport.HEIGHT)
                    .contains(gp.mouseH.mouseX, gp.mouseH.mouseY);
            GameMenu.chapterSelect(g, Viewport.WIDTH, Viewport.HEIGHT,
                    StoryRegistry.catalog(), gp.getStoryProgress(), chapterSelectedIndex, closeHovered);
        } else if (optionsOpen) {
            drawOptionsModal(g);
        }
        g.dispose();
    }

    private BufferedImage getStaticBackdrop() {
        int w = Viewport.WIDTH;
        int h = Viewport.HEIGHT;
        if (staticBackdrop != null && cachedBackdropW == w && cachedBackdropH == h) {
            return staticBackdrop;
        }
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D bg = img.createGraphics();
        bg.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        bg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        drawAnimatedBackdrop(bg);
        drawHeroHeader(bg);
        bg.dispose();
        staticBackdrop = AssetManager.toCompatibleImage(img);
        cachedBackdropW = w;
        cachedBackdropH = h;
        return staticBackdrop;
    }

    private void drawAnimatedBackdrop(Graphics2D source) {
        Graphics2D g = (Graphics2D) source.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        int w = Viewport.WIDTH;
        int h = Viewport.HEIGHT;

        // Nền đa vũ trụ đứng yên hoàn toàn
        BufferedImage portalBg = gp.assets.getImage("ui/title_bg_portal");
        g.drawImage(portalBg, 0, 0, w, h, null);

        // Nhân vật Sanbaka tách lớp đứng yên cố định trên khung hình
        drawFloatingSanbakaLayer(g, h);

        drawGraphicAccentsAndScrim(g, w, h);
        drawForegroundEffects(g, w, h);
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

    private void drawHeroHeader(Graphics2D g) {
        int x = MENU_X;

        // Nhãn phụ & kim cương phát sáng phía trên tiêu đề
        drawDiamond(g, x + 5, 63, 5, new Color(255, 215, 118));
        g.setColor(new Color(138, 228, 255, 225));
        UIFont.draw(g, "HUST  ·  23:59 MULTIVERSE", x + 18, 67, Font.BOLD, 12);

        // Quầng sáng ấm phía sau tên game
        g.setPaint(new RadialGradientPaint(
                new Point2D.Float(x + 135, 112), 165f,
                new float[]{0f, 1f},
                new Color[]{new Color(255, 215, 118, 56), new Color(255, 215, 118, 0)}
        ));
        g.fillOval(x - 30, 112 - 165, 330, 330);

        // Tên game hiển thị lớn, căn trái
        String title = "PARABOL";
        g.setFont(UIFont.bold(56));
        g.setColor(new Color(6, 12, 24, 220));
        g.drawString(title, x + 3, 137);
        g.setPaint(new GradientPaint(
                0, 82, new Color(255, 255, 255),
                0, 134, new Color(242, 178, 72)
        ));
        g.drawString(title, x, 133);

        // Phụ đề + 4 kim cương hạng mục kiểu splash art
        String sub = "DEFENSE  ·  CỔNG PARABOL";
        g.setColor(new Color(230, 238, 246, 225));
        UIFont.draw(g, sub, x, 165, Font.BOLD, 14);

        int starX = x + UIFont.stringWidth(g, sub, Font.BOLD, 14) + 18;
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
            GameMenu.button(g, getButtonBounds(i), ITEMS.get(i), selectedIndex == i);
        }
    }

    private Rectangle getOptionsPanelBounds() {
        int halfW = 230, halfH = 120;
        return new Rectangle(Viewport.WIDTH / 2 - halfW, Viewport.HEIGHT / 2 - halfH,
                halfW * 2, halfH * 2);
    }

    private Rectangle getVolumeSliderBounds() {
        Rectangle panel = getOptionsPanelBounds();
        return new Rectangle(panel.x + 36, panel.y + 122, panel.width - 72, 20);
    }

    private Rectangle getOptionsCloseButtonBounds() {
        Rectangle panel = getOptionsPanelBounds();
        int bw = 180, bh = 42;
        return new Rectangle(Viewport.WIDTH / 2 - bw / 2, panel.y + 168, bw, bh);
    }

    public void drawOptionsModal(Graphics2D source) {
        Graphics2D g = (Graphics2D) source.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        fill(g, 0, 0, Viewport.WIDTH, Viewport.HEIGHT, new Color(5, 13, 16, 165));

        Rectangle panel = getOptionsPanelBounds();
        popupFrame(g, panel.x, panel.y, panel.width, panel.height);
        popupHeader(g, panel.x, panel.width, panel.y + 52, 26, "TÙY CHỌN ÂM LƯỢNG", LIGHT);
        fill(g, panel.x + 28, panel.y + 68, panel.width - 56, 1, DIVIDER);

        text(g, "Âm lượng", panel.x + 36, panel.y + 104, 16, true, TEXT);

        String percentText = Math.round(gp.getAudioVolume() * 100) + "%";
        int pctW = 66, pctH = 26;
        int pctX = panel.x + panel.width - 36 - pctW;
        int pctY = panel.y + 84;
        smallFrame(g, pctX, pctY, pctW, pctH, EDGE, PANEL);
        GameMenu.center(g, percentText, pctX + pctW / 2, pctY + 18, 15, GOLD);

        Rectangle slider = getVolumeSliderBounds();
        cutSmall(g, slider.x, slider.y + 2, slider.width, slider.height, INK);
        cutSmall(g, slider.x, slider.y, slider.width, slider.height, INK);
        cutSmall(g, slider.x + 2, slider.y + 2, slider.width - 4, slider.height - 4, EDGE);
        cutSmall(g, slider.x + 3, slider.y + 3, slider.width - 6, slider.height - 6, PANEL);

        int innerX = slider.x + 5;
        int innerY = slider.y + 5;
        int innerW = slider.width - 10;
        int innerH = slider.height - 10;
        int filled = Math.round(innerW * gp.getAudioVolume());
        if (filled > 0) {
            fill(g, innerX, innerY, filled, innerH, GOLD);
            fill(g, innerX, innerY, filled, 2, LIGHT);
            fill(g, innerX, innerY + innerH - 2, filled, 2, BEVEL);
        }
        for (int q = 1; q <= 3; q++) {
            int tx = innerX + innerW * q / 4;
            fill(g, tx, innerY, 2, innerH, tx < innerX + filled ? BEVEL : DIVIDER);
        }

        int knobW = 16, knobH = 28;
        int knobX = innerX + filled - knobW / 2;
        int knobY = slider.y + (slider.height - knobH) / 2;
        cutSmall(g, knobX, knobY + 2, knobW, knobH, INK);
        cutSmall(g, knobX, knobY, knobW, knobH, INK);
        cutSmall(g, knobX + 2, knobY + 2, knobW - 4, knobH - 4, LIGHT);
        cutSmall(g, knobX + 3, knobY + 3, knobW - 6, knobH - 6, GOLD);
        fill(g, knobX + 5, knobY + knobH - 5, knobW - 10, 2, BEVEL);
        fill(g, knobX + knobW / 2 - 1, knobY + 8, 2, knobH - 16, INK);

        Rectangle closeBtn = getOptionsCloseButtonBounds();
        boolean closeHovered = closeBtn.contains(gp.mouseH.mouseX, gp.mouseH.mouseY);
        GameMenu.button(g, closeBtn, "Đóng", closeHovered);
        g.dispose();
    }

    private void drawGuideModal(Graphics2D source) {
        boolean closeHovered = GameMenu.guideCloseButton(Viewport.WIDTH, Viewport.HEIGHT)
                .contains(gp.mouseH.mouseX, gp.mouseH.mouseY);
        GameMenu.guide(source, Viewport.WIDTH, Viewport.HEIGHT, closeHovered);
    }
}
