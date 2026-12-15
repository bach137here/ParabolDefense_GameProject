package entity.defense;


import view.Viewport;
import entity.Projectile;
import game.GamePanel;
import game.SoundEffect;
import item.Equipment;
import item.ItemType;
import item.weapon.Weapons;

import java.awt.RenderingHints;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/** A machine gun planted on the courtyard floor; it is lost when destroyed. */
public final class MachineGunEmplacement extends Defense {
    private static final int MAX_HP = 55;
    private static final int FIRE_COOLDOWN = 5;
    private static final double AIM_STEP = Math.toRadians(2.0);
    private int cooldown;
    private int shotDamage;
    private int weaponLevel;
    private int fireCooldown;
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
            int spawnX = (int) Math.round(getCenterX() + dirX * 20 - Viewport.TILE / 2.0);
            int spawnY = (int) Math.round(getCenterY() + dirY * 20 - Viewport.TILE / 2.0);
            Projectile shot = new Projectile(gp, spawnX, spawnY, dirX, dirY,
                    Projectile.Team.PLAYER_SIDE, "projectile/player_bullet_", true, 11,
                    Weapons.MACHINE.volleyDamage(shotDamage, i, count));
            shot.setSourceWeapon(Weapons.MACHINE, weaponLevel);
            gp.world.projectiles().add(shot);
        }
        cooldown = fireCooldown;
        SoundEffect.play("turret_shoot");
        muzzleFrames = 3;
    }

    public double aimX() { return Math.cos(aimAngle); }
    public double aimY() { return Math.sin(aimAngle); }
    public int getWeaponLevel() { return weaponLevel; }

    /** Đồng bộ cấp độ từ bàn nâng cấp vũ khí cho súng máy đang đặt trên sân (không hồi máu). */
    public void syncWeaponLevel(int newLevel) {
        this.weaponLevel = Math.clamp(newLevel, 1, Equipment.MAX_WEAPON_LEVEL);
        this.shotDamage = Math.max(1, Weapons.MACHINE.damageAtLevel(this.weaponLevel, gp.player.equipment));
        this.fireCooldown = Math.max(4, FIRE_COOLDOWN - (this.weaponLevel - 1));
    }

    @Override
    public boolean canUpgrade() { return false; }

    @Override
    public String getDisplayName() { return "Súng máy đặt sàn"; }

    @Override
    public String getStatusText() { return "Súng máy Lv." + weaponLevel + " (" + hp + "/" + maxHp + " HP)"; }

    @Override
    public ItemType getItemType() { return ItemType.MACHINE_GUN; }

    @Override
    public void draw(Graphics2D g) {
        Graphics2D turret = (Graphics2D) g.create();
        int cx = (int) getCenterX();
        int ground = y + Viewport.TILE - 6;
        Graphics2D base = (Graphics2D) turret.create();
        base.translate(cx, ground);
        Graphics2D shadow = (Graphics2D) base.create();
        shadow.scale(1, 0.30);
        shadow.setPaint(new java.awt.RadialGradientPaint(0, 0, 30,
                new float[]{0f, .52f, 1f},
                new Color[]{new Color(9, 12, 22, 105), new Color(9, 12, 22, 65),
                        new Color(9, 12, 22, 0)}));
        shadow.fillRect(-30, -30, 60, 60);
        shadow.dispose();

        Color ink = new Color(0x101525);
        Color steel = new Color(0x637798);
        base.setColor(ink);
        base.fillRect(-5, -21, 10, 16);
        base.setColor(steel);
        base.fillRect(-3, -20, 6, 13);
        for (int side : new int[]{-1, 1}) {
            Graphics2D foot = (Graphics2D) base.create();
            foot.scale(side, 1);
            foot.setColor(ink);
            foot.fillPolygon(new int[]{0, 7, 21, 21, 13, 0},
                    new int[]{-12, -12, -4, 0, 0, -6}, 6);
            foot.fillRect(12, -4, 11, 6);
            foot.setColor(steel);
            foot.fillPolygon(new int[]{2, 7, 18, 13}, new int[]{-10, -10, -4, -4}, 4);
            foot.fillRect(14, -3, 7, 2);
            foot.setColor(new Color(0xFFBC48));
            foot.fillRect(15, -3, 3, 2);
            foot.dispose();
        }
        base.setColor(ink);
        base.fillRect(-7, -14, 14, 9);
        base.setColor(steel);
        base.fillRect(-5, -12, 10, 5);
        base.setColor(new Color(0xB6D7EB));
        base.fillRect(-4, -12, 6, 2);
        base.dispose();

        Graphics2D sprite = (Graphics2D) turret.create();
        sprite.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        sprite.translate(cx, ground - 23);
        sprite.rotate(Math.atan2(aimY(), aimX()));
        if (aimX() < 0) sprite.scale(1, -1);
        sprite.drawImage(gp.assets.getImage(ItemType.MACHINE_GUN.iconName()), -32, -29, 64, 64, null);
        sprite.dispose();
        int barrelX = cx + (int) Math.round(aimX() * 30);
        int barrelY = ground - 23 + (int) Math.round(aimY() * 30);
        if (muzzleFrames > 0) {
            turret.setColor(new Color(255, 218, 98, 210));
            turret.fillOval(barrelX - 7, barrelY - 7, 14, 14);
        }
        drawHpBar(turret);
        turret.dispose();
    }
}
