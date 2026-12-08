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
     * - Nguyên liệu thường được phân bổ theo nhóm công thức, khoảng 12-18 đơn vị mỗi loại.
     */
    public static List<Recipe> defaults() {
        return List.of(
                new Recipe(EquipmentType.GATE_UPGRADE, ingredients(ItemType.CONCRETE, 3, ItemType.PAPER, 3)),
                new Recipe(EquipmentType.HUST_ARMOR, ingredients(ItemType.PAPER, 3, ItemType.GRADE_A, 2)),
                new Recipe(EquipmentType.AUTO_CARD, ingredients(ItemType.CIRCUIT, 3, ItemType.RED_PEN, 2)),
                new Recipe(ItemType.MEDICAL_KIT, ingredients(ItemType.ENERGY_CAN, 2, ItemType.RED_PEN, 2)),
                new Recipe(EquipmentType.BACKPACK, ingredients(ItemType.PAPER, 3, ItemType.RED_PEN, 2)),
                new Recipe(ItemType.SANDBAG, ingredients(ItemType.CONCRETE, 2, ItemType.PAPER, 2)),
                new Recipe(ItemType.SPIKE_BARRICADE, ingredients(ItemType.CONCRETE, 3, ItemType.RED_PEN, 3)),
                new Recipe(ItemType.SLOW_TOWER, ingredients(ItemType.ENERGY_CAN, 3, ItemType.GRADE_A, 2)),
                new Recipe(ItemType.AUTOTURRET, ingredients(ItemType.CIRCUIT, 3, ItemType.CONCRETE, 3)),
                new Recipe(ItemType.BOMB, ingredients(ItemType.ENERGY_CAN, 2, ItemType.CIRCUIT, 2)),
                new Recipe(EquipmentType.HUST_HEART, ingredients(ItemType.CALCULUS_HEART, 3, ItemType.ENERGY_CAN, 3)),
                new Recipe(EquipmentType.SPELLBOOK, ingredients(ItemType.PAPER, 4, ItemType.GRADE_A, 3)),
                new Recipe(EquipmentType.COMPANION, ingredients(ItemType.BOSS_CORE, 2, ItemType.CALCULUS_HEART, 3)),
                new Recipe(ItemType.SNIPER_TOWER, ingredients(ItemType.RED_PEN, 4, ItemType.GRADE_A, 3)),
                new Recipe(ItemType.TESLA_TOWER, ingredients(ItemType.ENERGY_CAN, 5, ItemType.GRADE_A, 4)),
                new Recipe(EquipmentType.ARTILLERY, ingredients(ItemType.CIRCUIT, 4, ItemType.CONCRETE, 3)),
                new Recipe(ItemType.BATTLE_MECHA, ingredients(ItemType.BOSS_CORE, 3, ItemType.CALCULUS_HEART, 5)));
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
