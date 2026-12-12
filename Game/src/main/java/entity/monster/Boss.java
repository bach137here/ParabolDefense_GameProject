package entity.monster;

import game.GamePanel;
import game.GameState;
import game.SoundEffect;
import java.awt.Graphics2D;

/**
 * Boss — quái có trận đánh riêng: nhiều pha, HUD riêng, và luật sát thương Cổng dùng chung.
 *
 * <p>Lớp này giữ phần giống nhau của mọi boss (cắn Cổng, rơi lõi) và khai seam
 * {@link #drawBossHud(Graphics2D)}; subtype chỉ thêm kỹ năng của mình.
 */
public abstract class Boss extends Monster {

    /** Sát thương mỗi cú đánh vào Cổng (chỉ khi người chơi đang ở trong Xưởng). */
    protected static final int WORKSHOP_GATE_DAMAGE = 2;

    protected Boss(GamePanel gp, int x, int y) {
        super(gp, x, y);
    }

    protected Boss(GamePanel gp, MonsterType type, int x, int y) {
        super(gp, type, x, y);
    }

    @Override
    public boolean isBoss() {
        return true;
    }

    @Override
    public boolean canDamageGate() {
        return gp.gameState == GameState.WORKSHOP;
    }

    /**
     * Cắn Cổng: chỉ khi được phép, chưa hồi chiêu, và Cổng còn sống.
     * Boss nào đánh Cổng theo cách khác thì override (ví dụ {@code IceBearBoss} dùng {@code performAttack}).
     */
    @Override
    public void attack() {
        if (!canDamageGate() || attackCooldown > 0 || gp.gate == null || !gp.gate.isAlive()) {
            return;
        }
        gp.gate.takeDamage(WORKSHOP_GATE_DAMAGE);
        attackCooldown = attackInterval;
        attackAnimation = 12;
        SoundEffect.play("claw");
    }

    @Override
    protected void dropLoot() {
        dropBossLoot();
    }

    /** Vẽ HUD riêng của boss (thanh máu, pha, buff). Mặc định không có. */
    public void drawBossHud(Graphics2D g2) {
        /* boss không cần HUD riêng thì để trống */
    }
}