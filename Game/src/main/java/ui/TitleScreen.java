package ui;

import game.GamePanel;
import game.SoundEffect;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.Polygon;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.CubicCurve2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.QuadCurve2D;
import java.awt.image.BufferedImage;
import java.util.List;
import story.StoryRegistry;
import static ui.MenuPanel.*;

/** Màn hình chính vào game phong cách AAA key-art mang chủ đề Echoes · Cổng Parabol Đa Vũ Trụ. */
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
    private int tick;
    private int prevMouseX = -1;
    private int prevMouseY = -1;
    private BufferedImage auraCyan;
    private BufferedImage auraMagenta;
    private BufferedImage auraGold;
    private BufferedImage echoConfident;
    private BufferedImage echoThinking;
    private BufferedImage echoSmug;
    private BufferedImage echoPanic;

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
            if (gp.keyH.restartPressed || gp.keyH.attackTapped || gp.keyH.interactPressed) {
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

    private void launchSelectedChapter(List<StoryRegistry.ChapterMeta> chapters) {
        if (chapterSelectedIndex < 0 || chapterSelectedIndex >= chapters.size()) {
            return;
        }
        StoryRegistry.ChapterMeta meta = chapters.get(chapterSelectedIndex);
        if (!meta.unlocked()) {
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
            default -> { }
        }
    }

    public void draw(Graphics2D source) {
        Graphics2D g = (Graphics2D) source.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawAnimatedBackdrop(g);
        if (!guideOpen && !chapterSelectOpen) {
            drawHeroHeader(g);
            drawMenuCard(g);
        }

        if (guideOpen) {
            drawGuideModal(g);
        } else if (chapterSelectOpen) {
            GameMenu.chapterSelect(g, gp.screenWidth, gp.screenHeight,
                    StoryRegistry.catalog(), gp.getStoryProgress(), chapterSelectedIndex);
        }
        g.dispose();
    }

    private void drawAnimatedBackdrop(Graphics2D source) {
        Graphics2D g = (Graphics2D) source.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        int w = gp.screenWidth;
        int h = gp.screenHeight;

        BufferedImage portalArt = gp.assets.getOptionalImage("ui/title_sanbaka_portal");
        if (portalArt != null) {
            int driftX = (int) Math.round(Math.sin(tick * 0.015) * 3);
            g.drawImage(portalArt, -6 + driftX, -4, w + 12, h + 8, null);
            drawGraphicAccentsAndScrim(g, w, h);
            drawForegroundEffects(g, w, h);
        } else {
            drawAtmosphericBase(g, w, h);
            drawDimensionalMirrors(g);
            drawFlowingEnergyRibbons(g, w, h);
            drawMultiverseEchoCanopy(g);
            drawCelestialRing(g);
            drawShatteredPortal(g);
            drawBacklightAndFlare(g, w, h);
            drawSanbakaHeroArt(g, h);
            drawForegroundPortalRibbons(g, w, h);
            drawGlowingButterflies(g);
            drawGraphicAccentsAndScrim(g, w, h);
            drawForegroundEffects(g, w, h);
        }

        if (!guideOpen && !chapterSelectOpen) {
            drawControlBar(g, w, h);
        }
        g.dispose();
    }

    /** Lớp 1: Bầu trời hoàng hôn-nửa đêm phong cách Wuthering Waves, mây sáng và chân trời Cổng Parabol. */
    private void drawAtmosphericBase(Graphics2D g, int w, int h) {
        BufferedImage customBg = gp.assets.getOptionalImage("ui/title_bg");
        if (customBg != null) {
            int driftX = (int) Math.round(Math.sin(tick * 0.015) * 3);
            g.drawImage(customBg, -6 + driftX, -4, w + 12, h + 8, null);
            return;
        }

        g.setPaint(new LinearGradientPaint(
                0, 0, w * 0.35f, h,
                new float[]{0.0f, 0.32f, 0.62f, 0.82f, 1.0f},
                new Color[]{
                        new Color(9, 17, 36),
                        new Color(26, 49, 92),
                        new Color(91, 56, 107),
                        new Color(217, 140, 106),
                        new Color(13, 22, 40)
                }
        ));
        g.fillRect(0, 0, w, h);

        // Quầng sáng bình minh-hoàng hôn ấm rực phía phải
        g.setPaint(new RadialGradientPaint(
                new Point2D.Float(w * 0.72f, h * 0.56f), 460f,
                new float[]{0f, 0.38f, 0.75f, 1f},
                new Color[]{
                        new Color(255, 224, 158, 125),
                        new Color(103, 212, 240, 72),
                        new Color(172, 72, 136, 48),
                        new Color(12, 20, 42, 0)
                }
        ));
        g.fillRect(0, 0, w, h);

        // Những tầng mây họa sĩ mềm mại ánh vàng-hồng-xanh băng
        drawPainterlyCloud(g, 560, 130, 320, 110, new Color(115, 165, 235, 42), new Color(255, 226, 170, 56));
        drawPainterlyCloud(g, 820, 195, 340, 125, new Color(180, 118, 188, 50), new Color(255, 218, 165, 68));
        drawPainterlyCloud(g, 640, 365, 410, 115, new Color(55, 78, 128, 60), new Color(255, 192, 132, 62));
        drawPainterlyCloud(g, 330, 420, 310, 95, new Color(36, 44, 86, 65), new Color(126, 200, 235, 34));

        // Bóng mờ chân trời Cổng Parabol & khuôn viên xa chìm trong sương ánh sáng
        int horizonY = 448;
        g.setPaint(new LinearGradientPaint(
                0, horizonY - 24, 0, h,
                new float[]{0f, 0.45f, 1f},
                new Color[]{new Color(18, 28, 52, 0), new Color(15, 24, 44, 215), new Color(9, 15, 28, 250)}
        ));
        g.fillRect(0, horizonY - 24, w, h - horizonY + 24);

        // Đường nét Cổng Parabol mờ ảo ở chân trời trung tâm-phải
        Graphics2D archG = (Graphics2D) g.create();
        QuadCurve2D horizonArch = new QuadCurve2D.Float(472, horizonY + 12, 578, 286, 684, horizonY + 12);
        archG.setStroke(new BasicStroke(14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        archG.setColor(new Color(20, 30, 54, 150));
        archG.draw(horizonArch);
        archG.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        archG.setColor(new Color(255, 226, 162, 135));
        archG.draw(horizonArch);
        archG.dispose();

        // Sao xa lấp lánh dịu ở nửa trên bầu trời
        for (int i = 0; i < 42; i++) {
            int sx = (i * 173 + 29) % w;
            int sy = 16 + (i * 67 + 11) % 240;
            int alpha = 55 + (int) Math.round(115 * (0.5 + 0.5 * Math.sin(tick * 0.03 + i)));
            g.setColor(i % 5 == 0 ? new Color(255, 228, 168, alpha) : new Color(196, 234, 255, alpha));
            int sz = i % 6 == 0 ? 3 : 2;
            g.fillOval(sx, sy, sz, sz);
        }
    }

    private void drawPainterlyCloud(Graphics2D g, int cx, int cy, int rx, int ry, Color body, Color rim) {
        g.setPaint(new RadialGradientPaint(
                new Point2D.Float(cx, cy - ry * 0.18f), Math.max(rx, ry),
                new float[]{0f, 0.55f, 1f},
                new Color[]{rim, body, new Color(body.getRed(), body.getGreen(), body.getBlue(), 0)}
        ));
        g.fillOval(cx - rx, cy - ry, rx * 2, ry * 2);
    }

    /** Lớp 2: Dải năng lượng lụa vàng hổ phách & thủy lam uốn lượn lấy cảm hứng từ Suisui. */
    private void drawFlowingEnergyRibbons(Graphics2D g, int w, int h) {
        double phase = tick * 0.025;
        float sway1 = (float) (Math.sin(phase) * 18.0);
        float sway2 = (float) (Math.cos(phase * 0.85) * 14.0);

        Shape ribbonGold = new CubicCurve2D.Float(
                350, h + 18,
                510, 320 + sway1,
                690, 60 - sway2,
                w + 40, 210 + sway1
        );
        Shape ribbonCyan = new CubicCurve2D.Float(
                420, 40,
                580, 250 - sway2,
                760, 495 + sway1,
                w + 35, 315 - sway2
        );
        Shape ribbonRose = new CubicCurve2D.Float(
                390, 490,
                575, 420 + sway2,
                790, 175 - sway1,
                w + 30, 96 + sway2
        );

        drawGlowingRibbonStroke(g, ribbonCyan,
                new Color(103, 232, 249, 26), new Color(103, 232, 249, 130), new Color(224, 252, 255, 200), 26f, 7f, 2f);
        drawGlowingRibbonStroke(g, ribbonRose,
                new Color(255, 122, 198, 22), new Color(255, 138, 204, 110), new Color(255, 225, 244, 175), 22f, 5f, 1.5f);
        drawGlowingRibbonStroke(g, ribbonGold,
                new Color(255, 217, 125, 34), new Color(255, 217, 125, 165), new Color(255, 250, 228, 230), 34f, 9f, 2.5f);

        // Hạt bụi vàng li ti bám dọc đường cong năng lượng
        CubicCurve2D cGold = (CubicCurve2D) ribbonGold;
        CubicCurve2D cCyan = (CubicCurve2D) ribbonCyan;
        for (int i = 0; i < 28; i++) {
            double t = ((i / 28.0) + (tick * 0.0018)) % 1.0;
            Point2D pt = evalCubic(i % 2 == 0 ? cGold : cCyan, t);
            double jitterX = Math.sin(i * 3.1 + tick * 0.03) * 14;
            double jitterY = Math.cos(i * 2.3 + tick * 0.04) * 12;
            int px = (int) Math.round(pt.getX() + jitterX);
            int py = (int) Math.round(pt.getY() + jitterY);
            int alpha = 95 + (int) Math.round(125 * Math.abs(Math.sin(tick * 0.05 + i)));
            g.setColor(i % 2 == 0 ? new Color(255, 236, 168, alpha) : new Color(175, 248, 255, alpha));
            int sz = 2 + (i % 3);
            g.fillOval(px, py, sz, sz);
        }
    }

    private void drawGlowingRibbonStroke(Graphics2D source, Shape curve,
                                         Color outer, Color mid, Color core,
                                         float outerW, float midW, float coreW) {
        Graphics2D g = (Graphics2D) source.create();
        g.setStroke(new BasicStroke(outerW, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(outer);
        g.draw(curve);
        g.setStroke(new BasicStroke(midW, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(mid);
        g.draw(curve);
        g.setStroke(new BasicStroke(coreW, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(core);
        g.draw(curve);
        g.dispose();
    }

    private static Point2D evalCubic(CubicCurve2D c, double t) {
        double u = 1.0 - t;
        double x = u * u * u * c.getX1()
                + 3 * u * u * t * c.getCtrlX1()
                + 3 * u * t * t * c.getCtrlX2()
                + t * t * t * c.getX2();
        double y = u * u * u * c.getY1()
                + 3 * u * u * t * c.getCtrlY1()
                + 3 * u * t * t * c.getCtrlY2()
                + t * t * t * c.getY2();
        return new Point2D.Double(x, y);
    }

    /** Lớp 3: Biểu tượng vòng thiên thể Parabol & thời gian vẽ vector sắc nét phía sau Sanbaka. */
    private void drawCelestialRing(Graphics2D source) {
        int cx = 758;
        int cy = 286;
        Graphics2D g = (Graphics2D) source.create();

        // Vầng phát sáng vòng ngoài
        g.setPaint(new RadialGradientPaint(
                new Point2D.Float(cx, cy), 255f,
                new float[]{0.55f, 0.80f, 1f},
                new Color[]{new Color(255, 217, 125, 0), new Color(255, 217, 125, 48), new Color(103, 232, 249, 0)}
        ));
        g.fillOval(cx - 255, cy - 255, 510, 510);

        AffineTransform base = g.getTransform();
        g.rotate(tick * 0.005, cx, cy);

        // Các vòng tròn đồng tâm mảnh kiểu AAA UI
        g.setStroke(new BasicStroke(1.6f));
        g.setColor(new Color(255, 224, 150, 115));
        g.drawOval(cx - 216, cy - 216, 432, 432);

        g.setStroke(new BasicStroke(1.1f));
        g.setColor(new Color(145, 238, 255, 85));
        g.drawOval(cx - 196, cy - 196, 392, 392);

        // Vạch chia độ đồng hồ 23:59
        for (int i = 0; i < 36; i++) {
            double ang = i * (Math.PI * 2.0 / 36.0);
            int r1 = (i % 3 == 0) ? 194 : 204;
            int r2 = 216;
            int x1 = cx + (int) Math.round(Math.cos(ang) * r1);
            int y1 = cy + (int) Math.round(Math.sin(ang) * r1);
            int x2 = cx + (int) Math.round(Math.cos(ang) * r2);
            int y2 = cy + (int) Math.round(Math.sin(ang) * r2);
            g.setColor(i % 3 == 0 ? new Color(255, 228, 162, 165) : new Color(255, 228, 162, 72));
            g.drawLine(x1, y1, x2, y2);
        }

        // 4 điểm kim cương sáng tại 4 góc quỹ đạo
        for (int i = 0; i < 4; i++) {
            double ang = i * (Math.PI / 2.0);
            int dx = cx + (int) Math.round(Math.cos(ang) * 216);
            int dy = cy + (int) Math.round(Math.sin(ang) * 216);
            drawDiamond(g, dx, dy, 6, new Color(255, 240, 192, 210));
        }

        g.setTransform(base);
        g.rotate(-tick * 0.008, cx, cy);
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(255, 146, 206, 95));
        g.drawArc(cx - 168, cy - 168, 336, 336, 25, 115);
        g.drawArc(cx - 168, cy - 168, 336, 336, 205, 115);

        g.dispose();
    }

    /** Lớp 4: Chùm tia sáng ngược & vệt lóa ống kính anamorphic kiểu Hiyuki. */
    private void drawBacklightAndFlare(Graphics2D source, int w, int h) {
        int fx = 606;
        int fy = 266;

        // Tâm phát sáng rực rỡ sau vai nhân vật
        source.setPaint(new RadialGradientPaint(
                new Point2D.Float(fx, fy), 230f,
                new float[]{0f, 0.20f, 0.55f, 1f},
                new Color[]{
                        new Color(255, 252, 236, 195),
                        new Color(255, 218, 138, 110),
                        new Color(115, 222, 255, 36),
                        new Color(12, 20, 42, 0)
                }
        ));
        source.fillOval(fx - 230, fy - 230, 460, 460);

        // Chùm tia sáng chéo từ góc trên phải
        Graphics2D rays = (Graphics2D) source.create();
        for (int i = 0; i < 3; i++) {
            int ox = 610 + i * 96;
            Polygon ray = new Polygon(
                    new int[]{ox, ox + 75, ox - 260, ox - 360},
                    new int[]{0, 0, h, h},
                    4
            );
            rays.setColor(new Color(255, 236, 192, 16 - i * 3));
            rays.fillPolygon(ray);
        }
        rays.dispose();

        // Vệt lóa ngang anamorphic sắc nét
        source.setPaint(new LinearGradientPaint(
                140, fy, w, fy,
                new float[]{0f, 0.36f, 0.52f, 0.72f, 1f},
                new Color[]{
                        new Color(103, 232, 249, 0),
                        new Color(148, 238, 255, 95),
                        new Color(255, 252, 238, 210),
                        new Color(255, 204, 128, 105),
                        new Color(255, 160, 210, 0)
                }
        ));
        source.fillRect(140, fy - 3, w - 140, 6);
        source.setColor(new Color(255, 255, 248, 220));
        source.fillRect(fx - 155, fy - 1, 310, 2);

        // Các bóng lóa thấu kính (lens ghosts) dọc trục chéo
        int[][] ghosts = {{492, 312, 26}, {418, 344, 42}, {734, 212, 20}, {828, 174, 34}};
        for (int i = 0; i < ghosts.length; i++) {
            int gx = ghosts[i][0];
            int gy = ghosts[i][1];
            int gr = ghosts[i][2];
            Color gCol = i % 2 == 0 ? new Color(115, 236, 255, 34) : new Color(255, 206, 138, 32);
            source.setColor(gCol);
            source.fillOval(gx - gr, gy - gr, gr * 2, gr * 2);
            source.setColor(new Color(255, 255, 255, 42));
            source.drawOval(gx - gr, gy - gr, gr * 2, gr * 2);
        }
    }

    /** Khung gương không gian trôi nổi (cảm hứng từ splash art gương & bướm đa vũ trụ). */
    private void drawDimensionalMirrors(Graphics2D source) {
        int[][] mirrors = {
                {484, 134, 86, 118, -18},
                {942, 116, 92, 126, 16},
                {458, 412, 78, 106, 14},
                {964, 386, 82, 112, -14},
                {644, 72, 68, 92, 9}
        };
        for (int i = 0; i < mirrors.length; i++) {
            int mx = mirrors[i][0];
            int my = mirrors[i][1] + (int) Math.round(Math.sin(tick * 0.025 + i * 1.1) * 5);
            int mw = mirrors[i][2];
            int mh = mirrors[i][3];
            double angle = Math.toRadians(mirrors[i][4] + Math.sin(tick * 0.015 + i) * 2.0);

            Graphics2D g = (Graphics2D) source.create();
            g.translate(mx, my);
            g.rotate(angle);

            // Hào quang viền tím-lam nhẹ quanh khung gương
            g.setPaint(new RadialGradientPaint(
                    new Point2D.Float(0, 0), Math.max(mw, mh) * 0.85f,
                    new float[]{0f, 1f},
                    new Color[]{new Color(145, 130, 246, 54), new Color(16, 20, 48, 0)}
            ));
            g.fillOval(-mw, -mh, mw * 2, mh * 2);

            int x = -mw / 2;
            int y = -mh / 2;
            g.setPaint(new LinearGradientPaint(
                    x, y, x + mw, y + mh,
                    new float[]{0f, 0.55f, 1f},
                    new Color[]{new Color(14, 18, 44, 215), new Color(46, 32, 88, 195), new Color(108, 66, 138, 180)}
            ));
            g.fillRect(x, y, mw, mh);

            // Vệt phản chiếu chéo & sao nhỏ trong mặt gương
            Shape prevClip = g.getClip();
            g.setClip(new Rectangle(x, y, mw, mh));
            Polygon sheen = new Polygon(
                    new int[]{x - 10, x + mw / 2, x + mw + 10, x + mw / 3},
                    new int[]{y + mh, y - 10, y - 10, y + mh},
                    4
            );
            g.setColor(new Color(190, 232, 255, 34));
            g.fillPolygon(sheen);
            g.setColor(new Color(220, 240, 255, 165));
            g.fillOval(x + mw / 4, y + mh / 3, 3, 3);
            g.fillOval(x + (mw * 2) / 3, y + (mh * 2) / 3, 2, 2);
            g.setClip(prevClip);

            // Khung viền kim loại kép tối-bạc
            g.setStroke(new BasicStroke(3f));
            g.setColor(new Color(32, 38, 64, 235));
            g.drawRect(x, y, mw, mh);
            g.setStroke(new BasicStroke(1.2f));
            g.setColor(new Color(196, 182, 248, 180));
            g.drawRect(x + 3, y + 3, mw - 6, mh - 6);
            drawDiamond(g, 0, y, 4, new Color(220, 238, 255, 200));
            g.dispose();
        }
    }

    /** Vòm dư ảnh đa vũ trụ ánh băng-tím nở rộ sau lưng Sanbaka (cảm hứng từ ảnh mẫu Hiyuki canopy). */
    private void drawMultiverseEchoCanopy(Graphics2D source) {
        ensureSpectralEchoes();
        Graphics2D g = (Graphics2D) source.create();

        int cx = 746;
        int cy = 224;
        // Quầng mây sương băng-tím tỏa sáng phía sau vòm dư ảnh
        g.setPaint(new RadialGradientPaint(
                new Point2D.Float(cx, cy), 310f,
                new float[]{0f, 0.42f, 0.78f, 1f},
                new Color[]{
                        new Color(205, 238, 255, 118),
                        new Color(138, 178, 255, 72),
                        new Color(168, 128, 248, 40),
                        new Color(16, 22, 48, 0)
                }
        ));
        g.fillOval(cx - 310, cy - 260, 620, 520);

        // Các cụm tán sáng pha lê/anh đào băng viền quanh đỉnh vòm dư ảnh
        int[][] canopyPuffs = {
                {556, 162, 66}, {642, 92, 74}, {754, 68, 82}, {864, 98, 72}, {934, 168, 64},
                {496, 228, 56}, {978, 236, 56}
        };
        for (int i = 0; i < canopyPuffs.length; i++) {
            int px = canopyPuffs[i][0];
            int py = canopyPuffs[i][1] + (int) Math.round(Math.sin(tick * 0.02 + i) * 3);
            int pr = canopyPuffs[i][2];
            g.setPaint(new RadialGradientPaint(
                    new Point2D.Float(px, py), pr,
                    new float[]{0f, 0.65f, 1f},
                    new Color[]{
                            new Color(222, 244, 255, 58),
                            new Color(168, 198, 255, 32),
                            new Color(138, 152, 245, 0)
                    }
            ));
            g.fillOval(px - pr, py - pr, pr * 2, pr * 2);
        }

        // 4 bản thể Sanbaka ở các vũ trụ khác xếp thành vòm sau lưng
        int sway = (int) Math.round(Math.sin(tick * 0.03) * 4);
        drawSpectralEchoSlot(g, echoThinking, 624, 12 + sway / 2, 252, 280, 0.34f);
        drawSpectralEchoSlot(g, echoConfident, 466 - sway, 108, 244, 271, 0.32f);
        drawSpectralEchoSlot(g, echoSmug, 782 + sway, 98, 248, 275, 0.34f);
        drawSpectralEchoSlot(g, echoPanic, 540, 174 - sway / 2, 220, 244, 0.28f);

        g.dispose();
    }

    private void drawSpectralEchoSlot(Graphics2D g, BufferedImage img, int x, int y, int w, int h, float alpha) {
        Graphics2D eG = (Graphics2D) g.create();
        eG.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        eG.drawImage(img, x, y, w, h, null);
        eG.dispose();
    }

    /** Đàn bướm phát sáng màu tím-hồng-lam bay lượn quanh gương không gian và nhân vật. */
    private void drawGlowingButterflies(Graphics2D source) {
        int[][] butterflies = {
                {496, 184, 10, 0}, {566, 128, 9, 1}, {634, 242, 8, 2}, {888, 164, 11, 0},
                {948, 254, 9, 1}, {824, 98, 8, 2}, {478, 356, 10, 1}, {922, 342, 9, 0},
                {596, 442, 8, 2}, {864, 438, 10, 1}, {704, 102, 7, 0}, {978, 178, 8, 2}
        };
        for (int i = 0; i < butterflies.length; i++) {
            int bx = butterflies[i][0] + (int) Math.round(Math.sin(tick * 0.03 + i * 1.4) * 14);
            int by = butterflies[i][1] + (int) Math.round(Math.cos(tick * 0.04 + i * 0.9) * 10);
            int sz = butterflies[i][2];
            double flap = 0.38 + 0.62 * Math.abs(Math.sin(tick * 0.14 + i * 0.85));
            double tilt = Math.sin(tick * 0.025 + i) * 0.45 - 0.25;
            Color wingCol = switch (butterflies[i][3]) {
                case 0 -> new Color(216, 180, 254, 185);
                case 1 -> new Color(249, 168, 212, 185);
                default -> new Color(165, 243, 252, 185);
            };

            Graphics2D g = (Graphics2D) source.create();
            g.translate(bx, by);
            g.rotate(tilt);

            // Hào quang dịu quanh cánh bướm
            g.setPaint(new RadialGradientPaint(
                    new Point2D.Float(0, 0), sz * 2.1f,
                    new float[]{0f, 1f},
                    new Color[]{new Color(wingCol.getRed(), wingCol.getGreen(), wingCol.getBlue(), 75),
                            new Color(wingCol.getRed(), wingCol.getGreen(), wingCol.getBlue(), 0)}
            ));
            g.fillOval((int) (-sz * 2.1), (int) (-sz * 2.1), (int) (sz * 4.2), (int) (sz * 4.2));

            g.scale(flap, 1.0);
            g.setColor(wingCol);
            // Cánh trên & cánh dưới hai bên
            g.fillOval(-sz - 1, -sz, sz, (int) (sz * 1.15));
            g.fillOval(1, -sz, sz, (int) (sz * 1.15));
            g.fillOval(-sz + 2, 0, (int) (sz * 0.78), (int) (sz * 0.85));
            g.fillOval(2, 0, (int) (sz * 0.78), (int) (sz * 0.85));

            g.setColor(new Color(255, 255, 255, 220));
            g.fillOval(-1, -sz / 2, 2, sz);
            g.dispose();
        }
    }

    private void ensureSpectralEchoes() {
        if (echoConfident != null) {
            return;
        }
        Color shadow = new Color(42, 58, 126);
        Color iceHighlight = new Color(224, 246, 255);
        Color violetHighlight = new Color(228, 206, 255);
        echoConfident = buildSpectralEcho(gp.assets.getImage("story/sanbaka_confident"), shadow, iceHighlight);
        echoThinking = buildSpectralEcho(gp.assets.getImage("story/sanbaka_thinking"), new Color(56, 52, 134), violetHighlight);
        echoSmug = buildSpectralEcho(gp.assets.getImage("story/sanbaka_smug"), shadow, iceHighlight);
        echoPanic = buildSpectralEcho(gp.assets.getImage("story/sanbaka_panic"), new Color(78, 48, 128), violetHighlight);
    }

    private static BufferedImage buildSpectralEcho(BufferedImage src, Color shadowTint, Color highlightTint) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int sr = shadowTint.getRed(), sg = shadowTint.getGreen(), sb = shadowTint.getBlue();
        int hr = highlightTint.getRed(), hg = highlightTint.getGreen(), hb = highlightTint.getBlue();
        for (int y = 0; y < h; y++) {
            // Hòa tan mềm phần chân ảnh echo để nhập vào tán sáng phía sau
            double edgeFade = y > h * 0.68 ? Math.max(0.0, 1.0 - (y - h * 0.68) / (h * 0.32)) : 1.0;
            for (int x = 0; x < w; x++) {
                int argb = src.getRGB(x, y);
                int alpha = (argb >>> 24) & 0xFF;
                if (alpha == 0) {
                    continue;
                }
                int r = (argb >>> 16) & 0xFF;
                int g = (argb >>> 8) & 0xFF;
                int b = argb & 0xFF;
                double t = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0;
                int nr = (int) Math.round(sr + (hr - sr) * t);
                int ng = (int) Math.round(sg + (hg - sg) * t);
                int nb = (int) Math.round(sb + (hb - sb) * t);
                int na = (int) Math.round(alpha * edgeFade);
                out.setRGB(x, y, (na << 24) | (nr << 16) | (ng << 8) | nb);
            }
        }
        return out;
    }

    /** Khe nứt không-thời gian đa sắc và mảnh vỡ pha lê sau lưng Sanbaka. */
    private void drawShatteredPortal(Graphics2D source) {
        int cx = 768;
        int cy = 294;
        Graphics2D g = (Graphics2D) source.create();

        // Quầng hào quang đa sắc tỏa ra từ khe nứt không gian
        g.setPaint(new RadialGradientPaint(
                new Point2D.Float(cx, cy), 285f,
                new float[]{0f, 0.30f, 0.58f, 0.82f, 1f},
                new Color[]{
                        new Color(255, 246, 210, 165),
                        new Color(56, 224, 255, 130),
                        new Color(244, 114, 182, 105),
                        new Color(139, 92, 246, 65),
                        new Color(16, 20, 48, 0)
                }
        ));
        g.fillOval(cx - 285, cy - 285, 570, 570);

        // Lõi cổng hình thoi đa giác rạn nứt không gian
        AffineTransform base = g.getTransform();
        g.rotate(Math.sin(tick * 0.015) * 0.05, cx, cy);
        Polygon riftCore = new Polygon(
                new int[]{cx, cx + 115, cx + 178, cx + 112, cx - 10, cx - 135, cx - 190, cx - 118},
                new int[]{cy - 220, cy - 132, cy + 12, cy + 165, cy + 225, cy + 150, cy - 16, cy - 148},
                8
        );
        g.setPaint(new LinearGradientPaint(
                cx - 190, cy - 220, cx + 178, cy + 225,
                new float[]{0f, 0.35f, 0.68f, 1f},
                new Color[]{
                        new Color(56, 214, 255, 150),
                        new Color(168, 85, 247, 175),
                        new Color(244, 63, 94, 165),
                        new Color(250, 204, 21, 155)
                }
        ));
        g.fillPolygon(riftCore);

        g.setStroke(new BasicStroke(2.6f));
        g.setColor(new Color(224, 252, 255, 215));
        g.drawPolygon(riftCore);

        // Các tia nứt không gian sắc nhọn tỏa ra xung quanh
        double[] crackAngles = {-2.6, -2.0, -1.2, -0.5, 0.25, 0.95, 2.1, 2.75};
        for (int i = 0; i < crackAngles.length; i++) {
            double ang = crackAngles[i];
            int r1 = 155;
            int r2 = 225 + (i % 3) * 32;
            int x1 = cx + (int) Math.round(Math.cos(ang) * r1);
            int y1 = cy + (int) Math.round(Math.sin(ang) * r1);
            int xm = cx + (int) Math.round(Math.cos(ang + 0.06) * ((r1 + r2) / 2.0));
            int ym = cy + (int) Math.round(Math.sin(ang + 0.06) * ((r1 + r2) / 2.0));
            int x2 = cx + (int) Math.round(Math.cos(ang - 0.04) * r2);
            int y2 = cy + (int) Math.round(Math.sin(ang - 0.04) * r2);
            Path2D crack = new Path2D.Double();
            crack.moveTo(x1, y1);
            crack.lineTo(xm, ym);
            crack.lineTo(x2, y2);
            g.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(i % 2 == 0 ? new Color(56, 224, 255, 125) : new Color(244, 114, 182, 125));
            g.draw(crack);
            g.setStroke(new BasicStroke(1.2f));
            g.setColor(new Color(255, 255, 255, 215));
            g.draw(crack);
        }
        g.setTransform(base);

        // 16 mảnh vỡ pha lê đa sắc bay lơ lửng quanh cổng
        Color[] shardColors = {
                new Color(56, 224, 255, 145),
                new Color(244, 114, 182, 145),
                new Color(250, 204, 21, 145),
                new Color(167, 139, 250, 145)
        };
        for (int i = 0; i < 16; i++) {
            double ang = i * (Math.PI * 2.0 / 16.0) + Math.sin(tick * 0.015 + i) * 0.04;
            double dist = 192 + (i % 3) * 38 + Math.sin(tick * 0.03 + i) * 6;
            int sx = cx + (int) Math.round(Math.cos(ang) * dist);
            int sy = cy + (int) Math.round(Math.sin(ang) * (dist * 0.92));
            int size = 10 + (i % 4) * 5;
            Graphics2D sG = (Graphics2D) g.create();
            sG.translate(sx, sy);
            sG.rotate(ang + tick * 0.01 * ((i % 2 == 0) ? 1 : -1));
            Polygon shard = new Polygon(
                    new int[]{-size, size / 3, size, -size / 4},
                    new int[]{0, -size / 2, 2, size / 2},
                    4
            );
            sG.setColor(shardColors[i % shardColors.length]);
            sG.fillPolygon(shard);
            sG.setStroke(new BasicStroke(1.2f));
            sG.setColor(new Color(255, 255, 255, 195));
            sG.drawPolygon(shard);
            sG.dispose();
        }
        g.dispose();
    }

    /** Lớp 5: Pose mới của Sanbaka bước ra từ khe nứt với aura bóng ảnh đa sắc (Cyan / Magenta / Gold). */
    private void drawSanbakaHeroArt(Graphics2D g, int h) {
        int breath = (int) Math.round(Math.sin(tick * 0.04) * 3);
        int pw = 468;
        int ph = 520;
        int px = 532;
        int py = 62 + breath;

        BufferedImage portrait = gp.assets.getImage("story/sanbaka_battle");
        ensureAuraSilhouettes(portrait);

        // Vầng sáng viền đa sắc sau nhân vật
        g.setPaint(new RadialGradientPaint(
                new Point2D.Float(px + pw * 0.50f, py + ph * 0.42f), 265f,
                new float[]{0f, 0.45f, 0.78f, 1f},
                new Color[]{
                        new Color(255, 236, 175, 130),
                        new Color(56, 224, 255, 78),
                        new Color(244, 114, 182, 56),
                        new Color(12, 20, 42, 0)
                }
        ));
        g.fillOval(px + pw / 2 - 265, py + ph / 2 - 265, 530, 530);

        // 3 lớp aura bóng ảnh đa sắc tách pha nhẹ khi nhân vật bước ra khỏi chiều không gian khác
        int drift = (int) Math.round(Math.sin(tick * 0.05) * 4);
        Graphics2D aG = (Graphics2D) g.create();
        aG.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.36f));
        aG.drawImage(auraGold, px - 6, py - 10, pw + 12, ph + 12, null);
        aG.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.44f));
        aG.drawImage(auraCyan, px - 14 - drift, py - 4, pw, ph, null);
        aG.drawImage(auraMagenta, px + 14 + drift, py + 4, pw, ph, null);

        aG.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.99f));
        aG.drawImage(portrait, px, py, pw, ph, null);
        aG.dispose();

        // Hòa tan nhẹ phần chân dung sát cạnh dưới màn hình
        g.setPaint(new LinearGradientPaint(
                0, h - 120, 0, h,
                new float[]{0f, 1f},
                new Color[]{new Color(9, 16, 30, 0), new Color(9, 16, 30, 232)}
        ));
        g.fillRect(px - 24, h - 120, pw + 48, 120);
    }

    /** Dải năng lượng đa sắc quấn phía trước tạo cảm giác nhân vật thực sự bước ra khỏi cổng không gian. */
    private void drawForegroundPortalRibbons(Graphics2D g, int w, int h) {
        double phase = tick * 0.028;
        float sway = (float) (Math.sin(phase) * 12.0);
        Shape frontCyan = new CubicCurve2D.Float(
                495, h - 38,
                645, h - 135 + sway,
                825, h - 165 - sway,
                w + 20, h - 92 + sway
        );
        Shape frontMagenta = new CubicCurve2D.Float(
                525, h + 10,
                685, h - 95 - sway,
                860, h - 65 + sway,
                w + 20, h - 142 - sway
        );
        drawGlowingRibbonStroke(g, frontCyan,
                new Color(56, 224, 255, 34), new Color(56, 224, 255, 165), new Color(235, 252, 255, 230), 22f, 6f, 2f);
        drawGlowingRibbonStroke(g, frontMagenta,
                new Color(244, 114, 182, 30), new Color(244, 114, 182, 150), new Color(255, 230, 246, 215), 18f, 5f, 1.5f);
    }

    private void ensureAuraSilhouettes(BufferedImage src) {
        if (auraCyan != null) {
            return;
        }
        auraCyan = buildAuraSilhouette(src, new Color(56, 224, 255));
        auraMagenta = buildAuraSilhouette(src, new Color(244, 114, 182));
        auraGold = buildAuraSilhouette(src, new Color(250, 204, 21));
    }

    private static BufferedImage buildAuraSilhouette(BufferedImage src, Color tint) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int rgb = tint.getRGB() & 0x00FFFFFF;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int alpha = (src.getRGB(x, y) >>> 24) & 0xFF;
                if (alpha > 0) {
                    out.setRGB(x, y, (alpha << 24) | rgb);
                }
            }
        }
        return out;
    }

    /** Lớp 6: Dải vát đồ họa Marvel Rivals bên trái & lớp phủ tương phản dịu cho cột menu. */
    private void drawGraphicAccentsAndScrim(Graphics2D g, int w, int h) {
        // Phủ tối chuyển sắc từ trái sang phải để menu và chữ luôn rõ nét
        g.setPaint(new LinearGradientPaint(
                0, 0, 540, 0,
                new float[]{0f, 0.65f, 1f},
                new Color[]{new Color(8, 14, 28, 212), new Color(10, 18, 34, 142), new Color(10, 18, 34, 0)}
        ));
        g.fillRect(0, 0, 540, h);

        // Dải vát cạnh trái kiểu Marvel Rivals (vàng kim -> cam hổ phách -> đỏ son)
        Polygon slash = new Polygon(new int[]{0, 30, 12, 0}, new int[]{0, 0, h, h}, 4);
        g.setPaint(new LinearGradientPaint(
                0, 0, 0, h,
                new float[]{0f, 0.55f, 1f},
                new Color[]{new Color(255, 190, 46), new Color(240, 106, 40), new Color(200, 35, 63)}
        ));
        g.fillPolygon(slash);

        // Mảng tam giác cắt ánh sáng trên dải vát
        Polygon topFacet = new Polygon(new int[]{0, 30, 23, 0}, new int[]{0, 0, 185, 225}, 4);
        g.setColor(new Color(255, 242, 192, 65));
        g.fillPolygon(topFacet);

        // Đường chỉ mảnh song song tạo chiều sâu đồ họa
        Graphics2D lineG = (Graphics2D) g.create();
        lineG.setStroke(new BasicStroke(2f));
        lineG.setColor(new Color(255, 215, 118, 155));
        lineG.drawLine(38, 0, 20, h);
        lineG.dispose();

        // Viền tối dịu cạnh trên & dưới
        g.setPaint(new LinearGradientPaint(0, 0, 0, 64, new float[]{0f, 1f},
                new Color[]{new Color(6, 10, 20, 130), new Color(6, 10, 20, 0)}));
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
            int bx = bokehs[i][0] + (int) Math.round(Math.sin(tick * 0.018 + i) * 8);
            int by = bokehs[i][1] + (int) Math.round(Math.cos(tick * 0.015 + i * 0.7) * 6);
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

        // 18 cánh hoa ánh sáng bay chéo nhẹ nhàng
        for (int i = 0; i < 18; i++) {
            int px = (w + 40 - ((i * 97 + tick * (1 + i % 2)) % (w + 80)));
            int py = ((i * 63 + tick * (1 + (i + 1) % 2) / 2) % (h + 40)) - 20;
            double rot = tick * 0.03 + i * 0.8;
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
            double pulse = 0.55 + 0.45 * Math.sin(tick * 0.06 + i * 0.9);
            int r = (int) Math.max(4, Math.round(stars[i][2] * pulse));
            int alpha = (int) Math.clamp(Math.round(235 * pulse), 70, 245);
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

        String tag = "ECHOES · HUST MULTIVERSE";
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
        g.drawString("ECHOES  ·  23:59 MULTIVERSE", x + 18, 67);

        // Quầng sáng ấm sau chữ ECHOES
        g.setPaint(new RadialGradientPaint(
                new Point2D.Float(x + 135, 112), 165f,
                new float[]{0f, 1f},
                new Color[]{new Color(255, 215, 118, 56), new Color(255, 215, 118, 0)}
        ));
        g.fillOval(x - 30, 112 - 165, 330, 330);

        // Tiêu đề chính ECHOES cỡ lớn căn trái
        String title = "ECHOES";
        Font font = new Font("Segoe UI", Font.BOLD, 62);
        if (font.canDisplayUpTo(title) != -1) font = new Font("Arial", Font.BOLD, 62);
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
        String sub = "CỔNG PARABOL · HUST";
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

    private void drawGuideModal(Graphics2D source) {
        GameMenu.guide(source, gp.screenWidth, gp.screenHeight);
    }
}
