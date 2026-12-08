package ui;

import entity.monster.IceBearBoss;
import game.GamePanel;
import game.SoundEffect;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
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
 * Màn hình dẫn chuyện cho chiến dịch cốt truyện: giới thiệu bối cảnh Dị Điểm Parabol và đa vũ trụ 23:59,
 * phát các cutscene giữa trận, cho phép người chơi chọn nhánh đối đáp tương tác và xem phần kết rẽ nhánh
 * sau khi hoàn thành chương.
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
    private List<StoryBeat> sourceBeats = List.of();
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
        this.sourceBeats = List.copyOf(chapter.introScenes());
        this.scenes.addAll(StoryBeat.filterVisible(this.sourceBeats, this.session));
    }

    public void reset() {
        StoryChapter ch = StoryCampaign.chapter1();
        openOpening(ch, new StorySession(ch));
    }

    public void openOpening(StoryChapter storyChapter) {
        openOpening(storyChapter, new StorySession(storyChapter));
    }

    public void openOpening(StoryChapter storyChapter, StorySession storySession) {
        this.chapter = storyChapter;
        this.session = storySession != null ? storySession : new StorySession(storyChapter);
        this.sourceBeats = List.copyOf(storyChapter.introScenes());
        this.scenes.clear();
        this.scenes.addAll(StoryBeat.filterVisible(this.sourceBeats, this.session));
        this.mode = Mode.OPENING;
        this.sceneIndex = 0;
        this.selectedChoice = 0;
        this.tick = 0;
        this.transitionTicks = 0;
        this.revealedChars = 0;
    }

    public void openCutscene(StoryChapter storyChapter, StorySession storySession, List<StoryBeat> cutsceneBeats) {
        this.chapter = storyChapter;
        this.session = storySession != null ? storySession : new StorySession(storyChapter);
        this.sourceBeats = cutsceneBeats == null ? List.of() : List.copyOf(cutsceneBeats);
        this.scenes.clear();
        this.scenes.addAll(StoryBeat.filterVisible(this.sourceBeats, this.session));
        this.mode = Mode.CUTSCENE;
        this.sceneIndex = 0;
        this.selectedChoice = 0;
        this.tick = 0;
        this.transitionTicks = 0;
        this.revealedChars = 0;
    }

    public void openEpilogue(StoryChapter storyChapter) {
        openEpilogue(storyChapter, new StorySession(storyChapter));
    }

    public void openEpilogue(StoryChapter storyChapter, StorySession storySession) {
        this.chapter = storyChapter;
        this.session = storySession != null ? storySession : new StorySession(storyChapter);
        this.sourceBeats = List.copyOf(storyChapter.epilogueScenes());
        this.scenes.clear();
        this.scenes.addAll(StoryBeat.filterVisible(this.sourceBeats, this.session));
        this.mode = Mode.EPILOGUE;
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
        int dotSize = count > 10 ? 16 : 18;
        int gap = count > 10 ? 4 : 8;
        int startX = 856 - count * (dotSize + gap);
        return new Rectangle(startX + index * (dotSize + gap), 18, dotSize, dotSize);
    }

    private void finishCurrentMode() {
        switch (mode) {
            case OPENING -> {
                SoundEffect.play("wave_start");
                gp.startStoryChapter(chapter);
            }
            case CUTSCENE -> {
                SoundEffect.play("wave_start");
                gp.finishStoryCutscene();
            }
            case EPILOGUE -> {
                SoundEffect.play("ui_click");
                gp.finishStoryEpilogue();
            }
        }
    }

    private int findSourceBeatIndex(StoryBeat beat) {
        for (int i = 0; i < sourceBeats.size(); i++) {
            if (sourceBeats.get(i) == beat) {
                return i;
            }
        }
        return sourceBeats.indexOf(beat);
    }

    private void confirmChoice(int choiceIdx) {
        StoryBeat beat = currentScene();
        if (choiceIdx < 0 || choiceIdx >= beat.choices().size()) {
            return;
        }
        StoryChoice chosen = beat.choices().get(choiceIdx);
        if (session != null) {
            session.recordChoice(beat, chosen);
        }
        int sourceIdx = findSourceBeatIndex(beat);
        if (sourceIdx >= 0) {
            List<StoryBeat> rebuilt = new ArrayList<>(scenes.subList(0, sceneIndex + 1));
            if (chosen.reaction() != null) {
                rebuilt.add(chosen.reaction());
            }
            for (int i = sourceIdx + 1; i < sourceBeats.size(); i++) {
                StoryBeat candidate = sourceBeats.get(i);
                if (candidate != null && candidate.isVisibleFor(session)) {
                    rebuilt.add(candidate);
                }
            }
            scenes.clear();
            scenes.addAll(rebuilt);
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
            switch (mode) {
                case OPENING -> gp.startStoryChapter(chapter);
                case CUTSCENE -> gp.finishStoryCutscene();
                case EPILOGUE -> gp.finishStoryEpilogue();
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
            case GATE_DUSK -> drawGateDuskScene(g);
            case MONSTER_INVASION -> drawMonsterInvasionScene(g);
            case WORKSHOP_BLUEPRINT -> drawWorkshopScene(g);
            case CHAPTER1_ICE_BEAR -> drawChapter1IceBearScene(g);
            case LAB_ACCIDENT -> drawLabAccidentScene(g);
            case RIFT_OPEN -> drawRiftOpenScene(g);
            case CHRONOS_TEASER -> drawChronosTeaserScene(g);
            case SANBAKA_FAREWELL -> drawSanbakaFarewellScene(g);
            case MORNING_YARD -> drawMorningYardScene(g);
            case DANMAKU_REALM -> drawDanmakuRealmScene(g);
            case DEEP_WITCH_ARENA -> drawDeepWitchArenaScene(g);
            case CHRONOS_AMBUSH -> drawChronosAmbushScene(g);
            case TIME_CITADEL -> drawTimeCitadelScene(g);
            case MECHA_AWAKENING -> drawMechaAwakeningScene(g);
            case CHRONOS_FINAL_BATTLE -> drawChronosFinalBattleScene(g);
            case TRUE_DAWN -> drawTrueDawnScene(g);
            case FINAL_BOSS_TEASER, IN_GAME_OVERLAY -> drawFinalBossTeaserScene(g);
        }

        if (beat.sceneKey() != StoryBeat.SceneKey.MORNING_YARD
                && beat.sceneKey() != StoryBeat.SceneKey.TRUE_DAWN) {
            g.setPaint(new GradientPaint(520, 0, new Color(10, 14, 18, 0),
                    gp.screenWidth, 0, new Color(10, 14, 18, 175)));
            g.fillRect(520, 54, gp.screenWidth - 520, 340);
        }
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
        drawBanner(g, 24, "⚠ 23:59 · NỢ MÔN TỪ VŨ TRỤ SONG SONG",
                new Color(128, 22, 28, alertAlpha), new Color(255, 130, 120));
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
        text(g, "PHÒNG LAB DÃ CHIẾN", 68, 102, 14, true, GOLD);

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
        drawShowcaseRow(g, "VẬT LIỆU TỪ KHE NỨT", 296, 224, new String[][]{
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

        drawBanner(g, 332, "VŨ TRỤ #-273 · KỶ BĂNG HÀ",
                new Color(24, 58, 88, 225), new Color(145, 220, 255));
    }

    private void drawLabAccidentScene(Graphics2D g) {
        g.drawImage(gp.assets.getImage("maps/workshop"), 0, 0, gp.screenWidth, gp.screenHeight, null);
        fill(g, 0, 0, gp.screenWidth, gp.screenHeight, new Color(10, 12, 30, 170));

        int riftCx = 430;
        int riftCy = 214;
        int riftSize = 150 + (int) Math.round(20 * Math.sin(tick * 0.1));
        Graphics2D rotG = (Graphics2D) g.create();
        rotG.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        rotG.rotate(tick * 0.03, riftCx, riftCy);
        rotG.drawImage(gp.assets.getImage("monster/chronos_teleport_rift"),
                riftCx - riftSize / 2, riftCy - riftSize / 2, riftSize, riftSize, null);
        rotG.dispose();

        for (int i = 0; i < 6; i++) {
            double angle = tick * 0.05 + i * (Math.PI / 3.0);
            int sx = riftCx + (int) Math.round(Math.cos(angle) * 96) - 16;
            int sy = riftCy + (int) Math.round(Math.sin(angle) * 72) - 16;
            int sFrame = (tick / 10 + i) % 2 + 1;
            g.drawImage(gp.assets.getImage("effects/sparkle_" + sFrame), sx, sy, 32, 32, null);
        }

        int pFrame = (tick / 12) % 4 + 1;
        g.drawImage(gp.assets.getImage("player/player_right_" + pFrame), 180 + (tick / 3) % 2, 250, 56, 56, null);

        Color clockColor = ((tick / 8) % 2 == 0) ? GOLD : new Color(235, 86, 86);
        text(g, "23:59", 40, 130, 22, true, clockColor);

        drawBanner(g, 24, "⚠ PHÒNG LAB · PHÁT HIỆN DỊ ĐIỂM",
                new Color(40, 24, 88, 225), new Color(150, 190, 255));
    }

    private void drawRiftOpenScene(Graphics2D g) {
        g.drawImage(gp.assets.getImage("maps/Yard"), 0, 0, gp.screenWidth, gp.screenHeight, null);
        g.setPaint(new GradientPaint(0, 54, new Color(20, 10, 40, 160),
                gp.screenWidth, 380, new Color(10, 8, 24, 205)));
        g.fillRect(0, 0, gp.screenWidth, gp.screenHeight);

        g.drawImage(gp.assets.getImage("gate/Gate_1"), -5, -40, 200, 630, null);
        int pFrame = (tick / 12) % 4 + 1;
        g.drawImage(gp.assets.getImage("player/player_right_" + pFrame), 182, 262, 48, 48, null);

        int riftCx = 470;
        int riftCy = 220;
        Graphics2D rotG = (Graphics2D) g.create();
        rotG.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        AffineTransform old = rotG.getTransform();
        rotG.rotate(tick * 0.02, riftCx, riftCy);
        rotG.drawImage(gp.assets.getImage("monster/chronos_warp_zone"),
                riftCx - 100, riftCy - 100, 200, 200, null);
        rotG.setTransform(old);
        rotG.rotate(-tick * 0.035, riftCx, riftCy);
        rotG.drawImage(gp.assets.getImage("monster/chronos_teleport_rift"),
                riftCx - 60, riftCy - 60, 120, 120, null);
        rotG.dispose();

        String[] prefixes = {"ghost", "pointf", "giaitich2", "btl"};
        int mFrame = (tick / 12) % 2 + 1;
        for (int i = 0; i < prefixes.length; i++) {
            int p = (tick + i * 25) % 100;
            int size = 16 + p * 32 / 100;
            int mx = 470 - p * 2;
            int my = 200 + (int) Math.round((i - 1.5) * 40);
            g.drawImage(gp.assets.getImage("monster/" + prefixes[i] + "_left_" + mFrame),
                    mx - size / 2, my - size / 2, size, size, null);
        }

        drawBanner(g, 24, "KHE NỨT ĐA VŨ TRỤ · 2.359 VŨ TRỤ HỘI TỤ",
                new Color(60, 20, 90, 225), new Color(220, 145, 255));
    }

    private void drawChronosTeaserScene(Graphics2D g) {
        g.drawImage(gp.assets.getImage("maps/Yard"), 0, 0, gp.screenWidth, gp.screenHeight, null);
        fill(g, 0, 0, gp.screenWidth, gp.screenHeight, new Color(4, 6, 18, 215));

        for (int i = 0; i < 28; i++) {
            int sx = (i * 53 + tick / 2) % 650;
            int sy = 60 + (i * 37) % 305;
            int sSize = 2 + (i % 2);
            g.setColor(new Color(200, 210, 255, 135));
            g.fillOval(sx, sy, sSize, sSize);
        }

        g.drawImage(gp.assets.getImage("gate/Gate_1"), -5, -40, 200, 630, null);
        int pFrame = (tick / 12) % 4 + 1;
        g.drawImage(gp.assets.getImage("player/player_right_" + pFrame), 182, 262, 40, 40, null);

        int cx = 470;
        int cy = 214;
        Graphics2D rotG = (Graphics2D) g.create();
        rotG.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        rotG.rotate(tick * 0.015, cx, cy);
        rotG.drawImage(gp.assets.getImage("monster/chronos_clock_halo"),
                cx - 130, cy - 130, 260, 260, null);
        rotG.dispose();

        int pylonFrame = (tick / 14) % 2 + 1;
        g.drawImage(gp.assets.getImage("monster/chronos_pylon_" + pylonFrame), 330 - 36, 150 - 36, 72, 72, null);
        g.drawImage(gp.assets.getImage("monster/chronos_pylon_" + pylonFrame), 600 - 36, 150 - 36, 72, 72, null);

        int bossFrame = (tick / 15) % 2 + 1;
        int bossBob = (int) Math.round(Math.sin(tick * 0.07) * 4);
        g.drawImage(gp.assets.getImage("monster/chronos_boss_p1_" + bossFrame),
                cx - 84, cy - 84 + bossBob, 168, 168, null);

        int jitter = (tick * 7) % 5 - 2;
        Color clockColor = ((tick / 10) % 2 == 0) ? new Color(235, 86, 86) : GOLD;
        text(g, "23:59", 410 + jitter, 120, 28, true, clockColor);

        drawBanner(g, 24, "CHƯƠNG III · CHÚA TỂ 23:59",
                new Color(30, 20, 60, 225), new Color(255, 215, 120));
    }

    private void drawSanbakaFarewellScene(Graphics2D g) {
        g.drawImage(gp.assets.getImage("maps/Yard"), 0, 0, gp.screenWidth, gp.screenHeight, null);
        g.setPaint(new GradientPaint(0, 54, new Color(255, 170, 110, 120),
                gp.screenWidth, 380, new Color(90, 40, 90, 170)));
        g.fillRect(0, 0, gp.screenWidth, gp.screenHeight);

        g.drawImage(gp.assets.getImage("gate/Gate_1"), -5, -40, 200, 630, null);
        int pFrame = (tick / 14) % 4 + 1;
        g.drawImage(gp.assets.getImage("player/player_right_" + pFrame), 190, 262, 48, 48, null);

        int riftSize = Math.max(24, 160 - (tick % 600) / 4);
        Graphics2D riftG = (Graphics2D) g.create();
        Composite prevComp = riftG.getComposite();
        riftG.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.8f));
        riftG.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        riftG.rotate(tick * 0.02, 470, 214);
        riftG.drawImage(gp.assets.getImage("monster/chronos_teleport_rift"),
                470 - riftSize / 2, 214 - riftSize / 2, riftSize, riftSize, null);
        riftG.setComposite(prevComp);
        riftG.dispose();

        for (int i = 0; i < 30; i++) {
            int px = 440 + ((i * 37) % 80) - 40 + (int) Math.round(Math.sin(tick * 0.05 + i) * 10);
            int py = 330 - ((tick * (1 + i % 3) + i * 23) % 260);
            int pSize = 3 + (i % 3);
            g.setColor(i % 2 == 0 ? new Color(255, 220, 130, 195) : new Color(255, 185, 105, 160));
            g.fillOval(px, py, pSize, pSize);
        }

        drawBanner(g, 24, "00:00 · TIÊU ĐIỂM KHÉP LẠI",
                new Color(120, 60, 40, 225), new Color(255, 200, 140));
    }

    private void drawMorningYardScene(Graphics2D g) {
        g.drawImage(gp.assets.getImage("maps/Yard"), 0, 0, gp.screenWidth, gp.screenHeight, null);
        g.setPaint(new GradientPaint(0, 54, new Color(255, 226, 156, 82),
                gp.screenWidth, 380, new Color(255, 192, 122, 48)));
        g.fillRect(0, 0, gp.screenWidth, gp.screenHeight);

        g.setColor(new Color(255, 245, 200, 34));
        for (int i = 0; i < 3; i++) {
            int baseX = 180 + i * 165;
            int[] xs = {baseX, baseX + 76, baseX - 18, baseX - 94};
            int[] ys = {54, 54, 376, 376};
            g.fillPolygon(xs, ys, 4);
        }

        g.drawImage(gp.assets.getImage("gate/Gate_1"), -5, -40, 200, 630, null);
        int pFrame = (tick / 14) % 4 + 1;
        g.drawImage(gp.assets.getImage("player/player_right_" + pFrame), 238, 256, 48, 48, null);

        for (int i = 0; i < 18; i++) {
            int px = (i * 41 + tick) % 645;
            int py = 68 + (i * 33 + (int) Math.round(Math.sin(tick * 0.04 + i) * 12) + 280) % 280;
            int size = 2 + (i % 3);
            g.setColor(new Color(255, 236, 168, 145));
            g.fillOval(px, py, size, size);
        }

        drawBanner(g, 24, "07:58 · BÌNH MINH SAU CỔNG PARABOL",
                new Color(112, 74, 28, 220), new Color(255, 224, 140));
    }

    private static void drawBanner(Graphics2D g, int x, String label, Color bg, Color border) {
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        int width = g.getFontMetrics().stringWidth(label) + 28;
        fill(g, x, 72, width, 28, bg);
        g.setColor(border);
        g.drawRect(x, 72, width, 28);
        text(g, label, x + 14, 91, 13, true, TEXT);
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

        drawBanner(g, 322, "CHƯƠNG II · VŨ TRỤ ĐẠN VÒNG",
                new Color(72, 20, 48, 225), new Color(220, 145, 255));
    }

    private void drawDanmakuRealmScene(Graphics2D g) {
        g.drawImage(gp.assets.getImage("maps/Yard"), 0, 0, gp.screenWidth, gp.screenHeight, null);
        g.setPaint(new GradientPaint(0, 54, new Color(34, 16, 68, 175),
                gp.screenWidth, 380, new Color(14, 10, 34, 215)));
        g.fillRect(0, 0, gp.screenWidth, gp.screenHeight);

        g.drawImage(gp.assets.getImage("gate/Gate_1"), -5, -40, 200, 630, null);
        int pFrame = (tick / 12) % 4 + 1;
        g.drawImage(gp.assets.getImage("player/player_right_" + pFrame), 182, 256, 48, 48, null);

        int cx = 474;
        int cy = 214;
        Graphics2D rotG = (Graphics2D) g.create();
        rotG.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        rotG.rotate(tick * 0.022, cx, cy);
        rotG.drawImage(gp.assets.getImage("monster/touhou_magic_circle"), cx - 108, cy - 108, 216, 216, null);
        rotG.dispose();

        int famBob = (int) Math.round(Math.sin(tick * 0.08) * 6);
        g.drawImage(gp.assets.getImage("monster/touhou_familiar"), cx - 96, cy - 64 + famBob, 42, 42, null);
        g.drawImage(gp.assets.getImage("monster/touhou_familiar"), cx + 54, cy + 16 - famBob, 42, 42, null);

        BufferedImage star = gp.assets.getImage("projectile/danmaku_star_gold");
        BufferedImage knife = gp.assets.getImage("projectile/danmaku_knife_purple");
        for (int i = 0; i < 10; i++) {
            double angle = tick * 0.035 + i * (Math.PI / 5.0);
            int bx = cx + (int) Math.round(Math.cos(angle) * 124) - 14;
            int by = cy + (int) Math.round(Math.sin(angle) * 92) - 14;
            g.drawImage(i % 2 == 0 ? star : knife, bx, by, 28, 28, null);
        }

        drawBanner(g, 24, "VŨ TRỤ ĐẠN VÒNG · MA TRẬN XÁC SUẤT",
                new Color(52, 22, 86, 225), new Color(218, 160, 255));
    }

    private void drawDeepWitchArenaScene(Graphics2D g) {
        g.drawImage(gp.assets.getImage("maps/Yard"), 0, 0, gp.screenWidth, gp.screenHeight, null);
        g.setPaint(new GradientPaint(0, 54, new Color(68, 12, 36, 185),
                gp.screenWidth, 380, new Color(18, 8, 28, 220)));
        g.fillRect(0, 0, gp.screenWidth, gp.screenHeight);

        g.drawImage(gp.assets.getImage("gate/Gate_1"), -5, -40, 200, 630, null);
        int pFrame = (tick / 10) % 4 + 1;
        g.drawImage(gp.assets.getImage("defense/tesla_tower_2"), 238, 174, 48, 48, null);
        g.drawImage(gp.assets.getImage("player/player_right_" + pFrame), 184, 248, 48, 48, null);

        int bossX = 482;
        int bossY = 208;
        int bossBob = (int) Math.round(Math.sin(tick * 0.08) * 5);

        Graphics2D rotG = (Graphics2D) g.create();
        rotG.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        rotG.rotate(-tick * 0.03, bossX, bossY + bossBob);
        rotG.drawImage(gp.assets.getImage("monster/touhou_magic_circle"), bossX - 122, bossY + bossBob - 122, 244, 244, null);
        rotG.dispose();

        int bossFrame = (tick / 14) % 2 + 1;
        g.drawImage(gp.assets.getImage("monster/touhou_boss_p3_" + bossFrame),
                bossX - 72, bossY + bossBob - 72, 144, 144, null);
        g.drawImage(gp.assets.getImage("monster/touhou_familiar"), bossX - 134, bossY - 22 - bossBob, 38, 38, null);
        g.drawImage(gp.assets.getImage("monster/touhou_familiar"), bossX + 96, bossY - 22 + bossBob, 38, 38, null);

        BufferedImage orbRed = gp.assets.getImage("projectile/danmaku_orb_red");
        BufferedImage starGold = gp.assets.getImage("projectile/danmaku_star_gold");
        for (int i = 0; i < 12; i++) {
            double angle = tick * 0.045 + i * (Math.PI / 6.0);
            int bx = bossX + (int) Math.round(Math.cos(angle) * 136) - 13;
            int by = bossY + bossBob + (int) Math.round(Math.sin(angle) * 102) - 13;
            g.drawImage(i % 2 == 0 ? orbRed : starGold, bx, by, 26, 26, null);
        }

        drawBanner(g, 24, "CHƯƠNG II · PHÙ THỦY TẦNG SÂU",
                new Color(98, 20, 52, 230), new Color(255, 165, 205));
    }

    private void drawChronosAmbushScene(Graphics2D g) {
        g.drawImage(gp.assets.getImage("maps/Yard"), 0, 0, gp.screenWidth, gp.screenHeight, null);
        fill(g, 0, 0, gp.screenWidth, gp.screenHeight, new Color(8, 8, 22, 210));

        g.drawImage(gp.assets.getImage("gate/Gate_1"), -5, -40, 200, 630, null);
        int pFrame = (tick / 10) % 4 + 1;
        g.drawImage(gp.assets.getImage("player/player_right_" + pFrame), 182, 254, 48, 48, null);

        int riftCx = 368;
        int riftCy = 216;
        Graphics2D rotG = (Graphics2D) g.create();
        rotG.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        rotG.rotate(tick * 0.04, riftCx, riftCy);
        rotG.drawImage(gp.assets.getImage("monster/chronos_teleport_rift"), riftCx - 76, riftCy - 76, 152, 152, null);
        rotG.dispose();

        int pylonFrame = (tick / 12) % 2 + 1;
        int anchorFrame = (tick / 16) % 2 + 1;
        int dropOffset = (int) Math.round(Math.sin(tick * 0.09) * 4);
        g.drawImage(gp.assets.getImage("monster/chronos_pylon_" + pylonFrame), 282, 108 + dropOffset, 72, 72, null);
        g.drawImage(gp.assets.getImage("monster/chronos_pylon_" + pylonFrame), 532, 114 - dropOffset, 72, 72, null);
        g.drawImage(gp.assets.getImage("monster/chronos_anchor_" + anchorFrame), 300, 246 - dropOffset, 64, 64, null);
        g.drawImage(gp.assets.getImage("monster/chronos_anchor_" + anchorFrame), 516, 248 + dropOffset, 64, 64, null);

        int expFrame = (tick / 10) % 4 + 1;
        g.drawImage(gp.assets.getImage("effects/explosion_" + expFrame), 344, 192, 48, 48, null);

        drawBanner(g, 24, "⚠ TRỤ THỜI GIAN · ĐƯỜNG VỀ BỊ CẮT ĐỨT",
                new Color(108, 22, 32, 230), new Color(255, 196, 120));
    }

    private void drawTimeCitadelScene(Graphics2D g) {
        g.drawImage(gp.assets.getImage("maps/Yard"), 0, 0, gp.screenWidth, gp.screenHeight, null);
        fill(g, 0, 0, gp.screenWidth, gp.screenHeight, new Color(6, 8, 24, 218));

        for (int i = 0; i < 30; i++) {
            int sx = (i * 59 + tick / 2) % 660;
            int sy = 62 + (i * 41) % 305;
            g.setColor(new Color(185, 210, 255, 140));
            int sz = 2 + (i % 3);
            g.fillOval(sx, sy, sz, sz);
        }

        g.drawImage(gp.assets.getImage("gate/Gate_1"), -5, -40, 200, 630, null);
        int pFrame = (tick / 12) % 4 + 1;
        g.drawImage(gp.assets.getImage("player/player_right_" + pFrame), 182, 260, 44, 44, null);

        int cx = 472;
        int cy = 214;
        Graphics2D rotG = (Graphics2D) g.create();
        rotG.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        AffineTransform old = rotG.getTransform();
        rotG.rotate(tick * 0.015, cx, cy);
        rotG.drawImage(gp.assets.getImage("monster/chronos_clock_halo"), cx - 134, cy - 134, 268, 268, null);
        rotG.setTransform(old);
        rotG.rotate(-tick * 0.025, cx, cy);
        rotG.drawImage(gp.assets.getImage("monster/chronos_warp_zone"), cx - 86, cy - 86, 172, 172, null);
        rotG.dispose();

        int anchorFrame = (tick / 14) % 2 + 1;
        g.drawImage(gp.assets.getImage("monster/chronos_anchor_" + anchorFrame), 302, 148, 56, 56, null);
        g.drawImage(gp.assets.getImage("monster/chronos_anchor_" + anchorFrame), 584, 152, 56, 56, null);

        int meteorFrame = (tick / 10) % 2 + 1;
        for (int i = 0; i < 3; i++) {
            int my = 70 + (tick * 2 + i * 95) % 270;
            int mx = 330 + i * 110;
            g.drawImage(gp.assets.getImage("projectile/chronos_meteor_" + meteorFrame), mx, my, 36, 36, null);
        }

        Color clockColor = ((tick / 10) % 2 == 0) ? new Color(240, 96, 96) : GOLD;
        text(g, "23:59", 432, 224, 28, true, clockColor);

        drawBanner(g, 24, "CHƯƠNG III · VŨ TRỤ THỜI GIAN 23:59",
                new Color(28, 22, 68, 230), new Color(255, 215, 120));
    }

    private void drawMechaAwakeningScene(Graphics2D g) {
        g.drawImage(gp.assets.getImage("maps/workshop"), 0, 0, gp.screenWidth, gp.screenHeight, null);
        fill(g, 0, 0, gp.screenWidth, gp.screenHeight, new Color(10, 22, 32, 175));

        g.setColor(new Color(80, 180, 220, 42));
        for (int gx = 32; gx < 650; gx += 36) {
            g.drawLine(gx, 64, gx, 360);
        }
        for (int gy = 72; gy < 360; gy += 36) {
            g.drawLine(24, gy, 650, gy);
        }

        int mFrame = (tick / 14) % 2 + 1;
        int sFrame = (tick / 10) % 2 + 1;
        int pFrame = (tick / 12) % 4 + 1;
        int bob = (int) Math.round(Math.sin(tick * 0.08) * 3);

        fill(g, 114, 114, 168, 220, new Color(18, 34, 46, 230));
        g.setColor(new Color(110, 215, 245));
        g.drawRect(114, 114, 168, 220);
        text(g, "ĐỒ ÁN TỐT NGHIỆP", 132, 138, 13, true, GOLD);

        g.drawImage(gp.assets.getImage("defense/mecha_idle_" + mFrame), 144, 156 + bob, 108, 108, null);
        g.drawImage(gp.assets.getImage("defense/mecha_turret"), 182, 150 + bob, 44, 44, null);
        g.drawImage(gp.assets.getImage("effects/sparkle_" + sFrame), 126, 148, 30, 30, null);
        g.drawImage(gp.assets.getImage("effects/sparkle_" + sFrame), 238, 232, 30, 30, null);
        g.drawImage(gp.assets.getImage("projectile/mecha_plasma_" + sFrame), 248, 188, 32, 32, null);
        g.drawImage(gp.assets.getImage("player/player_right_" + pFrame), 46, 240, 52, 52, null);

        drawShowcaseRow(g, "LÕI HỢP NHẤT 3 CHƯƠNG", 296, 132, new String[][]{
                {"items/calculus_heart", "Giải Tích"},
                {"items/circuit", "Linh Kiện"},
                {"items/grade_a", "Điểm A"}
        });

        drawBanner(g, 24, "ĐỒ ÁN TỐT NGHIỆP · CHIẾN GIÁP MECHA",
                new Color(18, 58, 76, 230), new Color(135, 235, 255));
    }

    private void drawChronosFinalBattleScene(Graphics2D g) {
        g.drawImage(gp.assets.getImage("maps/Yard"), 0, 0, gp.screenWidth, gp.screenHeight, null);
        g.setPaint(new GradientPaint(0, 54, new Color(24, 12, 38, 195),
                gp.screenWidth, 380, new Color(10, 6, 20, 225)));
        g.fillRect(0, 0, gp.screenWidth, gp.screenHeight);

        g.drawImage(gp.assets.getImage("gate/Gate_1"), -5, -40, 200, 630, null);

        int mFrame = (tick / 14) % 2 + 1;
        int pFrame = (tick / 10) % 4 + 1;
        g.drawImage(gp.assets.getImage("defense/mecha_idle_" + mFrame), 192, 222, 84, 84, null);
        g.drawImage(gp.assets.getImage("player/player_right_" + pFrame), 156, 272, 44, 44, null);

        int cannonFrame = (tick / 8) % 2 + 1;
        int shotX = 282 + (tick * 4) % 130;
        g.drawImage(gp.assets.getImage("projectile/mecha_cannon_" + cannonFrame), shotX, 244, 34, 34, null);

        int cx = 492;
        int cy = 212;
        int bossBob = (int) Math.round(Math.sin(tick * 0.08) * 4);
        Graphics2D rotG = (Graphics2D) g.create();
        rotG.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        rotG.rotate(tick * 0.02, cx, cy);
        rotG.drawImage(gp.assets.getImage("monster/chronos_clock_halo"), cx - 134, cy - 134, 268, 268, null);
        rotG.dispose();

        int pylonFrame = (tick / 14) % 2 + 1;
        g.drawImage(gp.assets.getImage("monster/chronos_pylon_" + pylonFrame), 356, 110, 64, 64, null);
        g.drawImage(gp.assets.getImage("monster/chronos_pylon_" + pylonFrame), 584, 118, 64, 64, null);

        int bossFrame = (tick / 14) % 2 + 1;
        g.drawImage(gp.assets.getImage("monster/chronos_shield"), cx - 96, cy - 96 + bossBob, 192, 192, null);
        g.drawImage(gp.assets.getImage("monster/chronos_boss_p2_" + bossFrame),
                cx - 84, cy - 84 + bossBob, 168, 168, null);

        int meteorFrame = (tick / 10) % 2 + 1;
        g.drawImage(gp.assets.getImage("projectile/chronos_meteor_" + meteorFrame), 392, 74 + (tick * 2) % 190, 32, 32, null);
        g.drawImage(gp.assets.getImage("projectile/chronos_meteor_" + meteorFrame), 558, 92 + (tick * 2 + 90) % 180, 32, 32, null);

        drawBanner(g, 24, "CHƯƠNG III · QUYẾT CHIẾN CHÚA TỂ 23:59",
                new Color(74, 20, 40, 230), GOLD);
    }

    private void drawTrueDawnScene(Graphics2D g) {
        g.drawImage(gp.assets.getImage("maps/Yard"), 0, 0, gp.screenWidth, gp.screenHeight, null);
        g.setPaint(new GradientPaint(0, 54, new Color(255, 230, 165, 92),
                gp.screenWidth, 380, new Color(255, 200, 130, 52)));
        g.fillRect(0, 0, gp.screenWidth, gp.screenHeight);

        g.setColor(new Color(255, 248, 210, 42));
        for (int i = 0; i < 4; i++) {
            int baseX = 140 + i * 155;
            int[] xs = {baseX, baseX + 82, baseX - 18, baseX - 100};
            int[] ys = {54, 54, 376, 376};
            g.fillPolygon(xs, ys, 4);
        }

        g.drawImage(gp.assets.getImage("gate/Gate_1"), -5, -40, 200, 630, null);
        g.drawImage(gp.assets.getImage("defense/mecha_idle_1"), 158, 238, 64, 64, null);
        int pFrame = (tick / 14) % 4 + 1;
        g.drawImage(gp.assets.getImage("player/player_right_" + pFrame), 238, 256, 48, 48, null);

        for (int i = 0; i < 24; i++) {
            int px = (i * 41 + tick) % 660;
            int py = 68 + (i * 29 + (int) Math.round(Math.sin(tick * 0.04 + i) * 12) + 280) % 280;
            int size = 2 + (i % 3);
            g.setColor(new Color(255, 240, 175, 165));
            g.fillOval(px, py, size, size);
        }

        text(g, "00:01", 560, 104, 24, true, GOLD);
        drawBanner(g, 24, "00:01 · BÌNH MINH HỌC KỲ MỚI",
                new Color(120, 78, 26, 224), new Color(255, 228, 148));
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
        String escLabel = switch (mode) {
            case OPENING -> "Vào trận ngay";
            case CUTSCENE -> "Bỏ qua cảnh";
            case EPILOGUE -> "Kết thúc";
        };
        key(g, x, base, "ESC", escLabel);

        String tag = "Chương " + chapter.number() + ": " + chapter.title() + " · " + chapter.stages().size() + " Wave";
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        int tw = g.getFontMetrics().stringWidth(tag);
        text(g, tag, gp.screenWidth - tw - 24, base, 12, true, MUTED);
    }
}
