package entity.monster;


import view.Viewport;
import entity.Entity;
import entity.Projectile;
import entity.defense.Defense;
import game.GamePanel;
import game.GameState;
import game.SoundEffect;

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
 */
public class BulletHellBoss extends Monster {

    private static final int STANDOFF_X = 360;
    private static final int PHASE1_RING_INTERVAL = 55;
    private static final int PHASE2_RING_INTERVAL = 75;
    private static final int BULLET_SPEED = 4;

    private int ringCooldown = 40;
    private double spiralAngle = 0.0;
    private double patrolAngle;
    private boolean enragedTriggered = false;
    private boolean initialShieldsSpawned;
    private int shieldTicks;
    private int shieldCooldown = 120;

    public BulletHellBoss(GamePanel gp, int x, int y) {
        super(gp, MonsterType.BOSS, x, y);
        maxHp = hp = 380;
    }

    public boolean isPhaseTwo() {
        return hp <= maxHp / 2;
    }

    @Override
    public boolean shieldsShots() {
        return shieldTicks > 0;
    }

    protected static final int WORKSHOP_GATE_DAMAGE = 2;

    @Override
    public boolean canDamageGate() {
        return gp.gameState == GameState.WORKSHOP;
    }

    @Override
    public void attack() {
        if (!canDamageGate() || attackCooldown > 0 || gp.gate == null || !gp.gate.isAlive()) {
            return;
        }
        gp.gate.takeDamage(WORKSHOP_GATE_DAMAGE);
        attackCooldown = attackInterval;
        attackAnimation = 12;
        SoundEffect.play("claw");
    }

    @Override
    protected void dropLoot() {
        dropBossLoot();
    }

    @Override
    public void setAction() {
        checkPlayerContact();

        if (!initialShieldsSpawned && hasEnteredMap()) {
            initialShieldsSpawned = true;
            summonShieldGuards(2);
        }
        if (shieldTicks > 0) {
            if (--shieldTicks == 0) shieldCooldown = isPhaseTwo() ? 210 : 300;
        } else if (shieldCooldown > 0) {
            shieldCooldown--;
        } else {
            shieldTicks = isPhaseTwo() ? 100 : 70;
        }

        if (ringCooldown > 0) {
            ringCooldown--;
        }

        // Kích hoạt Phase 2 một lần khi máu xuống <= 50%
        if (!enragedTriggered && isPhaseTwo()) {
            enragedTriggered = true;
            summonEscortGhosts();
            summonShieldGuards(3);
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

        // Tuần tra quanh điểm uy hiếp thay vì đứng yên sau khi tới vị trí bắn (không gây sát thương lên cổng).
        if (hasEnteredMap() && x <= STANDOFF_X) {
            patrolWhileFiring();
            return;
        }

        Point target = chooseTargetPoint();
        moveTowards(target.x, target.y);
    }

    private void patrolWhileFiring() {
        boolean phase2 = isPhaseTwo();
        patrolAngle += phase2 ? 0.035 : 0.025;
        double centerX = STANDOFF_X + 100;
        double centerY = Viewport.HEIGHT / 2.0;
        double radiusX = phase2 ? 82 : 62;
        double radiusY = phase2 ? 104 : 78;
        double targetX = Math.clamp(centerX + Math.cos(patrolAngle) * radiusX,
                Viewport.TILE, Viewport.WIDTH - Viewport.TILE);
        double targetY = Math.clamp(centerY + Math.sin(patrolAngle) * radiusY,
                Viewport.TILE, Viewport.HEIGHT - Viewport.TILE);
        moveTowards(targetX, targetY);
    }

    /** Bắn 1 vòng đạn tỏa đều 360 độ xung quanh tâm Boss. */
    private void fireBulletRing() {
        SoundEffect.play("boss_volley");
        boolean phase2 = isPhaseTwo();
        int bulletCount = phase2 ? 16 : 10;
        int interval = phase2 ? PHASE2_RING_INTERVAL : PHASE1_RING_INTERVAL;

        double centerX = getCenterX();
        double centerY = getCenterY();
        int spawnX = (int) Math.round(centerX - Viewport.TILE / 2.0);
        int spawnY = (int) Math.round(centerY - Viewport.TILE / 2.0);

        for (int i = 0; i < bulletCount; i++) {
            double angle = spiralAngle + (2.0 * Math.PI * i / bulletCount);
            double dirX = Math.cos(angle);
            double dirY = Math.sin(angle);
            gp.world.projectiles().add(new Projectile(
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
            ).setWorkshopGateDamage(WORKSHOP_GATE_DAMAGE));
        }

        spiralAngle += phase2 ? 0.35 : 0.22;
        ringCooldown = interval;
    }

    private void summonShieldGuards(int count) {
        int spawnX = Math.max(Viewport.TILE, x - Viewport.TILE - 8);
        for (int i = 0; i < count; i++) {
            int spawnY = Math.clamp(y + drawSize / 2 + (i * 2 - count + 1) * 24,
                    Viewport.TILE, Viewport.HEIGHT - Viewport.TILE);
            gp.waveManager.spawnMinion(new Specialist(gp, Specialist.Role.SHIELD, spawnX, spawnY));
        }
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
        if (alive && shieldsShots()) {
            Entity target = gp.isInCourtyard() ? gp.player : gp.gate;
            double angle = Math.atan2(target.getCenterY() - getCenterY(), target.getCenterX() - getCenterX());
            Graphics2D shield = (Graphics2D) g2.create();
            shield.translate(getCenterX(), getCenterY());
            shield.rotate(angle);
            shield.setColor(new Color(111, 220, 255, 220));
            shield.setStroke(new BasicStroke(5f));
            shield.drawArc(-drawSize / 2 - 8, -drawSize / 2 - 8,
                    drawSize + 16, drawSize + 16, -62, 124);
            shield.dispose();
        }
    }
}
