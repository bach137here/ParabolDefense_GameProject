package item;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Bảng xác suất rơi vật phẩm của từng nhóm quái:
 * <ul>
 *     <li>Nguyên liệu thường tỷ lệ theo tổng nhu cầu thực tế (công thức chế tạo × {@code maxCount}
 *         cộng tiêu hao nâng cấp công trình bằng Bê tông và sửa chữa bằng Giấy nháp).</li>
 *     <li>Dùng cơ chế rút bài chia đều (shuffle-bag) khi chơi thật ({@link #roll()}) để tránh chuỗi
 *         lệch quá nhiều một nguyên liệu trong khi nguyên liệu khác mãi không rơi.</li>
 *     <li>Lõi Boss chỉ rơi từ Boss ({@link #BOSS}).</li>
 * </ul>
 */
public final class LootTable {
    private static final Random SHARED_RANDOM = new Random();
    private static final int SHUFFLE_BAG_TARGET_SIZE = 30;

    /** Nhóm Ghost / Deadline: tổng 56% rớt đúng 1 nguyên liệu thường theo nhu cầu thực tế. */
    public static final LootTable GHOST = proportionalToRecipes(0.56);
    /** Nhóm Điểm F / BTL / Thi giữa kỳ: tổng 56% rớt đúng 1 nguyên liệu thường theo nhu cầu thực tế. */
    public static final LootTable POINT_F = proportionalToRecipes(0.56);
    /** Nhóm Specialist: tổng 40% rớt đúng 1 nguyên liệu thường theo nhu cầu thực tế. */
    public static final LootTable SPECIALIST = proportionalToRecipes(0.40);
    /** Boss: nguồn duy nhất rớt Lõi Boss (chắc chắn 1 Lõi Boss mỗi con). */
    public static final LootTable BOSS = new LootTable(List.of(
        new Drop(ItemType.BOSS_CORE, 1.0, 1, 1)
    ));

    /**
     * Tính tổng nhu cầu thực tế của từng nguyên liệu thường (loại trừ Lõi Boss):
     * - Công thức trang bị có {@code maxCount > 1} (Nâng cấp cổng ×3, Áo giáp ×3, Thẻ nâng cấp ×3)
     *   được nhân đúng theo số lần có thể chế tối đa.
     * - Cộng thêm tiêu hao ngoài bàn chế tạo: Mảnh bê tông (+15 cho nâng cấp công trình Lv.1→3)
     *   và Giấy nháp (+6 cho sửa chữa công trình).
     */
    public static Map<ItemType, Integer> effectiveIngredientDemand() {
        Map<ItemType, Integer> demand = new LinkedHashMap<>();
        for (Recipe recipe : RecipeBook.defaults()) {
            int multiplier = recipe.getResult() != null ? recipe.getResult().getMaxCount() : 1;
            for (var entry : recipe.getIngredients().entrySet()) {
                ItemType type = entry.getKey();
                if (type == ItemType.BOSS_CORE) continue;
                demand.merge(type, entry.getValue() * multiplier, Integer::sum);
            }
        }
        demand.merge(ItemType.CONCRETE, 15, Integer::sum);
        demand.merge(ItemType.PAPER, 6, Integer::sum);
        return Collections.unmodifiableMap(demand);
    }

    private static LootTable proportionalToRecipes(double totalDropChance) {
        Map<ItemType, Integer> demand = effectiveIngredientDemand();
        int totalDemand = demand.values().stream().mapToInt(Integer::intValue).sum();
        List<Drop> generated = new ArrayList<>(demand.size());
        for (var entry : demand.entrySet()) {
            double chance = totalDropChance * entry.getValue() / totalDemand;
            generated.add(new Drop(entry.getKey(), chance, 1, 1));
        }
        return new LootTable(generated);
    }

    /** Trả về danh sách cấu hình rơi bất biến của bảng hiện tại. */
    public List<Drop> getDrops() {
        return drops;
    }

    private final List<Drop> drops;
    private final double totalChance;
    private final List<ItemType> shuffleBag = new ArrayList<>();

    /** Tạo bảng từ danh sách cấu hình rơi (tổng xác suất <= 1.0 để mỗi lượt rớt tối đa 1 món). */
    public LootTable(List<Drop> drops) {
        if (drops == null) {
            throw new IllegalArgumentException("Danh sách rơi không được null");
        }
        double sum = 0.0;
        for (Drop drop : drops) {
            sum += drop.chance();
        }
        if (sum > 1.0 + 1e-9) {
            throw new IllegalArgumentException("Tổng xác suất rơi không được vượt quá 1.0");
        }
        this.drops = List.copyOf(drops);
        this.totalChance = sum;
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

    /** Tung bảng khi chơi thật: dùng shuffle-bag theo tỷ lệ chuẩn để tránh lệch cực đoan giữa các nguyên liệu. */
    public List<ItemType> roll() {
        synchronized (shuffleBag) {
            return rollBag(SHARED_RANDOM);
        }
    }

    /**
     * Tung bằng shuffle-bag với nguồn ngẫu nhiên cho trước — để kiểm thử tái lập được.
     * Không tự khoá; nơi gọi phải bảo đảm không tranh chấp với {@link #roll()}.
     */
    public List<ItemType> rollBag(Random rng) {
        if (rng == null) {
            throw new IllegalArgumentException("Random không được null");
        }
        if (drops.isEmpty() || totalChance <= 0.0) {
            return List.of();
        }
        if (drops.size() == 1) {
            return rng.nextDouble() < totalChance ? List.of(drops.get(0).type()) : List.of();
        }
        if (rng.nextDouble() >= totalChance) {
            return List.of();
        }
        if (shuffleBag.isEmpty()) {
            refillShuffleBag(rng);
        }
        return List.of(shuffleBag.remove(shuffleBag.size() - 1));
    }

    private void refillShuffleBag(Random rng) {
        for (Drop drop : drops) {
            int copies = Math.max(1, (int) Math.round(SHUFFLE_BAG_TARGET_SIZE * (drop.chance() / totalChance)));
            for (int i = 0; i < copies; i++) {
                shuffleBag.add(drop.type());
            }
        }
        Collections.shuffle(shuffleBag, rng);
    }

    /** Tung bảng một lần duy nhất theo xác suất độc lập (dùng cho kiểm thử định sẵn seed). */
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
