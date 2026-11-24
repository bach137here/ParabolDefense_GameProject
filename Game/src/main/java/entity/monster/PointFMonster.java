package entity.monster;

import game.GamePanel;
import item.LootTable;

public class PointFMonster extends Monster {

    @Override
    protected void dropLoot() {
        gp.items.spawnAll(LootTable.POINT_F.roll(), x, y);
    }

    public PointFMonster(GamePanel gp, int x, int y) {
        super(gp, x, y);

        spriteName = "pointf";

        maxHp = 8;
        hp = maxHp;

        speed = 1;
        attackPower = 2;
        attackInterval = 60;
    }
}
