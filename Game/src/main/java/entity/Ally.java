package entity;

import entity.monster.Monster;
import game.GamePanel;
import java.awt.*;

/** Support allies that follow the player and attack nearby enemies. */
public final class Ally extends Entity {
    private static final int GUARDIAN_DISTANCE = 35;
    // Positions are stored in whole pixels, so allow for rounding on diagonal steps.
    private static final double DISTANCE_TOLERANCE = 0.75;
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

    @Override public void update() {
        if (!alive) return;
        if (cooldown > 0) cooldown--;
        if (swing > 0) swing--;
        if (shieldCooldown > 0) shieldCooldown--;
        if (shieldFlash > 0) shieldFlash--;
        double px = gp.player.getCenterX(), py = gp.player.getCenterY();
        if (guardian) {
            updateGuardianPosition(px, py);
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

    private void updateGuardianPosition(double px, double py) {
        double offsetX = getCenterX() - px;
        double offsetY = getCenterY() - py;
        double distance = Math.hypot(offsetX, offsetY);
        if (distance > 180) {
            x = (int) Math.round(x - offsetX);
            y = (int) Math.round(y - offsetY);
            offsetX = getCenterX() - px;
            offsetY = getCenterY() - py;
            distance = Math.hypot(offsetX, offsetY);
        }
        double correction = GUARDIAN_DISTANCE - distance;
        if (Math.abs(correction) <= DISTANCE_TOLERANCE || movementSpeed() <= 0) {
            stopMoving();
            return;
        }
        double step = Math.clamp(correction / movementSpeed(), -1, 1);
        steer(distance == 0 ? facing * step : offsetX / distance * step,
                distance == 0 ? 0 : offsetY / distance * step);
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
        drawHealthBar(g);
        g.dispose();
    }

    private void drawHealthBar(Graphics2D g) {
        int width = 28;
        int y = guardian ? -43 : -25;
        double ratio = Math.max(0.0, (double) hp / maxHp);
        g.setColor(new Color(20, 20, 28, 210));
        g.fillRect(-width / 2 - 1, y - 1, width + 2, 6);
        g.setColor(Color.DARK_GRAY);
        g.fillRect(-width / 2, y, width, 4);
        g.setColor(ratio > 0.5 ? new Color(65, 205, 95) : new Color(225, 65, 65));
        g.fillRect(-width / 2, y, (int) Math.round(width * ratio), 4);
    }
}
