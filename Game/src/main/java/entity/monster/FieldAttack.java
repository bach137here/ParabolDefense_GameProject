package entity.monster;

import entity.Ally;
import game.GamePanel;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/** Enemy attack effects persist independently of the monster that fired them. */
public final class FieldAttack {
    public enum Kind { ROCKET, CORN, MINE }
    private final Kind kind;
    private final double sx, sy, tx, ty;
    private int age;
    private boolean detonated;
    private int flash;

    public FieldAttack(Kind kind, double sx, double sy, double tx, double ty) {
        this.kind=kind; this.sx=sx; this.sy=sy; this.tx=tx; this.ty=ty;
    }

    private boolean near(Rectangle b, double radius) {
        double nx = Math.clamp(tx,b.x,b.getMaxX()), ny = Math.clamp(ty,b.y,b.getMaxY());
        return Math.hypot(tx-nx,ty-ny)<=radius;
    }
    private int duration() { return kind==Kind.ROCKET ? 34 : 66; }
    private int radius() { return switch(kind) {case CORN -> 72; case MINE -> 52; case ROCKET -> 40;}; }

    public boolean update(GamePanel gp) {
        if (detonated) return --flash > 0;
        age++;
        entity.defense.BattleMecha controlledMecha = gp.controlledMecha();
        boolean playerDodging = controlledMecha != null
                ? controlledMecha.isDodgeActive() : gp.player.isDodgeActive();
        Rectangle triggerBox = controlledMecha != null ? controlledMecha.getHitbox() : gp.player.getHitbox();
        boolean hit = kind==Kind.MINE
                ? age>=45 && gp.isInCourtyard() && !playerDodging && near(triggerBox,32)
                : age>=duration();
        if (hit) {
            int damage = kind==Kind.CORN ? 5 : 3;
            if (gp.isInCourtyard()) {
                for (Ally ally : gp.support.allies()) {
                    if (ally.alive && near(ally.getHitbox(), radius())) ally.takeDamage(damage);
                }
                if (controlledMecha == null && near(gp.player.getHitbox(), radius())) {
                    if (gp.player.isDodgeActive()) gp.player.onPerfectSkillDodge();
                    else gp.player.takeDamage(damage);
                }
            }
            for (var d : gp.world.defenses()) if (d.alive && near(d.getHitbox(),radius())) {
                if (d instanceof entity.defense.BattleMecha mecha && mecha.isPiloted() && mecha.isDodgeActive()) {
                    mecha.onPerfectSkillDodge();
                } else {
                    d.takeDamage(damage);
                }
            }
            if (near(gp.gate.getHitbox(),radius())) gp.gate.takeDamage(damage);
            detonated=true; flash=12;
        }
        return age<420;
    }

    public void draw(Graphics2D g) {
        int x=(int)tx, y=(int)ty, r=radius();
        Color accent=kind==Kind.CORN ? new Color(251,204,76) : new Color(255,111,79);
        if (detonated) {
            g.setColor(new Color(accent.getRed(),accent.getGreen(),accent.getBlue(),12*flash));
            g.fillOval(x-r,y-r,2*r,2*r);return;
        }
        if (kind==Kind.MINE) {
            g.setColor(new Color(42,50,52));g.fillOval(x-13,y-6,26,13);
            g.setColor(age<45 ? Color.GRAY : age%24<12 ? Color.RED : Color.ORANGE);
            g.fillRect(x-3,y-5,6,5);return;
        }
        g.setColor(new Color(accent.getRed(),accent.getGreen(),accent.getBlue(),60));
        g.fillOval(x-r,y-r,r*2,r*2);
        g.setColor(accent);g.drawOval(x-r,y-r,r*2,r*2);
        double t=Math.min(1,(double)age/duration());
        int px=(int)(sx+(tx-sx)*t), py=(int)(sy+(ty-sy)*t);
        if (kind==Kind.CORN) {
            py-=(int)(300*t*(1-t));
            g.setColor(new Color(70,140,79));g.fillOval(px-9,py+1,17,10);
            g.setColor(accent);g.fillOval(px-6,py-10,12,19);
            g.setColor(new Color(157,111,50));g.drawLine(px-4,py,px+4,py);
        } else {
            Graphics2D rocket=(Graphics2D)g.create();rocket.translate(px,py);
            rocket.rotate(Math.atan2(ty-sy,tx-sx));
            rocket.setColor(accent);rocket.fillPolygon(new int[]{-18,-5,-5},new int[]{0,-4,4},3);
            rocket.setColor(Color.LIGHT_GRAY);rocket.fillRect(-6,-3,12,7);
            rocket.setColor(accent);rocket.fillPolygon(new int[]{5,13,5},new int[]{-4,0,4},3);rocket.dispose();
        }
    }
}
