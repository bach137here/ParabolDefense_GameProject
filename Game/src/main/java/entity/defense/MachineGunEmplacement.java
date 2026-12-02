package entity.defense;

import entity.Projectile;
import game.GamePanel;
import item.ItemType;
import item.weapon.Weapons;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/** A machine gun planted on the courtyard floor; it is lost when destroyed. */
public final class MachineGunEmplacement extends Defense {
    private static final int MAX_HP = 55;
    private static final int FIRE_COOLDOWN = 5;
    private static final double AIM_STEP = Math.toRadians(2.0);
    private int cooldown;
    private final int shotDamage;
    private final int weaponLevel;
    private final int fireCooldown;
    private double aimAngle;
    private int muzzleFrames;

    public MachineGunEmplacement(GamePanel gp, int x, int y) {
        this(gp, x, y, 3);
    }

    public MachineGunEmplacement(GamePanel gp, int x, int y, int shotDamage) {
        this(gp, x, y, shotDamage, 1);
    }

    public MachineGunEmplacement(GamePanel gp, int x, int y, int shotDamage, int weaponLevel) {
        super(gp, x, y, MAX_HP, 0, new Rectangle(7, 16, 34, 28));
        this.shotDamage = Math.max(1, shotDamage);
        this.weaponLevel = Math.clamp(weaponLevel, 1, 4);
        fireCooldown = Math.max(4, FIRE_COOLDOWN - (this.weaponLevel - 1));
        aimAngle = Math.atan2(gp.player.facingY, gp.player.facingX);
    }

    @Override
    public void update() {
        if (cooldown > 0) cooldown--;
        if (muzzleFrames > 0) muzzleFrames--;
        if (gp.controlledMachineGun() != this) return;

        if (gp.keyH.upPressed) aimAngle -= AIM_STEP;
        else if (gp.keyH.downPressed) aimAngle += AIM_STEP;
        if (gp.keyH.shootPressed && !gp.player.moving && cooldown == 0
                && gp.isInCourtyard() && !gp.items.isInventoryOpen()) {
            fire();
        }
    }

    private void fire() {
        int count = gp.ultimate.active(Weapons.MACHINE) ? 5 : Weapons.MACHINE.projectileCount(weaponLevel);
        double centerAngle = aimAngle;
        double spread = Math.toRadians(Weapons.MACHINE.projectileSpreadDegrees(weaponLevel));
        for (int i = 0; i < count; i++) {
            double angle = centerAngle + (i - (count - 1) / 2.0) * spread;
            double dirX = Math.cos(angle);
            double dirY = Math.sin(angle);
            int spawnX = (int) Math.round(getCenterX() + dirX * 20 - gp.tileSize / 2.0);
            int spawnY = (int) Math.round(getCenterY() + dirY * 20 - gp.tileSize / 2.0);
            Projectile shot = new Projectile(gp, spawnX, spawnY, dirX, dirY,
                    Projectile.Team.PLAYER_SIDE, "projectile/player_bullet_", true, 11, shotDamage);
            shot.setSourceWeapon(Weapons.MACHINE, weaponLevel);
            gp.projectiles.add(shot);
        }
        cooldown = fireCooldown;
        muzzleFrames = 3;
    }

    public double aimX() { return Math.cos(aimAngle); }
    public double aimY() { return Math.sin(aimAngle); }

    @Override
    public boolean canUpgrade() { return false; }

    @Override
    public String getDisplayName() { return "Súng máy đặt sàn"; }

    @Override
    public String getStatusText() { return "Súng máy (" + hp + "/" + maxHp + " HP)"; }

    @Override
    public ItemType getItemType() { return ItemType.MACHINE_GUN; }

    @Override
    public void draw(Graphics2D g) {
        Graphics2D turret = (Graphics2D) g.create();
        int cx = (int) getCenterX();
        int cy = (int) getCenterY();
        turret.setColor(new Color(0, 0, 0, 85));
        turret.fillOval(x + 2, y + 30, 44, 14);
        turret.setColor(new Color(68, 77, 81));
        turret.fillRoundRect(x + 9, y + 18, 30, 20, 6, 6);
        turret.setColor(new Color(162, 174, 166));
        turret.fillRect(x + 14, y + 21, 20, 8);
        turret.setColor(new Color(36, 43, 49));
        turret.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int barrelX = cx + (int) Math.round(aimX() * 28);
        int barrelY = cy + (int) Math.round(aimY() * 25);
        turret.drawLine(cx, cy, barrelX, barrelY);
        if (muzzleFrames > 0) {
            turret.setColor(new Color(255, 218, 98, 210));
            turret.fillOval(barrelX - 7, barrelY - 7, 14, 14);
        }
        drawHpBar(turret);
        turret.dispose();
    }
}
