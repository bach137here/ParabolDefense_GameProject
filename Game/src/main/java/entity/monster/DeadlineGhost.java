package entity.monster;

import game.GamePanel;

public class DeadlineGhost extends Monster {

    public DeadlineGhost(GamePanel gp, int x, int y) {
        super(gp, x, y);

        spriteName = "ghost";

        maxHp = 3;
        hp = maxHp;

        speed = 2;
        attackPower = 1;
    }
}