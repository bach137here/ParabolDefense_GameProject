package ui;

import game.GamePanel;
import game.GameState;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import story.ChapterStage;
import story.StoryCampaign;
import story.StoryChapter;
import story.StorySession;
import story.StoryRegistry;

/** Kiểm thử TitleScreen, chuyển state INTRO, Pause menu và Game Over. Run with -ea -Djava.awt.headless=true. */
public final class TitleAndIntroCheck {

    private static void pressKey(GamePanel gp, int keyCode) {
        KeyEvent ev = new KeyEvent(gp, KeyEvent.KEY_PRESSED, 0, 0, keyCode, KeyEvent.CHAR_UNDEFINED);
        gp.keyH.keyPressed(ev);
        gp.update();
        gp.keyH.keyReleased(ev);
    }

    private static void click(GamePanel gp, int logicalX, int logicalY) {
        gp.setSize(gp.screenWidth, gp.screenHeight);
        MouseEvent press = new MouseEvent(gp, MouseEvent.MOUSE_PRESSED, 0, 0,
                logicalX, logicalY, 1, false, MouseEvent.BUTTON1);
        MouseEvent release = new MouseEvent(gp, MouseEvent.MOUSE_RELEASED, 0, 0,
                logicalX, logicalY, 1, false, MouseEvent.BUTTON1);
        gp.mouseH.mousePressed(press);
        gp.update();
        gp.mouseH.mouseReleased(release);
    }

    private static void renderPng(GamePanel gp, File out) throws Exception {
        gp.setSize(gp.screenWidth, gp.screenHeight);
        BufferedImage frame = new BufferedImage(gp.screenWidth, gp.screenHeight, BufferedImage.TYPE_INT_RGB);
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
        assert ch1.introScenes().size() == 5 : "Expected 5 opening scenes in chapter1.json";
        assert ch1.epilogueScenes().size() == 3 : "Expected 3 epilogue scenes in chapter1.json";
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
                case 1 -> 2;
                case 4, 11, 14 -> 3;
                case 7 -> 2;
                default -> 0;
            };
            assert st.dialogue().size() == expectedBeats
                    : "Unexpected dialogue beat count on wave " + waveNum + ": " + st.dialogue().size();
            assert st.hasIceBearBoss() == (waveNum == 4 || waveNum == 8 || waveNum == 12);
            assert st.hasBulletHellBoss() == (waveNum == 5 || waveNum == 10 || waveNum == 13);
            assert st.hasCalculusBoss() == (waveNum == 14);
        }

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
        assert story.getSceneCount() == 5;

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

        // Select second choice (sense_sadness) and confirm
        pressKey(gp, KeyEvent.VK_DOWN);
        assert story.getSelectedChoice() == 1;
        pressKey(gp, KeyEvent.VK_ENTER);
        assert gp.getStorySession().hasFlag("sense_sadness")
                : "Confirming choice must record its flag in StorySession";
        assert story.getSceneCount() == 6 : "Choice reaction should be inserted into opening sequence";

        for (int t = 0; t < 15; t++) {
            gp.update();
        }
        if (!story.isTextFullyRevealed()) {
            pressKey(gp, KeyEvent.VK_ENTER);
        }
        renderPng(gp, new File(dir, "story_choice_reaction.png"));

        // Advance past reaction and final opening scene into Wave 1
        pressKey(gp, KeyEvent.VK_ENTER); // final opening scene
        pressKey(gp, KeyEvent.VK_ENTER); // reveal
        pressKey(gp, KeyEvent.VK_ENTER); // start Wave 1

        assert gp.gameState == GameState.PLAYING : "Advancing past opening should start 14-wave gameplay";
        assert gp.waveManager.isStoryMode() && gp.waveManager.getTotalWaves() == 14;
        assert gp.getStoryOverlay().isActive() : "Wave 1 multi-beat overlay should open";
        assert gp.getStoryOverlay().getBeatCount() == 2;
        assert gp.projectiles.isEmpty();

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
        pressKey(gp, KeyEvent.VK_ENTER); // pick choice 0 (tease_back)
        assert gp.getStorySession().hasFlag("tease_back");
        pressKey(gp, KeyEvent.VK_ESCAPE);
        assert !gp.getStoryOverlay().isActive();

        // ESC during OPENING skips straight into playable 14-wave story
        gp.openTitleScreen();
        click(gp, startStory.x + 20, startStory.y + 20);
        click(gp, (int) ch1Row.getCenterX(), (int) ch1Row.getCenterY());
        assert gp.gameState == GameState.INTRO;
        pressKey(gp, KeyEvent.VK_ESCAPE);
        assert gp.gameState == GameState.PLAYING && gp.waveManager.isStoryMode()
                : "ESC should skip intro into story gameplay";

        // Epilogue flow and renders (3 scenes)
        gp.gameState = GameState.INTRO;
        story.openEpilogue(ch1, gp.getStorySession());
        assert story.getMode() == StoryIntroScreen.Mode.EPILOGUE;
        assert story.getSceneCount() == 3;
        for (int s = 0; s < story.getSceneCount(); s++) {
            for (int t = 0; t < 15; t++) {
                gp.update();
            }
            if (!story.isTextFullyRevealed()) {
                pressKey(gp, KeyEvent.VK_ENTER);
            }
            renderPng(gp, new File(dir, "story_epilogue_" + (s + 1) + ".png"));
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
        assert gp.player.equipment.quickCount(item.ItemType.BATTLE_MECHA) == 1
                : "Wave 5 Mecha cutscene choice must grant BattleMecha on quickbar";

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
        pauseAndGameOverReturnToTitle();
        System.out.println("PASS: TitleScreen, Story Chapter 1 (Intro, Stage Briefing, Epilogue), Pause & Game Over");
    }
}
