package game;

import entity.Entity;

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
<<<<<<< Updated upstream
        return !gp.activeMap().contains(hitbox);
=======
        if (!gp.activeMap().contains(hitbox)) {
            return true;
        }
        if (gp.isInCourtyard() && entity instanceof entity.Player && gp.gate != null && gp.gate.collidesWithStructure(hitbox)) {
            return true;
        }
        return false;
    }

    public boolean isColliding(Damageable a, Damageable b) {
        if (!a.isAlive() || !b.isAlive()) {
            return false;
        }
        return a.getHitbox().intersects(b.getHitbox());
>>>>>>> Stashed changes
    }
}
