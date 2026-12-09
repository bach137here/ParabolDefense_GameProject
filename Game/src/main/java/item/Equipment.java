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
    public static final int HOTBAR_SLOTS = 6;

    private final EnumMap<EquipmentType, Integer> owned = new EnumMap<>(EquipmentType.class);
    private final Map<Weapon, Integer> levels = new HashMap<>();
    private final Object[] slots = new Object[HOTBAR_SLOTS];
    private final int[] itemCounts = new int[HOTBAR_SLOTS];
    private int active;
    private int activeWeapon;
    private boolean selectionLocked;
    private final Map<Weapon,Integer> practice = new HashMap<>();
    public void setSelectionLocked(boolean locked) { selectionLocked = locked; }
    public boolean selectionLocked() { return selectionLocked; }
    public void practice(Weapon weapon) {
        int cap = masteryRequired(weapon);
        if (cap <= 0) return;
        practice.merge(weapon, 1, (a, b) -> Math.min(cap, a + b));
    }

    public int mastery(Weapon weapon) { return practice.getOrDefault(weapon, 0); }

    public int masteryRequired(Weapon weapon) {
        int lvl = level(weapon);
        if (lvl <= 0 || lvl >= MAX_WEAPON_LEVEL) return 0;
        if (weapon == Weapons.PISTOL && lvl == 1) return 1;
        int baseStep = (weapon == Weapons.PISTOL || weapon == Weapons.MACHINE) ? 20
                : (weapon == Weapons.SABRE || weapon == Weapons.ELECTRIC) ? 10 : 8;
        return baseStep * lvl;
    }

    public int upgradeCost(Weapon weapon) {
        int lvl = level(weapon);
        if (lvl <= 0 || lvl >= MAX_WEAPON_LEVEL) return 0;
        if (weapon == Weapons.PISTOL) return switch (lvl) { case 1 -> 250; case 2 -> 500; default -> 900; };
        if (weapon == Weapons.SABRE) return switch (lvl) { case 1 -> 350; case 2 -> 700; default -> 1200; };
        if (weapon == Weapons.HAMMER) return switch (lvl) { case 1 -> 500; case 2 -> 950; default -> 1500; };
        if (weapon == Weapons.MACHINE) return switch (lvl) { case 1 -> 650; case 2 -> 1200; default -> 1900; };
        if (weapon == Weapons.ELECTRIC) return switch (lvl) { case 1 -> 850; case 2 -> 1500; default -> 2400; };
        return 300 * lvl;
    }

    public Equipment() {
        clear();
    }

    public int level(Weapon weapon) {
        return levels.getOrDefault(weapon, 0);
    }

    public Weapon slot(int index) { return slots[index] instanceof Weapon weapon ? weapon : null; }
    public Weapon selectedWeapon() { return slot(active); }
    public Object entry(int index) { return slots[index]; }
    public ItemType quickItem(int index) { return slots[index] instanceof ItemType item ? item : null; }
    public int quickItemCount(int index) { return quickItem(index) == null ? 0 : itemCounts[index]; }
    public int activeSlot() { return active; }
    public Weapon weapon() {
        Weapon selected = slot(active);
        if (selected != null) return selected;
        Weapon previous = slot(activeWeapon);
        return previous != null ? previous : Weapons.PISTOL;
    }

    public void select(int index) {
        if (selectionLocked || index < 0 || index >= slots.length || slots[index] == null) return;
        active = index;
        if (slots[index] instanceof Weapon) activeWeapon = index;
    }

    public boolean isOnHotbar(Weapon weapon) {
        return findWeaponSlot(weapon) >= 0;
    }

    public boolean isDeployed(Weapon weapon) {
        return weapon != null && level(weapon) > 0 && !isOnHotbar(weapon);
    }

    public boolean assign(Weapon weapon, int index) {
        if (selectionLocked || level(weapon) == 0 || isDeployed(weapon) || index < 0 || index >= slots.length) return false;
        int oldIndex = -1;
        for (int i = 0; i < slots.length; i++) if (slots[i] == weapon) oldIndex = i;
        if (slots[index] instanceof ItemType) {
            int free = firstEmptySlot();
            if (free < 0) return false;
            slots[free] = slots[index];
            itemCounts[free] = itemCounts[index];
            slots[index] = null;
            itemCounts[index] = 0;
        }
        if (oldIndex >= 0 && oldIndex != index) {
            slots[oldIndex] = slots[index];
            itemCounts[oldIndex] = itemCounts[index];
        }
        slots[index] = weapon;
        itemCounts[index] = 0;
        active = activeWeapon = index;
        return true;
    }

    public boolean canAcquire(Weapon weapon) {
        return level(weapon) > 0 || firstEmptySlot() >= 0;
    }

    public void acquire(Weapon weapon) {
        if (level(weapon) > 0) return;
        int index = firstEmptySlot();
        if (index < 0) return;
        levels.put(weapon, 1);
        slots[index] = weapon;
        if (!selectionLocked) active = activeWeapon = index;
    }

    public boolean canAddQuickItem(ItemType item) {
        if (item == null) return false;
        return (item.isStackableOnHotbar() && quickCount(item) > 0) || firstEmptySlot() >= 0;
    }

    public boolean addQuickItem(ItemType item, int amount) {
        if (item == null || amount <= 0) return false;
        if (item.isStackableOnHotbar()) {
            for (int i = 0; i < slots.length; i++) {
                if (slots[i] == item) {
                    itemCounts[i] += amount;
                    return true;
                }
            }
            int index = firstEmptySlot();
            if (index < 0) return false;
            slots[index] = item;
            itemCounts[index] = amount;
            return true;
        }
        int freeSlots = 0;
        for (Object slot : slots) if (slot == null) freeSlots++;
        if (freeSlots < amount) return false;
        for (int n = 0; n < amount; n++) {
            int index = firstEmptySlot();
            slots[index] = item;
            itemCounts[index] = 1;
        }
        return true;
    }

    public int quickCount(ItemType item) {
        int count = 0;
        for (int i = 0; i < slots.length; i++) if (slots[i] == item) count += itemCounts[i];
        return count;
    }

    public boolean removeQuickItemAt(int index, int amount) {
        if (index < 0 || index >= slots.length || !(slots[index] instanceof ItemType)
                || amount <= 0 || itemCounts[index] < amount) return false;
        itemCounts[index] -= amount;
        if (itemCounts[index] == 0) {
            slots[index] = null;
            if (active == index) active = activeWeapon;
        }
        return true;
    }

    public boolean removeQuickItem(ItemType item, int amount) {
        if (item == null || amount <= 0) return false;
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == item && itemCounts[i] >= amount) {
                return removeQuickItemAt(i, amount);
            }
        }
        return false;
    }

    private int firstEmptySlot() {
        for (int i = 0; i < slots.length; i++) if (slots[i] == null) return i;
        return -1;
    }

    /** Chuyển vũ khí đặt sàn khỏi thanh nhanh nhưng vẫn giữ cấp độ và tiến độ nâng cấp. */
    public void deploy(Weapon weapon) {
        if (weapon == null || level(weapon) == 0) return;
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == weapon) slots[i] = null;
        }
        if (!selectionLocked) {
            restoreActiveWeaponSlot();
        }
    }

    /** Mất hoàn toàn vũ khí (khi súng máy đặt sàn bị phá hủy) để có thể mua lại từ cấp 1. */
    public void loseWeapon(Weapon weapon) {
        if (weapon == null) return;
        levels.remove(weapon);
        practice.remove(weapon);
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == weapon) slots[i] = null;
        }
        if (!selectionLocked) {
            restoreActiveWeaponSlot();
        }
    }

    public void consume(Weapon weapon) {
        if (selectionLocked || weapon == null || level(weapon) == 0) return;
        loseWeapon(weapon);
    }

    private void restoreActiveWeaponSlot() {
        activeWeapon = findWeaponSlot(Weapons.PISTOL);
        if (activeWeapon < 0) {
            activeWeapon = findFirstWeaponSlot();
            if (activeWeapon < 0) {
                acquire(Weapons.PISTOL);
                activeWeapon = findWeaponSlot(Weapons.PISTOL);
            }
        }
        if (active >= slots.length || slots[active] == null) active = activeWeapon;
    }

    private int findWeaponSlot(Weapon weapon) {
        for (int i = 0; i < slots.length; i++) if (slots[i] == weapon) return i;
        return -1;
    }

    private int findFirstWeaponSlot() {
        for (int i = 0; i < slots.length; i++) if (slots[i] instanceof Weapon) return i;
        return -1;
    }

    public boolean ownsMelee() {
        return levels.keySet().stream().anyMatch(Weapon::melee);
    }

    public boolean upgrade(Weapon weapon, GamePanel game) {
        int currentLevel = level(weapon);
        if (currentLevel == 0 || currentLevel >= MAX_WEAPON_LEVEL) return false;
        if (mastery(weapon) < masteryRequired(weapon)) return false;
        int cost = upgradeCost(weapon);
        if (!game.waveManager.spendAtArmory(cost, weapon.melee())) return false;
        practice.remove(weapon);
        int nextLevel = currentLevel + 1;
        levels.put(weapon, nextLevel);
        if (weapon == Weapons.MACHINE) {
            game.syncDeployedMachineGunLevel(nextLevel);
        }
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
        java.util.Arrays.fill(itemCounts, 0);
        active = activeWeapon = 0;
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
