package ui;

import game.GamePanel;
import game.SoundEffect;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.util.List;
import story.StoryRegistry;
import static ui.MenuPanel.*;

/** Màn hình chính vào game mang chủ đề Đại học Bách khoa Hà Nội (HUST) và Cổng Parabol. */
public final class TitleScreen {

    private static final List<String> ITEMS = List.of(
            "Chế độ cốt truyện", "Chế độ vô tận", "Hướng dẫn chơi", "Thoát game");

    private static final int MENU_X = 322;
    private static final int MENU_Y = 174;
    private static final int MENU_W = 380;
    private static final int ROW_H = 56;
    private static final int ROW_GAP = 10;

    private final GamePanel gp;
    private int selectedIndex;
    private boolean guideOpen;
    private boolean chapterSelectOpen;
    private int chapterSelectedIndex;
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
        return new Rectangle(MENU_X + 18, MENU_Y + 18 + index * (ROW_H + ROW_GAP), MENU_W - 36, ROW_H);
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
        drawHeroHeader(g);
        drawMenuCard(g);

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
        String title = "ECHOES";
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
        GameMenu.guide(source, gp.screenWidth, gp.screenHeight);
    }
}
