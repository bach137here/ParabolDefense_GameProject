package entity.defense;

import game.GamePanel;
import item.ItemType;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

/**
 * Bao cát phòng thủ: chặn bước tiến của quái và hứng đạn từ quái đánh xa / Boss.
 *
 * <p>Nâng cấp giúp tăng mạnh máu tối đa và cộng thêm giáp giảm sát thương nhận vào:
 * <ul>
 *     <li>Lv.1: 25 HP, 0 giáp</li>
 *     <li>Lv.2: 40 HP, giảm 1 sát thương mỗi đòn (tối thiểu nhận 1)</li>
 *     <li>Lv.3: 60 HP, giảm 2 sát thương mỗi đòn (tối thiểu nhận 1)</li>
 * </ul>
 *
 * <p>TODO (Mở rộng): Có thể tạo lớp {@code SpikeBarricade extends Defense} dùng bộ asset
 * {@code defense/barricade_1.png} & {@code defense/barricade_2.png} vừa giảm sát thương vừa phản dame
 * khi bị quái đánh cận chiến.
 */
public class Sandbag extends Defense {

    public static final int MAX_HP = 25;
    public static final int COST = 10;

    /** Lượng sát thương được giảm bớt ở các cấp cao. */
    private int damageReduction = 0;

    public Sandbag(GamePanel gp, int x, int y) {
        super(gp, x, y, MAX_HP, COST, new Rectangle(4, 14, 40, 30));
    }

    @Override
    public void takeDamage(int amount) {
        if (invincibleCounter > 0 || !alive || amount <= 0) {
            return;
        }
        // Giáp giúp bao cát chịu đòn lâu hơn trước bầy quái đông, luôn nhận ít nhất 1 sát thương
        int mitigatedDamage = Math.max(1, amount - damageReduction);
        super.takeDamage(mitigatedDamage);
    }

    @Override
    protected void onUpgrade() {
        if (level == 2) {
            maxHp = 40;
            damageReduction = 1;
        } else {
            maxHp = 60;
            damageReduction = 2;
        }
    }

    @Override
    public String getDisplayName() {
        return "Bao cát";
    }

    @Override
    public String getStatusText() {
        return "Bao cát Lv." + level + " (" + hp + "/" + maxHp + " HP, Giáp -" + damageReduction + ")";
    }

    @Override
    public void draw(Graphics2D g2) {
        String imageKey = ((double) hp / maxHp > 0.5) ? "defense/sandbag_1" : "defense/sandbag_2";
        BufferedImage image = gp.assets.getImage(imageKey);

        // Vẽ từ góc trên-trái (x, y) để hình trùng khít với solidArea
        g2.drawImage(image, x, y, gp.tileSize, gp.tileSize, null);
        drawHpBar(g2);
    }

    @Override
    public ItemType getItemType() {
        return ItemType.SANDBAG;
    }
}
