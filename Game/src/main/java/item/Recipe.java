package item;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Công thức bất biến gồm trang bị kết quả và tối đa hai loại nguyên liệu. */
public final class Recipe {
    private static final int MAX_INGREDIENT_TYPES = 2;

    private final EquipmentType result;
    private final Map<ItemType, Integer> ingredients;

    /** Tạo công thức với thứ tự nguyên liệu được giữ nguyên. */
    public Recipe(EquipmentType result, Map<ItemType, Integer> ingredients) {
        if (result == null || ingredients == null || ingredients.isEmpty()
                || ingredients.size() > MAX_INGREDIENT_TYPES) {
            throw new IllegalArgumentException("Công thức cần kết quả và từ 1 đến 2 loại nguyên liệu");
        }
        LinkedHashMap<ItemType, Integer> copy = new LinkedHashMap<>();
        for (Map.Entry<ItemType, Integer> entry : ingredients.entrySet()) {
            ItemType type = entry.getKey();
            Integer amount = entry.getValue();
            if (type == null || amount == null || amount <= 0 || type.isDefense()) {
                throw new IllegalArgumentException("Nguyên liệu công thức không hợp lệ");
            }
            copy.put(type, amount);
        }
        this.result = result;
        this.ingredients = Collections.unmodifiableMap(copy);
    }

    /** Trả về trang bị nhận được. */
    public EquipmentType getResult() { return result; }

    /** Trả về bản đồ nguyên liệu bất biến theo thứ tự khai báo. */
    public Map<ItemType, Integer> getIngredients() { return ingredients; }

    /** Kiểm tra túi có đủ toàn bộ nguyên liệu hay không. */
    public boolean canAfford(Inventory inventory) {
        if (inventory == null) throw new IllegalArgumentException("Túi đồ không được null");
        return ingredients.entrySet().stream().allMatch(e -> inventory.has(e.getKey(), e.getValue()));
    }

    /** Trả về số lượng còn thiếu của một nguyên liệu. */
    public int missing(Inventory inventory, ItemType type) {
        if (inventory == null || type == null) throw new IllegalArgumentException("Đối số không được null");
        return Math.max(0, ingredients.getOrDefault(type, 0) - inventory.count(type));
    }

    /** Kiểm tra trang bị kết quả đã đạt giới hạn chế tạo chưa. */
    public boolean isMaxed(Equipment equipment) {
        if (equipment == null) throw new IllegalArgumentException("Trang bị không được null");
        return equipment.isMaxed(result);
    }
}
