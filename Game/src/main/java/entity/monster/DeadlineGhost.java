package entity.monster;

import game.GamePanel;
import item.LootTable;

/**
 * Hồn ma Deadline ({@link MonsterType#DEADLINE_GHOST}):
 * chạy nhanh, tốc độ đánh cao nhưng máu ít; thường đi theo bầy để gây áp lực lên hàng rào.
 */
public class DeadlineGhost extends Monster {

    public DeadlineGhost(GamePanel gp, int x, int y) {
        super(gp, MonsterType.DEADLINE_GHOST, x, y);
    }

    @Override
    protected void dropLoot() {
        gp.items.spawnAll(LootTable.GHOST.roll(), x, y);
    }
}
