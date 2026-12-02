package item;

import game.GamePanel;
import item.weapon.Weapon;
import item.weapon.Weapons;
import java.util.HashMap;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/** Trang bị đã chế tạo và các chỉ số suy ra từ số lượng đang sở hữu. */
public final class Equipment {
    public static final int MAX_WEAPON_LEVEL = 4;

    private final EnumMap<EquipmentType, Integer> owned = new EnumMap<>(EquipmentType.class);
    private final Map<Weapon, Integer> levels = new HashMap<>();
    private final Weapon[] slots = new Weapon[3];
    private int active;
    private boolean selectionLocked;
    private final Map<Weapon,Integer> practice = new HashMap<>();
    public void setSelectionLocked(boolean locked) { selectionLocked = locked; }
    public boolean selectionLocked() { return selectionLocked; }
    public void practice(Weapon weapon) { practice.merge(weapon, 1, (a,b) -> Math.min(24,a+b)); }
    public int mastery(Weapon weapon) { return practice.getOrDefault(weapon,0); }
    public int masteryRequired(Weapon weapon) { return 8 * level(weapon); }
    public ItemType catalyst(Weapon weapon) {
        if (weapon == Weapons.SABRE) return ItemType.PENDANT;
        if (weapon == Weapons.HAMMER) return ItemType.CALCULUS_HEART;
        if (weapon == Weapons.ELECTRIC) return ItemType.GRADE_A;
        return ItemType.DICE;
    }

    public Equipment() {
        clear();
    }

    public int level(Weapon weapon) {
        return levels.getOrDefault(weapon, 0);
    }

    public Weapon slot(int index) { return slots[index]; }
    public int activeSlot() { return active; }
    public Weapon weapon() { return slots[active]; }

    public void select(int index) {
        if (!selectionLocked && slots[index] != null) active = index;
    }

    public void assign(Weapon weapon, int index) {
        if (selectionLocked || level(weapon) == 0) return;

        // Swap occupied slots so the same weapon never appears twice.
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == weapon) {
                slots[i] = slots[index];
                break;
            }
        }
        slots[index] = weapon;
        active = index;
    }

    public void acquire(Weapon weapon) {
        if (level(weapon) > 0) return;

        levels.put(weapon, 1);
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == null) {
                assign(weapon, i);
                return;
            }
        }
        assign(weapon, active);
    }

    public void consume(Weapon weapon) {
        if (selectionLocked || weapon == null || level(weapon) == 0) return;
        levels.remove(weapon);
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == weapon) slots[i] = null;
        }
        if (slots[active] == null) {
            active = 0;
            while (active < slots.length - 1 && slots[active] == null) active++;
        }
        if (slots[active] == null) acquire(Weapons.PISTOL);
    }

    public boolean ownsMelee() {
        return levels.keySet().stream().anyMatch(Weapon::melee);
    }

    public boolean upgrade(Weapon weapon, GamePanel game) {
        int currentLevel = level(weapon);
        if (currentLevel == 0 || currentLevel >= MAX_WEAPON_LEVEL) return false;

        if (mastery(weapon) < masteryRequired(weapon)
                && !game.player.inventory.remove(catalyst(weapon), currentLevel)) return false;
        practice.remove(weapon);
        levels.put(weapon, currentLevel + 1);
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
        selectionLocked = false;
        practice.clear();
        owned.clear();
        levels.clear();
        java.util.Arrays.fill(slots, null);
        active = 0;
        acquire(Weapons.PISTOL);
    }

    /** Trả về bản sao bất biến số lượng trang bị. */
    public synchronized Map<EquipmentType, Integer> asMap() {
        return Collections.unmodifiableMap(new EnumMap<>(owned));
    }

    public int damage() {
        Weapon equipped = weapon();
        return equipped.damageAtLevel(level(equipped), this);
    }

    private static void requireType(EquipmentType type) {
        if (type == null) throw new IllegalArgumentException("Trang bị không được null");
    }
}
