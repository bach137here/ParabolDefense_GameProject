package item.weapon;

public final class Pistol extends Weapon {
    private static final int PRICE = 0;
    private static final int BASE_DAMAGE = 2;
    private static final int COOLDOWN_FRAMES = 10;
    private static final int REACH_PIXELS = 0;

    Pistol() {
        super("Súng ngắn", "sidearm", PRICE, BASE_DAMAGE, COOLDOWN_FRAMES, REACH_PIXELS);
    }

    @Override
    public int projectileSpeed() { return 13; }

    @Override
    public int projectileSpeed(int level) { return level >= 4 ? 17 : level >= 2 ? 15 : 13; }

    @Override
    public int projectileCount(int level) { return level >= 3 ? 3 : 1; }

    @Override
    public double projectileSpreadDegrees(int level) { return 11; }

    @Override
    public int projectileRenderSize(int level) { return level >= 4 ? 56 : 48; }

    @Override
    public int projectileHitboxSize(int level) { return level >= 4 ? 22 : 16; }

    @Override
    public String featureAtLevel(int level) {
        return switch (level) {
            case 2 -> "Đạn bay nhanh hơn";
            case 3 -> "Bắn tỏa 3 viên";
            case 4 -> "Đạn lớn hơn";
            default -> "Đạn đơn";
        };
    }
}
