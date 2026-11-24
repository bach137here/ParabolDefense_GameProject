package item;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/** Túi đồ lưu số lượng của từng loại vật phẩm. */
public class Inventory {
    private final Map<ItemType, Integer> items = new EnumMap<>(ItemType.class);

    /** Thêm số lượng dương của một loại vật phẩm. */
    public void add(ItemType type, int amount) {
        if (type == null) {
            throw new IllegalArgumentException("Loại vật phẩm không được null");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn 0");
        }
        items.merge(type, amount, Integer::sum);
    }

    /** Trừ số lượng; trả về false và giữ nguyên túi nếu không đủ. */
    public boolean remove(ItemType type, int amount) {
        if (type == null || amount <= 0) {
            throw new IllegalArgumentException("Loại và số lượng phải hợp lệ");
        }
        int current = count(type);
        if (current < amount) {
            return false;
        }
        if (current == amount) {
            items.remove(type);
        } else {
            items.put(type, current - amount);
        }
        return true;
    }

    /** Trả về số lượng hiện có của loại vật phẩm. */
    public int count(ItemType type) {
        if (type == null) {
            throw new IllegalArgumentException("Loại vật phẩm không được null");
        }
        return items.getOrDefault(type, 0);
    }

    /** Kiểm tra túi có ít nhất số lượng yêu cầu hay không. */
    public boolean has(ItemType type, int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Số lượng không được âm");
        }
        return count(type) >= amount;
    }

    /** Trả về bản sao chỉ đọc của số lượng các vật phẩm. */
    public Map<ItemType, Integer> asMap() {
        return Collections.unmodifiableMap(new EnumMap<>(items));
    }
}
