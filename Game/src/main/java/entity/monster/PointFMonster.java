package entity.monster;

import game.GamePanel;
import game.GameState;
import item.LootTable;

public class PointFMonster extends Monster {

    @Override
    protected void dropLoot() {
        gp.items.spawnAll(LootTable.POINT_F.roll(), x, y);
    }

    @Override
    protected boolean prefersPlayer() {
        double dx = gp.player.x + gp.player.solidArea.getCenterX() - x - solidArea.getCenterX();
        double dy = gp.player.y + gp.player.solidArea.getCenterY() - y - solidArea.getCenterY();
        return gp.gameState == GameState.PLAYING && gp.player.alive
                && Math.hypot(dx, dy) <= 160;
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
