package item.weapon;

import item.Equipment;
import entity.monster.Monster;
import game.GamePanel;

/** Immutable weapon definition. Ownership and upgrades belong to each player's Equipment. */
public abstract class Weapon {
    public final String label;
    public final String icon;
    public final int price;
    public final int damage;
    public final int cooldown;
    public final int reach;

    protected Weapon(String label, String icon, int price, int damage, int cooldownFrames, int reachPixels) {
        this.label = label;
        this.icon = "items/" + icon;
        this.price = price;
        this.damage = damage;
        this.cooldown = cooldownFrames;
        this.reach = reachPixels;
    }

    public final boolean melee() { return reach > 0; }
    @SuppressWarnings("unused")
    public int windupFrames(int fps) { return 0; }
    public boolean automatic() { return false; }
    @SuppressWarnings("unused")
    public int damageAtLevel(int level, Equipment equipment) { return damage + 2 * (level - 1); }
    public String projectileSprite() { return "projectile/player_bullet_"; }
    public int projectileSpeed() { return 9; }
    @SuppressWarnings("unused")
    public int projectileSpeed(int level) { return projectileSpeed(); }
    public int volleyDamage(int base, int index, int count) {
        if (count != 3 || index == 1) return base;
        return Math.max(1, Math.round(base * sideDamageFactor()));
    }

    protected float sideDamageFactor() { return 0.5f; }

    @SuppressWarnings("unused")
    public int projectileCount(int level) { return 1; }
    @SuppressWarnings("unused")
    public double projectileSpreadDegrees(int level) { return 0; }
    public int projectileRenderSize() { return 48; }
    @SuppressWarnings("unused")
    public int projectileRenderSize(int level) { return projectileRenderSize(); }
    public int projectileHitboxSize() { return 16; }
    @SuppressWarnings("unused")
    public int projectileHitboxSize(int level) { return projectileHitboxSize(); }
    public boolean projectilePiercing() { return false; }
    @SuppressWarnings("unused")
    public boolean projectilePiercing(int level) { return projectilePiercing(); }
    @SuppressWarnings("unused")
    public String featureAtLevel(int level) { return "Sát thương tăng"; }
    @SuppressWarnings("unused")
    public void onProjectileHit(GamePanel game, Monster target, int hitDamage) { /* subclasses override */ }
}
