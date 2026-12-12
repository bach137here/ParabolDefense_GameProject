package entity.monster;

import game.GamePanel;
import game.GameState;
import game.SoundEffect;
import java.awt.Graphics2D;

/**
 * Boss — quái có trận đánh riêng: nhiều pha, HUD riêng, và luật sát thương Cổng dùng chung.
 *
 * <p>Trước đây các boss kế thừa thẳng {@code Monster} và mỗi lớp tự chép lại ba thứ giống hệt nhau:
 * {@code canDamageGate()}, {@code attack()} (cắn Cổng khi ở Xưởng), và {@code dropLoot()}. Việc phân
 * loại boss cũng nằm rải ở {@code WaveManager}, {@code GamePanel} dưới dạng chuỗi {@code instanceof}
 * bốn class cụ thể — thêm một boss là phải sửa những file không liên quan.
 *
 * <p>Nay: luật chung nằm ở đây, {@link #isBoss()} trả lời câu "đây có phải boss" mà không cần biết
 * class, và {@link #drawBossHud(Graphics2D)} là seam để vẽ HUD riêng của từng boss.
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