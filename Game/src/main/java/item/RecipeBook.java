package item;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Danh sách công thức chế tạo mặc định của M5. */
public final class RecipeBook {
    private RecipeBook() { }

    /**
     * Trả về các công thức cân bằng theo bậc sức mạnh và nhịp tiến trình 10 Wave:
     * - Tiêu hao & phòng thủ cơ bản (tổng 2-4): Bom, Túi cứu thương, Bao cát, Ba lô xịn.
     * - Phòng thủ & trang bị nền tảng (tổng 4): Hàng rào gai, Tháp làm chậm, Áo giáp, Thẻ nâng cấp, Nâng cấp cổng, Súng máy.
     * - Tháp & trang bị cao cấp (tổng 5-6): Pháo bắn, Tháp bắn tỉa, Sách phép thuật, Tháp Tesla.
     * - Thánh vật & siêu vũ khí: Trái tim Bách khoa, Bạn trai Bách Khoa (1 Lõi Boss), Chiến Giáp Mecha (1 Lõi Boss + 3 Trái tim giải tích).
     */
    public static List<Recipe> defaults() {
        return List.of(
                new Recipe(EquipmentType.GATE_UPGRADE, ingredients(ItemType.CONCRETE, 2, ItemType.PAPER, 2)),
                new Recipe(EquipmentType.HUST_ARMOR, ingredients(ItemType.PAPER, 2, ItemType.GRADE_A, 2)),
                new Recipe(EquipmentType.AUTO_CARD, ingredients(ItemType.CIRCUIT, 2, ItemType.RED_PEN, 2)),
                new Recipe(ItemType.MEDICAL_KIT, ingredients(ItemType.ENERGY_CAN, 1, ItemType.RED_PEN, 1)),
                new Recipe(EquipmentType.BACKPACK, ingredients(ItemType.PAPER, 2, ItemType.RED_PEN, 2)),
                new Recipe(ItemType.SANDBAG, ingredients(ItemType.CONCRETE, 2, ItemType.PAPER, 1)),
                new Recipe(ItemType.SPIKE_BARRICADE, ingredients(ItemType.CONCRETE, 2, ItemType.RED_PEN, 2)),
                new Recipe(ItemType.SLOW_TOWER, ingredients(ItemType.ENERGY_CAN, 2, ItemType.GRADE_A, 2)),
                new Recipe(ItemType.AUTOTURRET, ingredients(ItemType.CIRCUIT, 2, ItemType.CONCRETE, 2)),
                new Recipe(ItemType.BOMB, ingredients(ItemType.ENERGY_CAN, 1, ItemType.CIRCUIT, 1)),
                new Recipe(EquipmentType.HUST_HEART, ingredients(ItemType.CALCULUS_HEART, 2, ItemType.ENERGY_CAN, 2)),
                new Recipe(EquipmentType.SPELLBOOK, ingredients(ItemType.PAPER, 3, ItemType.GRADE_A, 2)),
                new Recipe(EquipmentType.COMPANION, ingredients(ItemType.BOSS_CORE, 1, ItemType.CALCULUS_HEART, 1)),
                new Recipe(ItemType.SNIPER_TOWER, ingredients(ItemType.RED_PEN, 3, ItemType.GRADE_A, 2)),
                new Recipe(ItemType.TESLA_TOWER, ingredients(ItemType.ENERGY_CAN, 3, ItemType.GRADE_A, 3)),
                new Recipe(EquipmentType.ARTILLERY, ingredients(ItemType.CIRCUIT, 3, ItemType.CONCRETE, 2)),
                new Recipe(ItemType.BATTLE_MECHA, ingredients(ItemType.BOSS_CORE, 1, ItemType.CALCULUS_HEART, 3)));
    }

    private static Map<ItemType, Integer> ingredients(
            ItemType first, int firstCount, ItemType second, int secondCount) {
        LinkedHashMap<ItemType, Integer> result = new LinkedHashMap<>();
        result.put(first, firstCount);
        result.put(second, secondCount);
        return result;
    }
}
