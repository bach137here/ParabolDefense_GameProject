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

    private static boolean rectsIntersect(int ax, int ay, int aw, int ah,
                                          int bx, int by, int bw, int bh) {
        return aw > 0 && ah > 0 && bw > 0 && bh > 0
                && ax < bx + bw && ax + aw > bx
                && ay < by + bh && ay + ah > by;
    }

    public boolean willCollide(Entity entity, double moveX, double moveY) {
        if (!entity.boundToPavement) {
            return false;
        }
        int hx = entity.solidArea.x + entity.x + (int) Math.round(moveX);
        int hy = entity.solidArea.y + entity.y + (int) Math.round(moveY);
        int hw = entity.solidArea.width;
        int hh = entity.solidArea.height;
        GameMap map = entity == gp.player ? gp.activeMap()
                : entity instanceof Projectile p && p.inWorkshop ? gp.workshopMap() : gp.courtyardMap();
        if (!map.contains(hx, hy, hw, hh)) {
            return true;
        }
        if (map == gp.courtyardMap()) {
            if (gp.gate != null && gp.gate.collidesWithStructure(hx, hy, hw, hh)) {
                return true;
            }
            // Chặn quái không cho đi xuyên qua các công trình phòng thủ đang sống
            if (entity instanceof Monster && collidesWithDefense(hx, hy, hw, hh)) {
                return true;
            }
        }
        return false;
    }

    /** Kiểm tra một vùng hitbox có giao với bất kỳ công trình chắn đường nào hay không (không cấp phát). */
    public boolean collidesWithDefense(int rx, int ry, int rw, int rh) {
        if (rw <= 0 || rh <= 0) {
            return false;
        }
        for (int i = 0; i < gp.world.defenses().size(); i++) {
            Defense defense = gp.world.defenses().get(i);
            if (defense.isAlive() && defense.blocksMonsters()
                    && rectsIntersect(
                            defense.x + defense.solidArea.x, defense.y + defense.solidArea.y,
                            defense.solidArea.width, defense.solidArea.height,
                            rx, ry, rw, rh)) {
                return true;
            }
        }
        return false;
    }

    /** Kiểm tra một vùng hitbox có giao với bất kỳ công trình chắn đường nào hay không. */
    public boolean collidesWithDefense(Rectangle hitbox) {
        return collidesWithDefense(hitbox.x, hitbox.y, hitbox.width, hitbox.height);
    }

    public boolean isColliding(Damageable a, Damageable b) {
        if (a == null || b == null || !a.isAlive() || !b.isAlive()) {
            return false;
        }
        if (a instanceof Entity ea && b instanceof Entity eb) {
            return rectsIntersect(
                    ea.x + ea.solidArea.x, ea.y + ea.solidArea.y, ea.solidArea.width, ea.solidArea.height,
                    eb.x + eb.solidArea.x, eb.y + eb.solidArea.y, eb.solidArea.width, eb.solidArea.height);
        }
        return a.getHitbox().intersects(b.getHitbox());
    }

    public boolean isNear(Entity source, Entity target, int range) {
        return rectsIntersect(
                target.x + target.solidArea.x - range,
                target.y + target.solidArea.y - range,
                target.solidArea.width + range * 2,
                target.solidArea.height + range * 2,
                source.x + source.solidArea.x,
                source.y + source.solidArea.y,
                source.solidArea.width,
                source.solidArea.height);
    }
}
