package entity;

import entity.monster.Monster;
import game.GamePanel;
import java.awt.*;

/** Fragile support allies that orbit the player and attack nearby enemies. */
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
        maxHp = hp = guardian ? 6 : 4;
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
        double formation = slot * Math.PI / 2 + orbitAngle;
        orbitAngle = (orbitAngle + 0.018) % (Math.PI * 2);
        double tx = px + Math.cos(formation) * 38;
        double ty = py + Math.sin(formation) * 35;
        double distance = Math.hypot(tx - getCenterX(), ty - getCenterY());

        if (Math.hypot(px - getCenterX(), py - getCenterY()) > 180) {
            x = gp.player.x;
            y = gp.player.y;
        } else if (distance > 4) {
            dx = (tx - getCenterX()) / distance;
            dy = (ty - getCenterY()) / distance;
            moving = true;
            if (Math.abs(dx) > .1) facing = dx < 0 ? -1 : 1;
            move();
        } else {
            dx = dy = 0;
            moving = false;
        }

        Monster target = gp.support.nearest(getCenterX(), getCenterY(), 58);
        if (target != null && cooldown == 0) {
            target.takeDamage(guardian ? 2 : 1);
            swing = 10;
            cooldown = guardian ? 75 : 90;
        }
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
            drawPartnerPlaceholder(g);
            g.setColor(shieldCooldown == 0 ? new Color(98,218,240) : Color.GRAY);
            g.fillPolygon(new int[]{-17,-7,-8,-13,-18},new int[]{-8,-8,3,9,3},5);
            g.setColor(new Color(205,248,255));
            g.drawPolygon(new int[]{-17,-7,-8,-13,-18},new int[]{-8,-8,3,9,3},5);
        } else {
            g.setColor(new Color(89,197,174)); g.fillOval(-10,-12,20,21);
            g.setColor(new Color(255,216,124)); g.fillPolygon(new int[]{-7,0,7},new int[]{-8,-19,-8},3);
            g.setColor(Color.WHITE); g.fillOval(2,-6,4,4);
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

    private void drawPartnerPlaceholder(Graphics2D g) {
        g.setColor(new Color(44, 47, 63));
        g.fillArc(-9, -31, 18, 15, 0, 180);
        g.setColor(new Color(228, 178, 143));
        g.fillOval(-7, -28, 14, 16);
        g.setColor(new Color(44, 47, 63));
        g.fillArc(-8, -30, 16, 10, 0, 180);
        g.setColor(new Color(45, 48, 57));
        g.fillOval(-3, -21, 2, 2);
        g.fillOval(3, -21, 2, 2);
        g.setColor(new Color(39, 54, 75));
        g.fillRect(-3, -13, 6, 5);
        g.setColor(new Color(61, 111, 164));
        g.fillRoundRect(-10, -11, 20, 20, 7, 7);
        g.setColor(new Color(191, 224, 241));
        g.fillPolygon(new int[]{-4, 0, 4}, new int[]{-10, -5, -10}, 3);
        g.setColor(new Color(42, 56, 82));
        g.drawLine(-5, 8, -7, 17);
        g.drawLine(5, 8, 7, 17);
        g.drawLine(-7, 17, -10, 18);
        g.drawLine(7, 17, 10, 18);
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
