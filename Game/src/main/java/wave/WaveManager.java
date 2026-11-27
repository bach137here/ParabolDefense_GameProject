package wave;

import game.GamePanel;
import entity.monster.Monster;
import entity.monster.MonsterType;
import entity.monster.StandardMonster;
import entity.monster.DeadlineGhost;
import entity.monster.PointFMonster;
import entity.monster.BulletHellBoss;
import entity.monster.IceBearBoss;

import java.awt.Graphics2D;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;

public class WaveManager {

    private final GamePanel gp;

    private final List<Monster> monsters =
            new CopyOnWriteArrayList<>();

    private final Random random = new Random();

    private Wave currentWave = new Wave(1);

    private int spawnedCount = 0;
    private int iceBearSpawnedCount = 0;
    private int spawnTimer = 0;
    private int waveDelay = 0;
    private int score = 99999;

    private boolean bulletHellBossSpawned = false;
    private boolean completed = false;

    private static final int SPAWN_INTERVAL = 120;
    private static final int WAVE_DELAY_SECONDS = 30;
    private static final int MAX_WAVES = 10;

    public WaveManager(GamePanel gp) {
        this.gp = gp;
    }

    public void update() {

        if (completed) {
            return;
        }

        // Cập nhật các quái đang tồn tại.
        for (Monster monster : monsters) {
            monster.update();
        }

        // Loại bỏ quái đã chết và cộng điểm.
        for (Monster monster : monsters) {
            if (!monster.alive) {
                score += 100;
                monsters.remove(monster);
            }
        }

        spawnTimer++;

        // Tạo quái mới.
        if (spawnedCount < currentWave.getMonsterCount()) {

            if (spawnTimer >= SPAWN_INTERVAL) {

                spawnMonster();

                spawnedCount++;
                spawnTimer = 0;
            }

            return;
        }

        // Số IceBearBoss trong mỗi wave bằng số thứ tự của wave.
        if (iceBearSpawnedCount < currentWave.getWaveNumber()) {

            if (spawnTimer >= SPAWN_INTERVAL) {

                spawnBoss();
                iceBearSpawnedCount++;
                spawnTimer = 0;
            }

            return;
        }

        // Wave 5 và Wave 10 có thêm BulletHellBoss.
        if (currentWave.hasBoss() && !bulletHellBossSpawned) {

            if (spawnTimer >= SPAWN_INTERVAL) {
                monsters.add(new BulletHellBoss(gp, gp.screenWidth + 48, 280));
                bulletHellBossSpawned = true;
                spawnTimer = 0;
            }

            return;
        }

        // Chỉ chuyển wave khi đã tiêu diệt hết quái.
        if (monsters.isEmpty()) {

            waveDelay++;

            if (waveDelay >= gp.FPS * WAVE_DELAY_SECONDS) {

                if (currentWave.getWaveNumber() >= MAX_WAVES) {
                    completed = true;
                } else {
                    nextWave();
                }
            }
        }
    }

    private SpawnPoint randomSpawnPoint() {

        // Các lối vào tương đối thông thoáng trên map.
        SpawnPoint[] points = {

            // Cạnh phải
            new SpawnPoint(gp.screenWidth + 48, 280),

            // Cạnh trên
            new SpawnPoint(580, -48),

            // Cạnh dưới
            new SpawnPoint(580, gp.screenHeight + 48),

        };

        return points[random.nextInt(points.length)];
    }

    private void spawnMonster() {

        SpawnPoint point = randomSpawnPoint();

        Monster monster;

        MonsterType[] roster = {MonsterType.DEADLINE_GHOST, MonsterType.POINT_F, MonsterType.GIAI_TICH_1,
                MonsterType.DAI_SO, MonsterType.GIAI_TICH_2, MonsterType.MIDTERM, MonsterType.GIAI_TICH_3, MonsterType.BTL};
        MonsterType type = roster[random.nextInt(Math.min(roster.length, currentWave.getWaveNumber() + 2))];
        monster = switch (type) {
            case DEADLINE_GHOST -> new DeadlineGhost(gp, point.getX(), point.getY());
            case POINT_F -> new PointFMonster(gp, point.getX(), point.getY());
            default -> new StandardMonster(gp, type, point.getX(), point.getY());
        };

        monsters.add(monster);
    }

    private void spawnBoss() {
        int x = gp.screenWidth + 48;
        monsters.add(new IceBearBoss(gp, x, 280));
    }

    private void nextWave() {

        currentWave = new Wave(
            currentWave.getWaveNumber() + 1
        );

        spawnedCount = 0;
        iceBearSpawnedCount = 0;
        spawnTimer = 0;
        waveDelay = 0;
        bulletHellBossSpawned = false;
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
