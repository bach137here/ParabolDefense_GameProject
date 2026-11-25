package game;

import entity.Damageable;
import entity.Entity;
import entity.Projectile;
import entity.defense.Defense;
import entity.monster.Monster;

import java.awt.Rectangle;

/** Kiểm tra va chạm với vùng đi được của bản đồ hiện tại, công trình phòng thủ và giữa các thực thể. */
public class CollisionChecker {
    private final GamePanel gp;

    public CollisionChecker(GamePanel gp) {
        this.gp = gp;
    }

    public boolean willCollide(Entity entity, double moveX, double moveY) {
        if (!entity.boundToPavement) {
            return false;
        }
        Rectangle hitbox = new Rectangle(entity.solidArea);
        hitbox.translate(entity.x + (int) Math.round(moveX), entity.y + (int) Math.round(moveY));
        GameMap map = entity == gp.player ? gp.activeMap()
                : entity instanceof Projectile p && p.inWorkshop ? gp.workshopMap() : gp.courtyardMap();
        if (!map.contains(hitbox)) {
            return true;
        }
        if (map == gp.courtyardMap()) {
            if (entity instanceof entity.Player && gp.gate != null && gp.gate.collidesWithPillars(hitbox)) {
                return true;
            }
            // Chặn quái không cho đi xuyên qua các công trình phòng thủ đang sống
            if (entity instanceof Monster && collidesWithDefense(hitbox)) {
                return true;
            }
        }
        return false;
    }

    /** Kiểm tra một vùng hitbox có giao với bất kỳ công trình chắn đường nào hay không. */
    public boolean collidesWithDefense(Rectangle hitbox) {
        for (Defense defense : gp.defenses) {
            if (defense.isAlive() && defense.blocksMonsters() && defense.getHitbox().intersects(hitbox)) {
                return true;
            }
        }
        return false;
    }

    public boolean isColliding(Damageable a, Damageable b) {
        if (a == null || b == null || !a.isAlive() || !b.isAlive()) {
            return false;
        }
        return a.getHitbox().intersects(b.getHitbox());
    }

    public boolean isNear(Entity source, Entity target, int range) {
        Rectangle targetHitbox = new Rectangle(
                target.x + target.solidArea.x,
                target.y + target.solidArea.y,
                target.solidArea.width,
                target.solidArea.height
        );

        targetHitbox.grow(range, range);

        Rectangle sourceHitbox = new Rectangle(
                source.x + source.solidArea.x,
                source.y + source.solidArea.y,
                source.solidArea.width,
                source.solidArea.height
        );
        return targetHitbox.intersects(sourceHitbox);
    }
}
