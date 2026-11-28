package item;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/** Trang bị đã chế tạo và các chỉ số suy ra từ số lượng đang sở hữu. */
public final class Equipment {
    // Các chỉ số khởi điểm của M5; chỉnh ở M7 khi cân bằng game.
    private static final int DEFAULT_PROJECTILE_SPEED = 8;
    private static final int NOTEBOOK_DAMAGE = 1;
    private static final int ELECTRIC_GUN_DAMAGE = 3;
    private static final int ELECTRIC_BULLET_SPEED = 10;
    private static final int BACKPACK_MAX_HP = 4;
    private static final int GATE_UPGRADE_MAX_HP = 50;

    private EquipmentType selectedWeapon;

    public synchronized void equip(EquipmentType type) {
        if ((type != EquipmentType.MACHINE_GUN && type != EquipmentType.ELECTRIC_GUN) || count(type) == 0)
            throw new IllegalArgumentException("Vũ khí chưa sở hữu");
        selectedWeapon = type;
    }

    private boolean usingMachineGun() {
        return selectedWeapon != EquipmentType.ELECTRIC_GUN && count(EquipmentType.MACHINE_GUN) > 0;
    }

    private final EnumMap<EquipmentType, Integer> owned = new EnumMap<>(EquipmentType.class);

    /** Trả về số lượng đang sở hữu. */
    public synchronized int count(EquipmentType type) {
        requireType(type);
        return owned.getOrDefault(type, 0);
    }

    /** Cho biết đã đạt giới hạn chế tạo chưa. */
    public synchronized boolean isMaxed(EquipmentType type) {
        return count(type) >= type.getMaxCount();
    }

    /** Thêm một trang bị nếu chưa vượt giới hạn chế tạo. */
    public synchronized void add(EquipmentType type) {
        requireType(type);
        if (isMaxed(type)) throw new IllegalStateException("Đã đạt giới hạn: " + type);
        owned.put(type, count(type) + 1);
    }

    /** Xóa toàn bộ trang bị trong phiên chơi hiện tại. */
    public synchronized void clear() { owned.clear(); selectedWeapon = null; }

    /** Trả về bản sao bất biến số lượng trang bị. */
    public synchronized Map<EquipmentType, Integer> asMap() {
        return Collections.unmodifiableMap(new EnumMap<>(owned));
    }

    /** Trả về tiền tố sprite đạn theo vũ khí mạnh nhất đang có. */
    public synchronized String projectileSprite() {
        if (usingMachineGun()) return "projectile/player_bullet_";
        if (count(EquipmentType.ELECTRIC_GUN) > 0) return "projectile/electric_bullet_";
        if (count(EquipmentType.MAGIC_NOTEBOOK) > 0) return "projectile/paper_shot_";
        return "projectile/player_bullet_";
    }

    /** Trả về tốc độ đạn theo vũ khí đang dùng. */
    public synchronized int projectileSpeed() {
        return (count(EquipmentType.ELECTRIC_GUN) > 0 || count(EquipmentType.MACHINE_GUN) > 0
                ? ELECTRIC_BULLET_SPEED : DEFAULT_PROJECTILE_SPEED) + 2 * count(EquipmentType.FAST_AMMO);
    }

    /** Trả về sát thương cộng thêm của vũ khí mạnh nhất. */
    public synchronized int damageBonus() {
        int bonus = count(EquipmentType.WEAPON_TUNING);
        if (usingMachineGun()) return bonus + 4 + count(EquipmentType.AUTO_CARD);
        if (count(EquipmentType.ELECTRIC_GUN) > 0) return bonus + ELECTRIC_GUN_DAMAGE;
        if (count(EquipmentType.MAGIC_NOTEBOOK) > 0) return bonus + NOTEBOOK_DAMAGE;
        return bonus;
    }

    /** Trả về khoảng cách bắn sau khi tính Nước tăng lực, tối thiểu một frame. */
    public synchronized int shootInterval(int baseInterval) {
        if (baseInterval < 1) throw new IllegalArgumentException("Khoảng bắn cơ sở phải từ 1 trở lên");
        int interval = usingMachineGun() ? baseInterval / 2 : baseInterval;
        return Math.max(1, interval - count(EquipmentType.ENERGY_DRINK));
    }

    /** Trả về mức tăng HP cho loại trang bị tương ứng mỗi lần chế. */
    public static int hpIncreasePerCraft(EquipmentType type) {
        requireType(type);
        return switch (type.getKind()) {
            case MAX_HP -> BACKPACK_MAX_HP;
            case GATE_HP -> GATE_UPGRADE_MAX_HP;
            default -> 0;
        };
    }

    private static void requireType(EquipmentType type) {
        if (type == null) throw new IllegalArgumentException("Trang bị không được null");
    }
}
