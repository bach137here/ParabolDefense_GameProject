package wave;

import entity.monster.BulletHellBoss;
import entity.monster.CalculusBookBoss;
import entity.monster.ChronosOverlordBoss;
import entity.monster.DeadlineGhost;
import entity.monster.IceBearBoss;
import entity.monster.Monster;
import entity.monster.MonsterType;
import entity.monster.Specialist;
import entity.monster.FieldAttack;
import entity.monster.TouhouBoss;
import entity.monster.PointFMonster;
import entity.monster.StandardMonster;
import game.GamePanel;
import game.SoundEffect;
import story.ChapterStage;
import story.StoryBeat;
import story.StoryChapter;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Điều phối toàn bộ vòng đời các đợt quái: sinh quái theo đội hình {@link Wave},
 * loại bỏ quái đã chết, cộng xu và chuyển wave.
 *
 * <p>Sửa lỗi spawn sau lưng cổng: chỉ chọn điểm xuất hiện từ cạnh phải, hành lang trên và hành lang dưới.
 */
public class WaveManager {

    private final GamePanel gp;
    private final List<Monster> monsters = new ArrayList<>();
    private final List<FieldAttack> attacks = new ArrayList<>();
    public void launch(FieldAttack attack) { attacks.add(attack); }
    public void drawAttacks(Graphics2D g) { for (var attack : attacks) attack.draw(g); }

    private final Random random = new Random();

    private final MonsterDialogue dialogue = new MonsterDialogue();

    private final StoryChapter storyChapter;
    private final boolean endlessMode;
    private List<StoryBeat> pendingDialogue = List.of();
    private List<StoryBeat> pendingCutscene = List.of();

    private Wave currentWave = new Wave(1);

    private int spawnedCount = 0;
    private boolean iceBearSpawned = false;
    private int spawnTimer = 0;
    private int waveDelay = 0;
    private int customBreakSeconds = 0;
    private boolean waveWarningPlayed = false;
    private int coins = 1200;
    private int totalCoinsEarned = 0;
    private int monstersDefeated = 0;

    private boolean bulletHellBossSpawned = false;
    private boolean completed = false;
    private boolean sandboxMode = false;
    private boolean normalSpawnsDisabled = false;
    private boolean demoShowMode;
    private boolean demoSpawnsPaused;
    private int demoMonsterTimer = 0;
    private int demoBossIndex = 0;
    private int demoBossCooldown = 0;

    private static final int WAVE_DELAY_SECONDS = 30;
    private static final int MAX_WAVES = 10;
    private static final double DEMO_BOSS_HP_SCALE = 0.8;

    public WaveManager(GamePanel gp) {
        this(gp, null, false);
    }

    public WaveManager(GamePanel gp, StoryChapter storyChapter) {
        this(gp, storyChapter, false);
    }

    private WaveManager(GamePanel gp, StoryChapter storyChapter, boolean endlessMode) {
        this.gp = gp;
        this.storyChapter = storyChapter;
        this.endlessMode = endlessMode;
        if (storyChapter != null && !storyChapter.stages().isEmpty()) {
            this.pendingDialogue = storyChapter.stages().getFirst().dialogue();
            this.pendingCutscene = storyChapter.stages().getFirst().cutscene();
        }
    }

    public static WaveManager endless(GamePanel gp) {
        return new WaveManager(gp, null, true);
    }

    public boolean isStoryMode() {
        return storyChapter != null;
    }

    public boolean isEndlessMode() {
        return endlessMode;
    }

    public void setSandboxMode(boolean sandboxMode) {
        this.sandboxMode = sandboxMode;
    }

    public boolean isSandboxMode() {
        return sandboxMode;
    }

    /** Tắt việc sinh quái thường theo wave (dùng khi triệu hồi Boss bằng phím tắt). */
    public void disableNormalSpawns() {
        setNormalSpawnsDisabled(true);
    }

    public void setNormalSpawnsDisabled(boolean disabled) {
        this.normalSpawnsDisabled = disabled;
        if (disabled) {
            this.waveDelay = 0;
            this.waveWarningPlayed = false;
        }
    }

    public boolean isNormalSpawnsDisabled() {
        return normalSpawnsDisabled;
    }

    public void setDemoShowMode(boolean enabled) {
        demoShowMode = enabled;
        demoSpawnsPaused = false;
        demoMonsterTimer = 0;
        demoBossIndex = 0;
        demoBossCooldown = enabled ? gp.FPS * 3 : 0;
        if (!enabled) {
            spawnedCount = 0;
            spawnTimer = 0;
            normalSpawnsDisabled = false;
        }
    }

    public boolean isDemoShowMode() {
        return demoShowMode;
    }

    public void toggleDemoSpawnsPaused() {
        if (demoShowMode) demoSpawnsPaused = !demoSpawnsPaused;
    }

    public boolean areDemoSpawnsPaused() {
        return demoSpawnsPaused;
    }

    public void clearAll() {
        monsters.clear();
        attacks.clear();
    }

    public StoryChapter getStoryChapter() {
        return storyChapter;
    }

    public ChapterStage getCurrentStage() {
        if (storyChapter == null) {
            return null;
        }
        int idx = currentWave.getWaveNumber() - 1;
        if (idx < 0 || idx >= storyChapter.stages().size()) {
            return null;
        }
        return storyChapter.stages().get(idx);
    }

    public int getTotalWaves() {
        return storyChapter != null ? storyChapter.stages().size() : MAX_WAVES;
    }

    public void setNextBreakSeconds(int seconds) {
        this.customBreakSeconds = Math.max(1, seconds);
    }

    private int targetMonsterCount(ChapterStage stage) {
        if (stage != null) {
            return stage.monsterCount();
        }
        int base = currentWave.getMonsterCount();
        int waveNum = currentWave.getWaveNumber();
        if (endlessMode && (isEndlessIceBearWave(waveNum) || isEndlessBossWave(waveNum))) {
            return Math.max(8, base * 4 / 5);
        }
        return base;
    }

    public boolean isCurrentWaveCleared() {
        int targetCount = targetMonsterCount(getCurrentStage());
        return spawnedCount >= targetCount && monsters.isEmpty();
    }

    public List<StoryBeat> consumePendingDialogue() {
        List<StoryBeat> dialogueList = pendingDialogue;
        pendingDialogue = List.of();
        return dialogueList;
    }

    public List<StoryBeat> consumePendingCutscene() {
        List<StoryBeat> cutsceneList = pendingCutscene;
        pendingCutscene = List.of();
        return cutsceneList;
    }

    public void update() {
        attacks.removeIf(attack -> !attack.update(gp));
        if (completed) {
            return;
        }

        // Cập nhật các quái đang tồn tại (dùng chỉ số để an toàn khi Boss triệu hồi thêm quái con)
        for (int i = 0; i < monsters.size(); i++) {
            monsters.get(i).update();
        }

        // Loại bỏ quái đã chết trong 1 lượt duyệt O(N) và cộng xu theo độ khó của loại quái
        monsters.removeIf(monster -> {
            if (!monster.alive) {
                addCoins(monster.getCoinReward());
                monstersDefeated++;
                return true;
            }
            return false;
        });

        if (demoShowMode) {
            updateDemoShow();
            return;
        }
        if (sandboxMode || normalSpawnsDisabled) {
            return;
        }
        if (normalSpawnsDisabled) {
            if (monsters.isEmpty()) {
                normalSpawnsDisabled = false;
            } else {
                return;
            }
        }
        if (gp.tutorial != null && gp.tutorial.isBlockingWaveSpawn()) {
            return;
        }

        spawnTimer++;
        ChapterStage stage = getCurrentStage();
        int interval = stage != null ? stage.spawnInterval() : currentWave.getSpawnInterval();
        int targetCount = targetMonsterCount(stage);

        // Tạo quái thường theo nhịp độ của wave / màn hiện tại
        if (spawnedCount < targetCount) {
            if (spawnTimer >= interval) {
                spawnMonster();
                if (spawnedCount == 0 && !isStoryMode()) {
                    SoundEffect.play("wave_start");
                }

                spawnedCount++;
                spawnTimer = 0;
            }
            return;
        }

        // Ice Bear vào sân sau đội hình thường (Đợt 4 & 8 ở chuẩn, tách riêng khỏi đợt boss lớn ở Endless, hoặc màn trùm Chương 1).
        int waveNum = currentWave.getWaveNumber();
        boolean needIceBear = stage != null
                ? stage.hasIceBearBoss()
                : endlessMode
                        ? isEndlessIceBearWave(waveNum)
                        : (waveNum == 4 || waveNum == 8);
        if (!iceBearSpawned && needIceBear) {

            if (spawnTimer >= interval) {

                spawnBoss();
                iceBearSpawned = true;
                spawnTimer = 0;
            }

            return;
        }

        // Boss Đạn Vòng / Touhou Boss / Giáo Trình Giải Tích I / Chúa Tể 23:59.
        boolean needBulletHell = stage != null
                ? (stage.hasBulletHellBoss() || stage.hasCalculusBoss() || stage.hasTouhouBoss() || stage.hasChronosBoss())
                : endlessMode
                        ? isEndlessBossWave(waveNum)
                        : currentWave.hasBoss();
        if (needBulletHell && !bulletHellBossSpawned) {

            if (spawnTimer >= interval) {
                int spawnX = gp.screenWidth + 48;
                String chapterId = storyChapter != null ? storyChapter.id() : "";
                Monster boss;
                if (stage != null) {
                    if (stage.hasChronosBoss()) {
                        boss = new ChronosOverlordBoss(gp, spawnX, 195);
                    } else if (stage.hasTouhouBoss()) {
                        boss = new TouhouBoss(gp, spawnX, 210, stage.stageNumber() == getTotalWaves());
                    } else if (stage.hasCalculusBoss()) {
                        boss = new CalculusBookBoss(gp, spawnX, 230);
                    } else if ("chapter1".equals(chapterId) && stage.stageNumber() == 10) {
                        boss = new TouhouBoss(gp, spawnX, 210, false);
                    } else if ("chapter1".equals(chapterId) && stage.stageNumber() == 13) {
                        boss = new TouhouBoss(gp, spawnX, 210, true);
                    } else {
                        boss = new BulletHellBoss(gp, spawnX, 280);
                    }
                } else if (endlessMode) {
                    boss = createEndlessBoss(waveNum, spawnX);
                } else {
                    boss = new TouhouBoss(gp, spawnX, 210, waveNum == MAX_WAVES);
                }
                addMonster(boss);
                if (stage != null && "chapter1".equals(chapterId) && stage.hasCalculusBoss()
                        && gp.getStorySession() != null && gp.getStorySession().hasFlag("hold_rift")) {
                    BulletHellBoss riftEcho = new BulletHellBoss(gp, spawnX + 36, 175);
                    riftEcho.maxHp = riftEcho.hp = 140;
                    addMonster(riftEcho);
                }
                if (stage != null && "chapter2".equals(chapterId) && stage.hasTouhouBoss()
                        && gp.getStorySession() != null && gp.getStorySession().hasFlag("ch2_break_seal")) {
                    addMonster(new Specialist(gp, Specialist.Role.PILOT, spawnX + 36, 175));
                }
                if (stage != null && "chapter3".equals(chapterId) && stage.hasChronosBoss()
                        && gp.getStorySession() != null && gp.getStorySession().hasFlag("ch3_overload_mecha")) {
                    BulletHellBoss timeGuard = new BulletHellBoss(gp, spawnX + 36, 175);
                    timeGuard.maxHp = timeGuard.hp = 160;
                    addMonster(timeGuard);
                }
                bulletHellBossSpawned = true;
                spawnTimer = 0;
            }
            return;
        }

        // Chỉ chuyển wave khi đã tiêu diệt hết quái trên sân
        if (monsters.isEmpty()) {
            if (gp.tutorial != null && gp.tutorial.isHoldingWaveBreak()) {
                waveDelay = 0;
                waveWarningPlayed = false;
                return;
            }
            waveDelay++;
            int delaySeconds = customBreakSeconds > 0
                    ? customBreakSeconds
                    : (stage != null ? stage.breakSeconds() : WAVE_DELAY_SECONDS);

            boolean hasNextWave = endlessMode || currentWave.getWaveNumber() < getTotalWaves();
            int remainingFrames = gp.FPS * delaySeconds - waveDelay;
            if (hasNextWave && !waveWarningPlayed
                    && remainingFrames <= 10 * gp.FPS && remainingFrames > 7 * gp.FPS) {
                waveWarningPlayed = true;
                SoundEffect.play("wave_warning");
            }

            if (waveDelay >= gp.FPS * delaySeconds) {

                if (!endlessMode && currentWave.getWaveNumber() >= getTotalWaves()) {
                    completed = true;
                } else {
                    nextWave();
                }
            }
        }
    }

    private void updateDemoShow() {
        if (demoSpawnsPaused) return;
        if (++demoMonsterTimer >= 120) {
            demoMonsterTimer = 0;
            spawnDemoMonster();
        }
        if (hasActiveBoss()) return;
        if (demoBossCooldown > 0) {
            demoBossCooldown--;
            return;
        }
        spawnDemoBoss();
        demoBossCooldown = gp.FPS * 4;
    }

    private void spawnDemoMonster() {
        SpawnPoint point = randomSpawnPoint();
        MonsterType[] types = java.util.Arrays.stream(MonsterType.values())
                .filter(type -> type != MonsterType.BOSS).toArray(MonsterType[]::new);
        Specialist.Role[] roles = Specialist.Role.values();
        int choice = random.nextInt(types.length + roles.length);
        Monster monster;
        if (choice < types.length) {
            monster = createMonster(types[choice], point.getX(), point.getY());
        } else {
            Specialist.Role role = roles[choice - types.length];
            int x = point.getX(), y = point.getY();
            if (role == Specialist.Role.PILOT) {
                x = 450 + random.nextInt(270);
                y = 205 + random.nextInt(130);
            }
            monster = new Specialist(gp, role, x, y);
        }
        addMonster(monster);
    }

    private void spawnDemoBoss() {
        int x = gp.screenWidth + 48;
        Monster boss = switch (demoBossIndex++ % 6) {
            case 0 -> new IceBearBoss(gp, x, 280);
            case 1 -> new BulletHellBoss(gp, x, 280);
            case 2 -> new CalculusBookBoss(gp, x, 230);
            case 3 -> new TouhouBoss(gp, x, 210, false);
            case 4 -> new TouhouBoss(gp, x, 210, true);
            default -> new ChronosOverlordBoss(gp, x, 195);
        };
        boss.maxHp = Math.max(1, (int) Math.round(boss.maxHp * DEMO_BOSS_HP_SCALE));
        boss.hp = boss.maxHp;
        addMonster(boss);
    }

    private SpawnPoint randomSpawnPoint() {
        // 3 hướng tiếp cận phía trước cổng (loại bỏ cạnh trái sau lưng ParabolGate)
        int rightY = 210 + random.nextInt(130);
        int topBottomX = 530 + random.nextInt(80);

        SpawnPoint[] points = {
                new SpawnPoint(gp.screenWidth + 48, rightY),      // Cạnh phải (chủ đạo)
                new SpawnPoint(gp.screenWidth + 48, rightY),      // Tăng tỉ lệ xuất hiện từ bên phải
                new SpawnPoint(topBottomX, -48),                  // Hành lang trên
                new SpawnPoint(topBottomX, gp.screenHeight + 48)  // Hành lang dưới
        };

        return points[random.nextInt(points.length)];
    }

    private void spawnMonster() {
        SpawnPoint point = randomSpawnPoint();
        ChapterStage stage = getCurrentStage();
        List<MonsterType> pool = stage != null ? stage.monsterPool() : currentWave.getAvailableTypes();
        MonsterType chosen = pool.get(random.nextInt(pool.size()));

        Monster monster;
        int wave = currentWave.getWaveNumber();
        int specCadence = specialistCadence(wave);
        if (stage != null) {
            List<Specialist.Role> roles = stage.specialistRoles();
            if (!roles.isEmpty() && spawnedCount % specCadence == 1) {
                var role = roles.get((spawnedCount / specCadence) % roles.size());
                if (role == Specialist.Role.SHIELD && !hasMeleeAccess()
                        && coins < item.weapon.Weapons.SABRE.price) {
                    role = Specialist.Role.SAPPER;
                }
                int x = point.getX(), y = point.getY();
                if (role == Specialist.Role.PILOT) {
                    x = 450 + random.nextInt(270);
                    y = 205 + random.nextInt(130);
                }
                monster = new Specialist(gp, role, x, y);
            } else {
                monster = createMonster(chosen, point.getX(), point.getY());
            }
        } else if (wave >= 2 && spawnedCount % specCadence == 1) {
            Specialist.Role[] roles = {Specialist.Role.ROCKET, Specialist.Role.MINER, Specialist.Role.PILOT,
                    Specialist.Role.SAPPER, Specialist.Role.CORN, Specialist.Role.SHIELD};
            int unlocked = Math.min(roles.length, wave - 1);
            var role = roles[(spawnedCount / specCadence + wave - 2) % unlocked];
            // A shield must always have an obtainable melee counter.
            if (role == Specialist.Role.SHIELD && !hasMeleeAccess()
                    && coins < item.weapon.Weapons.SABRE.price) {
                role = Specialist.Role.SAPPER;
            }
            int x = point.getX(), y = point.getY();
            if (role == Specialist.Role.PILOT) {
                x = 450 + random.nextInt(270);
                y = 205 + random.nextInt(130);
            }
            monster = new Specialist(gp, role, x, y);
        } else {
            monster = createMonster(chosen, point.getX(), point.getY());
        }
        double hpScale = stage != null ? stage.hpScale() : currentWave.getHpScale();
        if (hpScale > 1.0) {
            monster.maxHp = (int) Math.round(monster.maxHp * hpScale);
            monster.hp = monster.maxHp;
        }
        addMonster(monster);
    }

    /** Factory tạo thể hiện Monster cụ thể dựa trên MonsterType. */
    private Monster createMonster(MonsterType type, int x, int y) {
        return switch (type) {
            case DEADLINE_GHOST -> new DeadlineGhost(gp, x, y);
            case POINT_F -> new PointFMonster(gp, x, y);
            case BOSS -> new BulletHellBoss(gp, x, y);
            default -> new StandardMonster(gp, type, x, y);
        };
    }

    private static boolean isEndlessIceBearWave(int waveNum) {
        return waveNum == 3 || (waveNum >= 16 && waveNum % 10 == 8);
    }

    private static boolean isEndlessBossWave(int waveNum) {
        if (waveNum <= 15) {
            return waveNum == 5 || waveNum == 8 || waveNum == 10 || waveNum == 12 || waveNum == 15;
        }
        int mod = waveNum % 10;
        return mod == 0 || mod == 3 || mod == 5;
    }

    /** Tần suất xuất hiện quái đặc biệt: 1/5 ở Đợt 2-4, 1/4 ở Đợt 5-8, 1/3 từ Đợt 9 trở đi. */
    private static int specialistCadence(int wave) {
        if (wave <= 4) {
            return 5;
        }
        if (wave <= 8) {
            return 4;
        }
        return 3;
    }

    /** Hệ số tăng máu Boss ở Endless từ Đợt 16 trở đi (+10% mỗi chu kỳ 5 đợt). */
    private static double endlessBossScale(int waveNum) {
        if (waveNum <= 15) {
            return 1.0;
        }
        int tier = (waveNum - 11) / 5;
        return 1.0 + tier * 0.10;
    }

    private static void setBossHp(Monster boss, int targetHp) {
        boss.maxHp = Math.max(1, targetHp);
        boss.hp = boss.maxHp;
    }

    private Monster createEndlessBoss(int waveNum, int spawnX) {
        Monster boss = switch (waveNum) {
            case 5 -> {
                BulletHellBoss bh = new BulletHellBoss(gp, spawnX, 280);
                setBossHp(bh, 340);
                yield bh;
            }
            case 8 -> {
                CalculusBookBoss book = new CalculusBookBoss(gp, spawnX, 230);
                setBossHp(book, 520);
                yield book;
            }
            case 10 -> {
                TouhouBoss touhou = new TouhouBoss(gp, spawnX, 210, false);
                setBossHp(touhou, 680);
                yield touhou;
            }
            case 12 -> {
                TouhouBoss touhouEx = new TouhouBoss(gp, spawnX, 210, true);
                setBossHp(touhouEx, 920);
                yield touhouEx;
            }
            case 15 -> {
                ChronosOverlordBoss chronos = new ChronosOverlordBoss(gp, spawnX, 195);
                setBossHp(chronos, 1250);
                yield chronos;
            }
            default -> {
                int mod = waveNum % 10;
                if (mod == 0) {
                    ChronosOverlordBoss chronos = new ChronosOverlordBoss(gp, spawnX, 195);
                    setBossHp(chronos, 1350);
                    yield chronos;
                }
                if (mod == 5) {
                    TouhouBoss touhouEx = new TouhouBoss(gp, spawnX, 210, true);
                    setBossHp(touhouEx, 1080);
                    yield touhouEx;
                }
                if ((waveNum / 10) % 2 == 0) {
                    CalculusBookBoss book = new CalculusBookBoss(gp, spawnX, 230);
                    setBossHp(book, 920);
                    yield book;
                }
                BulletHellBoss bh = new BulletHellBoss(gp, spawnX, 280);
                setBossHp(bh, 780);
                yield bh;
            }
        };
        if (waveNum >= 16) {
            setBossHp(boss, (int) Math.round(boss.maxHp * endlessBossScale(waveNum)));
        }
        return boss;
    }

    private void spawnBoss() {
        IceBearBoss bear = new IceBearBoss(gp, gp.screenWidth + 40, 280);
        int waveNum = currentWave.getWaveNumber();
        if (endlessMode) {
            if (waveNum >= 16) {
                setBossHp(bear, (int) Math.round(680 * endlessBossScale(waveNum)));
            } else if (waveNum > 6) {
                setBossHp(bear, 480);
            }
        } else if (waveNum > 12) {
            setBossHp(bear, (int) Math.round(900 * endlessBossScale(waveNum)));
        } else if (waveNum > 8) {
            setBossHp(bear, 900);
        } else if (waveNum > 4) {
            setBossHp(bear, 520);
        }
        addMonster(bear);
        ChapterStage stage = getCurrentStage();
        if (stage != null && storyChapter != null && "chapter1".equals(storyChapter.id())
                && stage.stageNumber() == 8
                && gp.getStorySession() != null && gp.getStorySession().hasFlag("overclock_core")) {
            Specialist escort = new Specialist(gp, Specialist.Role.ROCKET, gp.screenWidth + 36, 236);
            addMonster(escort);
        }
    }

    /** Cho phép Boss hoặc quái đặc biệt triệu hồi thêm quái phụ vào trận đấu. */
    public void spawnMinion(Monster minion) {
        if (minion != null) {
            addMonster(minion);
        }
    }

    private void addMonster(Monster monster) {
        monster.setDialogue(dialogue.nextLine());
        monsters.add(monster);
        if (isBoss(monster)) {
            SoundEffect.play("boss_spawn");
            SoundEffect.play("boss_growl");
        } else {
            SoundEffect.play("monster_murmur");
        }
        if (monster instanceof BulletHellBoss || monster instanceof IceBearBoss) {
            int waveNum = currentWave.getWaveNumber();
            int medicCount = endlessMode
                    ? (waveNum <= 6 ? 1 : 2)
                    : (waveNum <= 4 ? 1 : (waveNum <= 10 ? 2 : 3));
            int[][] offsets = {{32, 36}, {30, 20}, {20, 25}};
            for (int i = 0; i < medicCount; i++) {
                Specialist medic = new Specialist(gp, Specialist.Role.MEDIC,
                        monster.x + offsets[i][0], monster.y + offsets[i][1]);
                if (i == 0) {
                    medic.setDialogue(dialogue.nextLine());
                }
                monsters.add(medic);
            }
        }
    }

    public boolean hasActiveBoss() {
        for (Monster monster : monsters) {
            if (monster.isAlive() && isBoss(monster)) return true;
        }
        return false;
    }

    private static boolean isBoss(Monster monster) {
        return monster instanceof IceBearBoss || monster instanceof CalculusBookBoss
                || monster instanceof TouhouBoss || monster instanceof ChronosOverlordBoss
                || monster.getType() == MonsterType.BOSS;
    }

    private void nextWave() {
        currentWave = new Wave(currentWave.getWaveNumber() + 1);
        spawnedCount = 0;
        iceBearSpawned = false;
        spawnTimer = 0;
        waveDelay = 0;
        customBreakSeconds = 0;
        waveWarningPlayed = false;
        bulletHellBossSpawned = false;
        ChapterStage stage = getCurrentStage();
        if (stage != null) {
            pendingDialogue = stage.dialogue();
            pendingCutscene = stage.cutscene();
            if (!stage.hasDialogue() && !stage.hasCutscene()) {
                SoundEffect.play("wave_start");
            }
        }
    }

    public void draw(Graphics2D g2) {
        for (Monster monster : monsters) {
            monster.draw(g2);
        }
    }

    public List<Monster> getMonsters() {
        return monsters;
    }

    public int getWaveNumber() {
        return currentWave.getWaveNumber();
    }

    public int getNextWaveRemainingFrames() {
        if (sandboxMode || normalSpawnsDisabled) {
            return 0;
        }
        if (gp.tutorial != null && gp.tutorial.isHoldingWaveBreak()) {
            return 0;
        }
        if (waveDelay <= 0 || (!endlessMode && currentWave.getWaveNumber() >= getTotalWaves()) || completed) {
            return 0;
        }

        ChapterStage stage = getCurrentStage();
        int delaySeconds = customBreakSeconds > 0
                ? customBreakSeconds
                : (stage != null ? stage.breakSeconds() : WAVE_DELAY_SECONDS);
        return Math.max(0, gp.FPS * delaySeconds - waveDelay);
    }

    public int getNextWaveCountdownSeconds() {
        int remainingFrames = getNextWaveRemainingFrames();
        if (remainingFrames <= 0) {
            return 0;
        }
        return Math.max(1, (remainingFrames + gp.FPS - 1) / gp.FPS);
    }

    private boolean hasMeleeAccess() {
        return gp.player.equipment.ownsMelee() || gp.items.hasDroppedMeleeWeapon();
    }

    public boolean spendAtArmory(int price, boolean buyingMelee) {
        if (!buyingMelee && !hasMeleeAccess() && coins - price < item.weapon.Weapons.SABRE.price) {
            for (Monster monster : monsters) {
                if (monster.alive && monster instanceof Specialist specialist && specialist.shieldsShots()) return false;
            }
        }
        return spendCoins(price);
    }

    public void addCoins(int amount) {
        if (amount > 0) {
            coins += amount;
            totalCoinsEarned += amount;
        }
    }

    public void addBonusScore(int amount) {
        addCoins(amount);
    }

    public void ensureMinimumCoins(int minimum) {
        if (minimum > coins) {
            coins = minimum;
        }
    }

    public boolean spendCoins(int cost) {
        if (cost < 0 || coins < cost) return false;
        coins -= cost;
        return true;
    }

    public int getCoins() {
        return coins;
    }

    public int getTotalCoinsEarned() {
        return totalCoinsEarned;
    }

    public int getMonstersDefeated() {
        return monstersDefeated;
    }

    public boolean isCompleted() {
        return completed;
    }
}
