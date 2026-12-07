package item;

import java.util.List;
import java.util.Random;

/** Bảng xác suất rơi vật phẩm của từng nhóm quái (mỗi con rớt tối đa 1 nguyên liệu). */
public final class LootTable {
    private static final Random SHARED_RANDOM = new Random();

    /** Nhóm Ghost / Deadline: tổng 56% rớt đúng 1 món (ưu tiên đều 6 nguyên liệu thường + Trái tim giải tích hiếm). */
    public static final LootTable GHOST = new LootTable(List.of(
        new Drop(ItemType.PAPER, 0.09, 1, 1),
        new Drop(ItemType.RED_PEN, 0.09, 1, 1),
        new Drop(ItemType.ENERGY_CAN, 0.09, 1, 1),
        new Drop(ItemType.CONCRETE, 0.07, 1, 1),
        new Drop(ItemType.CIRCUIT, 0.07, 1, 1),
        new Drop(ItemType.GRADE_A, 0.07, 1, 1),
        new Drop(ItemType.CALCULUS_HEART, 0.08, 1, 1)
    ));
    /** Nhóm Điểm F / BTL / Thi giữa kỳ: tổng 56% rớt đúng 1 món (đối xứng tỉ lệ với GHOST). */
    public static final LootTable POINT_F = new LootTable(List.of(
        new Drop(ItemType.CONCRETE, 0.09, 1, 1),
        new Drop(ItemType.CIRCUIT, 0.09, 1, 1),
        new Drop(ItemType.GRADE_A, 0.09, 1, 1),
        new Drop(ItemType.PAPER, 0.07, 1, 1),
        new Drop(ItemType.RED_PEN, 0.07, 1, 1),
        new Drop(ItemType.ENERGY_CAN, 0.07, 1, 1),
        new Drop(ItemType.CALCULUS_HEART, 0.08, 1, 1)
    ));
    /** Nhóm Specialist: tổng 36% rớt đúng 1 trong 6 nguyên liệu thường với xác suất bằng nhau (6% mỗi loại). */
    public static final LootTable SPECIALIST = new LootTable(List.of(
        new Drop(ItemType.PAPER, 0.06, 1, 1),
        new Drop(ItemType.CONCRETE, 0.06, 1, 1),
        new Drop(ItemType.CIRCUIT, 0.06, 1, 1),
        new Drop(ItemType.ENERGY_CAN, 0.06, 1, 1),
        new Drop(ItemType.RED_PEN, 0.06, 1, 1),
        new Drop(ItemType.GRADE_A, 0.06, 1, 1)
    ));
    /** Boss: nguồn duy nhất rớt Lõi Boss (chắc chắn 1 Lõi Boss mỗi con). */
    public static final LootTable BOSS = new LootTable(List.of(
        new Drop(ItemType.BOSS_CORE, 1.0, 1, 1)
    ));

    private final List<Drop> drops;

    /** Tạo bảng từ danh sách cấu hình rơi (tổng xác suất <= 1.0 để mỗi lượt rớt tối đa 1 món). */
    public LootTable(List<Drop> drops) {
        if (drops == null) {
            throw new IllegalArgumentException("Danh sách rơi không được null");
        }
        double totalChance = 0.0;
        for (Drop drop : drops) {
            totalChance += drop.chance();
        }
        if (totalChance > 1.0 + 1e-9) {
            throw new IllegalArgumentException("Tổng xác suất rơi không được vượt quá 1.0");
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

    /** Tung bảng một lần duy nhất: trả về danh sách có tối đa 1 vật phẩm. */
    public List<ItemType> roll(Random rng) {
        if (rng == null) {
            throw new IllegalArgumentException("Random không được null");
        }
        double roll = rng.nextDouble();
        double cumulative = 0.0;
        for (Drop drop : drops) {
            cumulative += drop.chance();
            if (roll < cumulative) {
                return List.of(drop.type());
            }
        }
        return List.of();
    }
}
