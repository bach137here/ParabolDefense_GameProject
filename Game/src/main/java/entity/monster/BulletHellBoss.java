package entity.monster;

import entity.Projectile;
import entity.defense.Defense;
import game.GamePanel;
import item.LootTable;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;

/**
 * Trùm Thi Cuối Kỳ ({@link MonsterType#BOSS}) - kích thước 96x96, sở hữu cơ chế 2 Phase:
 * <ul>
 *     <li><b>Phase 1 (HP > 50%)</b>: tiến tới khoảng cách ~360px trước cổng (phá công trình nếu bị chặn),
 *         định kỳ bắn vòng 8 viên đạn lửa chữ F ({@code projectile/boss_bullet_}) xoay góc.</li>
 *     <li><b>Phase 2 (HP <= 50% - Cuồng nộ)</b>: tỏa hào quang đỏ, bắn vòng 12 viên nhanh hơn và
 *         triệu hồi một đợt {@link DeadlineGhost} hộ vệ.</li>
 * </ul>
 *
 * <p>TODO (Mở rộng): Có thể thêm Phase 3 (HP <= 20%) bắn xoắn ốc liên hoàn hoặc kỹ năng lướt phá bao cát.
 */
public class BulletHellBoss extends Monster {

    private static final int STANDOFF_X = 360;
    private static final int PHASE1_RING_INTERVAL = 105;
    private static final int PHASE2_RING_INTERVAL = 75;
    private static final int BULLET_SPEED = 4;

    private int ringCooldown = 60;
    private double spiralAngle = 0.0;
    private boolean enragedTriggered = false;

    public BulletHellBoss(GamePanel gp, int x, int y) {
        super(gp, MonsterType.BOSS, x, y);
        maxHp = hp = 140;
    }

    public boolean isPhaseTwo() {
        return hp <= maxHp / 2;
    }

    @Override
    protected void dropLoot() {
        gp.items.spawnAll(LootTable.BOSS.roll(), x, y);
    }

    @Override
    public void setAction() {
        checkPlayerContact();

        if (ringCooldown > 0) {
            ringCooldown--;
        }

        // Kích hoạt Phase 2 một lần khi máu xuống <= 50%
        if (!enragedTriggered && isPhaseTwo()) {
            enragedTriggered = true;
            summonEscortGhosts();
        }

        // Bắn đạn vòng khi đã bước vào sân trường
        if (hasEnteredMap() && ringCooldown == 0) {
            fireBulletRing();
        }

        // Nếu bị công trình chặn đường thì vẫn đập công trình
        Defense blockingDefense = findBlockingDefense();
        if (blockingDefense != null) {
            stopAndFace(blockingDefense.getCenterX(), blockingDefense.getCenterY());
            performAttack(blockingDefense, defenseDamageMultiplier);
            return;
        }

        if (isInGateAttackRange()) {
            Rectangle gateBox = gp.gate.getHitbox();
            stopAndFace(gateBox.getCenterX(), gateBox.getCenterY());
            performAttack(gp.gate, 1.0);
            return;
        }

        // Dừng ở vị trí uy hiếp trước cổng để xả đạn vòng nếu chưa tới gần cổng hơn nữa
        if (hasEnteredMap() && x <= STANDOFF_X) {
            Rectangle gateBox = gp.gate.getHitbox();
            stopAndFace(gateBox.getCenterX(), gateBox.getCenterY());
            return;
        }

        Point target = chooseTargetPoint();
        moveTowards(target.x, target.y);
    }

    /** Bắn 1 vòng đạn tỏa đều 360 độ xung quanh tâm Boss. */
    private void fireBulletRing() {
        boolean phase2 = isPhaseTwo();
        int bulletCount = phase2 ? 16 : 10;
        int interval = phase2 ? PHASE2_RING_INTERVAL : PHASE1_RING_INTERVAL;

        double centerX = getCenterX();
        double centerY = getCenterY();
        int spawnX = (int) Math.round(centerX - gp.tileSize / 2.0);
        int spawnY = (int) Math.round(centerY - gp.tileSize / 2.0);

        for (int i = 0; i < bulletCount; i++) {
            double angle = spiralAngle + (2.0 * Math.PI * i / bulletCount);
            double dirX = Math.cos(angle);
            double dirY = Math.sin(angle);
            gp.projectiles.add(new Projectile(
                    gp,
                    spawnX,
                    spawnY,
                    dirX,
                    dirY,
                    Projectile.Team.ENEMY_SIDE,
                    "projectile/boss_bullet_",
                    true,
                    BULLET_SPEED,
                    1
            ));
        }

        spiralAngle += phase2 ? 0.35 : 0.22;
        ringCooldown = interval;
    }

    /** Triệu hồi 2 hồn ma Deadline hộ vệ khi bước vào Phase 2. */
    private void summonEscortGhosts() {
        int spawnX = Math.max(180, x - 36);
        gp.waveManager.spawnMinion(new DeadlineGhost(gp, spawnX, Math.max(120, y - 24)));
        gp.waveManager.spawnMinion(new DeadlineGhost(gp, spawnX, Math.min(440, y + drawSize - 24)));
    }

    @Override
    public void draw(Graphics2D g2) {
        if (alive && isPhaseTwo()) {
            // Hào quang đỏ báo hiệu Boss đang trong trạng thái cuồng nộ Phase 2
            Graphics2D auraG = (Graphics2D) g2.create();
            auraG.setColor(new Color(255, 50, 50, 55));
            auraG.fillOval(x + 6, y + drawSize - 24, drawSize - 12, 22);
            auraG.setColor(new Color(255, 90, 90, 170));
            auraG.setStroke(new BasicStroke(2f));
            auraG.drawOval(x + 6, y + drawSize - 24, drawSize - 12, 22);
            auraG.dispose();
        }
        super.draw(g2);
    }
}
