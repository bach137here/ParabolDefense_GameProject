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
    public int windupFrames(int fps) { return 0; }
    public boolean automatic() { return false; }
    public int damageAtLevel(int level, Equipment equipment) { return damage + 2 * (level - 1); }
    public String projectileSprite() { return "projectile/player_bullet_"; }
    public int projectileSpeed() { return 9; }
    public void onProjectileHit(GamePanel game, Monster target, int hitDamage) { }
}
