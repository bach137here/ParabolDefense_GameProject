package entity.monster;

import game.GamePanel;

public class BulletHellBoss extends Monster {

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