package game;

import entity.Bomb;
import entity.Entity;
import entity.ParabolGate;
import entity.Player;
import entity.Projectile;
import entity.defense.Autoturret;
import entity.defense.BattleMecha;
import entity.defense.Defense;
import entity.defense.MachineGunEmplacement;
import entity.workshop_items.UpgradeBench;
import entity.monster.ChronosOverlordBoss;
import entity.monster.Monster;
import entity.monster.TouhouBoss;
import item.Equipment;
import item.EquipmentType;
import item.ItemManager;
import item.ItemType;
import story.StoryBeat;
import story.StoryCampaignProgress;
import story.StoryChapter;
import story.StoryRegistry;
import story.StorySession;
import ui.DebugSpawnWindow;
import ui.HUD;
import ui.GameMenu;
import ui.StoryDialogueOverlay;
import ui.StoryIntroScreen;
import ui.TitleScreen;
import ui.UIFont;
import wave.WaveManager;
import item.CraftingManager;
import item.weapon.Weapons;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.Window;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.concurrent.ConcurrentLinkedQueue;

import java.util.List;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Bảng điều phối vòng lặp chính của game (60 FPS):
 * cập nhật trạng thái, điều phối đặt/sửa/nâng cấp/tháo dỡ công trình và vẽ toàn cảnh theo chiều sâu Y-sorting.
 */
public class GamePanel extends JPanel implements Runnable {

    private static final long serialVersionUID = 1L;

    public final int originalTileSize = 16;
    public final int scale = 3;
    public final int tileSize = originalTileSize * scale;

    public final int screenWidth = GameMap.WIDTH;
    public final int screenHeight = GameMap.HEIGHT;

    public KeyHandler keyH = new KeyHandler();
    public MouseHandler mouseH = new MouseHandler(this);
    public Thread gameThread;
    private final GameMusic music = new GameMusic();

    public int FPS = 60;
    public boolean debugMode;
    public volatile boolean demoShowMode;
    private DebugSpawnWindow debugSpawnWindow;
    private final ConcurrentLinkedQueue<Runnable> pendingDebugActions = new ConcurrentLinkedQueue<>();
    private boolean bossTestLocked = false;

    /** Đưa thao tác từ cửa sổ Debug (EDT) vào hàng đợi để thực thi an toàn trên luồng game. */
    public void enqueueDebugAction(Runnable action) {
        if (action != null) {
            pendingDebugActions.offer(action);
        }
    }

    private void drainDebugActions() {
        Runnable action;
        while ((action = pendingDebugActions.poll()) != null) {
            action.run();
        }
    }

    private void toggleDebugMode() {
        debugMode = !debugMode;
    }

    private void toggleDemoShowMode() {
        demoShowMode = !demoShowMode;
        waveManager.setDemoShowMode(demoShowMode);
        if (demoShowMode) applyDemoLoadout();
    }

    private void applyDemoLoadout() {
        for (int slot = 0; slot < Equipment.HOTBAR_SLOTS; slot++) {
            ItemType item = player.equipment.quickItem(slot);
            int count = player.equipment.quickItemCount(slot);
            if (item == null) continue;
            if (!player.inventory.add(item, count)) {
                for (int i = 0; i < count; i++) items.spawn(item, player.x, player.y);
            }
            player.equipment.removeQuickItemAt(slot, count);
        }
        for (var weapon : Weapons.CATALOG) player.equipment.acquireMaxLevel(weapon);
        for (EquipmentType type : EquipmentType.values()) {
            int missing = type.getMaxCount() - player.equipment.count(type);
            for (int i = 0; i < missing; i++) player.equipment.add(type);
            switch (type) {
                case GATE_UPGRADE -> {
                    gate.maxHp += missing * 50;
                    gate.hp = gate.maxHp;
                }
                case HUST_ARMOR -> {
                    for (int i = 0; i < missing; i++) player.applyArmorUpgrade();
                }
                case BACKPACK -> player.inventory.setBonusSlots(player.equipment.count(type) * 2);
                default -> { }
            }
        }
    }

    private void toggleSpawnWindow() {
        if (GraphicsEnvironment.isHeadless()) return;
        SwingUtilities.invokeLater(() -> {
            if (debugSpawnWindow == null) {
                debugSpawnWindow = new DebugSpawnWindow(this);
            }
            if (debugSpawnWindow.isVisible()) {
                debugSpawnWindow.setVisible(false);
            } else {
                debugSpawnWindow.openWindow();
            }
        });
    }

    public boolean isBossTestLocked() {
        return bossTestLocked;
    }

    void enableBossTestLock() {
        this.bossTestLocked = true;
        this.stations.close();
        this.crafting.close();
        this.items.closeInventory();
        this.storyOverlay.close();
        this.cancelDefensePlacement();
        this.activeStoryChapter = null;
        this.activeStorySession = null;
        this.stateBeforePause = GameState.PLAYING;
        this.gameState = GameState.PLAYING;
    }

    public GameState gameState = GameState.PLAYING;

    // Khởi tạo các thành phần của game
    public AssetManager assets = new AssetManager();
    public final ParabolGate gate = new ParabolGate(this);
    private final GameMap courtyard = GameMap.courtyard(gate.getInteractZone());
    private final GameMap workshop = GameMap.workshop();
    private final UpgradeBench bench = new UpgradeBench(this);
    private GameState stateBeforePause = GameState.PLAYING;
    private JFrame windowedFrame;

    public GameMap activeMap() {
        return gameState == GameState.WORKSHOP
                || (gameState == GameState.PAUSED && stateBeforePause == GameState.WORKSHOP)
                ? workshop : courtyard;
    }

    public boolean isInCourtyard() {
        return activeMap() == courtyard;
    }

    GameMap workshopMap() {
        return workshop;
    }

    GameMap courtyardMap() {
        return courtyard;
    }
    public CollisionChecker cChecker = new CollisionChecker(this);

    public Player player = new Player(this, keyH);

    public final BattleSupport support = new BattleSupport(this);
    public final Ultimate ultimate = new Ultimate(this);
    public WaveManager waveManager = new WaveManager(this);
    public ItemManager items = new ItemManager(this);
    public CraftingManager crafting = new CraftingManager(this);

    public final List<Defense> defenses = new ArrayList<>();
    public final List<Bomb> bombs = new ArrayList<>();

    public List<Projectile> projectiles = new ArrayList<>();
    private final List<Entity> renderables = new ArrayList<>(64);
    private final Comparator<Entity> renderOrder = Comparator.comparingInt(entity ->
            entity == player && player.mannedMachineGun() != null
                    ? player.mannedMachineGun().getRenderBaselineY() - 1 : entity.getRenderBaselineY());

    public final BaseStations stations = new BaseStations(this);
    public final TutorialManager tutorial = new TutorialManager(this);
    private final HUD hud = new HUD(this);
    private final TitleScreen titleScreen = new TitleScreen(this);
    private final StoryIntroScreen storyIntro = new StoryIntroScreen(this);
    private final StoryDialogueOverlay storyOverlay = new StoryDialogueOverlay(this);
    private final StoryCampaignProgress storyProgress = new StoryCampaignProgress();
    private StoryChapter activeStoryChapter = null;
    private StorySession activeStorySession = null;
    private boolean storyEpilogueShown = false;
    private GameState stateBeforeCutscene = GameState.PLAYING;
    private boolean endlessMode = false;
    private int menuSelectedIndex = 0;
    private int prevMenuMouseX = -1;
    private int prevMenuMouseY = -1;
    private boolean pauseGuideOpen;

    /** Công trình đang được chọn để đặt hoặc di chuyển theo chế độ preview trên sân. */
    private ItemType pendingDefenseType = null;
    private Defense movingDefense = null;
    private int movingOriginX;
    private int movingOriginY;

    private static final int INTERACT_RADIUS = 50;
    private static final int REPAIR_HEAL_AMOUNT = 12;

    public GamePanel() {
        this.setPreferredSize(
            new Dimension(screenWidth, screenHeight)
        );

        this.setBackground(Color.BLACK);
        this.setDoubleBuffered(true);
        this.addKeyListener(keyH);
        this.addMouseListener(mouseH);
        this.addMouseMotionListener(mouseH);
        this.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                keyH.releaseAll();
                mouseH.clearAll();
            }
        });
        this.setFocusable(true);
        setFocusTraversalKeysEnabled(false);
        registerKeyboardAction(e -> toggleDisplayMode(),
                javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_F11, 0, true),
                WHEN_IN_FOCUSED_WINDOW);
    }

    // Khởi động game
    public void startGameThread() {
        if (!bossTestLocked) {
            player.setDefaultValue();
        }

        gameThread = new Thread(this);
        gameThread.start();
    }

    // Kiểm tra thế giới game có đang hoạt động không
    private boolean isWorldRunning() {
        return gameState == GameState.PLAYING
                || gameState == GameState.WORKSHOP;
    }

    // Vòng lặp chính của game (nhịp 60 FPS ổn định, ngủ đúng phần thời gian còn dư)
    @Override
    public void run() {
        long frameNanos = 1_000_000_000L / FPS;
        long nextTick = System.nanoTime() + frameNanos;

        while (gameThread != null) {
            GameState musicState;
            List<Monster> musicMonsters;
            synchronized (this) {
                update();
                musicState = gameState;
                musicMonsters = isWorldRunning() ? List.copyOf(waveManager.getMonsters()) : List.of();
            }
            music.update(musicState, musicMonsters);
            repaint();

            long remaining = nextTick - System.nanoTime();
            if (remaining > 2_000_000L) {
                try {
                    Thread.sleep((remaining - 1_000_000L) / 1_000_000L);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
            while (System.nanoTime() < nextTick) {
                Thread.onSpinWait();
            }
            nextTick += frameNanos;
            long now = System.nanoTime();
            if (now - nextTick > frameNanos * 4) {
                nextTick = now + frameNanos;
            }
        }
        music.update(GameState.GAME_OVER, List.of());
    }

    private void clearTransientInputState() {
        keyH.releaseAll();
        mouseH.clearAll();
    }

    private void resetWorldState() {
        managedDefense = null;
        player.inventory.clear();
        player.inventory.setBonusSlots(0);
        crafting.reset();
        stations.reset();
        items.closeInventory();
        player.setDefaultValue();
        player.dx = 0;
        player.dy = 0;
        player.moving = false;
        player.invincibleCounter = 0;
        player.cancelAttackCharge();
        gate.hp = gate.maxHp;
        gate.alive = true;
        projectiles.clear();
        bombs.clear();
        support.reset();
        ultimate.reset();
        movingDefense = null;
        defenses.clear();
        cancelDefensePlacement();
        waveManager = new WaveManager(this);
        if (demoShowMode) {
            waveManager.setDemoShowMode(true);
            applyDemoLoadout();
        }
        items = new ItemManager(this);
        storyOverlay.close();
        storyEpilogueShown = false;
        tutorial.reset();
        clearTransientInputState();
        stateBeforePause = GameState.PLAYING;
        menuSelectedIndex = 0;
    }

    private void restartGame() {
        if (bossTestLocked) return;
        if (activeStoryChapter != null) {
            startStoryIntro(activeStoryChapter.id());
            return;
        }
        resetWorldState();
        if (endlessMode) {
            waveManager = WaveManager.endless(this);
            player.inventory.clear();
            player.inventory.setBonusSlots(0);
            player.inventory.add(ItemType.PAPER, 3);
            player.inventory.add(ItemType.CONCRETE, 3);
            player.inventory.add(ItemType.CIRCUIT, 2);
        }
        gameState = GameState.PLAYING;
        tutorial.startIfNeeded();
    }

    /** Mở màn hình chính vào game (Title Screen). */
    public void openTitleScreen() {
        if (bossTestLocked) return;
        if (demoShowMode) {
            demoShowMode = false;
            waveManager.setDemoShowMode(false);
        }
        stations.close();
        crafting.close();
        items.closeInventory();
        storyOverlay.close();
        activeStoryChapter = null;
        activeStorySession = null;
        endlessMode = false;
        cancelDefensePlacement();
        player.cancelAttackCharge();
        clearTransientInputState();
        titleScreen.reset();
        tutorial.reset();
        stateBeforePause = GameState.PLAYING;
        menuSelectedIndex = 0;
        gameState = GameState.TITLE;
    }

    /** Bắt đầu phần dẫn chuyện cốt truyện từ Chương 1. */
    public void startStoryIntro() {
        startStoryIntro("chapter1");
    }

    /** Bắt đầu phần dẫn chuyện cho chương đã chọn nếu chương đó được mở khóa. */
    public void startStoryIntro(String chapterId) {
        if (bossTestLocked || !storyProgress.isUnlocked(chapterId)) return;
        endlessMode = false;
        resetWorldState();
        StoryChapter chapter = StoryRegistry.loadChapter(chapterId);
        activeStoryChapter = chapter;
        activeStorySession = new StorySession(chapter, storyProgress.getCarriedFlags());
        storyIntro.openOpening(chapter, activeStorySession);
        gameState = GameState.INTRO;
    }

    /** Khởi động chiến dịch cho một chương cốt truyện cụ thể. */
    public void startStoryChapter(StoryChapter chapter) {
        if (bossTestLocked) return;
        endlessMode = false;
        resetWorldState();
        activeStoryChapter = chapter;
        if (activeStorySession == null || activeStorySession.getChapter() != chapter) {
            activeStorySession = new StorySession(chapter, storyProgress.getCarriedFlags());
        }
        waveManager = new WaveManager(this, chapter);
        applyPendingStoryEffects();
        List<StoryBeat> initialDialogue = waveManager.consumePendingDialogue();
        if (!initialDialogue.isEmpty()) {
            storyOverlay.show(initialDialogue, activeStorySession);
        }
        gameState = GameState.PLAYING;
        if (chapter.number() == 1) {
            tutorial.startIfNeeded();
        }
        playStoryCutscene(waveManager.consumePendingCutscene());
    }

    /** Áp dụng hiệu ứng chiến thuật và vật phẩm từ các lựa chọn cốt truyện chưa từng kích hoạt. */
    public void applyPendingStoryEffects() {
        if (bossTestLocked || activeStoryChapter == null || activeStorySession == null) {
            return;
        }
        if (activeStorySession.tryMarkEffectApplied("log_data")) {
            waveManager.addBonusScore(150);
            giveStoryItem(ItemType.PAPER, 2);
        }
        if (activeStorySession.tryMarkEffectApplied("ask_origin")) {
            giveStoryItem(ItemType.CIRCUIT, 1);
            giveStoryItem(ItemType.CALCULUS_HEART, 1);
        }
        if (activeStorySession.tryMarkEffectApplied("overclock_core")) {
            gate.hp = Math.max(20, gate.hp - 15);
            waveManager.addBonusScore(200);
            giveStoryItem(ItemType.CIRCUIT, 1);
            giveStoryItem(ItemType.ENERGY_CAN, 1);
        }
        if (activeStorySession.tryMarkEffectApplied("steady_shield")) {
            gate.maxHp += 35;
            gate.hp = Math.min(gate.maxHp, gate.hp + 35);
            giveStoryItem(ItemType.CONCRETE, 2);
        }
        if (activeStorySession.tryMarkEffectApplied("face_debt")) {
            player.hp = player.maxHp;
            giveStoryItem(ItemType.GRADE_A, 1);
        }
        if (activeStorySession.tryMarkEffectApplied("tempted_escape")) {
            waveManager.addBonusScore(120);
            giveStoryItem(ItemType.ENERGY_CAN, 2);
        }
        if (activeStorySession.tryMarkEffectApplied("close_rift")) {
            gate.maxHp += 50;
            gate.hp = Math.min(gate.maxHp, gate.hp + 50);
            giveStoryItem(ItemType.CONCRETE, 2);
        }
        if (activeStorySession.tryMarkEffectApplied("hold_rift")) {
            gate.hp = Math.max(25, gate.hp - 20);
            player.hp = player.maxHp;
            waveManager.addBonusScore(250);
            giveStoryItem(ItemType.CIRCUIT, 2);
        }
        if (activeStorySession.tryMarkEffectApplied("ch2_resonance_tune")) {
            waveManager.addBonusScore(200);
            giveStoryItem(ItemType.CIRCUIT, 2);
            giveStoryItem(ItemType.GRADE_A, 1);
        }
        if (activeStorySession.tryMarkEffectApplied("ch2_heavy_gear")) {
            gate.maxHp += 40;
            gate.hp = Math.min(gate.maxHp, gate.hp + 40);
            giveStoryItem(ItemType.CONCRETE, 2);
            giveQuickStoryItem(ItemType.BUN_BO, 1);
        }
        if (activeStorySession.tryMarkEffectApplied("ch2_listen_shadow")) {
            player.hp = player.maxHp;
            giveStoryItem(ItemType.ENERGY_CAN, 2);
            giveStoryItem(ItemType.CALCULUS_HEART, 1);
        }
        if (activeStorySession.tryMarkEffectApplied("ch2_reject_comparison")) {
            waveManager.addBonusScore(250);
            giveStoryItem(ItemType.CIRCUIT, 2);
            giveStoryItem(ItemType.GRADE_A, 1);
        }
        if (activeStorySession.tryMarkEffectApplied("ch2_break_seal")) {
            gate.hp = Math.max(25, gate.hp - 15);
            player.hp = player.maxHp;
            waveManager.addBonusScore(300);
            giveStoryItem(ItemType.CALCULUS_HEART, 2);
        }
        if (activeStorySession.tryMarkEffectApplied("ch2_stabilize_anchor")) {
            gate.maxHp += 50;
            gate.hp = Math.min(gate.maxHp, gate.hp + 50);
            giveStoryItem(ItemType.CONCRETE, 3);
            giveStoryItem(ItemType.CIRCUIT, 1);
        }
        if (activeStorySession.tryMarkEffectApplied("ch3_rush_pylons")) {
            waveManager.addBonusScore(250);
            giveStoryItem(ItemType.CIRCUIT, 2);
            giveStoryItem(ItemType.ENERGY_CAN, 2);
        }
        if (activeStorySession.tryMarkEffectApplied("ch3_fortify_gate")) {
            gate.maxHp += 60;
            gate.hp = Math.min(gate.maxHp, gate.hp + 60);
            giveStoryItem(ItemType.CONCRETE, 3);
            giveStoryItem(ItemType.PAPER, 2);
        }
        if (activeStorySession.tryMarkEffectApplied("ch3_overload_mecha")) {
            waveManager.addBonusScore(350);
            giveStoryItem(ItemType.CALCULUS_HEART, 2);
            gate.hp = Math.max(30, gate.hp - 20);
        }
        if (activeStorySession.tryMarkEffectApplied("ch3_sync_mecha")) {
            player.hp = player.maxHp;
            gate.maxHp += 40;
            gate.hp = Math.min(gate.maxHp, gate.hp + 40);
            giveStoryItem(ItemType.GRADE_A, 2);
        }
    }

    private void giveQuickStoryItem(ItemType type, int amount) {
        int dropX = Math.clamp(player.x + 24, 180, screenWidth - 64);
        int dropY = Math.clamp(player.y, 180, 350);
        for (int i = 0; i < amount; i++) {
            if (!player.equipment.addQuickItem(type, 1)) {
                items.spawnPersistent(type, dropX, dropY);
            }
        }
    }

    private void giveStoryItem(ItemType type, int amount) {
        int dropX = Math.clamp(player.x + 24, 180, screenWidth - 64);
        int dropY = Math.clamp(player.y, 180, 350);
        for (int i = 0; i < amount; i++) {
            if (!player.inventory.add(type, 1)) {
                items.spawnPersistent(type, dropX, dropY);
            }
        }
    }

    /** Phát chuỗi cutscene toàn màn hình giữa trận rồi quay lại trạng thái trước đó. */
    public void playStoryCutscene(List<StoryBeat> beats) {
        if (bossTestLocked || activeStoryChapter == null) {
            return;
        }
        List<StoryBeat> visible = StoryBeat.filterVisible(beats, activeStorySession);
        if (visible.isEmpty()) {
            return;
        }
        closeActiveGameplayModals();
        clearTransientInputState();
        player.cancelAttackCharge();
        stateBeforeCutscene = (gameState == GameState.WORKSHOP) ? GameState.WORKSHOP : GameState.PLAYING;
        storyIntro.openCutscene(activeStoryChapter, activeStorySession, visible);
        gameState = GameState.INTRO;
    }

    private void closeActiveGameplayModals() {
        stations.close();
        crafting.close();
        items.closeInventory();
        cancelDefensePlacement();
        managedDefense = null;
    }

    /** Kết thúc cutscene giữa trận và quay lại PLAYING hoặc WORKSHOP. */
    public void finishStoryCutscene() {
        clearTransientInputState();
        applyPendingStoryEffects();
        gameState = stateBeforeCutscene;
        SoundEffect.play("wave_start");
    }

    /** Chuyển từ phần kết cốt truyện sang màn hình tổng kết chương. */
    public void finishStoryEpilogue() {
        if (bossTestLocked) return;
        if (activeStoryChapter != null) {
            storyProgress.absorb(activeStorySession);
            storyProgress.markCompleted(activeStoryChapter.id());
        }
        clearTransientInputState();
        gameState = GameState.GAME_OVER;
    }

    public void endBattle(boolean victory) {
        if (gameState == GameState.GAME_OVER) return;
        gameState = GameState.GAME_OVER;
        SoundEffect.play(victory ? "victory" : "game_over");
    }

    /** Khởi động lại toàn bộ thế giới và vào thẳng chế độ Vô tận (Endless). */
    public void startGameplay() {
        if (bossTestLocked) return;
        endlessMode = true;
        activeStoryChapter = null;
        activeStorySession = null;
        restartGame();
    }

    /** Thoát game an toàn khi người chơi chọn Thoát trên Title Screen. */
    public void exitGame() {
        if (bossTestLocked) return;
        Window owner = SwingUtilities.getWindowAncestor(this);
        if (owner != null) {
            owner.dispose();
        }
        if (!GraphicsEnvironment.isHeadless()) {
            System.exit(0);
        }
    }

    public TitleScreen getTitleScreen() {
        return titleScreen;
    }

    public float getAudioVolume() {
        return SoundEffect.getVolume();
    }

    public void setAudioVolume(float volume) {
        SoundEffect.setVolume(volume);
        music.setVolume(SoundEffect.getVolume());
    }

    public StoryIntroScreen getStoryIntro() {
        return storyIntro;
    }

    public StoryDialogueOverlay getStoryOverlay() {
        return storyOverlay;
    }

    public StorySession getStorySession() {
        return activeStorySession;
    }

    /** Khóa lối vào Xưởng trong Đợt 1 cho đến khi dọn sạch đợt quái đầu tiên. */
    public boolean isWorkshopEntryLocked() {
        return !waveManager.isSandboxMode()
                && waveManager.getWaveNumber() == 1
                && !waveManager.isCurrentWaveCleared();
    }

    public StoryCampaignProgress getStoryProgress() {
        return storyProgress;
    }

    private void enterWorkshop() {
        if (bossTestLocked || isWorkshopEntryLocked()) return;
        if (waveManager.getWaveNumber() == 1 && waveManager.isCurrentWaveCleared()) {
            tutorial.ensureStarterPistolUpgradeReady();
        }
        player.clearWeaponActions();
        cancelDefensePlacement();
        gameState = GameState.WORKSHOP;
        SoundEffect.play("interact");
        player.x = 858 - player.solidArea.x;
        player.y = 303 - player.solidArea.height / 2 - player.solidArea.y;
    }

    private void leaveWorkshop() {
        player.clearWeaponActions();
        gameState = GameState.PLAYING;
        SoundEffect.play("interact");
        Rectangle opening = gate.getInteractZone();
        player.x = opening.x + player.solidArea.width - player.solidArea.x;
        player.y = opening.y + (opening.height - player.solidArea.height) / 2 - player.solidArea.y;
        tutorial.onReturnedToCourtyard();
    }

    private void toggleDisplayMode() {
        if (bossTestLocked) return;
        // Pause menu is updated by the game loop, while Swing components must
        // only be reparented/disposed on the Event Dispatch Thread.
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::toggleDisplayMode);
            return;
        }
        if (!(SwingUtilities.getWindowAncestor(this) instanceof JFrame frame)) return;
        if (windowedFrame == null) {
            var display = frame.getGraphicsConfiguration();
            JFrame fullscreen = new JFrame(frame.getTitle(), display);
            fullscreen.setDefaultCloseOperation(frame.getDefaultCloseOperation());
            fullscreen.setUndecorated(true);
            fullscreen.setBounds(display.getBounds());
            windowedFrame = frame;
            fullscreen.add(this);
            fullscreen.setVisible(true);
            frame.setVisible(false);
        } else {
            windowedFrame.add(this);
            windowedFrame.setVisible(true);
            windowedFrame.validate();
            frame.dispose();
            windowedFrame = null;
        }
        clearTransientInputState();
        requestFocusInWindow();
    }

    // Cập nhật trạng thái game
    public synchronized void update() {
        drainDebugActions();
        if (keyH.debugPressed && gameState != GameState.TITLE && gameState != GameState.INTRO) {
            toggleDebugMode();
            keyH.debugPressed = false;
        }
        if (keyH.spawnWindowPressed && gameState != GameState.TITLE && gameState != GameState.INTRO) {
            toggleSpawnWindow();
            keyH.spawnWindowPressed = false;
        }
        if (keyH.demoShowPressed) {
            if (!bossTestLocked && (gameState == GameState.PLAYING || gameState == GameState.WORKSHOP)) {
                toggleDemoShowMode();
            }
            keyH.demoShowPressed = false;
        }
        if (keyH.demoSpawnPausePressed) {
            if (demoShowMode && (gameState == GameState.PLAYING || gameState == GameState.WORKSHOP)) {
                waveManager.toggleDemoSpawnsPaused();
            }
            keyH.demoSpawnPausePressed = false;
        }
        if (bossTestLocked) {
            gameState = GameState.PLAYING;
            stations.close();
            crafting.close();
            items.closeInventory();
            storyOverlay.close();
            cancelDefensePlacement();
            player.alive = true;
            player.hp = player.maxHp;
            gate.alive = true;
            gate.hp = gate.maxHp;
        }
        if (gameState == GameState.TITLE) {
            titleScreen.update();
            keyH.resetOneShotKeys();
            mouseH.resetOneShotClicks();
            return;
        }
        if (gameState == GameState.INTRO) {
            storyIntro.update();
            keyH.resetOneShotKeys();
            mouseH.resetOneShotClicks();
            return;
        }
        if (isWorldRunning() && storyOverlay.isActive()) {
            storyOverlay.update();
            keyH.resetOneShotKeys();
            mouseH.resetOneShotClicks();
            return;
        }

        if (managedDefense != null) {
            updateDefenseMenu();
            keyH.resetOneShotKeys();
            mouseH.resetOneShotClicks();
            return;
        }
        if (gameState == GameState.PAUSED && pauseGuideOpen) {
            boolean clickedOutside = mouseH.leftClicked
                    && (GameMenu.guideCloseButton(screenWidth, screenHeight).contains(mouseH.mouseX, mouseH.mouseY)
                    || !GameMenu.guidePanel(screenWidth, screenHeight).contains(mouseH.mouseX, mouseH.mouseY));
            if (keyH.escapePressed || keyH.restartPressed || keyH.attackTapped || keyH.interactPressed || clickedOutside) {
                pauseGuideOpen = false;
                SoundEffect.play("ui_click");
            }
            keyH.resetOneShotKeys();
            mouseH.resetOneShotClicks();
            return;
        }
        if (gameState == GameState.PAUSED && titleScreen.isOptionsOpen()) {
            titleScreen.updateOptions();
            keyH.resetOneShotKeys();
            mouseH.resetOneShotClicks();
            return;
        }
        if (keyH.escapePressed && (items.isInventoryOpen() || crafting.isOpen() || stations.isOpen() || isPlacingDefense())) {
            if (items.isInventoryOpen()) items.closeInventory();
            else if (crafting.isOpen()) crafting.close();
            else if (stations.isOpen()) stations.close();
            else cancelDefensePlacement();
            SoundEffect.play("ui_click");
            keyH.resetOneShotKeys();
            mouseH.resetOneShotClicks();
            return;
        }
        if (keyH.inventoryPressed && isWorldRunning() && !bossTestLocked
                && !stations.isOpen() && !crafting.isOpen() && !isPlacingDefense()
                && player.pilotedMecha() == null && player.mannedMachineGun() == null) {
            items.toggleInventory();
            if (items.isInventoryOpen()) tutorial.onInventoryOpened();
            SoundEffect.play("ui_click");
            keyH.resetOneShotKeys();
            mouseH.resetOneShotClicks();
            return;
        }
        if (keyH.escapePressed && !bossTestLocked) {
            if (gameState == GameState.PAUSED) {
                gameState = stateBeforePause;
                menuSelectedIndex = 0;
            } else if (isWorldRunning()) {
                stateBeforePause = gameState;
                menuSelectedIndex = 0;
                stations.close();
                crafting.close();
                items.closeInventory();
                cancelDefensePlacement();
                player.cancelAttackCharge();
                keyH.clearDirections();
                keyH.shootPressed = false;
                mouseH.clearAll();
                gameState = GameState.PAUSED;
            } else if (gameState == GameState.GAME_OVER) {
                openTitleScreen();
            }
            keyH.resetOneShotKeys();
            mouseH.resetOneShotClicks();
            return;
        }
        if (gameState == GameState.PAUSED || gameState == GameState.GAME_OVER) {
            updateGameMenu();
            keyH.resetOneShotKeys();
            mouseH.resetOneShotClicks();
            return;
        }
        if (player.pilotedMecha() != null && keyH.interactPressed) {
            player.pilotedMecha().dismount();
            keyH.interactPressed = false;
        }
        if (player.mannedMachineGun() != null && keyH.interactPressed) {
            player.leaveMachineGun();
            keyH.interactPressed = false;
        }
        boolean menuWasOpen = stations.isOpen() || crafting.isOpen() || items.isInventoryOpen();
        boolean dismissedMenu = menuWasOpen && keyH.anyKeyPressed && !menuConsumesKey();
        if (dismissedMenu) {
            if (stations.isOpen()) stations.close();
            else if (crafting.isOpen()) crafting.close();
            else items.closeInventory();
        }
        if (!dismissedMenu && gameState == GameState.WORKSHOP) stations.handleInput();
        if (isWorldRunning() && keyH.dropPressed && !menuWasOpen
                && player.pilotedMecha() == null && player.mannedMachineGun() == null
                && !player.equipment.selectionLocked()) {
            items.dropActiveHotbarItem();
            keyH.dropPressed = false;
        }
        if (isWorldRunning() && keyH.attackTapped && !menuWasOpen && !isPlacingDefense()
                && player.pilotedMecha() == null && player.mannedMachineGun() == null) {
            if (player.equipment.quickItem(player.equipment.activeSlot()) != null) {
                useSelectedQuickbarItem();
                keyH.attackTapped = false;
            } else if (isInCourtyard() && player.equipment.selectedWeapon() == Weapons.MACHINE) {
                startDefensePlacement(ItemType.MACHINE_GUN);
                keyH.attackTapped = false;
            }
        }
        if (isWorldRunning() && keyH.interactPressed && !menuWasOpen && !isPlacingDefense()) {
            BattleMecha nearbyMecha = isInCourtyard() ? findNearbyMecha() : null;
            MachineGunEmplacement nearbyGun = isInCourtyard() ? findNearbyMachineGun() : null;
            if (nearbyMecha != null && player.pilotedMecha() == null && player.mannedMachineGun() == null) {
                if (!ultimate.active(Weapons.SABRE)) {
                    nearbyMecha.mount(player);
                }
            } else if (nearbyGun != null
                    && player.mannedMachineGun() == null && player.pilotedMecha() == null) {
                if (bossTestLocked) {
                    if (!ultimate.active(Weapons.SABRE)) {
                        player.mountMachineGun(nearbyGun);
                    }
                } else if (!defenseOptions(nearbyGun).isEmpty()) {
                    managedDefense = nearbyGun;
                    confirmRemoval = false;
                    defenseIndex = 0;
                    keyH.resetOneShotKeys();
                    mouseH.resetOneShotClicks();
                    return;
                }
            } else if (!bossTestLocked && gameState == GameState.WORKSHOP && bench.nearPlayer()) {
                crafting.open();
            } else if (!bossTestLocked && player.pilotedMecha() == null) {
                Defense target = isInCourtyard() ? findNearestInteractableDefense() : null;
                if (target != null && !defenseOptions(target).isEmpty()) {
                    managedDefense = target;
                    confirmRemoval = false;
                    defenseIndex = 0;
                    keyH.resetOneShotKeys();
                    mouseH.resetOneShotClicks();
                    return;
                }
                useSelectedQuickbarItem();
            }
            keyH.interactPressed = false;
        }
        if (keyH.dismantlePressed && isPlacingDefense()) cancelDefensePlacement();
        if (gameState == GameState.PLAYING && isInCourtyard() && !menuWasOpen && !waveManager.isStoryMode()) {
            handleDemoSummonHotkeys();
        }

        if (isWorldRunning()) {

            // Cập nhật người chơi và kiểm tra chuyển khu vực (Sân <-> Xưởng)
            GameMap map = activeMap();
            Rectangle startingHitbox = new Rectangle(player.solidArea);
            startingHitbox.translate(player.x, player.y);
            boolean inMenu = menuWasOpen || stations.isOpen() || crafting.isOpen() || items.isInventoryOpen();
            ultimate.update(!inMenu && isInCourtyard() && !isPlacingDefense() && controlledMecha() == null);
            player.update(inMenu);
            int horizontalStep = (int) Math.round(player.dx * player.speed);
            if (!inMenu && !bossTestLocked && player.pilotedMecha() == null) {
                int workshopEntryBarrierX = Math.max(gate.getInteractZone().x + 6, 102) - player.solidArea.x;
                if (map == courtyard && isWorkshopEntryLocked()
                        && (map.reachesExit(startingHitbox, horizontalStep) || player.x < workshopEntryBarrierX)) {
                    tutorial.notifyWorkshopEntryBlocked();
                    player.x = Math.max(player.x, workshopEntryBarrierX);
                    player.collisionOn = false;
                } else if (map.reachesExit(startingHitbox, horizontalStep)) {
                    if (map == courtyard) {
                        enterWorkshop();
                    } else if (tutorial.isWorkshopExitLocked()) {
                        tutorial.notifyExitBlocked();
                        player.x = Math.min(player.x, 860 - player.solidArea.x);
                    } else {
                        leaveWorkshop();
                    }
                    player.collisionOn = false;
                }
            }

            // Cập nhật cổng
            gate.update();
            stations.updateFood();

            // Kích hoạt Dash đầu frame trước khi quái / đạn cập nhật va chạm
            BattleMecha activeMecha = controlledMecha();
            if (activeMecha != null) {
                activeMecha.tryConsumeEarlyDash();
            }

            // Cập nhật hệ thống quái, vật phẩm và túi đồ
            boolean inventoryWasOpen = items.isInventoryOpen();
            waveManager.update();
            List<StoryBeat> pendingCutscene = waveManager.consumePendingCutscene();
            if (!pendingCutscene.isEmpty()) {
                playStoryCutscene(pendingCutscene);
                if (gameState == GameState.INTRO) {
                    return;
                }
            }
            List<StoryBeat> visibleDialogue = StoryBeat.filterVisible(
                    waveManager.consumePendingDialogue(), activeStorySession);
            if (!visibleDialogue.isEmpty()) {
                closeActiveGameplayModals();
                clearTransientInputState();
                player.cancelAttackCharge();
                storyOverlay.show(visibleDialogue, activeStorySession);
            }
            items.update();
            if (gameState == GameState.WORKSHOP) crafting.update();

            // Cập nhật các công trình phòng thủ và xử lý đặt/sửa/nâng cấp
            updateDefenses();
            updateBombs();
            support.update();
            if (!bossTestLocked && isInCourtyard() && !items.isInventoryOpen() && !inventoryWasOpen && !crafting.isOpen()) {
                handlePlacementInput();

            }

            // Cập nhật đạn và kiểm tra va chạm
            updateProjectiles();
            tutorial.update();
            ultimate.finishFrame();

            // Kiểm tra điều kiện kết thúc
            if (!bossTestLocked && (!gate.alive || !player.alive || waveManager.isCompleted())) {
                cancelDefensePlacement();
                boolean victory = waveManager.isCompleted() && gate.alive && player.alive;
                if (activeStoryChapter != null && victory && !storyEpilogueShown) {
                    storyEpilogueShown = true;
                    SoundEffect.play("victory");
                    storyProgress.absorb(activeStorySession);
                    storyProgress.markCompleted(activeStoryChapter.id());
                    clearTransientInputState();
                    storyIntro.openEpilogue(activeStoryChapter, activeStorySession);
                    gameState = GameState.INTRO;
                } else {
                    endBattle(victory);
                }
            }
        }

        keyH.resetOneShotKeys();
        mouseH.resetOneShotClicks();
    }

    private void updateGameMenu() {
        int optionCount = gameState == GameState.GAME_OVER ? GameMenu.RESULT_COUNT : GameMenu.PAUSE_COUNT;
        if (keyH.navUpPressed) {
            menuSelectedIndex = Math.floorMod(menuSelectedIndex - 1, optionCount);
            SoundEffect.play("ui_click");
        } else if (keyH.navDownPressed) {
            menuSelectedIndex = Math.floorMod(menuSelectedIndex + 1, optionCount);
            SoundEffect.play("ui_click");
        }

        int mx = (int) Math.round(mouseH.mouseX);
        int my = (int) Math.round(mouseH.mouseY);
        boolean movedMouse = prevMenuMouseX >= 0 && (mx != prevMenuMouseX || my != prevMenuMouseY);
        prevMenuMouseX = mx;
        prevMenuMouseY = my;

        boolean isResult = gameState == GameState.GAME_OVER;
        for (int i = 0; i < optionCount; i++) {
            if (GameMenu.row(screenWidth, screenHeight, i, isResult).contains(mx, my)) {
                if (mouseH.leftClicked) {
                    menuSelectedIndex = i;
                    activateMenuOption();
                    return;
                }
                if (movedMouse) {
                    menuSelectedIndex = i;
                }
            }
        }

        if (keyH.restartPressed || keyH.interactPressed || keyH.attackTapped) {
            activateMenuOption();
        }
    }

    private void activateMenuOption() {
        SoundEffect.play("ui_click");
        switch (menuSelectedIndex) {
            case 0 -> {
                if (gameState == GameState.GAME_OVER) {
                    boolean victory = waveManager.isCompleted() && gate.alive && player.alive;
                    String nextId = (activeStoryChapter != null && victory)
                            ? StoryRegistry.nextChapterId(activeStoryChapter.id()) : null;
                    if (nextId != null) {
                        storyProgress.absorb(activeStorySession);
                        storyProgress.markCompleted(activeStoryChapter.id());
                        startStoryIntro(nextId);
                    } else {
                        restartGame();
                    }
                } else {
                    gameState = stateBeforePause;
                }
            }
            case 1 -> {
                if (gameState == GameState.GAME_OVER) openTitleScreen();
                else pauseGuideOpen = true;
            }
            case 2 -> titleScreen.openOptions();
            case 3 -> openTitleScreen();
            default -> { }
        }
    }

    // Quản lý đạn và va chạm với quái/công trình/cổng
    private void updateProjectiles() {
        for (int i = 0; i < projectiles.size(); i++) {
            projectiles.get(i).update();
        }
        projectiles.removeIf(p -> !p.alive);
    }

    private void updateBombs() {
        for (int i = 0; i < bombs.size(); i++) {
            bombs.get(i).update();
        }
        bombs.removeIf(bomb -> !bomb.alive);
    }

    private boolean menuConsumesKey() {
        if (stations.isOpen()) {
            return keyH.interactPressed || keyH.slotPressed >= 0 || keyH.navLeftPressed
                    || keyH.navRightPressed;
        }
        if (crafting.isOpen()) return keyH.interactPressed || keyH.navUpPressed || keyH.navDownPressed;
        if (items.isInventoryOpen()) return true;
        return false;
    }

    private MachineGunEmplacement findNearbyMachineGun() {
        MachineGunEmplacement nearest = null;
        double nearestDistance = 82;
        for (Defense defense : defenses) {
            if (!(defense instanceof MachineGunEmplacement gun) || !gun.alive) continue;
            double distance = Math.hypot(gun.getCenterX() - player.getCenterX(),
                    gun.getCenterY() - player.getCenterY());
            if (distance <= nearestDistance) {
                nearest = gun;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    public MachineGunEmplacement controlledMachineGun() {
        if (!isInCourtyard() || player == null || !player.alive) return null;
        MachineGunEmplacement gun = player.mannedMachineGun();
        if (gun == null) return null;
        if (!gun.alive || !defenses.contains(gun)) {
            player.leaveMachineGun();
            return null;
        }
        return gun;
    }

    private BattleMecha findNearbyMecha() {
        BattleMecha nearest = null;
        double nearestDistance = 92;
        for (Defense defense : defenses) {
            if (!(defense instanceof BattleMecha mecha) || !mecha.alive || mecha.isPiloted()) continue;
            double distance = Math.hypot(mecha.getCenterX() - player.getCenterX(),
                    mecha.getCenterY() - player.getCenterY());
            if (distance <= nearestDistance) {
                nearest = mecha;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    public BattleMecha controlledMecha() {
        if (!isInCourtyard() || player == null || !player.alive) return null;
        BattleMecha mecha = player.pilotedMecha();
        if (mecha == null) return null;
        if (!mecha.alive || !mecha.isPiloted() || !defenses.contains(mecha)) {
            player.leaveMecha();
            return null;
        }
        return mecha;
    }

    private void handleDemoSummonHotkeys() {
        if (keyH.demoMechaPressed) {
            summonBattleMecha();
        }
        if (keyH.demoTouhouPressed) {
            waveManager.disableNormalSpawns();
            waveManager.spawnMinion(new TouhouBoss(this, screenWidth + 48, 210, true));
        }
        if (keyH.demoChronosPressed) {
            waveManager.disableNormalSpawns();
            waveManager.spawnMinion(new ChronosOverlordBoss(this, screenWidth + 48, 195));
        }
    }

    private void summonBattleMecha() {
        int[] front = computePreviewTileOrigin();
        int baseX = (int) Math.floor(player.getCenterX() / tileSize) * tileSize;
        int baseY = (int) Math.floor(player.getCenterY() / tileSize) * tileSize;
        int[][] candidates = {
                front,
                {baseX + tileSize, baseY},
                {baseX - tileSize, baseY},
                {baseX, baseY + tileSize},
                {baseX, baseY - tileSize},
                {baseX + tileSize, baseY + tileSize},
                {baseX + tileSize, baseY - tileSize},
                {baseX - tileSize, baseY + tileSize},
                {baseX - tileSize, baseY - tileSize},
                {baseX, baseY},
                {320, 240}
        };
        for (int[] pos : candidates) {
            BattleMecha mecha = new BattleMecha(this, pos[0], pos[1]);
            if (placeDefense(mecha)) {
                return;
            }
        }
        defenses.add(new BattleMecha(this, 320, 240));
        SoundEffect.play("place");
    }

    public boolean placeMine() {
        if (!isInCourtyard()) return false;
        Bomb mine = new Bomb(this, player.x, player.y);
        if (!courtyard.contains(mine.getHitbox())) return false;
        boolean consumed = player.equipment.removeQuickItem(ItemType.BOMB, 1)
                || player.inventory.remove(ItemType.BOMB, 1);
        if (!consumed) return false;
        bombs.add(mine);
        SoundEffect.play("place");
        return true;
    }

    public boolean useMedicalKit() {
        if (!player.alive || player.hp >= player.maxHp) return false;
        boolean consumed = player.equipment.removeQuickItem(ItemType.MEDICAL_KIT, 1)
                || player.inventory.remove(ItemType.MEDICAL_KIT, 1);
        if (!consumed) return false;
        player.hp = player.maxHp;
        SoundEffect.play("heal");
        return true;
    }

    private boolean useSelectedQuickbarItem() {
        ItemType item = player.equipment.quickItem(player.equipment.activeSlot());
        if (item == null || item == ItemType.BUN_BO) return false;
        if (item.isDefense()) {
            startDefensePlacement(item);
            return isPlacingDefense();
        }
        if (item == ItemType.BOMB) return placeMine();
        if (item == ItemType.MEDICAL_KIT) return useMedicalKit();
        EquipmentType type = item.equipmentType();
        if (type == null || player.equipment.isMaxed(type)
                || !player.equipment.removeQuickItem(item, 1)) return false;
        player.equipment.add(type);
        if (type == EquipmentType.BACKPACK) {
            player.inventory.setBonusSlots(player.equipment.count(type) * 2);
        } else if (type == EquipmentType.GATE_UPGRADE) {
            gate.maxHp += 50;
            gate.hp = Math.min(gate.maxHp, gate.hp + 50);
        } else if (type == EquipmentType.HUST_ARMOR) {
            player.applyArmorUpgrade();
        } else if (type == EquipmentType.AUTO_CARD) {
            int machineLevel = player.equipment.level(Weapons.MACHINE);
            if (machineLevel > 0) syncDeployedMachineGunLevel(machineLevel);
        }
        return true;
    }

    private boolean hasDefenseToPlace(ItemType type) {
        if (type == null || !type.isDefense()) return false;
        if (type == ItemType.MACHINE_GUN) {
            if (hasDeployedMachineGun()) return false;
            return (player.equipment.level(Weapons.MACHINE) > 0
                    && player.equipment.selectedWeapon() == Weapons.MACHINE)
                    || player.equipment.quickCount(type) > 0
                    || player.inventory.count(type) > 0;
        }
        return player.equipment.quickCount(type) > 0 || player.inventory.count(type) > 0;
    }

    /** Bắt đầu chế độ preview đặt công trình từ thanh nhanh, túi đồ hoặc súng máy đang cầm. */
    public void startDefensePlacement(ItemType type) {
        if (bossTestLocked) return;
        if (isInCourtyard() && hasDefenseToPlace(type)) {
            cancelDefensePlacement();
            this.pendingDefenseType = type;
        }
    }

    /** Bắt đầu chế độ di chuyển một công trình đã đặt sang ô hợp lệ mới (giữ nguyên cấp độ & HP). */
    private void startDefenseRelocation(Defense target) {
        if (bossTestLocked || target == null || !target.isAlive() || !isInCourtyard()) {
            return;
        }
        cancelDefensePlacement();
        this.movingDefense = target;
        this.movingOriginX = target.x;
        this.movingOriginY = target.y;
        defenses.remove(target);
        SoundEffect.play("equip");
    }

    /** Hủy chế độ preview đặt hoặc di chuyển công trình (nếu đang di chuyển sẽ hoàn trả về vị trí cũ). */
    public void cancelDefensePlacement() {
        this.pendingDefenseType = null;
        if (this.movingDefense != null) {
            Defense restored = this.movingDefense;
            this.movingDefense = null;
            if (restored.isAlive() && !defenses.contains(restored)) {
                restored.x = movingOriginX;
                restored.y = movingOriginY;
                defenses.add(restored);
            }
        }
    }

    public boolean isPlacingDefense() {
        return (pendingDefenseType != null || movingDefense != null) && isInCourtyard();
    }

    /** Tính tọa độ ô lưới (48x48) ngay phía trước hướng nhìn của Player. */
    private int[] computePreviewTileOrigin() {
        double targetCenterX = player.getCenterX() + player.facingX * tileSize;
        double targetCenterY = player.getCenterY() + player.facingY * tileSize;
        int gridX = (int) Math.floor(targetCenterX / tileSize) * tileSize;
        int gridY = (int) Math.floor(targetCenterY / tileSize) * tileSize;
        return new int[]{gridX, gridY};
    }

    private void handlePlacementInput() {
        if (!isPlacingDefense()) {
            return;
        }
        if (movingDefense != null) {
            if (!movingDefense.isAlive()) {
                if (movingDefense instanceof MachineGunEmplacement) {
                    player.equipment.loseWeapon(Weapons.MACHINE);
                }
                movingDefense = null;
                return;
            }
            if (keyH.interactPressed || keyH.attackTapped) {
                int[] pos = computePreviewTileOrigin();
                movingDefense.x = pos[0];
                movingDefense.y = pos[1];
                if (placeDefense(movingDefense)) {
                    movingDefense = null;
                } else {
                    movingDefense.x = movingOriginX;
                    movingDefense.y = movingOriginY;
                    SoundEffect.play("ui_error");
                }
            }
            return;
        }
        if (!hasDefenseToPlace(pendingDefenseType)) {
            cancelDefensePlacement();
            return;
        }
        if (keyH.interactPressed || keyH.attackTapped) {
            int[] pos = computePreviewTileOrigin();
            Defense defense = pendingDefenseType.createDefense(this, pos[0], pos[1]);
            if (defense != null && placeDefense(defense)) {
                if (defense instanceof MachineGunEmplacement gun
                        && player.equipment.level(Weapons.MACHINE) > 0
                        && player.equipment.selectedWeapon() == Weapons.MACHINE) {
                    player.equipment.deploy(Weapons.MACHINE);
                    player.mountMachineGun(gun);
                    cancelDefensePlacement();
                } else {
                    if (!player.equipment.removeQuickItem(pendingDefenseType, 1)) {
                        player.inventory.remove(pendingDefenseType, 1);
                    }
                    if (!hasDefenseToPlace(pendingDefenseType)) {
                        cancelDefensePlacement();
                    }
                }
            }
        }
    }

    /** Kiểm tra công trình có đặt hợp lệ trên sân mà không đè cấu trúc cổng, công trình khác hay quái sống. */
    public boolean canPlaceDefense(Defense defense) {
        if (defense == null) {
            return false;
        }
        if (defense instanceof MachineGunEmplacement && defense != movingDefense && hasDeployedMachineGun()) {
            return false;
        }
        Rectangle hitbox = defense.getHitbox();

        if (!isInCourtyard() || !courtyard.contains(hitbox)) {
            return false;
        }
        if (gate.collidesWithStructure(hitbox)) {
            return false;
        }
        for (Defense existing : defenses) {
            if (cChecker.isColliding(defense, existing)) {
                return false;
            }
        }
        for (Monster monster : waveManager.getMonsters()) {
            if (monster.isAlive() && monster.getHitbox().intersects(hitbox)) {
                return false;
            }
        }
        return true;
    }

    public boolean placeDefense(Defense defense) {
        if (!canPlaceDefense(defense)) {
            return false;
        }
        defenses.add(defense);
        SoundEffect.play("place");
        return true;
    }

    public boolean hasDeployedMachineGun() {
        if (movingDefense instanceof MachineGunEmplacement movingGun && movingGun.alive) {
            return true;
        }
        for (Defense defense : defenses) {
            if (defense instanceof MachineGunEmplacement gun && gun.alive) {
                return true;
            }
        }
        return false;
    }

    public void syncDeployedMachineGunLevel(int newLevel) {
        if (movingDefense instanceof MachineGunEmplacement movingGun && movingGun.alive) {
            movingGun.syncWeaponLevel(newLevel);
        }
        for (Defense defense : defenses) {
            if (defense instanceof MachineGunEmplacement gun && gun.alive) {
                gun.syncWeaponLevel(newLevel);
            }
        }
    }

    private void updateDefenses() {
        for (int i = 0; i < defenses.size(); i++) {
            defenses.get(i).update();
        }
        boolean lostMachineGun = false;
        for (int i = 0; i < defenses.size(); i++) {
            Defense d = defenses.get(i);
            if (!d.alive && d instanceof MachineGunEmplacement) {
                lostMachineGun = true;
            }
        }
        defenses.removeIf(d -> !d.alive);
        if (lostMachineGun && !hasDeployedMachineGun()) {
            if (player.mannedMachineGun() != null && !player.mannedMachineGun().alive) {
                player.leaveMachineGun();
            }
            player.equipment.loseWeapon(Weapons.MACHINE);
        }
    }

    /** Tìm công trình phòng thủ gần người chơi nhất trong bán kính tương tác. */
    private Defense findNearestInteractableDefense() {
        Defense nearest = null;
        double nearestDist = INTERACT_RADIUS;
        double px = player.getCenterX();
        double py = player.getCenterY();

        for (Defense defense : defenses) {
            if (!defense.isAlive()) {
                continue;
            }
            double dist = Math.hypot(defense.getCenterX() - px, defense.getCenterY() - py);
            if (dist <= nearestDist) {
                nearestDist = dist;
                nearest = defense;
            }
        }
        return nearest;
    }

    private static int defenseUpgradeCost(Defense defense) {
        return defense.getLevel() >= 2 ? 3 : 2;
    }

    private enum Action { MOUNT, REPAIR, UPGRADE, MOVE, SETTINGS, DISMANTLE }
    private Defense managedDefense;
    private int defenseIndex;

    private List<Action> defenseOptions(Defense d) {
        List<Action> options = new java.util.ArrayList<>();
        if (d instanceof MachineGunEmplacement) {
            if (!ultimate.active(Weapons.SABRE)) options.add(Action.MOUNT);
            if (!bossTestLocked) options.add(Action.MOVE);
            return options;
        }
        options.add(Action.REPAIR);
        options.add(Action.UPGRADE);
        options.add(Action.MOVE);
        if (d instanceof Autoturret) options.add(Action.SETTINGS);
        options.add(Action.DISMANTLE);
        return options;
    }

    private void updateDefenseMenu() {
        Defense target = managedDefense;
        if (keyH.escapePressed || !target.isAlive() || !defenses.contains(target)) {
            managedDefense = null;
            return;
        }
        var options = defenseOptions(target);
        if (options.isEmpty()) {
            managedDefense = null;
            return;
        }
        defenseIndex = Math.clamp(defenseIndex, 0, options.size() - 1);
        if (keyH.navUpPressed || keyH.navDownPressed) {
            confirmRemoval = false;
            defenseIndex = Math.floorMod(defenseIndex + (keyH.navUpPressed ? -1 : 1), options.size());
            SoundEffect.play("ui_click");
        }
        int mx = (int) Math.round(mouseH.mouseX);
        int my = (int) Math.round(mouseH.mouseY);
        boolean movedMouse = prevMenuMouseX >= 0 && (mx != prevMenuMouseX || my != prevMenuMouseY);
        prevMenuMouseX = mx;
        prevMenuMouseY = my;

        for (int i = 0; i < options.size(); i++) {
            if (GameMenu.defenseRow(screenWidth, screenHeight, options.size(), i).contains(mx, my)) {
                if (mouseH.leftClicked) {
                    if (defenseIndex != i) confirmRemoval = false;
                    defenseIndex = i;
                    confirmDefenseOption(target, options.get(i));
                    return;
                }
                if (movedMouse) {
                    if (defenseIndex != i) confirmRemoval = false;
                    defenseIndex = i;
                }
            }
        }
        if (mouseH.leftClicked) {
            if (!GameMenu.defensePanel(screenWidth, screenHeight, options.size()).contains(mx, my)) {
                managedDefense = null;
                SoundEffect.play("ui_click");
                return;
            }
        }
        if (keyH.interactPressed || keyH.restartPressed) {
            confirmDefenseOption(target, options.get(defenseIndex));
        }
    }

    private void confirmDefenseOption(Defense target, Action action) {
        SoundEffect.play("ui_click");
        if (action == Action.DISMANTLE && !confirmRemoval) {
            confirmRemoval = true;
            return;
        }
        applyDefenseAction(target, action);
        managedDefense = null;
    }

    private boolean confirmRemoval;

    private void drawDefenseMenu(Graphics2D source) {
        var options = defenseOptions(managedDefense);
        List<String> labels = new ArrayList<>(options.size());
        for (Action action : options) {
            labels.add(switch (action) {
                case MOUNT -> "Ngồi vào súng";
                case REPAIR -> managedDefense.hp < managedDefense.maxHp
                        ? "Sửa chữa  ·  1 giấy nháp" : "Sửa chữa  ·  Đã đầy máu";
                case UPGRADE -> managedDefense.canUpgrade()
                        ? "Nâng cấp  ·  " + defenseUpgradeCost(managedDefense) + " bê tông"
                        : "Nâng cấp  ·  Cấp tối đa";
                case MOVE -> "Di chuyển";
                case SETTINGS -> "Đổi chế độ ưu tiên";
                case DISMANTLE -> confirmRemoval ? "Nhấn E lần nữa để tháo dỡ" : "Tháo dỡ";
            });
        }
        GameMenu.defenseMenu(source, screenWidth, screenHeight,
                managedDefense.getDisplayName(), managedDefense.getStatusText(), labels, defenseIndex);
    }

    private void applyDefenseAction(Defense target, Action action) {
        if (action == Action.MOUNT && target instanceof MachineGunEmplacement gun) {
            if (player.pilotedMecha() == null && player.mannedMachineGun() == null && !ultimate.active(Weapons.SABRE)) {
                player.mountMachineGun(gun);
            }
            return;
        }
        if (target instanceof MachineGunEmplacement && action != Action.MOVE) {
            return;
        }

        // Sửa chữa: tốn 1 Giấy nháp (PAPER) để hồi tối đa 12 HP (áp dụng cho mọi công trình phòng thủ)
        if (action == Action.REPAIR) {
            if (target.hp < target.maxHp && player.inventory.has(ItemType.PAPER, 1)
                    && target.repair(REPAIR_HEAL_AMOUNT) > 0) {
                player.inventory.remove(ItemType.PAPER, 1);
                SoundEffect.play("repair");
            } else {
                SoundEffect.play("ui_error");
            }
            return;
        }

        if (action == Action.UPGRADE) {
            int concreteCost = defenseUpgradeCost(target);
            if (target.canUpgrade() && player.inventory.has(ItemType.CONCRETE, concreteCost) && target.upgrade()) {
                player.inventory.remove(ItemType.CONCRETE, concreteCost);
                SoundEffect.play("craft");
            } else {
                SoundEffect.play("ui_error");
            }
            return;
        }

        // Di chuyển công trình trực tiếp sang ô mới mà vẫn giữ nguyên cấp độ và HP
        if (action == Action.MOVE) {
            startDefenseRelocation(target);
            return;
        }

        // Đổi chế độ ưu tiên mục tiêu của Autoturret
        if (action == Action.SETTINGS && target instanceof Autoturret turret) {
            turret.cycleTargetPriority();
            return;
        }

        // Tháo dỡ công trình: hoàn lại đồ nếu còn >= 50% HP, ngược lại hoàn 1 Mảnh bê tông
        if (action == Action.DISMANTLE) {
            ItemType refundItem = (target.hp * 2 >= target.maxHp)
                    ? target.getItemType()
                    : ItemType.CONCRETE;
            if (refundItem != null) {
                boolean stored = refundItem.isDefense()
                        ? player.equipment.addQuickItem(refundItem, 1)
                        : player.inventory.add(refundItem, 1);
                if (!stored) items.spawn(refundItem, target.x, target.y);
            }
            target.alive = false;
            defenses.remove(target);
            SoundEffect.play("equip");
        }
    }

    // Hiển thị màn hình kết thúc
    private void drawGameOverScreen(Graphics2D g2) {
        boolean victory = waveManager.isCompleted() && gate.alive && player.alive;
        String text;
        String scoreText;
        String restartText;
        if (activeStoryChapter != null) {
            String nextId = victory ? StoryRegistry.nextChapterId(activeStoryChapter.id()) : null;
            if (!victory) {
                text = "THẤT BẠI · CHƯƠNG " + activeStoryChapter.number();
                restartText = "Chơi lại Chương " + activeStoryChapter.number();
            } else if (nextId != null) {
                text = "HOÀN THÀNH CHƯƠNG " + activeStoryChapter.number() + "!";
                restartText = "Tiếp tục Chương " + (activeStoryChapter.number() + 1);
            } else {
                text = "HOÀN THÀNH CHIẾN DỊCH PARABOL DEFENSE!";
                restartText = "Chơi lại Chương " + activeStoryChapter.number();
            }
            scoreText = "WAVE " + waveManager.getWaveNumber() + "/" + waveManager.getTotalWaves()
                    + "  ·  HẠ " + waveManager.getMonstersDefeated() + " QUÁI"
                    + "  ·  KIẾM " + waveManager.getTotalCoinsEarned() + " XU";
        } else if (waveManager.isEndlessMode()) {
            text = "KẾT THÚC VÔ TẬN!";
            scoreText = "ĐẠT ĐỢT " + waveManager.getWaveNumber()
                    + "  ·  HẠ " + waveManager.getMonstersDefeated() + " QUÁI"
                    + "  ·  KIẾM " + waveManager.getTotalCoinsEarned() + " XU";
            restartText = "Chơi lại Endless";
        } else {
            text = victory ? "CHIẾN THẮNG!" : "THẤT BẠI!";
            scoreText = "ĐỢT " + waveManager.getWaveNumber()
                    + "  ·  HẠ " + waveManager.getMonstersDefeated() + " QUÁI"
                    + "  ·  KIẾM " + waveManager.getTotalCoinsEarned() + " XU";
            restartText = "Chơi lại";
        }
        GameMenu.result(g2, screenWidth, screenHeight, menuSelectedIndex,
                victory, text, scoreText, restartText);
    }

    // Hiển thị các vùng va chạm để kiểm tra lỗi
    private void drawDemoShowBadge(Graphics2D g2) {
        String label = waveManager.areDemoSpawnsPaused()
                ? "SHOW DEMO  ·  F3: TẮT  ·  P: TIẾP SPAWN"
                : "SHOW DEMO  ·  F3: TẮT  ·  P: DỪNG SPAWN";
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        int width = g2.getFontMetrics().stringWidth(label);
        int x = screenWidth - width - 28;
        g2.setColor(new Color(20, 32, 43, 220));
        g2.fillRoundRect(x - 10, 10, width + 20, 28, 8, 8);
        g2.setColor(new Color(126, 231, 203));
        g2.drawString(label, x, 29);
    }

    private void drawDebug(Graphics2D g2) {
        player.drawDebugHitbox(g2);

        if (isInCourtyard()) {
            gate.drawDebugHitbox(g2);

            for (Monster monster : waveManager.getMonsters()) {
                if (monster.alive) {
                    monster.drawDebugHitbox(g2);
                }
            }

            for (Defense defense : defenses) {
                if (defense.alive) {
                    defense.drawDebugHitbox(g2);
                }
            }
        }

        g2.setColor(Color.WHITE);
        g2.setFont(g2.getFont().deriveFont(20f));
        g2.drawString("HP: " + player.hp + "/" + player.maxHp, 10, 25);

        int stepX = (int) Math.round(player.dx * player.speed);
        int stepY = (int) Math.round(player.dy * player.speed);

        g2.setColor(player.collisionOn ? Color.YELLOW : Color.CYAN);
        g2.drawRect(
            player.x + stepX + player.solidArea.x,
            player.y + stepY + player.solidArea.y,
            player.solidArea.width,
            player.solidArea.height
        );

        g2.setColor(Color.CYAN);
        activeMap().drawWalkableBoundary(g2);
    }

    /** Vẽ bóng mờ preview theo lưới 48x48 khi người chơi đang chọn vị trí đặt hoặc di chuyển công trình. */
    private void drawPlacementPreview(Graphics2D g2) {
        if (!isPlacingDefense()) {
            return;
        }
        int[] pos = computePreviewTileOrigin();
        boolean relocating = movingDefense != null;
        Defense preview = relocating ? movingDefense : pendingDefenseType.createDefense(this, pos[0], pos[1]);
        if (preview == null) {
            return;
        }
        int savedX = preview.x;
        int savedY = preview.y;
        boolean valid;
        Graphics2D pG = (Graphics2D) g2.create();
        try {
            if (relocating) {
                preview.x = pos[0];
                preview.y = pos[1];
            }
            valid = canPlaceDefense(preview);

            // Vẽ tầm bắn nếu công trình là tháp bắn
            if (preview.getRange() > 0) {
                preview.drawRange(
                        pG,
                        valid ? new Color(70, 210, 120, 35) : new Color(230, 70, 70, 35),
                        valid ? new Color(70, 210, 120, 140) : new Color(230, 70, 70, 140)
                );
            }

            // Khung ô lưới xanh/đỏ
            pG.setColor(valid ? new Color(60, 220, 110, 80) : new Color(235, 65, 65, 85));
            pG.fillRect(pos[0], pos[1], tileSize, tileSize);
            pG.setColor(valid ? new Color(80, 245, 130) : new Color(255, 85, 85));
            pG.setStroke(new BasicStroke(2f));
            pG.drawRect(pos[0], pos[1], tileSize, tileSize);

            // Vẽ hình công trình bán trong suốt tại ô preview
            pG.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.7f));
            preview.draw(pG);
        } finally {
            if (relocating) {
                preview.x = savedX;
                preview.y = savedY;
            }
            pG.dispose();
        }

        // Thanh hướng dẫn đặt / di chuyển công trình
        Graphics2D hintG = (Graphics2D) g2.create();
        UIFont.enableTextAntialiasing(hintG);
        String msg = (relocating ? "Đang di chuyển: " : "Đang đặt: ") + preview.getDisplayName()
                + "  ·  [Space / E] Xác nhận   [X] Hủy"
                + (valid ? "" : "  (Vị trí không hợp lệ)");
        int msgW = UIFont.stringWidth(hintG, msg, Font.BOLD, 13);
        int bx = (screenWidth - msgW) / 2 - 14;
        int by = screenHeight - 38;
        GameMenu.tooltipBox(hintG, bx, by, msgW + 28, 28, !valid);
        hintG.setColor(valid ? new Color(249, 201, 118) : new Color(255, 158, 139));
        UIFont.draw(hintG, msg, bx + 14, by + 19, Font.BOLD, 13);
        hintG.dispose();
    }

    /** Vẽ bảng gợi ý tương tác khi đứng cạnh một công trình phòng thủ. */
    private void drawNearbyDefensePrompt(Graphics2D g2) {
        if (!isInCourtyard() || isPlacingDefense() || items.isInventoryOpen() || player.pilotedMecha() != null) {
            return;
        }
        Defense target = player.mannedMachineGun() != null
                ? player.mannedMachineGun()
                : findNearestInteractableDefense();
        if (target == null) {
            target = findNearbyMachineGun();
        }
        if (target == null) {
            return;
        }
        if (bossTestLocked && !(target instanceof BattleMecha || target instanceof MachineGunEmplacement)) {
            return;
        }

        StringBuilder actions = new StringBuilder();
        if (target instanceof BattleMecha) {
            actions.append("[E] Lái Mecha  ");
        }
        if (target instanceof MachineGunEmplacement) {
            actions.append(player.mannedMachineGun() == target
                    ? "[W/S] Ngắm  [Space] Bắn  [E] Rời"
                    : (bossTestLocked ? "[E] Ngồi vào súng" : "[E] Ngồi vào / Di chuyển"));
        }
        if (!bossTestLocked && actions.isEmpty() && !defenseOptions(target).isEmpty()) actions.append("[E] Quản lý công trình");

        String line1 = target.getStatusText();
        String line2 = actions.toString().trim();

        Graphics2D uiG = (Graphics2D) g2.create();
        UIFont.enableTextAntialiasing(uiG);
        int w1 = UIFont.stringWidth(uiG, line1, Font.BOLD, 12);
        int w2 = UIFont.stringWidth(uiG, line2, Font.BOLD, 12);
        int boxW = Math.max(w1, w2) + 22;
        int boxH = 42;
        int boxX = Math.max(8, Math.min(screenWidth - boxW - 8, (int) target.getCenterX() - boxW / 2));
        int boxY = Math.max(66, target.y - boxH - 14);

        GameMenu.tooltipBox(uiG, boxX, boxY, boxW, boxH, false);
        uiG.setColor(new Color(249, 201, 118));
        UIFont.draw(uiG, line1, boxX + 11, boxY + 17, Font.BOLD, 12);
        uiG.setColor(new Color(247, 241, 221));
        UIFont.draw(uiG, line2, boxX + 11, boxY + 33, Font.BOLD, 12);
        uiG.dispose();
    }

    // Vẽ toàn bộ màn hình game
    @Override
    public synchronized void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();
        double scale = Math.min(getWidth() / (double) screenWidth, getHeight() / (double) screenHeight);
        double offsetX = (getWidth() - screenWidth * scale) / 2;
        double offsetY = (getHeight() - screenHeight * scale) / 2;
        g2.translate(offsetX, offsetY);
        g2.scale(scale, scale);
        g2.clipRect(0, 0, screenWidth, screenHeight);

        if (gameState == GameState.TITLE) {
            titleScreen.draw(g2);
            g2.dispose();
            return;
        }
        if (gameState == GameState.INTRO) {
            storyIntro.draw(g2);
            g2.dispose();
            return;
        }

        // Vẽ bản đồ hiện tại (Sân hoặc Xưởng)
        var camera = g2.getTransform();
        if (isInCourtyard()) g2.translate(support.shakeOffset(), 0);
        activeMap().draw(g2);

        boolean inWorkshop = !isInCourtyard();
        items.drawDrops(g2);
        if (!inWorkshop) {
            // Vẽ vật phẩm rơi trên mặt đất trước


            // Vẽ vòng tầm bắn nếu đang preview hoặc đứng cạnh tháp
            support.draw(g2);
            tutorial.drawWorldHints(g2);
            drawPlacementPreview(g2);

            // Y-sorting 2.5D cho toàn bộ thực thể đứng trên sân: Cổng, Công trình, Người chơi, Quái
            renderables.clear();
            if (gate != null && gate.alive) {
                renderables.add(gate);
            }
            for (Defense defense : defenses) {
                if (defense.alive) {
                    renderables.add(defense);
                }
            }
            renderables.addAll(bombs);
            renderables.addAll(support.allies());
            if (player != null && player.alive) {
                renderables.add(player);
            }
            for (Monster monster : waveManager.getMonsters()) {
                if (monster.alive) {
                    renderables.add(monster);
                }
            }
            renderables.sort(renderOrder);
            for (int i = 0; i < renderables.size(); i++) {
                renderables.get(i).draw(g2);
            }

            // Vẽ đạn bay phía trên các thực thể
            for (Projectile p : projectiles) {
                if (p.alive && !p.inWorkshop) {
                    p.draw(g2);
                }
            }

            for (Monster monster : waveManager.getMonsters()) {
                monster.drawDialogue(g2);
            }
            support.drawArcs(g2);
            waveManager.drawAttacks(g2);
            drawNearbyDefensePrompt(g2);
        } else {
            // Trong xưởng chỉ vẽ người chơi và đạn trong xưởng trên nền xưởng
            stations.drawLabels(g2);
            bench.draw(g2);
            tutorial.drawWorldHints(g2);
            player.draw(g2);
            for (Projectile p : projectiles) {
                if (p.alive && p.inWorkshop) {
                    p.draw(g2);
                }
            }
        }

        // Vẽ giao diện HUD và lớp phủ túi đồ
        g2.setTransform(camera);
        hud.draw(g2);
        if (demoShowMode) drawDemoShowBadge(g2);
        if (!bossTestLocked && gameState != GameState.PAUSED) {
            tutorial.drawHudOverlay(g2);
        }
        if (isInCourtyard()) {
            for (Monster monster : waveManager.getMonsters()) {
                if (!monster.alive) continue;
                if (monster instanceof ChronosOverlordBoss chronos) {
                    chronos.drawSuperBossHud(g2);
                    break;
                }
                if (monster instanceof TouhouBoss touhou) {
                    touhou.drawBossHud(g2);
                    break;
                }
            }
        }
        if (!bossTestLocked) {
            items.drawOverlay(g2);
            if (managedDefense != null) drawDefenseMenu(g2);
            crafting.drawOverlay(g2);

            if (gameState == GameState.WORKSHOP) stations.drawShop(g2);
            if (isWorldRunning() && storyOverlay.isActive()) {
                storyOverlay.draw(g2);
            }
        }
        if (debugMode) {
            drawDebug(g2);
        }

        if (!bossTestLocked) {
            if (gameState == GameState.PAUSED) {
                GameMenu.pause(g2, screenWidth, screenHeight, menuSelectedIndex);
                if (titleScreen.isOptionsOpen()) titleScreen.drawOptionsModal(g2);
                else if (pauseGuideOpen) {
                    boolean closeHovered = GameMenu.guideCloseButton(screenWidth, screenHeight)
                            .contains(mouseH.mouseX, mouseH.mouseY);
                    GameMenu.guide(g2, screenWidth, screenHeight, closeHovered);
                }
            } else if (gameState == GameState.GAME_OVER) {
                drawGameOverScreen(g2);
            }
        }

        g2.dispose();
    }

}
