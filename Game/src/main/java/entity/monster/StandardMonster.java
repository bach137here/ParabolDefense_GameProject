package entity.monster;

import entity.Damageable;
import game.GamePanel;

/**
 * Quái đánh gần dùng chung cho các loại quái thường thông qua MonsterType.
 */
public class StandardMonster extends Monster {

    public StandardMonster(GamePanel gp, MonsterType type, int startX, int startY) {
        super(gp, type, startX, startY);
    }

    @Override
    public void attack(Damageable target) {
        target.takeDamage(attackPower);
    }
}
