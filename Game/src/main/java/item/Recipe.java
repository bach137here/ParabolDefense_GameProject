package item;


import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Crafting recipe with an equipment or inventory-item result. */
public final class Recipe {
    private static final int MAX_INGREDIENT_TYPES = 2;

    private final EquipmentType result;
    private final ItemType itemResult;
    private final Map<ItemType, Integer> ingredients;

    public Recipe(EquipmentType result, Map<ItemType, Integer> ingredients) {
        this(result, null, ingredients);
    }

    public Recipe(ItemType result, Map<ItemType, Integer> ingredients) {
        this(null, result, ingredients);
    }

    private Recipe(EquipmentType result, ItemType itemResult, Map<ItemType, Integer> ingredients) {
        if ((result == null) == (itemResult == null) || ingredients == null || ingredients.isEmpty()
                || ingredients.size() > MAX_INGREDIENT_TYPES) {
            throw new IllegalArgumentException("Công thức cần một kết quả và từ 1 đến 2 loại nguyên liệu");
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
        this.itemResult = itemResult;
        this.ingredients = Collections.unmodifiableMap(copy);
    }

    public EquipmentType getResult() { return result; }
    public ItemType getItemResult() { return itemResult; }
    public String getDisplayName() { return result != null ? result.getDisplayName() : itemResult.getDisplayName(); }
    public String iconName() { return result != null ? result.iconName() : itemResult.iconName(); }
    public String getDescription() {
        if (result != null) return result.getDescription();
        return switch (itemResult) {
            case AUTOTURRET -> "Đặt xuống sân để tự động ngắm và bắn quái";
            case ARTILLERY -> "Đặt xuống sân để bắn pháo diện rộng; rất ít máu";
            case SANDBAG -> "Đặt xuống sân để chắn quái và đạn";
            case SPIKE_BARRICADE -> "Chắn quái bền hơn bao cát, giảm sát thương và phản đòn cận chiến";
            case SLOW_TOWER -> "Bắn đạn băng làm chậm tốc độ di chuyển của quái trong tầm";
            case TESLA_TOWER -> "Phóng tia sét lan tấn công tối đa 3 quái cùng lúc ở tầm gần";
            case SNIPER_TOWER -> "Tầm bắn rất xa, đạn xuyên mục tiêu và có tỉ lệ chí mạng cao";
            case BOMB -> "Đặt ở chân. Quái giẫm lên sẽ kích nổ diện rộng";
            case MEDICAL_KIT -> "Dùng lập tức để hồi đầy 100% máu cho nhân vật";
            case BATTLE_MECHA -> "Chiến giáp cơ động: đặt sân, nhấn [E] lái, né đạn & bắn pháo";
            default -> "Dùng để đặt công trình phòng thủ";
        };
    }
    public Map<ItemType, Integer> getIngredients() { return ingredients; }

    public boolean canAfford(Inventory inventory) {
        if (inventory == null) throw new IllegalArgumentException("Túi đồ không được null");
        return ingredients.entrySet().stream().allMatch(e -> inventory.has(e.getKey(), e.getValue()));
    }

    public int missing(Inventory inventory, ItemType type) {
        if (inventory == null || type == null) throw new IllegalArgumentException("Đối số không được null");
        return Math.max(0, ingredients.getOrDefault(type, 0) - inventory.count(type));
    }

    public boolean isMaxed(Equipment equipment) {
        if (equipment == null) throw new IllegalArgumentException("Trang bị không được null");
        return result != null && equipment.count(result) + equipment.quickCount(result.inventoryType()) >= result.getMaxCount();
    }

    public int ownedCount(Equipment equipment) {
        return result != null
                ? equipment.count(result) + equipment.quickCount(result.inventoryType())
                : equipment.quickCount(itemResult);
    }

    public ItemType outputType() {
        return result != null ? result.inventoryType() : itemResult;
    }
}
