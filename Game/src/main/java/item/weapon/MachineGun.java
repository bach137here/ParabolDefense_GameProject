package item.weapon;

import item.Equipment;
import item.EquipmentType;

public final class MachineGun extends Weapon {
    private static final int PRICE = 780;
    private static final int BASE_DAMAGE = 3;
    private static final int COOLDOWN_FRAMES = 5;
    private static final int REACH_PIXELS = 0;

    MachineGun() {
        super("Súng máy", "machine", PRICE, BASE_DAMAGE, COOLDOWN_FRAMES, REACH_PIXELS);
    }

    @Override
    protected float sideDamageFactor() { return 0.65f; }

    @Override
    public boolean automatic() { return true; }

    @Override
    public int damageAtLevel(int level, Equipment equipment) {
        return damage + level - 1 + equipment.count(EquipmentType.AUTO_CARD);
    }

    @Override
    public int projectileCount(int level) { return level >= 3 ? 3 : 1; }

    @Override
    public double projectileSpreadDegrees(int level) { return 9; }

    @Override
    public int projectileRenderSize(int level) { return level >= 4 ? 56 : 48; }

    @Override
    public int projectileHitboxSize(int level) { return level >= 4 ? 22 : 16; }

    @Override
    public String featureAtLevel(int level) {
        return switch (level) {
            case 2 -> "Súng máy bắn nhanh hơn";
            case 3 -> "Đặt súng bắn tỏa 3 viên";
            case 4 -> "Đạn lớn hơn";
            default -> "Súng chỉ bắn khi đặt xuống";
        };
    }
}
