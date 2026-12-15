package entity;


import view.Viewport;
import entity.monster.Monster;
import game.GamePanel;
import java.awt.*;

/** Support allies that follow the player and attack nearby enemies. */
public final class Ally extends Entity {

    private final int slot;
    private final boolean guardian;
    private int swing, cooldown, shieldCooldown, shieldFlash;
    private int facing = 1;
    private double orbitAngle;

    public Ally(GamePanel game, int slot, boolean guardian) {
        super(game);
        this.slot = slot;
        this.guardian = guardian;
        maxHp = hp = guardian ? 20 : 4;
        x = game.player.x;
        y = game.player.y;
        solidArea = new Rectangle(12,16,20,20);
        speed = 3;
    }

    @Override
    protected boolean isDemoInvulnerable() {
        return true;
    }

    @Override public void update() {
        if (!alive) return;
        if (cooldown > 0) cooldown--;
        if (swing > 0) swing--;
        if (shieldCooldown > 0) shieldCooldown--;
        if (shieldFlash > 0) shieldFlash--;
        double px = gp.player.getCenterX(), py = gp.player.getCenterY();
        if (guardian) {
            updateIndependentPosition();
        } else {
            updateOrbit(px, py);
        }

        Monster target = gp.support.nearest(getCenterX(), getCenterY(), guardian ? 80 : 58);
        if (target != null && cooldown == 0) {
            target.takeDamage(guardian ? 2 : 1);
            swing = 10;
            cooldown = guardian ? 75 : 90;
        }
    }

    private void updateIndependentPosition() {
        Monster target = gp.support.nearest(getCenterX(), getCenterY(),
                Math.hypot(Viewport.WIDTH, Viewport.HEIGHT));
        if (target == null || Math.hypot(target.getCenterX() - getCenterX(),
                target.getCenterY() - getCenterY()) <= 70) {
            stopMoving();
            return;
        }
        double distance = Math.hypot(target.getCenterX() - getCenterX(),
                target.getCenterY() - getCenterY());
        steer((target.getCenterX() - getCenterX()) / distance,
                (target.getCenterY() - getCenterY()) / distance);
    }

    private void updateOrbit(double px, double py) {
        double formation = slot * Math.PI / 2 + orbitAngle;
        orbitAngle = (orbitAngle + 0.018) % (Math.PI * 2);
        double tx = px + Math.cos(formation) * 38;
        double ty = py + Math.sin(formation) * 35;
        double distance = Math.hypot(tx - getCenterX(), ty - getCenterY());

        if (Math.hypot(px - getCenterX(), py - getCenterY()) > 180) {
            x = gp.player.x;
            y = gp.player.y;
        } else if (distance > 4) {
            steer((tx - getCenterX()) / distance, (ty - getCenterY()) / distance);
        } else {
            stopMoving();
        }
    }

    private void steer(double directionX, double directionY) {
        dx = directionX;
        dy = directionY;
        moving = true;
        if (Math.abs(dx) > .1) facing = dx < 0 ? -1 : 1;
        move();
    }

    private void stopMoving() {
        dx = dy = 0;
        moving = false;
    }

    public boolean block() {
        if (!alive || !guardian || shieldCooldown > 0 || Math.hypot(getCenterX()-gp.player.getCenterX(),
                getCenterY()-gp.player.getCenterY()) > 85) return false;
        shieldCooldown = 180;
        shieldFlash = 18;
        return true;
    }

    @Override public void draw(Graphics2D graphics) {
        if (!alive) return;
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(getCenterX(),getCenterY());
        g.scale(facing,1);
        g.setColor(new Color(22,30,40,82)); g.fillOval(-13,6,26,8);
        if (guardian) {
            g.drawImage(gp.assets.getImage("support/companion"), -15, -32, 30, 52, null);
            g.setColor(shieldCooldown == 0 ? new Color(98,218,240) : Color.GRAY);
            g.fillPolygon(new int[]{-17,-7,-8,-13,-18},new int[]{-8,-8,3,9,3},5);
            g.setColor(new Color(205,248,255));
            g.drawPolygon(new int[]{-17,-7,-8,-13,-18},new int[]{-8,-8,3,9,3},5);
        } else {
            g.drawImage(gp.assets.getImage("support/hust_spirit"), -14, -20, 28, 28, null);
        }
        if (guardian || swing > 0) {
            g.setColor(new Color(215,246,255)); g.setStroke(new BasicStroke(3));
            g.drawLine(7,1, swing > 0 ? 30 : 17, swing > 0 ? swing-8 : -15);
            if (swing > 0) g.drawArc(1,-20,30,28,-55,115);
        }
        if (shieldFlash > 0) {
            g.setColor(new Color(124,226,255,170)); g.drawOval(-18,-30,38,46);
        }
        g.dispose();
    }
}
