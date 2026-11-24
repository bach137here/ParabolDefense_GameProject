package entity.monster;

import game.GamePanel;
import item.LootTable;

public class BulletHellBoss extends Monster {

    @Override
    protected void dropLoot() {
        gp.items.spawnAll(LootTable.BOSS.roll(), x, y);
    }

    public BulletHellBoss(GamePanel gp, int x, int y) {
        super(gp, x, y);

        spriteName = "boss";

        maxHp = 60;
        hp = maxHp;

        speed = 1;
        attackPower = 5;
        attackInterval = 90;
    }
}
