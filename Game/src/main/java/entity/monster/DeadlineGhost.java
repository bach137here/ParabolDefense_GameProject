package entity.monster;

import game.GamePanel;
import item.LootTable;

public class DeadlineGhost extends Monster {

    @Override
    protected void dropLoot() {
        gp.items.spawnAll(LootTable.GHOST.roll(), x, y);
    }

    public DeadlineGhost(GamePanel gp, int x, int y) {
        super(gp, x, y);

        spriteName = "ghost";

        maxHp = 3;
        hp = maxHp;

        speed = 2;
        attackPower = 1;
    }
}
