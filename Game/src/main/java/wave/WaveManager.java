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
import item.ItemType;
import entity.monster.PointFMonster;
import entity.monster.StandardMonster;
import game.GamePanel;
import game.SoundEffect;
import story.ChapterStage;
import story.StoryBeat;
import story.StoryChapter;

import java.awt.Graphics2D;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Điều phối toàn bộ vòng đời các đợt quái: sinh quái theo đội hình {@link Wave},
 * loại bỏ quái đã chết, cộng điểm và chuyển wave.
 *
 * <p>Sửa lỗi spawn sau lưng cổng: chỉ chọn điểm xuất hiện từ cạnh phải, hành lang trên và hành lang dưới.
 */
public class WaveManager {

    private final GamePanel gp;
    private final List<Monster> monsters = new CopyOnWriteArrayList<>();
    private final List<FieldAttack> attacks = new CopyOnWriteArrayList<>();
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
    private int score = 1000;

    private boolean bulletHellBossSpawned = false;
    private boolean completed = false;
    private boolean sandboxMode = false;

    private static final int WAVE_DELAY_SECONDS = 30;
    private static final int MAX_WAVES = 10;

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

        // Cập nhật các quái đang tồn tại
        for (Monster monster : monsters) {
            monster.update();
        }

        // Loại bỏ quái đã chết và cộng điểm theo độ khó của loại quái
        for (Monster monster : monsters) {
            if (!monster.alive) {
                if (monster instanceof IceBearBoss || monster instanceof BulletHellBoss
                        || monster instanceof CalculusBookBoss
                        || monster instanceof TouhouBoss || monster instanceof ChronosOverlordBoss) {
                    // Drops at the last walkable lane if a ranged hit killed a boss at the map edge.
                    int dropX=Math.clamp(monster.x,175,gp.screenWidth-55);
                    int dropY=Math.clamp(monster.y,205,350);
                    gp.items.spawn(ItemType.CALCULUS_HEART,dropX,dropY);
                    gp.items.spawn(ItemType.CIRCUIT,dropX+12,dropY);
                }
                score += monster.getCoinReward() * 10;
                monsters.remove(monster);
            }
        }

        if (sandboxMode) {
            return;
        }

        spawnTimer++;
        ChapterStage stage = getCurrentStage();
        int interval = stage != null ? stage.spawnInterval() : currentWave.getSpawnInterval();
        int targetCount = stage != null ? stage.monsterCount() : currentWave.getMonsterCount();

        // Tạo quái thường theo nhịp độ của wave / màn hiện tại
        if (spawnedCount < targetCount) {
            if (spawnTimer >= interval) {
                spawnMonster();

                spawnedCount++;
                spawnTimer = 0;
            }
            return;
        }

        // Ice Bear vào sân sau đội hình thường (Đợt 4 & 8 ở chuẩn, mỗi 4 đợt ở Endless, hoặc màn trùm Chương 1).
        boolean needIceBear = stage != null
                ? stage.hasIceBearBoss()
                : endlessMode
                        ? (currentWave.getWaveNumber() % 4 == 0)
                        : (currentWave.getWaveNumber() == 4 || currentWave.getWaveNumber() == 8);
        if (!iceBearSpawned && needIceBear) {

            if (spawnTimer >= interval) {

                spawnBoss();
                iceBearSpawned = true;
                spawnTimer = 0;
            }

            return;
        }

        // Boss Đạn Vòng / Touhou Boss / Giáo Trình Giải Tích I / Chúa Tể 23:59.
        int waveNum = currentWave.getWaveNumber();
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
                    BulletHellBoss riftEnvoy = new BulletHellBoss(gp, spawnX + 36, 175);
                    riftEnvoy.maxHp = riftEnvoy.hp = 140;
                    addMonster(riftEnvoy);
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
                if (boss instanceof TouhouBoss || boss instanceof ChronosOverlordBoss) {
                    SoundEffect.play("boss_spawn");
                }
                bulletHellBossSpawned = true;
                spawnTimer = 0;
            }
            return;
        }

        // Chỉ chuyển wave khi đã tiêu diệt hết quái trên sân
        if (monsters.isEmpty()) {
            waveDelay++;
            int delaySeconds = stage != null ? stage.breakSeconds() : WAVE_DELAY_SECONDS;

            if (waveDelay >= gp.FPS * delaySeconds) {

                if (!endlessMode && currentWave.getWaveNumber() >= getTotalWaves()) {
                    completed = true;
                } else {
                    nextWave();
                }
            }
        }
    }

    private SpawnPoint randomSpawnPoint() {
        // 3 hướng tiếp cận phía trước cổng (loại bỏ cạnh trái sau lưng ParabolGate)
        int rightY = 210 + random.nextInt(130);
        int topBottomX = 530 + random.nextInt(110);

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
        if (stage != null) {
            List<Specialist.Role> roles = stage.specialistRoles();
            if (!roles.isEmpty() && spawnedCount % 3 == 1) {
                var role = roles.get((spawnedCount / 3) % roles.size());
                if (role == Specialist.Role.SHIELD && !gp.player.equipment.ownsMelee()
                        && score < item.weapon.Weapons.SABRE.price) {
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
        } else if (wave >= 2 && spawnedCount % 3 == 1) {
            Specialist.Role[] roles = {Specialist.Role.ROCKET, Specialist.Role.MINER, Specialist.Role.PILOT,
                    Specialist.Role.SAPPER, Specialist.Role.CORN, Specialist.Role.SHIELD};
            int unlocked = Math.min(roles.length, wave - 1);
            var role = roles[(spawnedCount / 3 + wave - 2) % unlocked];
            // A shield must always have an obtainable melee counter.
            if (role == Specialist.Role.SHIELD && !gp.player.equipment.ownsMelee()
                    && score < item.weapon.Weapons.SABRE.price) {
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

    private static boolean isEndlessBossWave(int waveNum) {
        if (waveNum <= 15) {
            return waveNum == 5 || waveNum == 7 || waveNum == 10 || waveNum == 13 || waveNum == 15;
        }
        int mod = waveNum % 10;
        return mod == 0 || mod == 5 || mod == 7 || mod == 8;
    }

    private Monster createEndlessBoss(int waveNum, int spawnX) {
        Monster boss = switch (waveNum) {
            case 5 -> new BulletHellBoss(gp, spawnX, 280);
            case 7 -> new CalculusBookBoss(gp, spawnX, 230);
            case 10 -> new TouhouBoss(gp, spawnX, 210, false);
            case 13 -> new ChronosOverlordBoss(gp, spawnX, 195);
            case 15 -> new TouhouBoss(gp, spawnX, 210, true);
            default -> {
                int mod = waveNum % 10;
                if (mod == 0) yield new ChronosOverlordBoss(gp, spawnX, 195);
                if (mod == 5) yield new TouhouBoss(gp, spawnX, 210, true);
                if (mod == 7) yield new CalculusBookBoss(gp, spawnX, 230);
                yield new BulletHellBoss(gp, spawnX, 280);
            }
        };
        if (waveNum > 10 && (boss instanceof BulletHellBoss || boss instanceof CalculusBookBoss)) {
            double scale = 1.0 + (waveNum - 10) * 0.08;
            boss.maxHp = (int) Math.round(boss.maxHp * scale);
            boss.hp = boss.maxHp;
        }
        return boss;
    }

    private void spawnBoss() {
        IceBearBoss bear = new IceBearBoss(gp, gp.screenWidth + 40, 280);
        if (endlessMode && currentWave.getWaveNumber() >= 12) {
            double scale = 1.0 + (currentWave.getWaveNumber() - 8) * 0.1;
            bear.maxHp = (int) Math.round(bear.maxHp * scale);
            bear.hp = bear.maxHp;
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
        if (monster instanceof BulletHellBoss || monster instanceof IceBearBoss) {
            var medic=new Specialist(gp,Specialist.Role.MEDIC,monster.x+32,monster.y+36);
            medic.setDialogue(dialogue.nextLine());
            monsters.add(medic);
            monsters.add(new Specialist(gp,Specialist.Role.MEDIC,monster.x+30,monster.y+20));
            monsters.add(new Specialist(gp,Specialist.Role.MEDIC,monster.x+20,monster.y+25));
        }
    }

    private void nextWave() {
        currentWave = new Wave(currentWave.getWaveNumber() + 1);
        spawnedCount = 0;
        iceBearSpawned = false;
        spawnTimer = 0;
        waveDelay = 0;
        bulletHellBossSpawned = false;
        ChapterStage stage = getCurrentStage();
        if (stage != null && stage.hasDialogue()) {
            pendingDialogue = stage.dialogue();
        }
        if (stage != null && stage.hasCutscene()) {
            pendingCutscene = stage.cutscene();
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

    public int getNextWaveCountdownSeconds() {
        if (waveDelay <= 0 || (!endlessMode && currentWave.getWaveNumber() >= getTotalWaves()) || completed) {
            return 0;
        }

        ChapterStage stage = getCurrentStage();
        int delaySeconds = stage != null ? stage.breakSeconds() : WAVE_DELAY_SECONDS;
        int remainingFrames = gp.FPS * delaySeconds - waveDelay;
        return Math.max(1, (remainingFrames + gp.FPS - 1) / gp.FPS);
    }

    public boolean spendAtArmory(int price, boolean buyingMelee) {
        if (!buyingMelee && !gp.player.equipment.ownsMelee() && score-price<item.weapon.Weapons.SABRE.price) {
            for (Monster monster : monsters) {
                if (monster.alive && monster instanceof Specialist specialist && specialist.shieldsShots()) return false;
            }
        }
        return spendScore(price);
    }

    public void addBonusScore(int points) {
        if (points > 0) score += points;
    }

    public boolean spendScore(int cost) {
        if (cost < 0 || score < cost) return false;
        score -= cost;
        return true;
    }

    public int getScore() {
        return score;
    }

    public boolean isCompleted() {
        return completed;
    }
}
