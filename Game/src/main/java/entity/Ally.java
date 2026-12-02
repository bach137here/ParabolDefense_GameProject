package entity;

import entity.monster.Monster;
import game.GamePanel;
import java.awt.*;

/** A courtyard follower. Steer toward nearby enemies, then return to formation. */
public final class Ally extends Entity {
    private final int slot;
    private final boolean guardian;
    private int swing, cooldown, shieldCooldown, shieldFlash;
    private int facing = 1;

    public Ally(GamePanel game, int slot, boolean guardian) {
        super(game);
        this.slot = slot;
        this.guardian = guardian;
        x = game.player.x;
        y = game.player.y;
        solidArea = new Rectangle(12,16,20,20);
        speed = guardian ? 4 : 5;
    }

    @Override public void update() {
        if (cooldown > 0) cooldown--;
        if (swing > 0) swing--;
        if (shieldCooldown > 0) shieldCooldown--;
        if (shieldFlash > 0) shieldFlash--;
        double px = gp.player.getCenterX(), py = gp.player.getCenterY();
        double formation = slot * Math.PI / 2;
        double tx = px + Math.cos(formation)*38, ty = py + Math.sin(formation)*35;
        Monster target = gp.support.nearest(getCenterX(),getCenterY(),guardian ? 105 : 150);
        if (target != null && Math.hypot(target.getCenterX()-px,target.getCenterY()-py) < (guardian ? 105 : 175)) {
            tx = target.getCenterX();
            ty = target.getCenterY();
            if (Math.hypot(tx-getCenterX(),ty-getCenterY()) < 39 && cooldown == 0) {
                target.takeDamage(guardian ? 5 : 2);
                swing = 10;
                cooldown = guardian ? 35 : 48;
            }
        }
        double distance = Math.hypot(tx-getCenterX(),ty-getCenterY());
        if (distance > (target == null ? 7 : 19)) {
            dx = (tx-getCenterX())/distance;
            dy = (ty-getCenterY())/distance;
            if (Math.abs(dx) > .1) facing = dx < 0 ? -1 : 1;
            move();
        }
        if (Math.hypot(px-getCenterX(),py-getCenterY()) > 220) {
            x = gp.player.x;
            y = gp.player.y;
        }
    }

    public boolean block() {
        if (!guardian || shieldCooldown > 0 || Math.hypot(getCenterX()-gp.player.getCenterX(),
                getCenterY()-gp.player.getCenterY()) > 85) return false;
        shieldCooldown = 180;
        shieldFlash = 18;
        return true;
    }

    @Override public void draw(Graphics2D graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(getCenterX(),getCenterY());
        g.scale(facing,1);
        g.setColor(new Color(22,30,40,82)); g.fillOval(-13,6,26,8);
        if (guardian) {
            g.drawImage(gp.assets.getImage("player/player_right_1"),-23,-37,46,51,null);
            g.setColor(new Color(233,151,184));
            g.fillPolygon(new int[]{-7,-2,-7,-14},new int[]{-13,-11,-6,-4},4);
            g.setColor(shieldCooldown == 0 ? new Color(98,218,240) : Color.GRAY);
            g.fillPolygon(new int[]{-10,0,-1,-6,-10},new int[]{-6,-6,4,9,4},5);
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
        g.dispose();
    }
}
