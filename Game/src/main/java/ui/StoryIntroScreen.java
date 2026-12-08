package ui;

import entity.monster.IceBearBoss;
import game.GamePanel;
import game.SoundEffect;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import story.StoryBeat;
import story.StoryCampaign;
import story.StoryChapter;
import story.StoryChoice;
import story.StorySession;
import static ui.MenuPanel.*;

/**
 * Màn hình dẫn chuyện cho chiến dịch cốt truyện: giới thiệu bối cảnh Khe Nứt Áp Lực quanh Cổng Parabol,
 * cho phép người chơi chọn nhánh đối đáp tương tác và xem phần kết sau khi hoàn thành chương.
 */
public final class StoryIntroScreen {

    public enum Mode {
        OPENING,
        CUTSCENE,
        EPILOGUE
    }

    private static final Color HUST_CRIMSON = StoryDialogueOverlay.HUST_CRIMSON;
    private static final Color HUST_CRIMSON_DARK = StoryDialogueOverlay.HUST_CRIMSON_DARK;

    private static final Rectangle SKIP_BUTTON = new Rectangle(874, 12, 126, 30);
    private static final Rectangle PREV_BUTTON = new Rectangle(694, 484, 118, 30);
    private static final Rectangle NEXT_BUTTON = new Rectangle(822, 484, 162, 30);

    private static final int DIALOGUE_X = 24;
    private static final int DIALOGUE_Y = 376;
    private static final int DIALOGUE_W = 976;
    private static final int DIALOGUE_H = 148;
    private static final int CHARS_PER_TICK = 2;
    private static final int TRANSITION_FRAMES = 12;

    private final GamePanel gp;
    private StoryChapter chapter = StoryCampaign.chapter1();
    private List<StoryBeat> sourceBeats = chapter.introScenes();
    private final List<StoryBeat> scenes = new ArrayList<>();
    private StorySession session = new StorySession(chapter);
    private Mode mode = Mode.OPENING;
    private int sceneIndex;
    private int selectedChoice;
    private int tick;
    private int transitionTicks;
    private int revealedChars;
    private int prevMouseX = -1;
    private int prevMouseY = -1;
    private IceBearBoss previewIceBear;

    public StoryIntroScreen(GamePanel gp) {
        this.gp = gp;
        this.scenes.addAll(chapter.introScenes());
    }

    public void reset() {
        StoryChapter ch = StoryCampaign.chapter1();
        openOpening(ch, new StorySession(ch));
    }

    public void openOpening(StoryChapter storyChapter) {
        openOpening(storyChapter, new StorySession(storyChapter));
    }

    public void openOpening(StoryChapter storyChapter, StorySession storySession) {
        open(storyChapter, storySession, storyChapter.introScenes(), Mode.OPENING);
    }

    public void openCutscene(StoryChapter storyChapter, StorySession storySession, List<StoryBeat> beats) {
        open(storyChapter, storySession, beats, Mode.CUTSCENE);
    }

    public void openEpilogue(StoryChapter storyChapter) {
        openEpilogue(storyChapter, new StorySession(storyChapter));
    }

    public void openEpilogue(StoryChapter storyChapter, StorySession storySession) {
        open(storyChapter, storySession, storyChapter.epilogueScenes(), Mode.EPILOGUE);
    }

    private void open(StoryChapter storyChapter, StorySession storySession, List<StoryBeat> beats, Mode mode) {
        this.chapter = storyChapter;
        this.session = storySession != null ? storySession : new StorySession(storyChapter);
        this.sourceBeats = beats;
        this.scenes.clear();
        this.scenes.addAll(StoryBeat.filterVisible(beats, this.session));
        this.mode = mode;
        this.sceneIndex = 0;
        this.selectedChoice = 0;
        this.tick = 0;
        this.transitionTicks = 0;
        this.revealedChars = 0;
    }

    public Mode getMode() {
        return mode;
    }

    public int getSceneIndex() {
        return sceneIndex;
    }

    public int getSceneCount() {
        return scenes.size();
    }

    public Rectangle getSkipButtonBounds() {
        return new Rectangle(SKIP_BUTTON);
    }

    public Rectangle getPrevButtonBounds() {
        return new Rectangle(PREV_BUTTON);
    }

    public Rectangle getNextButtonBounds() {
        return new Rectangle(NEXT_BUTTON);
    }

    private StoryBeat currentScene() {
        return scenes.get(sceneIndex);
    }

    public boolean isTextFullyRevealed() {
        return revealedChars >= StoryDialogueOverlay.totalChars(currentScene());
    }

    public boolean hasActiveChoices() {
        StoryBeat beat = currentScene();
        return beat.hasChoices() && isTextFullyRevealed();
    }

    public int getSelectedChoice() {
        return selectedChoice;
    }

    public Rectangle getChoiceBounds(int index) {
        StoryBeat beat = currentScene();
        if (index < 0 || index >= beat.choices().size()) {
            return new Rectangle();
        }
        return StoryDialogueOverlay.getChoiceRect(index, beat.choices().size(), DIALOGUE_Y);
    }

    private void jumpToScene(int targetIndex) {
        sceneIndex = Math.clamp(targetIndex, 0, scenes.size() - 1);
        selectedChoice = 0;
        transitionTicks = 0;
        revealedChars = 0;
        SoundEffect.play("ui_click");
    }

    private Rectangle getDotBounds(int index) {
        int count = scenes.size();
        int dotSize = 18;
        int gap = 8;
        int startX = 856 - count * (dotSize + gap);
        return new Rectangle(startX + index * (dotSize + gap), 18, dotSize, dotSize);
    }

    private void finishCurrentMode() {
        if (mode == Mode.OPENING) {
            SoundEffect.play("wave_start");
            gp.startStoryChapter(chapter);
        } else if (mode == Mode.CUTSCENE) {
            gp.finishStoryCutscene();
        } else {
            SoundEffect.play("ui_click");
            gp.finishStoryEpilogue();
        }
    }

    private void confirmChoice(int choiceIdx) {
        StoryBeat beat = currentScene();
        if (choiceIdx < 0 || choiceIdx >= beat.choices().size()) {
            return;
        }
        StoryChoice chosen = beat.choices().get(choiceIdx);
        if (session != null) {
            session.recordFlag(chosen.flagKey());
        }
        int sourceIndex = sourceBeats.indexOf(beat);
        if (sourceIndex >= 0) {
            scenes.subList(sceneIndex + 1, scenes.size()).clear();
            if (chosen.reaction() != null) scenes.add(chosen.reaction());
            scenes.addAll(StoryBeat.filterVisible(sourceBeats.subList(sourceIndex + 1, sourceBeats.size()), session));
        } else if (chosen.reaction() != null) {
            StoryDialogueOverlay.insertOrReplaceReaction(scenes, sceneIndex, beat, chosen.reaction());
        }
        if (sceneIndex < scenes.size() - 1) {
            jumpToScene(sceneIndex + 1);
        } else {
            finishCurrentMode();
        }
    }

    public void update() {
        tick++;
        if (transitionTicks < TRANSITION_FRAMES) {
            transitionTicks++;
        }
        int total = StoryDialogueOverlay.totalChars(currentScene());
        if (revealedChars < total) {
            revealedChars = Math.min(total, revealedChars + CHARS_PER_TICK);
        }

        int mx = (int) Math.round(gp.mouseH.mouseX);
        int my = (int) Math.round(gp.mouseH.mouseY);
        boolean movedMouse = prevMouseX >= 0 && (mx != prevMouseX || my != prevMouseY);
        prevMouseX = mx;
        prevMouseY = my;
        boolean clicked = gp.mouseH.leftClicked;

        if (gp.keyH.escapePressed || (clicked && SKIP_BUTTON.contains(mx, my))) {
            SoundEffect.play("ui_click");
            if (mode == Mode.OPENING) {
                gp.startStoryChapter(chapter);
            } else if (mode == Mode.CUTSCENE) {
                gp.finishStoryCutscene();
            } else {
                gp.finishStoryEpilogue();
            }
            return;
        }

        if (clicked) {
            for (int i = 0; i < scenes.size(); i++) {
                if (getDotBounds(i).contains(mx, my)) {
                    jumpToScene(i);
                    return;
                }
            }
        }

        boolean wantPrev = gp.keyH.navLeftPressed || (clicked && PREV_BUTTON.contains(mx, my));
        if (wantPrev && sceneIndex > 0) {
            jumpToScene(sceneIndex - 1);
            return;
        }

        if (hasActiveChoices()) {
            StoryBeat beat = currentScene();
            int count = beat.choices().size();
            if (gp.keyH.navUpPressed) {
                selectedChoice = Math.floorMod(selectedChoice - 1, count);
                SoundEffect.play("ui_click");
            } else if (gp.keyH.navDownPressed) {
                selectedChoice = Math.floorMod(selectedChoice + 1, count);
                SoundEffect.play("ui_click");
            }

            if (gp.keyH.slotPressed >= 0 && gp.keyH.slotPressed < count) {
                confirmChoice(gp.keyH.slotPressed);
                return;
            }

            for (int i = 0; i < count; i++) {
                if (StoryDialogueOverlay.getChoiceRect(i, count, DIALOGUE_Y).contains(mx, my)) {
                    if (clicked) {
                        selectedChoice = i;
                        confirmChoice(i);
                        return;
                    }
                    if (movedMouse) {
                        selectedChoice = i;
                    }
                }
            }

            if (gp.keyH.restartPressed || gp.keyH.attackTapped || gp.keyH.interactPressed) {
                confirmChoice(selectedChoice);
            }
            return;
        }

        boolean wantAdvance = gp.keyH.restartPressed
                || gp.keyH.attackTapped
                || gp.keyH.interactPressed
                || gp.keyH.navRightPressed
                || (clicked && (!PREV_BUTTON.contains(mx, my) || sceneIndex == 0));

        if (wantAdvance) {
            if (!isTextFullyRevealed()) {
                revealedChars = total;
                SoundEffect.play("ui_click");
            } else if (sceneIndex < scenes.size() - 1) {
                jumpToScene(sceneIndex + 1);
            } else {
                finishCurrentMode();
            }
        }
    }

    public void draw(Graphics2D source) {
        Graphics2D g = (Graphics2D) source.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        StoryBeat beat = currentScene();
        drawStageScene(g, beat);
        StoryDialogueOverlay.drawSpeakerVisuals(
                g, gp, beat, 668, 54, 324, 360, DIALOGUE_Y - 178, tick, transitionTicks, TRANSITION_FRAMES);
        if (hasActiveChoices()) {
            StoryDialogueOverlay.drawChoices(g, beat.choices(), selectedChoice, DIALOGUE_Y);
        }
        drawTopHeader(g, beat);
        drawDialogueSection(g, beat);
        drawFooterBar(g);

        g.dispose();
    }

    private void drawStageScene(Graphics2D source, StoryBeat beat) {
        Graphics2D g = (Graphics2D) source.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        switch (beat.sceneKey()) {
            case GATE_DUSK, SANBAKA_FAREWELL, MORNING_YARD, TRUE_DAWN -> drawGateDuskScene(g);
            case MONSTER_INVASION, RIFT_OPEN, DANMAKU_REALM, DEEP_WITCH_ARENA -> drawMonsterInvasionScene(g);
            case WORKSHOP_BLUEPRINT, LAB_ACCIDENT, MECHA_AWAKENING -> drawWorkshopScene(g);
            case CHAPTER1_ICE_BEAR -> drawChapter1IceBearScene(g);
            case FINAL_BOSS_TEASER, IN_GAME_OVERLAY, CHRONOS_TEASER, CHRONOS_AMBUSH,
                    TIME_CITADEL, CHRONOS_FINAL_BATTLE -> drawFinalBossTeaserScene(g);
        }

        g.setPaint(new GradientPaint(520, 0, new Color(10, 14, 18, 0),
                gp.screenWidth, 0, new Color(10, 14, 18, 175)));
        g.fillRect(520, 54, gp.screenWidth - 520, 340);
        g.dispose();
    }

    private void drawGateDuskScene(Graphics2D g) {
        g.drawImage(gp.assets.getImage("maps/Yard"), 0, 0, gp.screenWidth, gp.screenHeight, null);
        g.setPaint(new GradientPaint(0, 54, new Color(16, 18, 28, 135),
                0, 390, new Color(36, 16, 20, 180)));
        g.fillRect(0, 0, gp.screenWidth, gp.screenHeight);

        g.drawImage(gp.assets.getImage("gate/Gate_1"), -5, -40, 200, 630, null);

        int pFrame = (tick / 12) % 4 + 1;
        int tFrame = (tick / 16) % 2 + 1;
        int bob = (int) Math.round(Math.sin(tick * 0.08) * 2);

        g.drawImage(gp.assets.getImage("defense/sandbag_1"), 276, 198, 48, 48, null);
        g.drawImage(gp.assets.getImage("defense/sandbag_1"), 276, 266, 48, 48, null);
        g.drawImage(gp.assets.getImage("defense/turret_right_" + tFrame), 216, 214, 48, 48, null);
        g.drawImage(gp.assets.getImage("player/player_right_" + pFrame), 182, 268 + bob, 48, 48, null);

        for (int i = 0; i < 20; i++) {
            int px = (i * 47 + tick * (1 + i % 2)) % 680;
            int py = 74 + (i * 29 + (int) Math.round(Math.sin(tick * 0.04 + i) * 14) + 290) % 290;
            g.setColor(i % 2 == 0 ? new Color(249, 201, 118, 145) : new Color(215, 86, 86, 115));
            int size = 3 + (i % 3);
            g.fillOval(px, py, size, size);
        }
    }

    private void drawMonsterInvasionScene(Graphics2D g) {
        g.drawImage(gp.assets.getImage("maps/Yard"), 0, 0, gp.screenWidth, gp.screenHeight, null);
        int pulse = (int) Math.round(25 * Math.sin(tick * 0.1));
        g.setPaint(new GradientPaint(0, 54, new Color(48, 12, 16, 155 + pulse),
                gp.screenWidth, 380, new Color(18, 10, 14, 200)));
        g.fillRect(0, 0, gp.screenWidth, gp.screenHeight);

        g.drawImage(gp.assets.getImage("gate/Gate_1"), -5, -40, 200, 630, null);
        int pFrame = (tick / 10) % 4 + 1;
        g.drawImage(gp.assets.getImage("player/player_right_" + pFrame), 166, 246, 48, 48, null);

        int mFrame = (tick / 12) % 2 + 1;
        int floatOffset = (int) Math.round(Math.sin(tick * 0.09) * 5);
        int march = (tick / 2) % 36;

        g.drawImage(gp.assets.getImage("monster/ghost_left_" + mFrame), 344 - march / 2, 142 + floatOffset, 48, 48, null);
        g.drawImage(gp.assets.getImage("monster/daiso_left_" + mFrame), 392 - march / 3, 198, 48, 48, null);
        g.drawImage(gp.assets.getImage("monster/pointf_left_" + mFrame), 462 - march / 2, 232 - floatOffset / 2, 48, 48, null);
        g.drawImage(gp.assets.getImage("monster/giaitich1_left_" + mFrame), 358 - march / 3, 294, 48, 48, null);
        g.drawImage(gp.assets.getImage("monster/midterm_left_" + mFrame), 524 - march / 2, 174, 48, 48, null);
        g.drawImage(gp.assets.getImage("monster/btl_left_" + mFrame), 530 - march / 3, 286, 48, 48, null);

        int alertAlpha = 160 + (int) Math.round(65 * Math.sin(tick * 0.14));
        fill(g, 24, 72, 296, 28, new Color(128, 22, 28, alertAlpha));
        g.setColor(new Color(255, 130, 120));
        g.drawRect(24, 72, 296, 28);
        text(g, "⚠ 23:59 · ĐOÀN DIỄU HÀNH KÝ ỨC", 36, 91, 13, true, TEXT);
    }

    private void drawWorkshopScene(Graphics2D g) {
        g.drawImage(gp.assets.getImage("maps/workshop"), 0, 0, gp.screenWidth, gp.screenHeight, null);
        fill(g, 0, 0, gp.screenWidth, gp.screenHeight, new Color(14, 22, 28, 165));

        int pFrame = (tick / 14) % 4 + 1;
        int mFrame = (tick / 18) % 2 + 1;
        int sFrame = (tick / 14) % 2 + 1;

        fill(g, 28, 76, 244, 276, new Color(22, 32, 36, 224));
        g.setColor(LINE);
        g.drawRect(28, 76, 244, 276);
        fill(g, 29, 77, 242, 4, HUST_CRIMSON);
        text(g, "XƯỞNG CŨ SAU CỔNG", 72, 102, 14, true, GOLD);

        g.drawImage(gp.assets.getImage("player/player_right_" + pFrame), 76, 152, 64, 64, null);
        g.drawImage(gp.assets.getImage("defense/mecha_idle_" + mFrame), 160, 142, 72, 72, null);
        g.drawImage(gp.assets.getImage("effects/sparkle_" + sFrame), 96, 126, 32, 32, null);
        g.drawImage(gp.assets.getImage("items/electric_gun"), 64, 256, 44, 44, null);
        g.drawImage(gp.assets.getImage("items/magic_notebook"), 128, 256, 44, 44, null);
        g.drawImage(gp.assets.getImage("items/med_kit"), 192, 256, 44, 44, null);
        text(g, "Bún Bò nóng hổi & bàn chế tạo", 58, 328, 12, false, MUTED);

        drawShowcaseRow(g, "CÔNG TRÌNH PHÒNG TUYẾN", 296, 86, new String[][]{
                {"defense/turret_right_1", "Tháp Pháo"},
                {"defense/tesla_tower_1", "Tháp Tesla"},
                {"defense/slow_tower_1", "Tháp Băng"}
        });
        drawShowcaseRow(g, "MẢNH KÝ ỨC CHẾ TẠO", 296, 224, new String[][]{
                {"items/paper", "Giấy nháp"},
                {"items/circuit", "Linh kiện điện tử"},
                {"items/concrete", "Bê tông"}
        });
    }

    private void drawShowcaseRow(Graphics2D g, String header, int startX, int startY, String[][] cards) {
        text(g, header, startX, startY + 12, 13, true, GOLD);
        int cardW = 110;
        int cardH = 92;
        int gap = 12;
        for (int i = 0; i < cards.length; i++) {
            int cx = startX + i * (cardW + gap);
            int cy = startY + 22;
            int hoverBob = (int) Math.round(Math.sin(tick * 0.06 + i * 0.9) * 2);
            fill(g, cx, cy, cardW, cardH, new Color(22, 36, 44, 225));
            g.setColor(new Color(86, 138, 152));
            g.drawRect(cx, cy, cardW, cardH);
            fill(g, cx + 1, cy + 1, cardW - 2, 3, HUST_CRIMSON);

            g.drawImage(gp.assets.getImage(cards[i][0]), cx + 31, cy + 12 + hoverBob, 48, 48, null);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
            int lw = g.getFontMetrics().stringWidth(cards[i][1]);
            text(g, cards[i][1], cx + (cardW - lw) / 2, cy + 78, 12, true, TEXT);
        }
    }

    private void drawChapter1IceBearScene(Graphics2D g) {
        g.drawImage(gp.assets.getImage("maps/Yard"), 0, 0, gp.screenWidth, gp.screenHeight, null);
        g.setPaint(new GradientPaint(0, 54, new Color(16, 36, 56, 165),
                gp.screenWidth, 380, new Color(10, 18, 30, 200)));
        g.fillRect(0, 0, gp.screenWidth, gp.screenHeight);

        g.drawImage(gp.assets.getImage("gate/Gate_1"), -5, -40, 200, 630, null);

        int pFrame = (tick / 12) % 4 + 1;
        int tFrame = (tick / 16) % 2 + 1;
        g.drawImage(gp.assets.getImage("defense/sandbag_1"), 264, 210, 48, 48, null);
        g.drawImage(gp.assets.getImage("defense/turret_right_" + tFrame), 212, 198, 48, 48, null);
        g.drawImage(gp.assets.getImage("player/player_right_" + pFrame), 178, 258, 48, 48, null);

        int mFrame = (tick / 14) % 2 + 1;
        g.drawImage(gp.assets.getImage("monster/ghost_left_" + mFrame), 344, 154, 48, 48, null);
        g.drawImage(gp.assets.getImage("monster/giaitich1_left_" + mFrame), 362, 286, 48, 48, null);
        g.drawImage(gp.assets.getImage("monster/pointf_left_" + mFrame), 584, 164, 48, 48, null);
        g.drawImage(gp.assets.getImage("monster/midterm_left_" + mFrame), 592, 286, 48, 48, null);

        if (previewIceBear == null) {
            previewIceBear = new IceBearBoss(gp, 470, 212);
        }
        int bearBob = (int) Math.round(Math.sin(tick * 0.08) * 3);
        Graphics2D bearG = (Graphics2D) g.create();
        bearG.translate(0, bearBob);
        previewIceBear.draw(bearG);
        bearG.dispose();

        for (int i = 0; i < 24; i++) {
            int sx = (i * 39 + tick) % 670;
            int sy = 62 + (i * 31 + tick * (1 + i % 2)) % 308;
            g.setColor(new Color(205, 240, 255, 165));
            int size = 3 + (i % 3);
            g.fillOval(sx, sy, size, size);
        }

        fill(g, 332, 72, 298, 28, new Color(24, 58, 88, 225));
        g.setColor(new Color(145, 220, 255));
        g.drawRect(332, 72, 298, 28);
        text(g, "23:59 · 14 ĐỢT TRƯỚC BÌNH MINH", 346, 91, 13, true, TEXT);
    }

    private void drawFinalBossTeaserScene(Graphics2D g) {
        g.drawImage(gp.assets.getImage("maps/Yard"), 0, 0, gp.screenWidth, gp.screenHeight, null);
        g.setPaint(new GradientPaint(0, 54, new Color(28, 8, 16, 185),
                gp.screenWidth, 380, new Color(10, 10, 22, 210)));
        g.fillRect(0, 0, gp.screenWidth, gp.screenHeight);

        g.drawImage(gp.assets.getImage("gate/Gate_1"), -5, -40, 200, 630, null);

        int pFrame = (tick / 10) % 4 + 1;
        g.drawImage(gp.assets.getImage("defense/tesla_tower_2"), 238, 168, 48, 48, null);
        g.drawImage(gp.assets.getImage("defense/turret_right_2"), 246, 266, 48, 48, null);
        g.drawImage(gp.assets.getImage("player/player_right_" + pFrame), 188, 228, 48, 48, null);

        int bossX = 486;
        int bossY = 212;
        int bossBob = (int) Math.round(Math.sin(tick * 0.08) * 5);

        Graphics2D rotG = (Graphics2D) g.create();
        rotG.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        AffineTransform old = rotG.getTransform();
        rotG.rotate(tick * 0.025, bossX, bossY + bossBob);
        BufferedImage circle = gp.assets.getImage("monster/touhou_magic_circle");
        rotG.drawImage(circle, bossX - 110, bossY + bossBob - 110, 220, 220, null);
        rotG.setTransform(old);
        int bossFrame = (tick / 15) % 2 + 1;
        rotG.drawImage(gp.assets.getImage("monster/touhou_boss_p1_" + bossFrame),
                bossX - 66, bossY + bossBob - 66, 132, 132, null);
        rotG.dispose();

        BufferedImage bullet = gp.assets.getImage("projectile/danmaku_star_gold");
        for (int i = 0; i < 8; i++) {
            double angle = tick * 0.04 + i * (Math.PI / 4.0);
            int bx = bossX + (int) Math.round(Math.cos(angle) * 116) - 16;
            int by = bossY + bossBob + (int) Math.round(Math.sin(angle) * 96) - 16;
            g.drawImage(bullet, bx, by, 32, 32, null);
        }

        fill(g, 322, 72, 328, 28, new Color(72, 20, 48, 225));
        g.setColor(new Color(220, 145, 255));
        g.drawRect(322, 72, 328, 28);
        text(g, "CHƯƠNG II (SẮP MỞ) · VÒNG LẶP ĐẢO NGƯỢC", 336, 91, 13, true, GOLD);
    }

    private void drawTopHeader(Graphics2D g, StoryBeat beat) {
        fill(g, 0, 0, gp.screenWidth, 54, new Color(14, 20, 22, 236));
        fill(g, 0, 0, gp.screenWidth, 3, HUST_CRIMSON);
        fill(g, 0, 53, gp.screenWidth, 1, LINE);

        String badgeText = beat.badge() + " · " + (sceneIndex + 1) + "/" + scenes.size();
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        int badgeW = Math.max(118, g.getFontMetrics().stringWidth(badgeText) + 24);
        fill(g, 24, 12, badgeW, 30, HUST_CRIMSON_DARK);
        g.setColor(HUST_CRIMSON);
        g.drawRect(24, 12, badgeW, 30);
        text(g, badgeText, 36, 32, 13, true, GOLD);

        text(g, beat.title(), 36 + badgeW, 33, 18, true, TEXT);

        for (int i = 0; i < scenes.size(); i++) {
            Rectangle dot = getDotBounds(i);
            boolean active = i == sceneIndex;
            boolean done = i < sceneIndex;
            fill(g, dot.x, dot.y, dot.width, dot.height,
                    active ? GOLD : (done ? HUST_CRIMSON : SURFACE));
            g.setColor(active ? TEXT : LINE);
            g.drawRect(dot.x, dot.y, dot.width, dot.height);
            text(g, String.valueOf(i + 1), dot.x + 5, dot.y + 13, 11, true, active ? PANEL : TEXT);
        }

        fill(g, SKIP_BUTTON.x, SKIP_BUTTON.y, SKIP_BUTTON.width, SKIP_BUTTON.height, SURFACE);
        g.setColor(LINE);
        g.drawRect(SKIP_BUTTON.x, SKIP_BUTTON.y, SKIP_BUTTON.width, SKIP_BUTTON.height);
        text(g, "Bỏ qua [ESC]", SKIP_BUTTON.x + 17, SKIP_BUTTON.y + 20, 13, true, MUTED);
    }

    private void drawDialogueSection(Graphics2D g, StoryBeat beat) {
        StoryDialogueOverlay.drawDialogueCard(
                g, beat, DIALOGUE_X, DIALOGUE_Y, DIALOGUE_W, DIALOGUE_H, revealedChars);

        boolean hasPrev = sceneIndex > 0;
        fill(g, PREV_BUTTON.x, PREV_BUTTON.y, PREV_BUTTON.width, PREV_BUTTON.height,
                hasPrev ? SURFACE : new Color(28, 36, 38));
        g.setColor(hasPrev ? LINE : new Color(48, 58, 60));
        g.drawRect(PREV_BUTTON.x, PREV_BUTTON.y, PREV_BUTTON.width, PREV_BUTTON.height);
        text(g, "◀ Cảnh trước", PREV_BUTTON.x + 16, PREV_BUTTON.y + 20, 12, true,
                hasPrev ? TEXT : new Color(92, 104, 102));

        boolean ready = isTextFullyRevealed();
        boolean lastScene = sceneIndex == scenes.size() - 1;
        String nextLabel;
        if (hasActiveChoices()) {
            nextLabel = "Chọn đáp án ▲";
        } else if (!ready) {
            nextLabel = "Hiện hết ▶";
        } else if (lastScene) {
            nextLabel = switch (mode) {
                case OPENING -> "Vào Wave 1 ▶";
                case CUTSCENE -> "Tiếp tục trận ▶";
                case EPILOGUE -> "Hoàn thành ▶";
            };
        } else {
            nextLabel = "Cảnh tiếp ▶";
        }

        fill(g, NEXT_BUTTON.x, NEXT_BUTTON.y, NEXT_BUTTON.width, NEXT_BUTTON.height,
                lastScene && ready && !hasActiveChoices() ? HUST_CRIMSON
                        : (ready && !hasActiveChoices() ? new Color(68, 70, 54) : SURFACE));
        g.setColor(ready ? GOLD : LINE);
        g.drawRect(NEXT_BUTTON.x, NEXT_BUTTON.y, NEXT_BUTTON.width, NEXT_BUTTON.height);
        text(g, nextLabel, NEXT_BUTTON.x + 22, NEXT_BUTTON.y + 20, 13, true,
                ready ? GOLD : TEXT);
    }

    private void drawFooterBar(Graphics2D g) {
        fill(g, 0, gp.screenHeight - 40, gp.screenWidth, 40, new Color(14, 20, 22, 232));
        fill(g, 0, gp.screenHeight - 40, gp.screenWidth, 1, LINE);

        int x = 24;
        int base = gp.screenHeight - 14;
        if (hasActiveChoices()) {
            x = key(g, x, base, "↑ / ↓ · 1-2", "Chọn phương án");
            x = key(g, x, base, "ENTER / Click", "Xác nhận");
        } else {
            x = key(g, x, base, "ENTER / SPACE / Click", "Tiếp tục");
            x = key(g, x, base, "A / ←", "Cảnh trước");
        }
        key(g, x, base, "ESC", mode == Mode.OPENING ? "Vào trận ngay" : "Kết thúc");

        String tag = "Chương " + chapter.number() + ": " + chapter.title() + " · " + chapter.stages().size() + " Wave";
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        int tw = g.getFontMetrics().stringWidth(tag);
        text(g, tag, gp.screenWidth - tw - 24, base, 12, true, MUTED);
    }
}
