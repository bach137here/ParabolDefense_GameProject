package entity.defense;

import entity.Projectile;
import entity.monster.Monster;
import game.GamePanel;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

public class Autoturret extends Defense {

    public static final int MAX_HP = 15;
    public static final int COST = 40;

    private static final int RANGE = 240;
    private static final int FIRE_INTERVAL = 45;
    private int fireFlashTimer = 0;

    public Autoturret(GamePanel gp, int x, int y) {
        super(gp, x, y, MAX_HP, COST, new Rectangle(4, 8, 40, 36));
        this.attackPower = 5;
        this.direction = "right"; // Default direction
    }

    @Override
    public void setAction() {
        if(shootCooldown > 0) {
            shootCooldown--;
        }
        if(fireFlashTimer > 0) {
            fireFlashTimer--;
        }
        Monster target = findNearestMonster();
        if(target == null) return;

        double myX = x + gp.tileSize / 2.0;
        double myY = y + gp.tileSize / 2.0;
        double vx = target.getHitbox().getCenterX() - myX;
        double vy = target.getHitbox().getCenterY() - myY;

        double distance = Math.hypot(vx, vy);

        if(distance == 0) return; // Avoid division by zero

        // Normalize the vector
        double dirX = vx / distance;
        double dirY = vy / distance;

        // Determine the direction based on the normalized vector
        if(Math.abs(dirX) > Math.abs(dirY)) {
            direction = (dirX > 0) ? "right" : "left";
        } else {
            direction = (dirY > 0) ? "down" : "up";
        }

        if(shootCooldown == 0) {
            Projectile bullet = new Projectile(gp, x, y, dirX, dirY, Projectile.Team.PLAYER_SIDE, "projectile/turret_bullet", false, 9, attackPower
            );
            gp.projectiles.add(bullet);
            shootCooldown = FIRE_INTERVAL;
            fireFlashTimer = 8;
        }
    }

    private Monster findNearestMonster() {
        
        Monster nearest = null;
        double nearestDistance = RANGE;

        for(Monster monster : gp.waveManager.getMonsters()) {
            if(!monster.isAlive()) continue;
            double distance = Math.hypot(monster.x - x, monster.y - y);

            if(distance <= RANGE && distance < nearestDistance) {
                nearestDistance = distance;
                nearest = monster;
            }
        }

        return nearest;
    }

    @Override
    public void draw(Graphics2D g2) {
        int frame = (fireFlashTimer > 0) ? 2 : 1;
        BufferedImage image = gp.assets.getImage("defense/turret_" + direction + "_" + frame);
        g2.drawImage(image, x, y, gp.tileSize, gp.tileSize, null);
        drawHpBar(g2);
    }
    
}
