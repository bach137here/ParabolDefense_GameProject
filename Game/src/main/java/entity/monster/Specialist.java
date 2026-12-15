package entity.monster;


import view.Viewport;
import entity.Entity;
import entity.defense.Defense;
import game.GamePanel;
import item.LootTable;
import java.awt.*;
import java.awt.geom.Path2D;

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
        maxHp=hp=switch(role){case SHIELD,SAPPER -> 16; case MEDIC -> 9; default -> 11;};
        if (role==Role.CORN) {
            drawSize = 92;
            solidArea = new Rectangle(5, 16, 82, 48);
        }
        if (role==Role.PILOT) descent=72;
    }

    @Override public boolean shieldsShots() { return role==Role.SHIELD; }

    /** Binh chủng còn đang bay xuống thì chưa bị nhắm bắn. */
    @Override public boolean canBeTargeted() { return alive && descent <= 0; }
    public boolean airborne() { return descent>0; }
    public Role role() { return role; }

    @Override protected void dropLoot() {
        gp.items.spawnAll(LootTable.SPECIALIST.roll(), x, y);
    }

    @Override public void setAction() {
        if (descent>0) {
            dx=dy=0; moving=false;
            if (--descent==0 && gp.isInCourtyard() && distance(gp.player)<62) gp.player.takeDamage(2);
            return;
        }
        if (healingFlash>0) healingFlash--;
        if (timer>0) timer--;
        if (walkIntoArenaIfNeeded()) return;
        if (role==Role.SHIELD) {
            Entity target=gp.isInCourtyard()?gp.player:gp.gate;
            if (distance(target)>30) moveTowards(target.getCenterX(),target.getCenterY());
            else stopAndFace(target.getCenterX(),target.getCenterY());
            return;
        }
        if (role==Role.MEDIC && tendBoss()) return;
        if (role==Role.SAPPER && siege()) return;
        if (role==Role.CORN) {
            if (!hasEnteredMap()) {
                super.setAction();
                return;
            }
            Entity target=gp.isInCourtyard() && distance(gp.player)<340 ? gp.player : gp.gate;
            stopAndFace(target.getCenterX(),target.getCenterY());
            if (distance(target)<=Viewport.WIDTH && timer==0) {
                gp.waveManager.launch(new FieldAttack(FieldAttack.Kind.CORN,
                        getCenterX(),getCenterY(),target.getCenterX(),target.getCenterY()));
                timer=150;
            }
            return;
        }
        if (role==Role.ROCKET) {
            Entity target=gp.isInCourtyard() && distance(gp.player)<340 ? gp.player : gp.gate;
            if (hasEnteredMap() && distance(target)<300) {
                stopAndFace(target.getCenterX(),target.getCenterY());
                if (timer==0) {
                    gp.waveManager.launch(new FieldAttack(FieldAttack.Kind.ROCKET,
                            getCenterX(),getCenterY(),target.getCenterX(),target.getCenterY()));
                    timer=115;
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
        for (var d:gp.world.defenses()) if (d.alive && (target==null || distance(d)<distance(target))) target=d;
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
        if (role==Role.CORN) drawCornCart(g,px,py);
        else {
            super.drawBody(g,px,py);
            g.drawImage(gp.assets.getImage("monster/kit_"+role.name().toLowerCase(java.util.Locale.ROOT)),px+5,py+10,37,37,null);
        }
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

    private void drawCornCart(Graphics2D source, int x, int y) {
        Graphics2D g=(Graphics2D)source.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(18,24,14,90));g.fillOval(x+7,y+56,83,12);
        drawWheel(g,x+12,y+38,29);drawWheel(g,x+61,y+38,29);

        g.setPaint(new GradientPaint(x+54,y+5,new Color(255,237,83),x+83,y+38,new Color(205,143,22)));
        g.fillOval(x+52,y+1,39,41);
        for(int row=0;row<4;row++)for(int col=0;col<4;col++){
            int kx=x+57+col*8+(row%2==0?0:3),ky=y+5+row*8;
            g.setColor((row+col)%2==0?new Color(255,221,49):new Color(255,235,97));
            g.fillRoundRect(kx,ky,9,8,5,5);
            g.setColor(new Color(195,141,20,130));g.drawRoundRect(kx,ky,9,8,5,5);
        }

        g.setPaint(new GradientPaint(x+12,y+35,new Color(175,117,42),x+12,y+48,new Color(94,53,25)));
        g.fillRoundRect(x+7,y+34,83,15,5,5);
        g.setColor(new Color(225,177,86));g.fillRect(x+10,y+34,77,3);
        g.setColor(new Color(103,60,29));g.drawLine(x+15,y+40,x+81,y+40);g.drawLine(x+22,y+46,x+73,y+46);

        Path2D leaf=new Path2D.Double();
        leaf.moveTo(x+9,y+37);leaf.curveTo(x+1,y+31,x-2,y+23,x+5,y+17);
        leaf.curveTo(x+8,y+8,x+20,y+5,x+31,y+2);leaf.curveTo(x+50,y-3,x+68,y+2,x+75,y+13);
        leaf.curveTo(x+72,y+24,x+65,y+34,x+54,y+38);leaf.closePath();
        g.setPaint(new GradientPaint(x+8,y+9,new Color(133,191,48),x+67,y+36,new Color(54,111,34)));
        g.fill(leaf);g.setColor(new Color(38,91,34));g.setStroke(new BasicStroke(2));g.draw(leaf);

        Path2D huskTip=new Path2D.Double();
        huskTip.moveTo(x+9,y+32);huskTip.curveTo(x-4,y+29,x-6,y+18,x+1,y+13);
        huskTip.curveTo(x+1,y+22,x+8,y+22,x+13,y+25);huskTip.closePath();
        g.setColor(new Color(79,145,39));g.fill(huskTip);g.draw(huskTip);
        Path2D topLeaf=new Path2D.Double();
        topLeaf.moveTo(x+34,y+8);topLeaf.curveTo(x+41,y-3,x+54,y-7,x+63,y-3);
        topLeaf.curveTo(x+54,y+1,x+50,y+7,x+47,y+13);topLeaf.closePath();
        g.setColor(new Color(69,137,38));g.fill(topLeaf);g.draw(topLeaf);
        g.setColor(new Color(190,224,111));g.setStroke(new BasicStroke(2));
        g.draw(new java.awt.geom.QuadCurve2D.Double(x+13,y+29,x+34,y+17,x+61,y+9));

        g.setColor(new Color(247,251,221));g.fillOval(x+34,y+13,16,10);
        g.setColor(new Color(190,35,35));g.fillOval(x+43,y+14,7,8);
        g.setColor(new Color(33,38,28));g.fillOval(x+47,y+15,4,5);
        g.setColor(Color.WHITE);g.fillOval(x+44,y+14,2,2);
        g.dispose();
    }

    private void drawWheel(Graphics2D g,int x,int y,int size) {
        int cx=x+size/2,cy=y+size/2,r=size/2;
        g.setColor(new Color(88,66,34));g.fillOval(x,y,size,size);
        g.setColor(new Color(249,243,204));g.fillOval(x+3,y+3,size-6,size-6);
        for(int i=0;i<10;i++){
            double a=Math.PI*2*i/10;
            int px=cx+(int)Math.round(Math.cos(a)*r*.48)-4;
            int py=cy+(int)Math.round(Math.sin(a)*r*.48)-6;
            Graphics2D petal=(Graphics2D)g.create();petal.rotate(a,cx,cy);
            petal.setColor(new Color(255,255,224));petal.fillOval(px,py,8,13);petal.dispose();
        }
        g.setColor(new Color(255,251,217));g.fillOval(cx-5,cy-5,10,10);
    }
}
