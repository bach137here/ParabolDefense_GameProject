package entity;

import java.awt.Rectangle;

/**
 * Hợp đồng chung cho mọi thực thể có thể nhận sát thương trong game
 * (Player, Monster, Defense, ParabolGate...).
 */
public interface Damageable {
    void takeDamage(int amount);

    Rectangle getHitbox();

    boolean isAlive();
}
