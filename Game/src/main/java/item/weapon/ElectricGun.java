package item.weapon;

import entity.monster.Monster;
import entity.monster.Specialist;
import game.GamePanel;

public final class ElectricGun extends Weapon {
    private static final int PRICE = 1100;
    private static final int BASE_DAMAGE = 10;
    private static final int COOLDOWN_FRAMES = 30;
    private static final int REACH_PIXELS = 0;

    ElectricGun() {
        super("Súng Laser", "electric_gun", PRICE, BASE_DAMAGE, COOLDOWN_FRAMES, REACH_PIXELS);
    }

    @Override
    public String projectileSprite() { return "projectile/electric_bullet_"; }

    @Override
    public int projectileSpeed() { return 4; }

    @Override
    public int projectileRenderSize() { return 64; }

    @Override
    public int projectileRenderSize(int level) {
        return level >= 4 ? 88 : level >= 3 ? 80 : level >= 2 ? 72 : 64;
    }

    @Override
    public int projectileHitboxSize() { return 28; }

    @Override
    public int projectileHitboxSize(int level) {
        return level >= 4 ? 40 : level >= 3 ? 36 : level >= 2 ? 32 : 28;
    }

    @Override
    public boolean projectilePiercing() { return true; }

    @Override
    public int projectileCount(int level) { return level >= 3 ? 3 : 1; }

    @Override
    public double projectileSpreadDegrees(int level) { return 8; }

    @Override
    public String featureAtLevel(int level) {
        return switch (level) {
            case 2 -> "Tia lớn hơn";
            case 3 -> "Tỏa 3 tia xuyên mục tiêu";
            case 4 -> "Tia cực lớn";
            default -> "Tia xuyên mục tiêu";
        };
    }

    @Override
    public void onProjectileHit(GamePanel game, Monster target, int hitDamage) {
        for (Monster candidate : game.waveManager.getMonsters()) {
            if (!candidate.alive || candidate == target) continue;
            if (candidate instanceof Specialist specialist && (specialist.shieldsShots() || specialist.airborne())) continue;

            double dx = target.getCenterX() - candidate.getCenterX();
            double dy = target.getCenterY() - candidate.getCenterY();
            double distance = Math.hypot(dx, dy);
            if (distance > 128 || distance == 0) continue;

            int pullX = (int) Math.round(dx / distance * 16);
            int pullY = (int) Math.round(dy / distance * 16);
            if (pullX != 0 && !game.cChecker.willCollide(candidate, pullX, 0)) candidate.x += pullX;
            if (pullY != 0 && !game.cChecker.willCollide(candidate, 0, pullY)) candidate.y += pullY;
            candidate.takeDamage(Math.max(1, hitDamage / 2));
        }
    }
}
