package item.weapon;

import entity.monster.Monster;
import entity.monster.Specialist;
import game.GamePanel;

public final class ElectricGun extends Weapon {
    private static final int PRICE = 1100;
    private static final int BASE_DAMAGE = 8;
    private static final int COOLDOWN_FRAMES = 31;
    private static final int REACH_PIXELS = 0;

    ElectricGun() {
        super("Súng điện", "electric_gun", PRICE, BASE_DAMAGE, COOLDOWN_FRAMES, REACH_PIXELS);
    }

    @Override
    public String projectileSprite() { return "projectile/electric_bullet_"; }

    @Override
    public int projectileSpeed() { return 12; }

    @Override
    public void onProjectileHit(GamePanel game, Monster target, int hitDamage) {
        Monster nearest = null;
        double shortestDistance = 100;
        for (Monster candidate : game.waveManager.getMonsters()) {
            if (!candidate.alive || candidate == target) continue;
            if (candidate instanceof Specialist specialist && (specialist.shieldsShots() || specialist.airborne())) continue;

            double distance = Math.hypot(candidate.getCenterX() - target.getCenterX(),
                    candidate.getCenterY() - target.getCenterY());
            if (distance < shortestDistance) {
                shortestDistance = distance;
                nearest = candidate;
            }
        }
        if (nearest != null) nearest.takeDamage(Math.max(1, hitDamage / 2));
    }
}
