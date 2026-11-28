package item;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Danh sách công thức chế tạo mặc định của M5. */
public final class RecipeBook {
    private RecipeBook() { }

    /** Trả về năm công thức theo thứ tự hiển thị trong Xưởng. */
    public static List<Recipe> defaults() {
        return List.of(
                new Recipe(EquipmentType.MAGIC_NOTEBOOK,
                        ingredients(ItemType.PAPER, 5, ItemType.RED_PEN, 1)),
                new Recipe(EquipmentType.REINFORCED_BACKPACK,
                        ingredients(ItemType.PAPER, 8, ItemType.CONCRETE, 3)),
                new Recipe(EquipmentType.ENERGY_DRINK,
                        ingredients(ItemType.ENERGY_CAN, 2)),
                new Recipe(EquipmentType.GATE_UPGRADE,
                        ingredients(ItemType.CONCRETE, 10)),
                new Recipe(EquipmentType.ELECTRIC_GUN,
                        ingredients(ItemType.CIRCUIT, 3, ItemType.RED_PEN, 5)),
                new Recipe(EquipmentType.AUTO_CARD, ingredients(ItemType.CIRCUIT, 2, ItemType.PAPER, 3)),
                new Recipe(EquipmentType.FAST_AMMO, ingredients(ItemType.CONCRETE, 2, ItemType.RED_PEN, 1)),
                new Recipe(EquipmentType.MEDICAL_KIT, ingredients(ItemType.PAPER, 3, ItemType.ENERGY_CAN, 1)));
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
