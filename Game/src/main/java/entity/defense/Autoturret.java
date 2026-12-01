package entity.defense;

import entity.Projectile;
import entity.monster.Monster;
import game.GamePanel;
import item.ItemType;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

/**
 * Tháp pháo tự động (AutoTurret): tự động xoay nòng theo 4 hướng và bắn đạn về phía quái trong tầm.
 *
 * <p>Cải tiến so với bản sơ khai:
 * <ul>
 *     <li>Đo tầm bắn và xuất phát đạn từ <b>tâm hitbox</b> thay vì góc trên-trái (x, y).</li>
 *     <li>Hỗ trợ 3 chế độ ưu tiên mục tiêu ({@link TargetPriority}) có thể đổi bằng phím {@code T}.</li>
 *     <li>Hỗ trợ nâng cấp Lv.1 -> Lv.3 tăng sát thương, tầm bắn và tốc độ bắn.</li>
 * </ul>
 *
 * <p>TODO (Mở rộng): Theo khuôn mẫu lớp này, có thể tạo thêm:
 * <ul>
 *     <li>{@code SlowTower}: bắn đạn {@code projectile/ice_shot_} với hiệu ứng {@code applySlow}.</li>
 *     <li>{@code TeslaTower}: phóng sét lan AOE nhiều quái quanh tâm dùng {@code projectile/electric_bullet_}.</li>
 *     <li>{@code SniperTower}: tầm rất xa, bắn chậm nhưng sát thương cực cao ưu tiên {@code HIGHEST_HP}.</li>
 * </ul>
 */
public class Autoturret extends Defense {

    /** Chế độ chọn mục tiêu của tháp pháo. */
    public enum TargetPriority {
        NEAREST_TO_GATE("Gần cổng nhất"),
        CLOSEST("Gần tháp nhất"),
        HIGHEST_HP("Máu cao nhất");

        private final String label;

        TargetPriority(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }

        public TargetPriority next() {
            TargetPriority[] values = values();
            return values[(ordinal() + 1) % values.length];
        }
    }

    public static final int MAX_HP = 15;
    public static final int COST = 40;

    private int range = 240;
    private int fireInterval = 36;
    private int fireFlashTimer = 0;
    private TargetPriority targetPriority = TargetPriority.NEAREST_TO_GATE;

    public Autoturret(GamePanel gp, int x, int y) {
        super(gp, x, y, MAX_HP, COST, new Rectangle(4, 8, 40, 36));
        this.attackPower = 3;
        this.direction = "right"; // Hướng mặc định khi chưa có mục tiêu
    }

    public TargetPriority getTargetPriority() {
        return targetPriority;
    }

    /** Chuyển sang chế độ ưu tiên mục tiêu tiếp theo (nhấn T khi đứng cạnh tháp). */
    public void cycleTargetPriority() {
        targetPriority = targetPriority.next();
    }

    @Override
    protected void onUpgrade() {
        maxHp += 8;
        attackPower += 2;
        range += 35;
        fireInterval = Math.max(18, fireInterval - 8);
    }

    @Override
    public int getRange() {
        return range;
    }

    @Override
    public String getDisplayName() {
        return "Tháp pháo";
    }

    @Override
    public String getStatusText() {
        return "Tháp pháo Lv." + level + " | DMG:" + (attackPower + gp.player.equipment.count(item.EquipmentType.AUTO_CARD)) + " | Ngắm: " + targetPriority.getLabel();
    }

    @Override
    public void setAction() {
        if (shootCooldown > 0) {
            shootCooldown--;
        }
        if (fireFlashTimer > 0) {
            fireFlashTimer--;
        }

        Monster target = findTarget();
        if (target == null) {
            return;
        }

        double myX = getCenterX();
        double myY = getCenterY();
        double vx = target.getCenterX() - myX;
        double vy = target.getCenterY() - myY;
        double distance = Math.hypot(vx, vy);

        if (distance == 0) {
            return; // Tránh chia cho 0 khi trùng tâm
        }

        // Chuẩn hóa vector hướng bắn
        double dirX = vx / distance;
        double dirY = vy / distance;

        // Xác định hướng sprite 4 chiều dựa theo thành phần vector lớn hơn
        if (Math.abs(dirX) > Math.abs(dirY)) {
            direction = (dirX > 0) ? "right" : "left";
        } else {
            direction = (dirY > 0) ? "down" : "up";
        }

        if (shootCooldown == 0) {
            // Đạn có hitbox đặt ở giữa ô 48x48 nên xuất phát sao cho tâm đạn trùng tâm tháp
            int spawnX = (int) Math.round(myX - gp.tileSize / 2.0);
            int spawnY = (int) Math.round(myY - gp.tileSize / 2.0);
            Projectile bullet = new Projectile(
                    gp,
                    spawnX,
                    spawnY,
                    dirX,
                    dirY,
                    Projectile.Team.PLAYER_SIDE,
                    "projectile/turret_bullet",
                    false,
                    9,
                    attackPower + gp.player.equipment.count(item.EquipmentType.AUTO_CARD)
            );
            gp.projectiles.add(bullet);
            shootCooldown = fireInterval;
            fireFlashTimer = 8;
        }
    }

    /** Tìm quái hợp lệ trong tầm bắn theo chế độ ưu tiên hiện tại. */
    private Monster findTarget() {
        Monster best = null;
        double bestScore = Double.MAX_VALUE;
        double myX = getCenterX();
        double myY = getCenterY();

        for (Monster monster : gp.waveManager.getMonsters()) {
            if (!monster.isAlive()) {
                continue;
            }
            double dist = Math.hypot(monster.getCenterX() - myX, monster.getCenterY() - myY);
            if (dist > range) {
                continue;
            }

            // Quy ước điểm nhỏ hơn = được ưu tiên hơn
            double score = switch (targetPriority) {
                case NEAREST_TO_GATE -> monster.getCenterX(); // Cổng ở bên trái nên X nhỏ hơn là nguy hiểm hơn
                case CLOSEST -> dist;
                case HIGHEST_HP -> -monster.hp * 1000.0 + dist;
            };

            if (best == null || score < bestScore) {
                bestScore = score;
                best = monster;
            }
        }

        return best;
    }

    @Override
    public void draw(Graphics2D g2) {
        if (gp.debugMode) {
            drawRange(g2, new Color(70, 175, 255, 28), new Color(70, 175, 255, 110));
        }
        int frame = (fireFlashTimer > 0) ? 2 : 1;
        BufferedImage image = gp.assets.getImage("defense/turret_" + direction + "_" + frame);
        g2.drawImage(image, x, y, gp.tileSize, gp.tileSize, null);
        drawHpBar(g2);
    }

    @Override
    public ItemType getItemType() {
        return ItemType.AUTOTURRET;
    }
}
