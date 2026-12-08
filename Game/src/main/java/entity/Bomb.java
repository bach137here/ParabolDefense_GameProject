package entity;

import entity.monster.Monster;
import entity.monster.Specialist;
import game.GamePanel;
import game.SoundEffect;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/** A stationary mine triggered by contact with a grounded enemy. */
public final class Bomb extends Entity {
    public static final int BLAST_RADIUS = 96;
    public static final int DAMAGE = 26;
    private static final int EXPLOSION_FRAMES = 9;

    private int pulse;
    private int explosionFrames;
    private boolean exploded;

    public Bomb(GamePanel gp, int x, int y) {
        super(gp);
        this.x = x;
        this.y = y;
        boundToPavement = false;
        solidArea = new Rectangle(18, 18, 12, 12);
    }

    @Override
    public void update() {
        if (exploded) {
            if (--explosionFrames <= 0) alive = false;
            return;
        }
        pulse = (pulse + 1) % 60;
        Rectangle trigger = getHitbox();
        for (Monster monster : gp.waveManager.getMonsters()) {
            if (monster.alive && !(monster instanceof Specialist s && s.airborne())
                    && trigger.intersects(monster.getHitbox())) {
                explode();
                break;
            }
        }
    }

    private void explode() {
        exploded = true;
        explosionFrames = EXPLOSION_FRAMES;
        moving = false;
        SoundEffect.play("explosion");
        double centerX = getCenterX();
        double centerY = getCenterY();
        for (Monster monster : gp.waveManager.getMonsters()) {
            if (!monster.isAlive()) continue;
            if (monster instanceof Specialist specialist && specialist.airborne()) continue;
            if (Math.hypot(monster.getCenterX() - centerX, monster.getCenterY() - centerY) <= BLAST_RADIUS) {
                monster.takeDamage(DAMAGE);
            }
        }
    }

    @Override
    public void draw(Graphics2D graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        int cx = (int) Math.round(getCenterX());
        int cy = (int) Math.round(getCenterY());
        if (exploded) {
            int radius = BLAST_RADIUS * (EXPLOSION_FRAMES - explosionFrames + 1) / EXPLOSION_FRAMES;
            g.setColor(new Color(255, 175, 58, 55));
            g.fillOval(cx - radius, cy - radius, radius * 2, radius * 2);
            g.setColor(new Color(255, 224, 126, 205));
            g.setStroke(new BasicStroke(4f));
            g.drawOval(cx - radius, cy - radius, radius * 2, radius * 2);
        } else {
            g.drawImage(gp.assets.getImage("items/bomb"), cx - 17, cy - 15, 34, 30, null);
            g.setColor(pulse < 30 ? Color.ORANGE : Color.RED);
            g.fillOval(cx-2, cy-4, 4, 4);
        }
        g.dispose();
    }
}
