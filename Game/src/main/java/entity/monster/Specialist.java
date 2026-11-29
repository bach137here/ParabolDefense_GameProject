package entity.monster;

import entity.Entity;
import entity.defense.Defense;
import game.GamePanel;
import item.ItemType;
import java.awt.*;
import java.util.concurrent.ThreadLocalRandom;

public final class Specialist extends Monster {
    public enum Role { ROCKET, CORN, SHIELD, MINER, MEDIC, PILOT, SAPPER }
    private final Role role;
    private int timer;
    private int descent;
    private int healingFlash;
    private Monster patient;

    public Specialist(GamePanel gp, Role role, int x, int y) {
        super(gp, role==Role.SAPPER ? MonsterType.MIDTERM : MonsterType.GIAI_TICH_2,x,y);
        this.role=role;
        timer=65;
        maxHp=hp=switch(role){case SHIELD,SAPPER -> 18; case MEDIC -> 9; default -> 12;};
        if (role==Role.PILOT) descent=72;
    }

    public boolean shieldsShots() { return role==Role.SHIELD; }
    public boolean airborne() { return descent>0; }
    public Role role() { return role; }

    @Override protected void dropLoot() {
        if (ThreadLocalRandom.current().nextInt(5)==0) gp.items.spawn(ItemType.CIRCUIT,x,y);
    }

    @Override public void setAction() {
        if (descent>0) {
            dx=dy=0; moving=false;
            if (--descent==0 && gp.isInCourtyard() && distance(gp.player)<62) gp.player.takeDamage(4);
            return;
        }
        if (healingFlash>0) healingFlash--;
        if (timer>0) timer--;
        if (role==Role.SHIELD) {
            Entity target=gp.isInCourtyard()?gp.player:gp.gate;
            if (distance(target)>48) moveTowards(target.getCenterX(),target.getCenterY());
            else stopAndFace(target.getCenterX(),target.getCenterY());
            return;
        }
        if (role==Role.MEDIC && tendBoss()) return;
        if (role==Role.SAPPER && siege()) return;
        if (role==Role.ROCKET || role==Role.CORN) {
            Entity target=gp.isInCourtyard() && distance(gp.player)<340 ? gp.player : gp.gate;
            if (hasEnteredMap() && distance(target)<(role==Role.CORN?400:300)) {
                stopAndFace(target.getCenterX(),target.getCenterY());
                if (timer==0) {
                    var kind=role==Role.ROCKET?FieldAttack.Kind.ROCKET:FieldAttack.Kind.CORN;
                    gp.waveManager.launch(new FieldAttack(kind,getCenterX(),getCenterY(),target.getCenterX(),target.getCenterY()));
                    timer=role==Role.CORN?165:115;
                }
                return;
            }
        }
        if (role==Role.MINER && hasEnteredMap() && timer==0) {
            gp.waveManager.launch(new FieldAttack(FieldAttack.Kind.MINE,getCenterX(),getCenterY(),getCenterX(),getCenterY()));
            timer=130;
        }
        super.setAction();
    }

    private double distance(Entity e) { return Math.hypot(getCenterX()-e.getCenterX(),getCenterY()-e.getCenterY()); }

    private boolean tendBoss() {
        if (patient==null || !patient.alive) {
            patient=null;
            for (Monster m:gp.waveManager.getMonsters()) {
                if (m.alive && (m instanceof IceBearBoss || m instanceof BulletHellBoss)
                        && (patient==null || distance(m)<distance(patient))) patient=m;
            }
        }
        if (patient==null) return false;
        if (distance(patient)>115) moveTowards(patient.getCenterX(),patient.getCenterY());
        else {
            stopAndFace(patient.getCenterX(),patient.getCenterY());
            if (timer==0 && patient.hp<patient.maxHp) {
                patient.hp=Math.min(patient.maxHp,patient.hp+6);
                healingFlash=24;timer=100;
            }
        }
        return true;
    }

    private boolean siege() {
        Defense target=findBlockingDefense();
        if (target!=null) {
            stopAndFace(target.getCenterX(),target.getCenterY());
            performAttack(target,3);return true;
        }
        for (var d:gp.defenses) if (d.alive && (target==null || distance(d)<distance(target))) target=d;
        if (target==null) return false;
        moveTowards(target.getCenterX(),target.getCenterY());return true;
    }

    @Override protected void drawBody(Graphics2D g,int px,int py) {
        if (descent>0) {
            g.setColor(new Color(230,95,64,140));g.drawOval(px-23,py-23,92,92);
            py-=descent*3;
            g.setColor(new Color(239,205,130));g.fillArc(px-4,py-18,56,33,0,180);
            g.setColor(Color.DARK_GRAY);g.drawLine(px,py-2,px+20,py+17);g.drawLine(px+48,py-2,px+28,py+17);
        }
        super.drawBody(g,px,py);
        g.drawImage(gp.assets.getImage("monster/kit_"+role.name().toLowerCase(java.util.Locale.ROOT)),px+5,py+10,37,37,null);
        if (role==Role.SHIELD) {
            Entity target=gp.isInCourtyard()?gp.player:gp.gate;
            double angle=Math.atan2(target.getCenterY()-getCenterY(),target.getCenterX()-getCenterX());
            Graphics2D arc=(Graphics2D)g.create();
            arc.translate(getCenterX(),getCenterY());arc.rotate(angle);
            arc.setColor(new Color(113,221,255,215));arc.setStroke(new BasicStroke(3));
            arc.drawArc(-26,-26,52,52,-65,130);arc.dispose();
        }
        if (healingFlash>0 && patient!=null) {
            g.setColor(new Color(117,253,170));g.drawLine(px+24,py+18,(int)patient.getCenterX(),(int)patient.getCenterY());
        }
    }
}
