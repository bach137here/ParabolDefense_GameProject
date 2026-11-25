package entity.monster;

import game.GamePanel;
import item.LootTable;

/**
 * Quái đánh gần dùng chung cho các loại quái môn học thông qua {@link MonsterType}
 * (Giải tích 1/2/3, Đại số, Thi giữa kỳ, Bài tập lớn).
 *
 * <p>Trong đó nhóm {@link MonsterType.Role#SIEGE} (Midterm, BTL) có máu dày và tự động
 * gây sát thương nhân hệ số (x1.5 / x2.0) lên các công trình {@code Defense}.
 *
 * <p>TODO (Mở rộng): Có thể tách riêng {@code SplitterMonster} cho Giải tích 3 (chết tách 2 con nhỏ)
 * hoặc {@code ArmoredMonster} cho Đại số (giảm sát thương từ đạn thường).
 */
public class StandardMonster extends Monster {

    public StandardMonster(GamePanel gp, MonsterType type, int startX, int startY) {
        super(gp, type, startX, startY);
    }

    @Override
    protected void dropLoot() {
        if (type != null && type.getRole() == MonsterType.Role.SIEGE) {
            gp.items.spawnAll(LootTable.POINT_F.roll(), x, y);
        } else {
            gp.items.spawnAll(LootTable.GHOST.roll(), x, y);
        }
    }
}
