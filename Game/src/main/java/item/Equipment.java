package item;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/** Trang bị đã chế tạo và các chỉ số suy ra từ số lượng đang sở hữu. */
public final class Equipment {
    private final EnumMap<EquipmentType, Integer> owned = new EnumMap<>(EquipmentType.class);
    private final EnumMap<Weapon, Integer> levels = new EnumMap<>(Weapon.class);
    private final Weapon[] slots = new Weapon[3];
    private int active;

    public Equipment() { clear(); }
    public int level(Weapon w) { return levels.getOrDefault(w, 0); }
    public Weapon slot(int index) { return slots[index]; }
    public int activeSlot() { return active; }
    public Weapon weapon() { return slots[active]; }
    public void select(int index) { if (slots[index] != null) active = index; }

    public void assign(Weapon w, int index) {
        if (level(w) == 0) return;
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == w) { slots[i] = slots[index]; break; }
        }
        slots[index] = w;
        active = index;
    }

    public void acquire(Weapon w) {
        if (level(w) > 0) return;
        levels.put(w, 1);
        int index = active;
        for (int i = 0; i < slots.length; i++) if (slots[i] == null) { index = i; break; }
        assign(w, index);
    }

    public boolean ownsMelee() { return level(Weapon.SABRE)>0 || level(Weapon.HAMMER)>0; }

    public int upgradePrice(Weapon w) { return level(w) * 650; }
    public int chipsRequired(Weapon w) { return level(w) * 2; }
    public int coresRequired(Weapon w) { return Math.max(0, level(w) - 1); }

    public boolean upgrade(Weapon w, game.GamePanel gp) {
        int level = level(w);
        if (level == 0 || level >= 4) return false;
        Inventory bag = gp.player.inventory;
        int chips = chipsRequired(w), cores = coresRequired(w);
        if (!bag.has(ItemType.CIRCUIT, chips) || !bag.has(ItemType.CORE, cores)
                || !gp.waveManager.spendAtArmory(upgradePrice(w), false)) return false;
        bag.remove(ItemType.CIRCUIT, chips);
        if (cores > 0) bag.remove(ItemType.CORE, cores);
        levels.put(w, level + 1);
        return true;
    }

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
    public synchronized void clear() {
        owned.clear();
        levels.clear();
        java.util.Arrays.fill(slots, null);
        active = 0;
        acquire(Weapon.PISTOL);
    }

    /** Trả về bản sao bất biến số lượng trang bị. */
    public synchronized Map<EquipmentType, Integer> asMap() {
        return Collections.unmodifiableMap(new EnumMap<>(owned));
    }

    public String projectileSprite() {
        return weapon() == Weapon.ELECTRIC ? "projectile/electric_bullet_" : "projectile/player_bullet_";
    }
    public int projectileSpeed() { return weapon() == Weapon.ELECTRIC ? 12 : 9; }
    public int damage() {
        Weapon w = weapon();
        return w.damage + (level(w) - 1) * (w == Weapon.MACHINE ? 1 : 2)
                + (w == Weapon.MACHINE ? count(EquipmentType.AUTO_CARD) : 0);
    }

    private static void requireType(EquipmentType type) {
        if (type == null) throw new IllegalArgumentException("Trang bị không được null");
    }
}
