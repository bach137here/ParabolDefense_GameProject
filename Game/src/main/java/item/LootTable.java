package item;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Bảng xác suất rơi vật phẩm của từng nhóm quái. */
public final class LootTable {
    private static final Random SHARED_RANDOM = new Random();

    /** Giá trị khởi điểm, chỉnh ở M7. */
    public static final LootTable GHOST = new LootTable(List.of(
        new Drop(ItemType.PAPER, 0.24, 1, 1),
        new Drop(ItemType.CALCULUS_HEART, 0.14, 1, 1),
        new Drop(ItemType.CIRCUIT, 0.1, 1, 1),
        new Drop(ItemType.ENERGY_CAN, 0.08, 1, 1)
    ));
    /** Giá trị khởi điểm, chỉnh ở M7. */
    public static final LootTable POINT_F = new LootTable(List.of(
        new Drop(ItemType.GRADE_A, 0.18, 1, 1),
        new Drop(ItemType.ENERGY_CAN, 0.14, 1, 1),
        new Drop(ItemType.CIRCUIT, 0.16, 1, 1),
        new Drop(ItemType.CONCRETE, 0.24, 1, 1)
    ));
    /** Giá trị khởi điểm, chỉnh ở M7. */
    public static final LootTable BOSS = new LootTable(List.of(
        new Drop(ItemType.CALCULUS_HEART, 0.5, 1, 1),
        new Drop(ItemType.GRADE_A, 0.5, 1, 1),
        new Drop(ItemType.CIRCUIT, 0.2, 1, 1)
    ));

    private final List<Drop> drops;

    /** Tạo bảng từ danh sách cấu hình rơi. */
    public LootTable(List<Drop> drops) {
        if (drops == null) {
            throw new IllegalArgumentException("Danh sách rơi không được null");
        }
        this.drops = List.copyOf(drops);
    }

    /** Một cấu hình rơi gồm loại, xác suất và khoảng số lượng. */
    public record Drop(ItemType type, double chance, int min, int max) {
        public Drop {
            if (type == null || chance < 0.0 || chance > 1.0
                    || min < 1 || max < min) {
                throw new IllegalArgumentException("Cấu hình rơi không hợp lệ");
            }
        }
    }

    /** Tung bảng bằng bộ sinh số ngẫu nhiên dùng chung. */
    public List<ItemType> roll() {
        return roll(SHARED_RANDOM);
    }

    /** Tung bảng bằng bộ sinh số ngẫu nhiên được truyền vào. */
    public List<ItemType> roll(Random rng) {
        if (rng == null) {
            throw new IllegalArgumentException("Random không được null");
        }
        List<ItemType> result = new ArrayList<>();
        for (Drop drop : drops) {
            if (rng.nextDouble() < drop.chance()) {
                int amount = drop.min() + rng.nextInt(drop.max() - drop.min() + 1);
                for (int i = 0; i < amount; i++) {
                    result.add(drop.type());
                }
            }
        }
        return List.copyOf(result);
    }
}
