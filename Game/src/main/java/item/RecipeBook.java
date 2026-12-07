package item;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Danh sách công thức chế tạo mặc định của M5. */
public final class RecipeBook {
    private RecipeBook() { }

    /**
     * Trả về các công thức theo bậc sức mạnh thực tế:
     * - Lõi Boss: chỉ dùng cho Bạn trai Bách Khoa và Chiến Giáp Mecha.
     * - Trái tim giải tích: chỉ dùng cho Trái tim Bách khoa, Bạn trai Bách Khoa và Chiến Giáp Mecha.
     * - 6 nguyên liệu thường còn lại được phân bổ đều (8-9 đơn vị mỗi loại).
     */
    public static List<Recipe> defaults() {
        return List.of(
                new Recipe(EquipmentType.GATE_UPGRADE, ingredients(ItemType.CONCRETE, 2, ItemType.PAPER, 2)),
                new Recipe(EquipmentType.HUST_ARMOR, ingredients(ItemType.PAPER, 2, ItemType.GRADE_A, 1)),
                new Recipe(EquipmentType.AUTO_CARD, ingredients(ItemType.CIRCUIT, 2, ItemType.RED_PEN, 1)),
                new Recipe(ItemType.MEDICAL_KIT, ingredients(ItemType.ENERGY_CAN, 1, ItemType.RED_PEN, 1)),
                new Recipe(EquipmentType.BACKPACK, ingredients(ItemType.PAPER, 2, ItemType.RED_PEN, 1)),
                new Recipe(ItemType.SANDBAG, ingredients(ItemType.CONCRETE, 1, ItemType.PAPER, 1)),
                new Recipe(ItemType.SPIKE_BARRICADE, ingredients(ItemType.CONCRETE, 2, ItemType.RED_PEN, 2)),
                new Recipe(ItemType.SLOW_TOWER, ingredients(ItemType.ENERGY_CAN, 2, ItemType.GRADE_A, 1)),
                new Recipe(ItemType.AUTOTURRET, ingredients(ItemType.CIRCUIT, 2, ItemType.CONCRETE, 2)),
                new Recipe(ItemType.BOMB, ingredients(ItemType.ENERGY_CAN, 1, ItemType.CIRCUIT, 1)),
                new Recipe(EquipmentType.HUST_HEART, ingredients(ItemType.CALCULUS_HEART, 2, ItemType.ENERGY_CAN, 2)),
                new Recipe(EquipmentType.SPELLBOOK, ingredients(ItemType.PAPER, 3, ItemType.GRADE_A, 2)),
                new Recipe(EquipmentType.COMPANION, ingredients(ItemType.BOSS_CORE, 1, ItemType.CALCULUS_HEART, 2)),
                new Recipe(ItemType.SNIPER_TOWER, ingredients(ItemType.RED_PEN, 3, ItemType.GRADE_A, 2)),
                new Recipe(ItemType.TESLA_TOWER, ingredients(ItemType.ENERGY_CAN, 3, ItemType.GRADE_A, 3)),
                new Recipe(EquipmentType.ARTILLERY, ingredients(ItemType.CIRCUIT, 3, ItemType.CONCRETE, 2)),
                new Recipe(ItemType.BATTLE_MECHA, ingredients(ItemType.BOSS_CORE, 2, ItemType.CALCULUS_HEART, 4)));
    }

    private static Map<ItemType, Integer> ingredients(ItemType first, int firstCount) {
        LinkedHashMap<ItemType, Integer> result = new LinkedHashMap<>();
        result.put(first, firstCount);
        return result;
    }

    private static Map<ItemType, Integer> ingredients(
            ItemType first, int firstCount, ItemType second, int secondCount) {
        LinkedHashMap<ItemType, Integer> result = new LinkedHashMap<>();
        result.put(first, firstCount);
        result.put(second, secondCount);
        return result;
    }
}
