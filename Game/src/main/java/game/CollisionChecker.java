package game;

import entity.Entity;
import entity.Projectile;

import java.awt.Rectangle;

/** Giữ toàn bộ hitbox của entity trong vùng đi được của bản đồ hiện tại. */
public class CollisionChecker {
    private final GamePanel gp;

    public CollisionChecker(GamePanel gp) {
        this.gp = gp;
    }

    public boolean willCollide(Entity entity, double moveX, double moveY) {
        Rectangle hitbox = new Rectangle(entity.solidArea);
        hitbox.translate(entity.x + (int) Math.round(moveX), entity.y + (int) Math.round(moveY));
        GameMap map = entity == gp.player ? gp.activeMap()
                : entity instanceof Projectile p && p.inWorkshop ? gp.workshopMap() : gp.courtyardMap();
        return !map.contains(hitbox)
                || (map == gp.courtyardMap() && gp.gate.collidesWithStructure(hitbox));
    }

    public boolean isColliding(entity.Damageable a, entity.Damageable b) {
        return a.isAlive() && b.isAlive() && a.getHitbox().intersects(b.getHitbox());
    }

    public boolean isNear(Entity source, Entity target, int range){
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
