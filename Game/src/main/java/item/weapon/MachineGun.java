package item.weapon;

import item.Equipment;
import item.EquipmentType;

public final class MachineGun extends Weapon {
    private static final int PRICE = 780;
    private static final int BASE_DAMAGE = 2;
    private static final int COOLDOWN_FRAMES = 7;
    private static final int REACH_PIXELS = 0;

    MachineGun() {
        super("Súng máy", "machine", PRICE, BASE_DAMAGE, COOLDOWN_FRAMES, REACH_PIXELS);
    }

    @Override
    public boolean automatic() { return true; }

    @Override
    public int damageAtLevel(int level, Equipment equipment) {
        return damage + level - 1 + equipment.count(EquipmentType.AUTO_CARD);
    }
}
