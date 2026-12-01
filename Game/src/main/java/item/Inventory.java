package item;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Túi đồ lưu số lượng của từng loại vật phẩm. */
public class Inventory {
    public static final int SLOTS = 4;
    private final Map<ItemType, Integer> items = new EnumMap<>(ItemType.class);
    private final List<ItemType> itemOrder = new ArrayList<>();
    private int bonusSlots;

    /** Thêm số lượng dương của một loại vật phẩm. */
    public synchronized boolean add(ItemType type, int amount) {
        if (type == null) {
            throw new IllegalArgumentException("Loại vật phẩm không được null");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn 0");
        }
        if (!items.containsKey(type)) {
            if (itemOrder.size() >= capacity()) return false;
            itemOrder.add(type);
        }
        items.merge(type, amount, Integer::sum);
        return true;
    }

    /** Trừ số lượng; trả về false và giữ nguyên túi nếu không đủ. */
    public synchronized boolean remove(ItemType type, int amount) {
        if (type == null || amount <= 0) {
            throw new IllegalArgumentException("Loại và số lượng phải hợp lệ");
        }
        int current = count(type);
        if (current < amount) {
            return false;
        }
        if (current == amount) {
            items.remove(type);
            itemOrder.remove(type);
        } else {
            items.put(type, current - amount);
        }
        return true;
    }

    public synchronized int capacity() { return SLOTS + bonusSlots; }

    public synchronized boolean canAdd(ItemType type) {
        return type != null && (items.containsKey(type) || itemOrder.size() < capacity());
    }

    public synchronized void setBonusSlots(int bonusSlots) {
        if (bonusSlots < 0) throw new IllegalArgumentException("Số ô cộng thêm không được âm");
        this.bonusSlots = bonusSlots;
    }

    /** Trả về số lượng hiện có của một loại vật phẩm. */
    public synchronized int count(ItemType type) {
        if (type == null) {
            throw new IllegalArgumentException("Loại vật phẩm không được null");
        }
        return items.getOrDefault(type, 0);
    }

    /** Kiểm tra túi có ít nhất số lượng yêu cầu hay không. */
    public synchronized boolean has(ItemType type, int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Số lượng không được âm");
        }
        return count(type) >= amount;
    }

    /** Xóa toàn bộ vật phẩm khi bắt đầu phiên chơi mới. */
    public synchronized void clear() {
        items.clear();
        itemOrder.clear();
    }

    /** Trả về bản sao chỉ đọc của số lượng các vật phẩm. */
    public synchronized Map<ItemType, Integer> asMap() {
        return Collections.unmodifiableMap(new EnumMap<>(items));
    }

    /** Trả về các loại đang có trong thứ tự được thêm vào túi. */
    public synchronized List<ItemType> orderedTypes() {
        return List.copyOf(itemOrder);
    }
}
