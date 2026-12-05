package entity.defense;

import entity.monster.Monster;
import game.GamePanel;
import item.ItemType;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/** A fragile artillery emplacement that launches delayed area strikes. */
public final class ArtilleryTower extends Defense {
    public static final int MAX_HP = 6;
    public static final int COST = 35;

    private int range = 440;
    private int fireInterval;
    private int muzzleFlash;
    private double aimX = 1;
    private double aimY;

    public ArtilleryTower(GamePanel gp, int x, int y) {
        super(gp, x, y, MAX_HP, COST, new Rectangle(6, 12, 36, 32));
        fireInterval = gp.FPS * 4;
    }

    @Override
    public ItemType getItemType() { return ItemType.ARTILLERY; }

    @Override
    public String getDisplayName() { return "Pháo bắn"; }

    @Override
    public String getStatusText() {
        return getDisplayName() + " (" + hp + "/" + maxHp + " HP)";
    }

    @Override
    public int getRange() { return range; }

    @Override
    protected void onUpgrade() {
        maxHp += 2;
        range += 25;
        fireInterval = Math.max(gp.FPS * 2, fireInterval - gp.FPS / 2);
    }

    @Override
    public void setAction() {
        if (shootCooldown > 0) shootCooldown--;
        if (muzzleFlash > 0) muzzleFlash--;

        Monster target = gp.support.nearest(getCenterX(), getCenterY(), range);
        if (target == null) return;

        double dx = target.getCenterX() - getCenterX();
        double dy = target.getCenterY() - getCenterY();
        double distance = Math.hypot(dx, dy);
        if (distance == 0) return;
        aimX = dx / distance;
        aimY = dy / distance;

        if (shootCooldown == 0) {
            gp.support.artilleryStrike((int) getCenterX(), (int) getCenterY(),
                    (int) target.getCenterX(), (int) target.getCenterY());
            shootCooldown = fireInterval;
            muzzleFlash = 12;
        }
    }

    @Override
    public void draw(Graphics2D g) {
        if (gp.debugMode) drawRange(g, new Color(255, 174, 76, 28), new Color(255, 174, 76, 110));

        int cx = (int) getCenterX();
        int cy = (int) getCenterY();
        Graphics2D barrel = (Graphics2D) g.create();
        barrel.translate(cx, cy);
        barrel.rotate(Math.atan2(aimY, aimX));
        barrel.setColor(new Color(83, 88, 91));
        barrel.fillRoundRect(-2, -5, 24, 10, 5, 5);
        barrel.setColor(new Color(177, 180, 165));
        barrel.fillRoundRect(13, -6, 9, 12, 3, 3);
        barrel.dispose();

        g.setColor(new Color(40, 48, 52));
        g.fillOval(cx - 17, cy - 14, 34, 28);
        g.setColor(new Color(119, 127, 119));
        g.fillOval(cx - 13, cy - 11, 26, 22);
        g.setColor(new Color(184, 143, 83));
        g.fillOval(cx - 7, cy - 7, 14, 14);
        if (muzzleFlash > 0) {
            g.setColor(new Color(255, 201, 100, 210));
            g.fillOval(cx + (int) (aimX * 23) - 4, cy + (int) (aimY * 23) - 4, 8, 8);
        }
        g.setColor(new Color(34, 44, 48));
        g.setStroke(new BasicStroke(1.5f));
        g.drawOval(cx - 17, cy - 14, 34, 28);
        drawHpBar(g);
    }
}
