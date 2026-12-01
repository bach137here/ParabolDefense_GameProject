package entity;

import entity.monster.Monster;
import entity.monster.Specialist;
import game.GamePanel;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/** A short-range throwable that damages every monster inside its blast radius. */
public final class Bomb extends Entity {
    public static final int BLAST_RADIUS = 96;
    public static final int DAMAGE = 26;
    private static final int FUSE_FRAMES = 34;
    private static final int EXPLOSION_FRAMES = 9;

    private int fuse = FUSE_FRAMES;
    private int explosionFrames;
    private boolean exploded;

    public Bomb(GamePanel gp, int x, int y, double directionX, double directionY) {
        super(gp);
        this.x = x;
        this.y = y;
        double length = Math.hypot(directionX, directionY);
        dx = length == 0 ? 1 : directionX / length;
        dy = length == 0 ? 0 : directionY / length;
        speed = 3;
        moving = true;
        boundToPavement = false;
        solidArea = new Rectangle(18, 18, 12, 12);
    }

    @Override
    public void update() {
        if (exploded) {
            if (--explosionFrames <= 0) alive = false;
            return;
        }
        x += (int) Math.round(dx * speed);
        y += (int) Math.round(dy * speed);
        if (--fuse <= 0) explode();
    }

    private void explode() {
        exploded = true;
        explosionFrames = EXPLOSION_FRAMES;
        moving = false;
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
            g.setColor(new Color(25, 31, 34, 100));
            g.fillOval(x + 12, y + 27, 24, 9);
            g.setColor(new Color(52, 61, 64));
            g.fillOval(x + 12, y + 12, 24, 24);
            g.setColor(new Color(132, 145, 138));
            g.fillOval(x + 16, y + 14, 15, 13);
            g.setColor(new Color(239, 177, 61));
            g.fillRect(x + 22, y + 8, 6, 7);
            g.setColor(new Color(255, 221, 114));
            g.drawLine(x + 27, y + 9, x + 32, y + 5);
            if (fuse < 12 && fuse % 4 < 2) {
                g.setColor(Color.ORANGE);
                g.fillOval(x + 29, y + 1, 7, 7);
            }
        }
        g.dispose();
    }
}
