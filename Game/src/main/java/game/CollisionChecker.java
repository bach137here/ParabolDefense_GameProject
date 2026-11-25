package game;

import entity.Entity;
import entity.Player;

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
        if (!gp.activeMap().contains(hitbox)) {
            return true;
        }
        return gp.isInCourtyard() && entity instanceof Player && gp.gate.collidesWithStructure(hitbox);
    }
}
