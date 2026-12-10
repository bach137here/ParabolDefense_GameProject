package game;

import entity.Ally;
import entity.monster.Monster;
import entity.monster.Specialist;
import item.EquipmentType;
import java.awt.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Simulation for crafted allies, poison and delayed area strikes. */
public final class BattleSupport {
    private final GamePanel gp;
    private final List<Ally> allies = new ArrayList<>();
    private final List<Strike> strikes = new ArrayList<>();
    private final List<Arc> arcs = new ArrayList<>();
    private int tick, shake;
    private Ally guardian;
    private boolean guardianSpawned;
    private boolean spiritsSpawned;

    private static final Color SPELL_FILL = new Color(81, 201, 145, 38);
    private static final Color SPELL_ARC = new Color(115, 235, 159, 152);
    private static final Color LIGHTNING_ARC = new Color(168, 248, 255);
    private final List<Ally> alliesView = Collections.unmodifiableList(allies);

    BattleSupport(GamePanel gp) { this.gp = gp; }

    public void reset() {
        allies.clear(); strikes.clear(); arcs.clear();
        guardian = null;
        guardianSpawned = false;
        spiritsSpawned = false;
        tick = shake = 0;
    }

    public List<Ally> allies() { return alliesView; }
    public boolean block() { return gp.isInCourtyard() && guardian != null && guardian.block(); }
    public int shakeOffset() { return shake > 0 ? (shake % 4 < 2 ? 2 : -2) : 0; }
    public void quake(int x, int y) { strikes.add(new Strike(x,y,x,y,0,72,14)); shake = 9; }
    public void artilleryStrike(int sx, int sy, int x, int y) {
        strikes.add(new Strike(sx, sy, x, y, gp.FPS, 56, 16));
    }
    public void arc(Monster from, Monster to) {
        arcs.add(new Arc((int)from.getCenterX(),(int)from.getCenterY(),(int)to.getCenterX(),(int)to.getCenterY(),tick+9));
    }

    private boolean owns(EquipmentType type) { return gp.player.equipment.count(type) > 0; }
    private static boolean grounded(Monster m) { return m.alive && !(m instanceof Specialist s && s.airborne()); }
    public Monster nearest(double x,double y,double range) {
        Monster result = null;
        for (Monster m : gp.waveManager.getMonsters()) {
            if (!grounded(m)) continue;
            double distance = Math.hypot(m.getCenterX()-x,m.getCenterY()-y);
            if (distance < range) { range = distance; result = m; }
        }
        return result;
    }

    public Ally nearestAlly(double x, double y, double range) {
        Ally result = null;
        for (Ally ally : allies) {
            if (!ally.alive) continue;
            double distance = Math.hypot(ally.getCenterX() - x, ally.getCenterY() - y);
            if (distance < range) { range = distance; result = ally; }
        }
        return result;
    }

    void update() {
        tick++;
        if (shake > 0) shake--;
        arcs.removeIf(a -> tick >= a.until);
        if (gp.isInCourtyard()) {
            if (owns(EquipmentType.COMPANION) && !guardianSpawned) {
                guardianSpawned = true;
                guardian = new Ally(gp,3,true);
                allies.add(guardian);
            }
            if (owns(EquipmentType.HUST_HEART) && !spiritsSpawned) {
                spiritsSpawned = true;
                for (int i=0;i<3;i++) allies.add(new Ally(gp,i,false));
            }
            for (Ally ally : allies) ally.update();
            allies.removeIf(ally -> !ally.alive);
            if (guardian != null && !guardian.alive) guardian = null;
            int px=(int)gp.player.getCenterX(), py=(int)gp.player.getCenterY();
            if (owns(EquipmentType.SPELLBOOK)) {
                for (Monster m : gp.waveManager.getMonsters()) {
                    if (grounded(m) && Math.hypot(m.getCenterX()-px,m.getCenterY()-py)<=89) {
                        m.applySlow(.55,12);
                        if (tick % 30 == 0) m.takeDamage(2);
                    }
                }
            }

        }
        strikes.removeIf(strike -> !strike.advance());
    }

    void draw(Graphics2D g) {
        if (owns(EquipmentType.SPELLBOOK)) {
            int x=(int)gp.player.getCenterX(), y=(int)gp.player.getCenterY();
            g.setColor(SPELL_FILL); g.fillOval(x-89,y-89,178,178);
            g.setColor(SPELL_ARC);
            for(int i=0;i<5;i++) g.drawArc(x-89,y-89,178,178,tick/2+i*72,48);
        }
        for (Strike strike : strikes) strike.draw(g);
    }

    void drawArcs(Graphics2D g) {
        g.setColor(LIGHTNING_ARC);
        for (Arc a : arcs) {
            int mx=(a.x+a.tx)/2, my=(a.y+a.ty)/2;
            g.drawPolyline(new int[]{a.x,mx-4,mx+5,a.tx},new int[]{a.y,my-7,my+6,a.ty},4);
        }
    }
    private record Arc(int x,int y,int tx,int ty,int until) {}

    private final class Strike {
        final int sx,sy,x,y,flight,radius,damage;
        int age;
        Strike(int sx,int sy,int x,int y,int flight,int radius,int damage) {
            this.sx=sx; this.sy=sy; this.x=x; this.y=y;
            this.flight=flight; this.radius=radius; this.damage=damage;
        }
        boolean advance() {
            int burn = age++ - flight;
            if (burn == 0 && flight > 0) SoundEffect.play("explosion");
            if (burn >= 0 && burn % 30 == 0) {
                for (Monster m : gp.waveManager.getMonsters())
                    if (grounded(m) && Math.hypot(m.getCenterX()-x,m.getCenterY()-y)<=radius)
                        m.takeDamage(burn==0 ? damage : 3);
            }
            return burn < 119;
        }
        void draw(Graphics2D g) {
            int d=radius*2;
            if (age < flight) {
                double t=(double)age/flight;
                int bx=(int)(sx+(x-sx)*t), by=(int)(sy+(y-sy)*t-125*Math.sin(t*Math.PI));
                g.setColor(new Color(255,199,94,185)); g.drawOval(x-radius,y-radius,d,d);
                g.drawLine(x-5,y,x+5,y); g.drawLine(x,y-5,x,y+5);
                g.setColor(new Color(255,208,108)); g.fillOval(bx-6,by-6,12,12);
                g.setColor(new Color(84,61,63)); g.fillOval(bx-4,by-4,8,8);
                return;
            }
            int alpha=Math.max(0,120-(age-flight));
            g.setColor(new Color(255,113,46,alpha/2)); g.fillOval(x-radius,y-radius,d,d);
            int impactAge = age - flight;
            if (impactAge < 14) {
                int ring = radius * (impactAge + 1) / 14;
                g.setColor(new Color(255, 224, 149, 190 - impactAge * 12));
                g.drawOval(x-ring, y-ring, 2*ring, 2*ring);
            }
            for(int i=0;i<8;i++) {
                double angle=i*2.4;
                int fx=x+(int)(Math.cos(angle)*radius*(i+1)/9), fy=y+(int)(Math.sin(angle)*radius*(i+1)/9);
                int height = 11 + (int)(4*Math.sin(age*.23 + i));
                int lean = (int)(3*Math.sin(age*.15 + i));
                g.setColor(new Color(255, 95, 44, alpha + 70));
                g.fillPolygon(new int[]{fx-6, fx-4, fx-1, fx+lean, fx+4, fx+6, fx+3, fx-3},
                        new int[]{fy-3, fy-10, fy-7, fy-height-4, fy-8, fy-3, fy+1, fy+1}, 8);
                g.setColor(new Color(255, 208, 102, alpha + 90));
                g.fillPolygon(new int[]{fx-3, fx+lean, fx+3, fx}, new int[]{fy-2, fy-height/2, fy-2, fy}, 4);
                if ((age+i*3)%18 < 9) g.fillRect(fx+lean, fy-height-7, 2, 2);
            }
        }
    }
}
