package entity.monster;

import game.GamePanel;

public class PointFMonster extends Monster {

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