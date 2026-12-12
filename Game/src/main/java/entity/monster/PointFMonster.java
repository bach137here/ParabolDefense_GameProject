package entity.monster;


import view.Viewport;
import entity.Ally;
import entity.Damageable;
import entity.Projectile;
import entity.defense.Defense;
import game.GamePanel;
import item.LootTable;

import java.awt.Point;
import java.awt.Rectangle;

/**
 * Quái Điểm F ({@link MonsterType#POINT_F}) - vai trò {@code RANGED}:
 * giữ khoảng cách ở tuyến sau và bắn đạn giấy đỏ ({@code projectile/paper_shot_})
 * về phía công trình phòng thủ gần nhất, người chơi hoặc Cổng Parabol.
 *
 * <p>Vì đạn địch bị {@code Defense} chặn lại, việc đặt {@code Sandbag} phía trước
 * giúp che chắn rất hiệu quả cho tháp pháo và cổng trước hỏa lực của PointFMonster.
 */
public class PointFMonster extends Monster {

    private static final int RANGED_ATTACK_RANGE = 210;
    private static final int BULLET_SPEED = 5;

    public PointFMonster(GamePanel gp, int x, int y) {
        super(gp, MonsterType.POINT_F, x, y);
    }

    @Override
    protected void dropLoot() {
        gp.items.spawnAll(LootTable.POINT_F.roll(), x, y);
    }

    @Override
    public void setAction() {
        if (walkIntoArenaIfNeeded()) {
            return;
        }
        if (gp.isInCourtyard() && gp.player != null && gp.player.isAlive()) {
            Ally ally = gp.support.nearestAlly(getCenterX(), getCenterY(), RANGED_ATTACK_RANGE);
            double playerDistance = Math.hypot(
                    gp.player.getCenterX() - getCenterX(),
                    gp.player.getCenterY() - getCenterY()
            );
            if (ally == null && playerDistance <= RANGED_ATTACK_RANGE) {
                Rectangle playerReach = getHitbox();
                playerReach.grow(12, 8);
                if (playerReach.intersects(gp.player.getHitbox())) {
                    stopAndFace(gp.player.getCenterX(), gp.player.getCenterY());
                    performAttack(gp.player, 1.0);
                } else {
                    moveTowards(gp.player.getCenterX(), gp.player.getCenterY());
                }
                return;
            }
        }

        // Nếu bị chặn sát mặt thì vẫn đánh cận chiến bình thường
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

        // Sau khi vào sân, nếu tìm được mục tiêu trong tầm bắn thì đứng lại xả đạn
        if (hasEnteredMap()) {
            Damageable rangedTarget = findRangedTarget();
            if (rangedTarget != null) {
                Rectangle targetBox = rangedTarget.getHitbox();
                stopAndFace(targetBox.getCenterX(), targetBox.getCenterY());
                shootAt(targetBox.getCenterX(), targetBox.getCenterY());
                return;
            }
        }

        Point target = chooseTargetPoint();
        moveTowards(target.x, target.y);
    }

    /** Ưu tiên bắn công trình chắn phía trước, rồi mới tới cổng hoặc người chơi trong tầm. */
    private Damageable findRangedTarget() {
        double myX = getCenterX();
        double myY = getCenterY();

        Damageable best = null;
        double bestDist = RANGED_ATTACK_RANGE;

        for (Defense defense : gp.world.defenses()) {
            if (!defense.isAlive()) {
                continue;
            }
            double dist = Math.hypot(defense.getCenterX() - myX, defense.getCenterY() - myY);
            if (dist <= bestDist) {
                bestDist = dist;
                best = defense;
            }
        }
        if (best != null) {
            return best;
        }
        Ally ally = gp.support.nearestAlly(myX, myY, RANGED_ATTACK_RANGE);
        if (ally != null) return ally;

        if (gp.gate != null && gp.gate.isAlive()) {
            Rectangle gateBox = gp.gate.getHitbox();
            double gateEdgeX = gateBox.x + gateBox.width;
            double gateCenterY = Math.max(gateBox.y, Math.min(gateBox.y + gateBox.height, myY));
            if (Math.hypot(gateEdgeX - myX, gateCenterY - myY) <= RANGED_ATTACK_RANGE) {
                return gp.gate;
            }
        }

        if (gp.isInCourtyard() && gp.player != null && gp.player.isAlive()) {
            double playerDist = Math.hypot(gp.player.getCenterX() - myX, gp.player.getCenterY() - myY);
            if (playerDist <= RANGED_ATTACK_RANGE) {
                return gp.player;
            }
        }
        return null;
    }

    private void shootAt(double targetX, double targetY) {
        if (attackCooldown > 0) {
            return;
        }
        double myX = getCenterX();
        double myY = getCenterY();
        double vx = targetX - myX;
        double vy = targetY - myY;
        double dist = Math.hypot(vx, vy);
        if (dist == 0) {
            return;
        }

        double dirX = vx / dist;
        double dirY = vy / dist;
        int spawnX = (int) Math.round(myX - Viewport.TILE / 2.0);
        int spawnY = (int) Math.round(myY - Viewport.TILE / 2.0);

        gp.world.projectiles().add(new Projectile(
                gp,
                spawnX,
                spawnY,
                dirX,
                dirY,
                Projectile.Team.ENEMY_SIDE,
                "projectile/paper_shot_",
                true,
                BULLET_SPEED,
                attackPower
        ));

        attackCooldown = attackInterval;
        attackAnimation = 10;
        attackDirX = dirX;
        attackDirY = dirY;
    }
}
