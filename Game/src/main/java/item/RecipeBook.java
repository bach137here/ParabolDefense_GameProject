package item;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Danh sách công thức chế tạo mặc định của M5. */
public final class RecipeBook {
    private RecipeBook() { }

    /** Trả về các công thức theo thứ tự hiển thị trong Xưởng. */
    public static List<Recipe> defaults() {
        return List.of(
                new Recipe(EquipmentType.GATE_UPGRADE, ingredients(ItemType.CONCRETE, 4)),
                new Recipe(EquipmentType.AUTO_CARD, ingredients(ItemType.CIRCUIT, 1, ItemType.PAPER, 2)),
                new Recipe(EquipmentType.MEDICAL_KIT, ingredients(ItemType.ENERGY_CAN, 2)),
                new Recipe(EquipmentType.BACKPACK, ingredients(ItemType.PAPER, 3)),
                new Recipe(ItemType.SANDBAG, ingredients(ItemType.CONCRETE, 2, ItemType.PAPER, 1)),
                new Recipe(ItemType.SPIKE_BARRICADE, ingredients(ItemType.CONCRETE, 3, ItemType.PAPER, 1)),
                new Recipe(ItemType.SLOW_TOWER, ingredients(ItemType.CONCRETE, 2, ItemType.ENERGY_CAN, 2)),
                new Recipe(ItemType.AUTOTURRET, ingredients(ItemType.CIRCUIT, 1, ItemType.CONCRETE, 2)),
                new Recipe(ItemType.BOMB, ingredients(ItemType.PAPER, 1, ItemType.CONCRETE, 1)),
                new Recipe(EquipmentType.HUST_HEART, ingredients(ItemType.CALCULUS_HEART, 2, ItemType.GRADE_A, 1)),
                new Recipe(EquipmentType.SPELLBOOK, ingredients(ItemType.GRADE_A, 2, ItemType.PAPER, 2)),
                new Recipe(EquipmentType.COMPANION, ingredients(ItemType.CALCULUS_HEART, 1, ItemType.CIRCUIT, 2)),
                new Recipe(ItemType.SNIPER_TOWER, ingredients(ItemType.CIRCUIT, 2, ItemType.CONCRETE, 2)),
                new Recipe(ItemType.TESLA_TOWER, ingredients(ItemType.CIRCUIT, 2, ItemType.GRADE_A, 2)),
                new Recipe(EquipmentType.ARTILLERY, ingredients(ItemType.CONCRETE, 3, ItemType.CIRCUIT, 3)),
                new Recipe(ItemType.BATTLE_MECHA, ingredients(ItemType.CIRCUIT, 4, ItemType.CALCULUS_HEART, 2)));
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
