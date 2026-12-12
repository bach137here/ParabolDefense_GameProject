package ui;


import view.Viewport;
import game.GamePanel;
import game.GameState;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import story.ChapterStage;
import story.StoryBeat;
import story.StoryCampaign;
import story.StoryChapter;
import story.StoryRegistry;
import story.StorySession;

/** Kiểm thử TitleScreen, chuyển state INTRO, Pause menu và Game Over. Run with -ea -Djava.awt.headless=true. */
public final class TitleAndIntroCheck {

    private static void pressKey(GamePanel gp, int keyCode) {
        KeyEvent ev = new KeyEvent(gp, KeyEvent.KEY_PRESSED, 0, 0, keyCode, KeyEvent.CHAR_UNDEFINED);
        gp.keyH.keyPressed(ev);
        gp.update();
        gp.keyH.keyReleased(ev);
    }

    private static void click(GamePanel gp, int logicalX, int logicalY) {
        gp.setSize(Viewport.WIDTH, Viewport.HEIGHT);
        MouseEvent press = new MouseEvent(gp, MouseEvent.MOUSE_PRESSED, 0, 0,
                logicalX, logicalY, 1, false, MouseEvent.BUTTON1);
        MouseEvent release = new MouseEvent(gp, MouseEvent.MOUSE_RELEASED, 0, 0,
                logicalX, logicalY, 1, false, MouseEvent.BUTTON1);
        gp.mouseH.mousePressed(press);
        gp.update();
        gp.mouseH.mouseReleased(release);
    }

    private static void renderPng(GamePanel gp, File out) throws Exception {
        gp.setSize(Viewport.WIDTH, Viewport.HEIGHT);
        BufferedImage frame = new BufferedImage(Viewport.WIDTH, Viewport.HEIGHT, BufferedImage.TYPE_INT_RGB);
        var g = frame.createGraphics();
        gp.paintComponent(g);
        g.dispose();
        ImageIO.write(frame, "png", out);
    }

    static void titleFreezesWorldAndOpensGuide() throws Exception {
        File dir = new File("target/ui-preview");
        dir.mkdirs();

        GamePanel gp = new GamePanel();
        gp.openTitleScreen();
        assert gp.gameState == GameState.TITLE;

        for (int i = 0; i < 30; i++) {
            gp.update();
        }
        assert gp.waveManager.getMonsters().isEmpty() : "TITLE must freeze wave simulation";
        renderPng(gp, new File(dir, "title.png"));

        pressKey(gp, KeyEvent.VK_DOWN);
        assert gp.getTitleScreen().getSelectedIndex() == 1;
        pressKey(gp, KeyEvent.VK_DOWN);
        assert gp.getTitleScreen().getSelectedIndex() == 2;
        pressKey(gp, KeyEvent.VK_ENTER);
        assert gp.getTitleScreen().isGuideOpen();
        renderPng(gp, new File(dir, "title_guide.png"));

        pressKey(gp, KeyEvent.VK_ESCAPE);
        assert !gp.getTitleScreen().isGuideOpen() && gp.gameState == GameState.TITLE;

        Rectangle quickPlay = gp.getTitleScreen().getButtonBounds(1);
        click(gp, quickPlay.x + 20, quickPlay.y + 20);
        assert gp.gameState == GameState.PLAYING : "Quick play should enter PLAYING directly";
        assert !gp.waveManager.isStoryMode() && gp.waveManager.isEndlessMode()
                : "Free play should run Endless mode";
    }

    static void storyChapter1FlowAndRendering() throws Exception {
        File dir = new File("target/ui-preview");
        dir.mkdirs();

        // Registry catalog & JSON schema assertions
        var catalog = StoryRegistry.catalog();
        assert catalog.size() == 3
                && catalog.get(0).unlocked()
                && !catalog.get(1).unlocked()
                && !catalog.get(2).unlocked() : "Only chapter 1 must be unlocked by default";
        assert "chapter2".equals(StoryRegistry.nextChapterId("chapter1"));
        assert "chapter3".equals(StoryRegistry.nextChapterId("chapter2"));
        assert StoryRegistry.nextChapterId("chapter3") == null;
        assert StoryRegistry.previousChapterId("chapter1") == null;
        assert "chapter1".equals(StoryRegistry.previousChapterId("chapter2"));
        assert "chapter2".equals(StoryRegistry.previousChapterId("chapter3"));

        StoryChapter ch1 = StoryCampaign.chapter1();
        assert ch1.introScenes().size() == 4 : "Expected 4 opening scenes in chapter1.json";
        assert ch1.epilogueScenes().size() == 14 : "Expected 14 epilogue beats in chapter1.json";
        var stages = ch1.stages();
        assert stages.size() == 14 : "Story campaign must have 14 waves";
        int prevMonsterCount = 0;
        int prevSpawnInterval = Integer.MAX_VALUE;
        for (int i = 0; i < stages.size(); i++) {
            ChapterStage st = stages.get(i);
            int waveNum = i + 1;
            assert st.stageNumber() == waveNum;
            assert st.monsterCount() > prevMonsterCount : "Wave " + waveNum + " should increase normal monster count";
            assert st.spawnInterval() < prevSpawnInterval : "Wave " + waveNum + " should tighten spawn interval";
            if (waveNum == 1) assert st.monsterCount() == 8;
            if (waveNum == 14) assert st.monsterCount() >= 40;
            prevMonsterCount = st.monsterCount();
            prevSpawnInterval = st.spawnInterval();
            int expectedBeats = switch (waveNum) {
                case 2, 12 -> 1;
                case 13, 14 -> 3;
                default -> 2;
            };
            assert st.dialogue().size() == expectedBeats
                    : "Unexpected dialogue beat count on wave " + waveNum + ": " + st.dialogue().size();
            int expectedCut = switch (waveNum) {
                case 4, 7, 11 -> 3;
                case 14 -> 2;
                default -> 0;
            };
            assert st.cutscene().size() == expectedCut
                    : "Unexpected cutscene beat count on wave " + waveNum + ": " + st.cutscene().size();
            int expectedVisibleCut = switch (waveNum) {
                case 4 -> 3;
                case 7, 11, 14 -> 2;
                default -> 0;
            };
            assert StoryBeat.filterVisible(st.cutscene(), null).size() == expectedVisibleCut;
            assert st.hasIceBearBoss() == (waveNum == 4 || waveNum == 8 || waveNum == 12);
            assert st.hasBulletHellBoss() == (waveNum == 5 || waveNum == 10 || waveNum == 13);
            assert st.hasCalculusBoss() == (waveNum == 14);
        }
        assert stages.get(3).cutscene().get(2).hasChoices() : "Wave 4 cutscene beat 2 should have choices";
        assert stages.get(6).dialogue().get(1).hasChoices() : "Wave 7 dialogue beat 1 should have choices";
        assert stages.get(13).cutscene().get(1).hasChoices() : "Wave 14 cutscene beat 1 should have choices";

        StoryBeat openingChoiceBeat = ch1.introScenes().get(3);
        StorySession switchSession = new StorySession(ch1);
        switchSession.recordChoice(openingChoiceBeat, openingChoiceBeat.choices().get(0));
        assert switchSession.hasFlag("log_data");
        switchSession.recordChoice(openingChoiceBeat, openingChoiceBeat.choices().get(1));
        assert !switchSession.hasFlag("log_data") && switchSession.hasFlag("ask_origin")
                : "Re-choosing on same beat must clear sibling flag";

        assert StoryBeat.filterVisible(ch1.epilogueScenes(), null).size() == 6;
        StorySession debtSession = new StorySession(ch1);
        debtSession.recordFlag("ask_origin");
        debtSession.recordFlag("face_debt");
        debtSession.recordFlag("close_rift");
        var debtEpilogue = StoryBeat.filterVisible(ch1.epilogueScenes(), debtSession);
        assert debtEpilogue.size() == 8;
        assert debtEpilogue.stream().anyMatch(b -> "Dây Chuyền Lệch Pha & Hồ Sơ Cũ".equals(b.title()));
        assert debtEpilogue.stream().anyMatch(b -> "Hàm Sóng Sụp Đổ".equals(b.title()));

        StorySession holdSession = new StorySession(ch1);
        holdSession.recordFlag("hold_rift");
        var holdEpilogue = StoryBeat.filterVisible(ch1.epilogueScenes(), holdSession);
        assert holdEpilogue.size() == 6;
        assert holdEpilogue.stream().anyMatch(b -> "Bàn Tay Từ Tiêu Điểm".equals(b.title()));
        assert holdEpilogue.stream().anyMatch(b -> "Chạy Trước Đi, Đồ Ngốc".equals(b.title()));

        StorySession secretSession = new StorySession(ch1);
        secretSession.recordFlag("log_data");
        secretSession.recordFlag("face_debt");
        secretSession.recordFlag("hold_rift");
        var secretEpilogue = StoryBeat.filterVisible(ch1.epilogueScenes(), secretSession);
        assert secretEpilogue.size() == 8;
        assert secretEpilogue.stream().anyMatch(b -> "Tọa Độ Khóa Chặt".equals(b.title()));
        assert secretEpilogue.stream().noneMatch(b -> "Chạy Trước Đi, Đồ Ngốc".equals(b.title()));
        assert secretEpilogue.stream().noneMatch(b -> "Chưa Kịp Khóa Tần Số".equals(b.title()));

        GamePanel gp = new GamePanel();
        gp.openTitleScreen();

        Rectangle startStory = gp.getTitleScreen().getButtonBounds(0);
        click(gp, startStory.x + 20, startStory.y + 20);
        assert gp.gameState == GameState.TITLE && gp.getTitleScreen().isChapterSelectOpen()
                : "Story mode button should open Chapter Select modal";
        assert gp.getStoryProgress().isUnlocked("chapter1")
                && !gp.getStoryProgress().isUnlocked("chapter2")
                && !gp.getStoryProgress().isUnlocked("chapter3")
                : "Only Chapter 1 should be unlocked initially";

        Rectangle ch2Row = gp.getTitleScreen().getChapterOptionBounds(1);
        click(gp, ch2Row.x + 20, ch2Row.y + 20);
        assert gp.gameState == GameState.TITLE && gp.getTitleScreen().isChapterSelectOpen()
                : "Locked Chapter 2 must not launch on click";
        Rectangle ch3Row = gp.getTitleScreen().getChapterOptionBounds(2);
        click(gp, ch3Row.x + 20, ch3Row.y + 20);
        assert gp.gameState == GameState.TITLE && gp.getTitleScreen().isChapterSelectOpen()
                : "Locked Chapter 3 must not launch on click";
        gp.startStoryIntro("chapter2");
        assert gp.gameState == GameState.TITLE : "Locked Chapter 2 must not start directly";

        renderPng(gp, new File(dir, "title_chapters.png"));

        Rectangle ch1Row = gp.getTitleScreen().getChapterOptionBounds(0);
        click(gp, ch1Row.x + 20, ch1Row.y + 20);
        assert gp.gameState == GameState.INTRO && !gp.getTitleScreen().isChapterSelectOpen();
        StoryIntroScreen story = gp.getStoryIntro();
        assert story.getMode() == StoryIntroScreen.Mode.OPENING;
        assert story.getSceneIndex() == 0;
        assert story.getSceneCount() == 4;

        // First Enter while typewriter is mid-line reveals full text without skipping scene
        pressKey(gp, KeyEvent.VK_ENTER);
        assert story.isTextFullyRevealed();
        assert story.getSceneIndex() == 0;

        // Walk scenes 0 -> 1 -> (back to 0) -> 1 -> 2 -> 3 (Choice #1)
        pressKey(gp, KeyEvent.VK_ENTER); // scene 1
        assert story.getSceneIndex() == 1;
        pressKey(gp, KeyEvent.VK_LEFT);  // back to 0
        assert story.getSceneIndex() == 0 : "VK_LEFT should step back to previous scene";
        pressKey(gp, KeyEvent.VK_ENTER); // reveal 0
        pressKey(gp, KeyEvent.VK_ENTER); // scene 1
        pressKey(gp, KeyEvent.VK_ENTER); // reveal 1
        pressKey(gp, KeyEvent.VK_ENTER); // scene 2
        pressKey(gp, KeyEvent.VK_ENTER); // reveal 2
        pressKey(gp, KeyEvent.VK_ENTER); // scene 3 (has choices)
        assert story.getSceneIndex() == 3;

        for (int t = 0; t < 15; t++) {
            gp.update();
        }
        if (!story.isTextFullyRevealed()) {
            pressKey(gp, KeyEvent.VK_ENTER);
        }
        assert story.hasActiveChoices() : "Scene 3 should present interactive choices once text finishes";
        renderPng(gp, new File(dir, "story_choice_opening.png"));

        // Select second choice (ask_origin) and confirm
        pressKey(gp, KeyEvent.VK_DOWN);
        assert story.getSelectedChoice() == 1;
        pressKey(gp, KeyEvent.VK_ENTER);
        assert gp.getStorySession().hasFlag("ask_origin")
                : "Confirming choice must record its flag in StorySession";
        assert story.getSceneCount() == 5 : "Choice reaction should be inserted into opening sequence";

        for (int t = 0; t < 15; t++) {
            gp.update();
        }
        if (!story.isTextFullyRevealed()) {
            pressKey(gp, KeyEvent.VK_ENTER);
        }
        renderPng(gp, new File(dir, "story_choice_reaction.png"));

        // Advance past reaction directly into Wave 1
        pressKey(gp, KeyEvent.VK_ENTER); // start Wave 1

        assert gp.gameState == GameState.PLAYING : "Advancing past opening should start 14-wave gameplay";
        assert gp.waveManager.isStoryMode() && gp.waveManager.getTotalWaves() == 14;
        assert gp.player.inventory.count(item.ItemType.CIRCUIT) == 1
                : "ask_origin opening choice should grant Circuit at Wave 1";
        assert gp.player.inventory.count(item.ItemType.CALCULUS_HEART) == 1
                : "ask_origin opening choice should grant Calculus Heart at Wave 1";
        assert gp.getStoryOverlay().isActive() : "Wave 1 multi-beat overlay should open";
        assert gp.getStoryOverlay().getBeatCount() == 2;
        assert gp.world.projectiles().isEmpty();

        // World stays paused during Wave 1 multi-beat dialogue
        for (int t = 0; t < 20; t++) {
            gp.update();
        }
        assert gp.waveManager.getMonsters().isEmpty() : "Overlay must pause monster spawning";
        pressKey(gp, KeyEvent.VK_ENTER);
        assert gp.getStoryOverlay().isTextFullyRevealed();
        renderPng(gp, new File(dir, "story_wave1_sanbaka.png"));

        pressKey(gp, KeyEvent.VK_ENTER); // Beat 1: SINH VIÊN
        assert gp.getStoryOverlay().isActive() && gp.getStoryOverlay().getBeatIndex() == 1;
        pressKey(gp, KeyEvent.VK_ENTER);
        renderPng(gp, new File(dir, "story_wave1_player.png"));

        pressKey(gp, KeyEvent.VK_ENTER); // Close Wave 1 dialogue
        assert !gp.getStoryOverlay().isActive() : "Advancing past final beat closes overlay";
        assert gp.tutorial.isActive() && gp.tutorial.isBlockingWaveSpawn()
                : "Tutorial should hold Wave 1 spawn until basic controls or skip";
        pressKey(gp, KeyEvent.VK_G); // Skip tutorial
        assert !gp.tutorial.isActive() : "G key should skip tutorial";
        for (int t = 0; t < 130; t++) {
            gp.update();
        }
        assert !gp.waveManager.getMonsters().isEmpty() : "Wave 1 should spawn monsters after dialogue closes";

        // Preview Wave 4 Enemy portrait card and Wave 7 interactive choice overlay
        gp.getStoryOverlay().show(stages.get(3).dialogue(), gp.getStorySession());
        for (int t = 0; t < 12; t++) {
            gp.update();
        }
        pressKey(gp, KeyEvent.VK_ENTER);
        renderPng(gp, new File(dir, "story_wave4_enemy.png"));

        gp.getStoryOverlay().show(stages.get(6).dialogue(), gp.getStorySession());
        pressKey(gp, KeyEvent.VK_ENTER); // reveal beat 0
        pressKey(gp, KeyEvent.VK_ENTER); // beat 1 (Sanbaka + Choice #2)
        for (int t = 0; t < 12; t++) {
            gp.update();
        }
        if (!gp.getStoryOverlay().isTextFullyRevealed()) {
            pressKey(gp, KeyEvent.VK_ENTER);
        }
        assert gp.getStoryOverlay().hasActiveChoices();
        renderPng(gp, new File(dir, "story_wave7_choice.png"));
        pressKey(gp, KeyEvent.VK_ENTER); // pick choice 0 (face_debt)
        assert gp.getStorySession().hasFlag("face_debt");
        pressKey(gp, KeyEvent.VK_ESCAPE);
        assert !gp.getStoryOverlay().isActive();

        // ESC during OPENING skips straight into playable 14-wave story
        gp.openTitleScreen();
        click(gp, startStory.x + 20, startStory.y + 20);
        click(gp, ch1Row.x + 20, ch1Row.y + 20);
        assert gp.gameState == GameState.INTRO;
        pressKey(gp, KeyEvent.VK_ESCAPE);
        assert gp.gameState == GameState.PLAYING && gp.waveManager.isStoryMode()
                : "ESC should skip intro into story gameplay";

        // Mid-game cutscene Wave 4 (3 beats, tactical choice at beat 2)
        int gateMaxBeforeW4 = gp.gate.maxHp;
        gp.playStoryCutscene(stages.get(3).cutscene());
        assert gp.gameState == GameState.INTRO;
        assert story.getMode() == StoryIntroScreen.Mode.CUTSCENE;
        assert story.getSceneCount() == 3;
        for (int n = 0; n < 2; n++) {
            for (int t = 0; t < 15; t++) {
                gp.update();
            }
            if (!story.isTextFullyRevealed()) {
                pressKey(gp, KeyEvent.VK_ENTER);
            }
            renderPng(gp, new File(dir, "story_cutscene_w4_" + (n + 1) + ".png"));
            pressKey(gp, KeyEvent.VK_ENTER);
        }
        for (int t = 0; t < 15; t++) {
            gp.update();
        }
        if (!story.isTextFullyRevealed()) {
            pressKey(gp, KeyEvent.VK_ENTER);
        }
        assert story.hasActiveChoices() : "Wave 4 cutscene beat 2 should present tactical choices";
        renderPng(gp, new File(dir, "story_cutscene_w4_choice.png"));
        pressKey(gp, KeyEvent.VK_DOWN); // steady_shield
        pressKey(gp, KeyEvent.VK_ENTER);
        assert gp.getStorySession().hasFlag("steady_shield");
        for (int t = 0; t < 15; t++) {
            gp.update();
        }
        if (!story.isTextFullyRevealed()) {
            pressKey(gp, KeyEvent.VK_ENTER);
        }
        pressKey(gp, KeyEvent.VK_ENTER);
        assert gp.gameState == GameState.PLAYING : "Finishing Wave 4 cutscene should resume PLAYING";
        assert gp.gate.maxHp > gateMaxBeforeW4 : "steady_shield choice should reinforce ParabolGate maxHp";

        // Mid-game cutscene Wave 14 with choice (hold_rift)
        gp.playStoryCutscene(stages.get(13).cutscene());
        assert gp.gameState == GameState.INTRO && story.getMode() == StoryIntroScreen.Mode.CUTSCENE;
        pressKey(gp, KeyEvent.VK_ENTER); // reveal beat 0
        pressKey(gp, KeyEvent.VK_ENTER); // advance to scene 1 (choice)
        for (int t = 0; t < 15; t++) {
            gp.update();
        }
        if (!story.isTextFullyRevealed()) {
            pressKey(gp, KeyEvent.VK_ENTER);
        }
        assert story.hasActiveChoices();
        renderPng(gp, new File(dir, "story_cutscene_w14_choice.png"));
        pressKey(gp, KeyEvent.VK_DOWN);
        pressKey(gp, KeyEvent.VK_ENTER);
        assert gp.getStorySession().hasFlag("hold_rift");
        assert story.getSceneCount() == 3;
        for (int t = 0; t < 15; t++) {
            gp.update();
        }
        if (!story.isTextFullyRevealed()) {
            pressKey(gp, KeyEvent.VK_ENTER);
        }
        renderPng(gp, new File(dir, "story_cutscene_w14_reaction.png"));
        pressKey(gp, KeyEvent.VK_ENTER);
        assert gp.gameState == GameState.PLAYING : "Finishing Wave 14 cutscene should resume PLAYING";

        // Mid-game cutscene Wave 11 (Chronos teaser) & ESC skip
        gp.playStoryCutscene(stages.get(10).cutscene());
        assert gp.gameState == GameState.INTRO;
        for (int t = 0; t < 20; t++) {
            gp.update();
        }
        if (!story.isTextFullyRevealed()) {
            pressKey(gp, KeyEvent.VK_ENTER);
        }
        renderPng(gp, new File(dir, "story_cutscene_w11_chronos.png"));
        pressKey(gp, KeyEvent.VK_ESCAPE);
        assert gp.gameState == GameState.PLAYING : "ESC should skip mid-game cutscene back to PLAYING";

        // Epilogue flow and renders (8 scenes for hold_rift + ask_origin + face_debt branch)
        StoryBeat ch1OpeningChoice = ch1.introScenes().get(3);
        gp.getStorySession().recordChoice(ch1OpeningChoice, ch1OpeningChoice.choices().get(1));
        gp.getStorySession().recordFlag("face_debt");
        gp.gameState = GameState.INTRO;
        story.openEpilogue(ch1, gp.getStorySession());
        assert story.getMode() == StoryIntroScreen.Mode.EPILOGUE;
        assert story.getSceneCount() == 8;
        for (int s = 0; s < story.getSceneCount(); s++) {
            for (int t = 0; t < 15; t++) {
                gp.update();
            }
            if (!story.isTextFullyRevealed()) {
                pressKey(gp, KeyEvent.VK_ENTER);
            }
            renderPng(gp, new File(dir, "story_epilogue_" + (s + 1) + ".png"));
            if (s == 3) {
                renderPng(gp, new File(dir, "story_epilogue_morning.png"));
            }
            pressKey(gp, KeyEvent.VK_ENTER);
        }
        assert gp.gameState == GameState.GAME_OVER : "Finishing epilogue should enter summary screen";
    }

    static void storyChapter2FlowAndRendering() throws Exception {
        File dir = new File("target/ui-preview");
        dir.mkdirs();

        StoryChapter ch2 = StoryCampaign.chapter2();
        assert ch2.number() == 2 && ch2.stages().size() == 10 : "Chapter 2 must have 10 stages";
        int prevCount = 0;
        int prevInterval = Integer.MAX_VALUE;
        for (int i = 0; i < ch2.stages().size(); i++) {
            ChapterStage st = ch2.stages().get(i);
            assert st.stageNumber() == i + 1;
            assert st.monsterCount() > prevCount : "Ch2 wave " + (i + 1) + " should increase monsterCount";
            assert st.spawnInterval() < prevInterval : "Ch2 wave " + (i + 1) + " should decrease spawnInterval";
            prevCount = st.monsterCount();
            prevInterval = st.spawnInterval();
            assert st.hasTouhouBoss() == (st.stageNumber() == 10);
            if (st.hasCutscene()) {
                assert !st.hasDialogue()
                        : "Ch2 cutscene wave " + st.stageNumber() + " should not repeat post-cutscene overlay dialogue";
            }
        }

        GamePanel gp = new GamePanel();
        assert !gp.getStoryProgress().isUnlocked("chapter2") : "Chapter 2 starts locked";
        StorySession ch1Done = new StorySession(StoryCampaign.chapter1());
        ch1Done.recordFlag("hold_rift");
        gp.getStoryProgress().absorb(ch1Done);
        gp.getStoryProgress().markCompleted("chapter1");
        assert gp.getStoryProgress().isUnlocked("chapter2") && !gp.getStoryProgress().isUnlocked("chapter3")
                : "Completing Chapter 1 unlocks Chapter 2 only";
        gp.startStoryIntro("chapter2");
        assert gp.gameState == GameState.INTRO;
        assert gp.getStorySession().hasFlag("hold_rift") : "Chapter 2 must inherit hold_rift from progress";

        StoryIntroScreen story = gp.getStoryIntro();
        assert story.getMode() == StoryIntroScreen.Mode.OPENING;
        assert story.getSceneCount() == 5 : "Expected 5 visible opening scenes for Chapter 2";

        // Advance to scene 3 (DANMAKU_REALM + Choice #1)
        for (int s = 0; s < 3; s++) {
            pressKey(gp, KeyEvent.VK_ENTER);
            pressKey(gp, KeyEvent.VK_ENTER);
        }
        for (int t = 0; t < 20; t++) gp.update();
        if (!story.isTextFullyRevealed()) pressKey(gp, KeyEvent.VK_ENTER);
        assert story.hasActiveChoices() : "Ch2 opening scene 3 must present choices";
        renderPng(gp, new File(dir, "story_ch2_danmaku_choice.png"));
        pressKey(gp, KeyEvent.VK_ENTER); // ch2_resonance_tune
        assert gp.getStorySession().hasFlag("ch2_resonance_tune");
        assert story.getSceneCount() == 6;

        // Finish reaction + final opening scene -> Wave 1
        pressKey(gp, KeyEvent.VK_ENTER);
        pressKey(gp, KeyEvent.VK_ENTER);
        pressKey(gp, KeyEvent.VK_ENTER);
        pressKey(gp, KeyEvent.VK_ENTER);
        assert gp.gameState == GameState.PLAYING;
        assert gp.waveManager.isStoryMode() && gp.waveManager.getTotalWaves() == 10;
        assert gp.player.inventory.count(item.ItemType.CIRCUIT) >= 2
                : "ch2_resonance_tune should grant 2 Circuits";
        assert gp.player.inventory.count(item.ItemType.GRADE_A) >= 1
                : "ch2_resonance_tune should grant 1 Grade A";
        if (gp.getStoryOverlay().isActive()) {
            pressKey(gp, KeyEvent.VK_ENTER);
            pressKey(gp, KeyEvent.VK_ENTER);
            pressKey(gp, KeyEvent.VK_ENTER);
            pressKey(gp, KeyEvent.VK_ENTER);
        }

        // Wave 5 DEEP_WITCH_ARENA cutscene + choice (ch2_listen_shadow)
        gp.playStoryCutscene(ch2.stages().get(4).cutscene());
        assert gp.gameState == GameState.INTRO && story.getMode() == StoryIntroScreen.Mode.CUTSCENE;
        for (int s = 0; s < 2; s++) {
            for (int t = 0; t < 20; t++) gp.update();
            if (!story.isTextFullyRevealed()) pressKey(gp, KeyEvent.VK_ENTER);
            pressKey(gp, KeyEvent.VK_ENTER);
        }
        for (int t = 0; t < 20; t++) gp.update();
        if (!story.isTextFullyRevealed()) pressKey(gp, KeyEvent.VK_ENTER);
        assert story.hasActiveChoices();
        assert story.getChoiceBounds(0).x >= 190
                : "Choices on LEFT_PLAYER beat must not overlap the left portrait card (x=34..178)";
        renderPng(gp, new File(dir, "story_ch2_witch_cutscene.png"));
        pressKey(gp, KeyEvent.VK_ENTER); // ch2_listen_shadow
        assert gp.getStorySession().hasFlag("ch2_listen_shadow");
        pressKey(gp, KeyEvent.VK_ENTER);
        pressKey(gp, KeyEvent.VK_ENTER);
        assert gp.gameState == GameState.PLAYING;

        // Wave 10 TouhouBoss cutscene
        gp.playStoryCutscene(ch2.stages().get(9).cutscene());
        assert gp.gameState == GameState.INTRO;
        for (int t = 0; t < 20; t++) gp.update();
        if (!story.isTextFullyRevealed()) pressKey(gp, KeyEvent.VK_ENTER);
        renderPng(gp, new File(dir, "story_ch2_boss_cutscene.png"));
        pressKey(gp, KeyEvent.VK_ESCAPE);
        assert gp.gameState == GameState.PLAYING;

        // Epilogue flow (7 visible scenes for ch2_listen_shadow)
        gp.gameState = GameState.INTRO;
        story.openEpilogue(ch2, gp.getStorySession());
        assert story.getMode() == StoryIntroScreen.Mode.EPILOGUE;
        assert story.getSceneCount() == 7 : "Expected 7 visible epilogue beats in Chapter 2";
        for (int s = 0; s < story.getSceneCount(); s++) {
            for (int t = 0; t < 15; t++) gp.update();
            if (!story.isTextFullyRevealed()) pressKey(gp, KeyEvent.VK_ENTER);
            if (s == 3) renderPng(gp, new File(dir, "story_ch2_chronos_ambush.png"));
            if (s == 5) renderPng(gp, new File(dir, "story_ch2_mecha_teaser.png"));
            pressKey(gp, KeyEvent.VK_ENTER);
        }
        assert gp.gameState == GameState.GAME_OVER;

        // Victory on Chapter 2 offers "Tiếp tục Chương 3" and advances directly into Chapter 3 opening
        var completedField = gp.waveManager.getClass().getDeclaredField("completed");
        completedField.setAccessible(true);
        completedField.setBoolean(gp.waveManager, true);
        gp.getStoryProgress().absorb(gp.getStorySession());
        pressKey(gp, KeyEvent.VK_ENTER);
        assert gp.getStoryProgress().isUnlocked("chapter3") : "Victory on Ch2 must unlock Ch3";
        assert gp.gameState == GameState.INTRO : "Victory option 0 on Ch2 should launch Ch3 intro";
        assert gp.getStorySession().getChapter().number() == 3;
        assert gp.getStorySession().hasFlag("ch2_listen_shadow")
                : "Chapter 3 must inherit ch2_listen_shadow from Chapter 2";
    }

    static void storyChapter3FlowAndRendering() throws Exception {
        File dir = new File("target/ui-preview");
        dir.mkdirs();

        StoryChapter ch3 = StoryCampaign.chapter3();
        assert ch3.number() == 3 && ch3.stages().size() == 10 : "Chapter 3 must have 10 stages";
        int prevCount = 0;
        int prevInterval = Integer.MAX_VALUE;
        for (int i = 0; i < ch3.stages().size(); i++) {
            ChapterStage st = ch3.stages().get(i);
            assert st.stageNumber() == i + 1;
            assert st.monsterCount() > prevCount;
            assert st.spawnInterval() < prevInterval;
            prevCount = st.monsterCount();
            prevInterval = st.spawnInterval();
            assert st.hasCalculusBoss() == (st.stageNumber() == 7);
            assert st.hasTouhouBoss() == (st.stageNumber() == 8);
            assert st.hasChronosBoss() == (st.stageNumber() == 10);
            if (st.hasCutscene()) {
                assert !st.hasDialogue()
                        : "Ch3 cutscene wave " + st.stageNumber() + " should not repeat post-cutscene overlay dialogue";
            }
        }

        GamePanel gp = new GamePanel();
        StorySession prevProgress = new StorySession(StoryCampaign.chapter1());
        prevProgress.recordFlag("hold_rift");
        prevProgress.recordFlag("log_data");
        prevProgress.recordFlag("face_debt");
        prevProgress.recordFlag("ch2_listen_shadow");
        gp.getStoryProgress().absorb(prevProgress);
        gp.getStoryProgress().markCompleted("chapter1");
        gp.getStoryProgress().markCompleted("chapter2");
        gp.startStoryIntro("chapter3");

        StoryIntroScreen story = gp.getStoryIntro();
        assert story.getMode() == StoryIntroScreen.Mode.OPENING;
        assert story.getSceneCount() == 5;

        // Render TIME_CITADEL opening scene 1
        pressKey(gp, KeyEvent.VK_ENTER);
        pressKey(gp, KeyEvent.VK_ENTER);
        for (int t = 0; t < 20; t++) gp.update();
        if (!story.isTextFullyRevealed()) pressKey(gp, KeyEvent.VK_ENTER);
        renderPng(gp, new File(dir, "story_ch3_time_citadel.png"));

        // Skip opening straight into Chapter 3 Wave 1
        pressKey(gp, KeyEvent.VK_ESCAPE);
        assert gp.gameState == GameState.PLAYING;
        assert gp.waveManager.isStoryMode() && gp.waveManager.getTotalWaves() == 10;
        if (gp.getStoryOverlay().isActive()) {
            pressKey(gp, KeyEvent.VK_ESCAPE);
        }

        // Wave 5 MECHA_AWAKENING cutscene + choice granting BATTLE_MECHA on quickbar
        gp.playStoryCutscene(ch3.stages().get(4).cutscene());
        assert gp.gameState == GameState.INTRO && story.getMode() == StoryIntroScreen.Mode.CUTSCENE;
        for (int s = 0; s < 2; s++) {
            for (int t = 0; t < 20; t++) gp.update();
            if (!story.isTextFullyRevealed()) pressKey(gp, KeyEvent.VK_ENTER);
            if (s == 0) renderPng(gp, new File(dir, "story_ch3_mecha_awakening.png"));
            pressKey(gp, KeyEvent.VK_ENTER);
        }
        for (int t = 0; t < 20; t++) gp.update();
        if (!story.isTextFullyRevealed()) pressKey(gp, KeyEvent.VK_ENTER);
        assert story.hasActiveChoices();
        pressKey(gp, KeyEvent.VK_DOWN); // ch3_sync_mecha
        pressKey(gp, KeyEvent.VK_ENTER);
        assert gp.getStorySession().hasFlag("ch3_sync_mecha");
        pressKey(gp, KeyEvent.VK_ENTER);
        pressKey(gp, KeyEvent.VK_ENTER);
        assert gp.gameState == GameState.PLAYING;
        assert gp.player.equipment.quickCount(item.ItemType.BATTLE_MECHA) == 0
                : "Wave 5 choice must no longer grant a free BattleMecha";
        assert gp.player.inventory.count(item.ItemType.GRADE_A) >= 2
                : "ch3_sync_mecha choice must grant 2 Grade A";

        // Verify hotbar Q drop & re-pickup straight back onto 6-slot hotbar
        assert gp.player.equipment.addQuickItem(item.ItemType.SANDBAG, 2);
        int sandbagSlot = -1;
        for (int i = 0; i < item.Equipment.HOTBAR_SLOTS; i++) {
            if (gp.player.equipment.quickItem(i) == item.ItemType.SANDBAG) { sandbagSlot = i; break; }
        }
        assert sandbagSlot >= 0;
        int sandbagBefore = gp.player.equipment.quickCount(item.ItemType.SANDBAG);
        gp.player.equipment.select(sandbagSlot);
        pressKey(gp, KeyEvent.VK_Q);
        assert gp.player.equipment.quickCount(item.ItemType.SANDBAG) == sandbagBefore - 1
                : "Pressing Q must drop 1 item from active 6-slot hotbar";
        assert gp.items.getDroppedItems().stream().anyMatch(d -> d.getType() == item.ItemType.SANDBAG)
                : "Dropped hotbar item must spawn on the ground";
        // Walk away then walk back onto dropped item -> must return to hotbar
        int oldPx = gp.player.x;
        int oldPy = gp.player.y;
        gp.player.x = 640;
        gp.player.y = 320;
        gp.update();
        var drop = gp.items.getDroppedItems().stream()
                .filter(d -> d.getType() == item.ItemType.SANDBAG).findFirst().orElseThrow();
        gp.player.x = drop.x;
        gp.player.y = drop.y;
        gp.update();
        assert gp.player.equipment.quickCount(item.ItemType.SANDBAG) == sandbagBefore
                : "Picking up dropped quickbar item must return it to 6-slot hotbar";
        gp.player.x = oldPx;
        gp.player.y = oldPy;

        // Wave 10 CHRONOS_FINAL_BATTLE cutscene
        gp.playStoryCutscene(ch3.stages().get(9).cutscene());
        assert gp.gameState == GameState.INTRO && story.getSceneCount() == 3;
        for (int t = 0; t < 20; t++) gp.update();
        if (!story.isTextFullyRevealed()) pressKey(gp, KeyEvent.VK_ENTER);
        renderPng(gp, new File(dir, "story_ch3_chronos_final.png"));
        pressKey(gp, KeyEvent.VK_ESCAPE);
        assert gp.gameState == GameState.PLAYING;

        // Epilogue dynamic choice test: choose Ending A, then step back and switch to Ending B!
        gp.gameState = GameState.INTRO;
        story.openEpilogue(ch3, gp.getStorySession());
        assert story.getMode() == StoryIntroScreen.Mode.EPILOGUE;
        assert story.getSceneCount() == 5 : "Before final choice, 2 non-choice endings are hidden";

        // Advance to Beat 2 (Final Choice)
        for (int s = 0; s < 2; s++) {
            pressKey(gp, KeyEvent.VK_ENTER);
            pressKey(gp, KeyEvent.VK_ENTER);
        }
        for (int t = 0; t < 20; t++) gp.update();
        if (!story.isTextFullyRevealed()) pressKey(gp, KeyEvent.VK_ENTER);
        assert story.hasActiveChoices();
        pressKey(gp, KeyEvent.VK_ENTER); // ch3_ending_return
        assert gp.getStorySession().hasFlag("ch3_ending_return");
        assert story.getSceneCount() == 7 : "Dynamic epilogue tail must reveal Ending A + Secret + Finale";

        // Step back with VK_LEFT to Beat 2 and switch to ch3_ending_guide
        pressKey(gp, KeyEvent.VK_LEFT);
        for (int t = 0; t < 20; t++) gp.update();
        if (!story.isTextFullyRevealed()) pressKey(gp, KeyEvent.VK_ENTER);
        pressKey(gp, KeyEvent.VK_DOWN);
        pressKey(gp, KeyEvent.VK_ENTER); // ch3_ending_guide
        assert !gp.getStorySession().hasFlag("ch3_ending_return")
                && gp.getStorySession().hasFlag("ch3_ending_guide");
        assert story.getSceneCount() == 7 : "Switching final choice must replace tail with Ending B";

        // Walk through reaction -> Ending B -> Secret True Dawn -> Finale
        for (int s = 3; s < story.getSceneCount(); s++) {
            for (int t = 0; t < 15; t++) gp.update();
            if (!story.isTextFullyRevealed()) pressKey(gp, KeyEvent.VK_ENTER);
            if (s == 4) renderPng(gp, new File(dir, "story_ch3_true_dawn.png"));
            pressKey(gp, KeyEvent.VK_ENTER);
        }
        assert gp.gameState == GameState.GAME_OVER;

        // Replaying Chapter 3 must reset chapter3-own flags (keep Ch1/Ch2 flags, avoid duplicate endings)
        gp.startStoryIntro("chapter3");
        assert gp.getStorySession().hasFlag("ch2_listen_shadow")
                : "Replaying Ch3 must keep inherited Ch2 flags";
        assert !gp.getStorySession().hasFlag("ch3_ending_guide")
                && !gp.getStorySession().hasFlag("ch3_ending_return")
                && !gp.getStorySession().hasFlag("ch3_sync_mecha")
                : "Replaying Ch3 must not carry over stale Ch3 choice flags";
    }
    static void pauseAndGameOverReturnToTitle() {
        GamePanel gp = new GamePanel();
        gp.startGameplay();
        assert gp.gameState == GameState.PLAYING;

        pressKey(gp, KeyEvent.VK_ESCAPE);
        assert gp.gameState == GameState.PAUSED;

        pressKey(gp, KeyEvent.VK_ENTER);
        assert gp.gameState == GameState.PLAYING;

        pressKey(gp, KeyEvent.VK_ESCAPE);
        assert gp.gameState == GameState.PAUSED;

        pressKey(gp, KeyEvent.VK_DOWN);
        pressKey(gp, KeyEvent.VK_DOWN);
        pressKey(gp, KeyEvent.VK_DOWN);
        pressKey(gp, KeyEvent.VK_ENTER);
        assert gp.gameState == GameState.TITLE;

        gp.startGameplay();
        gp.gameState = GameState.GAME_OVER;
        pressKey(gp, KeyEvent.VK_ESCAPE);
        assert gp.gameState == GameState.TITLE;
    }

    public static void main(String[] args) throws Exception {
        titleFreezesWorldAndOpensGuide();
        storyChapter1FlowAndRendering();
        storyChapter2FlowAndRendering();
        storyChapter3FlowAndRendering();
        pauseAndGameOverReturnToTitle();
        System.out.println("PASS: TitleScreen, Story Chapters 1-3 (Select, Cutscenes, Branching Endings), Pause & Game Over");
    }
}
