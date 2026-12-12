package entity.combat;

import entity.monster.Monster;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * Truy vấn mục tiêu trên danh sách quái: ai nằm trong bán kính, ai gần nhất, ai "tốt nhất" theo một
 * điểm số do nơi gọi quyết định.
 *
 * <p>Trước đây bốn công trình ({@code Autoturret}, {@code SlowTower}, {@code TeslaTower},
 * {@code SniperTower}) mỗi nơi tự viết lại vòng quét + luật bỏ qua quái đang bay. Nay luật đó là
 * {@link Monster#canBeTargeted()} (đa hình) và vòng quét nằm ở đây, nên công trình chỉ còn khai
 * <em>chính sách</em> của mình: khoảng cách, máu, hay quái chưa bị làm chậm.
 *
 * <p>Module thuần: không Swing, không trạng thái, test được bằng một danh sách dựng tay.
 */
public final class TargetScan {

    private TargetScan() {
    }

    /** Khoảng cách từ tâm quái tới một điểm. */
    public static double distanceTo(Monster monster, double x, double y) {
        return Math.hypot(monster.getCenterX() - x, monster.getCenterY() - y);
    }

    /** Mọi quái có thể bị nhắm và nằm trong bán kính, giữ nguyên thứ tự danh sách gốc. */
    public static List<Monster> inRadius(List<Monster> monsters, double x, double y, double radius) {
        List<Monster> found = new ArrayList<>();
        for (Monster monster : monsters) {
            if (monster.canBeTargeted() && distanceTo(monster, x, y) <= radius) found.add(monster);
        }
        return found;
    }

    /** Như {@link #inRadius} nhưng xếp từ gần tới xa. */
    public static List<Monster> inRadiusNearestFirst(List<Monster> monsters, double x, double y, double radius) {
        List<Monster> found = inRadius(monsters, x, y, radius);
        found.sort(Comparator.comparingDouble(monster -> distanceTo(monster, x, y)));
        return found;
    }

    /** Các quái có thể bị nhắm và thoả thêm một điều kiện của nơi gọi. */
    public static List<Monster> matching(List<Monster> monsters, Predicate<Monster> filter) {
        List<Monster> found = new ArrayList<>();
        for (Monster monster : monsters) {
            if (monster.canBeTargeted() && filter.test(monster)) found.add(monster);
        }
        return found;
    }

    /**
     * Mục tiêu trong bán kính có điểm số nhỏ nhất (điểm nhỏ hơn = được ưu tiên hơn);
     * {@code null} nếu không có mục tiêu nào.
     */
    public static Monster best(List<Monster> monsters, double x, double y, double radius,
                               ToDoubleFunction<Monster> score) {
        Monster best = null;
        double bestScore = Double.MAX_VALUE;
        for (Monster monster : monsters) {
            if (!monster.canBeTargeted()) continue;
            double distance = distanceTo(monster, x, y);
            if (distance > radius) continue;
            double value = score.applyAsDouble(monster);
            if (best == null || value < bestScore) {
                bestScore = value;
                best = monster;
            }
        }
        return best;
    }
}