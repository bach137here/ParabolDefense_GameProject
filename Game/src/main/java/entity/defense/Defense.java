package entity.defense;


import view.Viewport;
import entity.Entity;
import game.GamePanel;
import item.ItemType;
import entity.monster.Monster;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * Lớp cha trừu tượng cho mọi công trình phòng thủ đặt trên sân trường
 * (Sandbag, Autoturret, và các tháp mở rộng như SlowTower, TeslaTower, SniperTower, Barricade).
 *
 * <p>Thiết kế theo mẫu <b>Template Method</b>:
 * <ul>
 *     <li>{@link #upgrade()} kiểm tra cấp tối đa, tăng {@code level}, gọi {@link #onUpgrade()} để lớp con tự nâng chỉ số riêng.</li>
 *     <li>{@link #repair(int)} hồi máu an toàn không vượt {@code maxHp}.</li>
 *     <li>{@link #drawHpBar(Graphics2D)} và {@link #drawRange(Graphics2D, Color, Color)} dùng chung cho mọi công trình.</li>
 * </ul>
 */
public abstract class Defense extends Entity {

    private final int cost;

    /** Cấp độ hiện tại của công trình (1 .. maxLevel). */
    protected int level = 1;
    protected int maxLevel = 3;
    /** Chi phí tham chiếu (theo coin hoặc đơn vị nâng cấp) để lên cấp kế tiếp. */
    protected int upgradeCost;

    protected Defense(GamePanel gp, int x, int y, int maxHp, int cost) {
        this(gp, x, y, maxHp, cost, new Rectangle(4, 8, 40, 36));
    }

    protected Defense(GamePanel gp, int x, int y, int maxHp, int cost, Rectangle solidArea) {
        super(gp);
        this.x = x;
        this.y = y;
        this.maxHp = maxHp;
        this.hp = maxHp;
        this.cost = cost;
        this.upgradeCost = Math.max(10, cost);
        this.solidArea = solidArea;
        // Công trình đứng cố định nên không cần kiểm tra biên đi bộ mỗi frame
        this.boundToPavement = false;
    }

    @Override
    protected boolean isDemoInvulnerable() {
        return true;
    }

    public int getCost() {
        return cost;
    }

    // Lớp con override để trả về loại vật phẩm tương ứng (ItemType) của công trình phòng thủ này
    public abstract ItemType getItemType();

    public int getLevel() {
        return level;
    }

    public int getMaxLevel() {
        return maxLevel;
    }

    public int getUpgradeCost() {
        return upgradeCost;
    }

    /** Kiểm tra công trình có còn nâng cấp được nữa hay không. */
    public boolean canUpgrade() {
        return alive && level < maxLevel;
    }

    /**
     * Nâng cấp công trình lên 1 cấp (Template Method).
     * Lớp con override {@link #onUpgrade()} để tăng sát thương, tầm bắn, giáp, tốc độ bắn...
     *
     * @return true nếu nâng cấp thành công, false nếu đã đạt cấp tối đa hoặc đã bị phá
     */
    public boolean upgrade() {
        if (!canUpgrade()) {
            return false;
        }
        level++;
        onUpgrade();
        // Hồi đầy HP sau khi gia cố lên cấp mới
        hp = maxHp;
        upgradeCost = (int) Math.round(upgradeCost * 1.5);
        return true;
    }

    /** Hook cho lớp con tự tăng chỉ số khi lên cấp. */
    protected void onUpgrade() {
        maxHp += 10;
    }

    /**
     * Sửa chữa công trình thêm tối đa {@code amount} HP.
     *
     * @return lượng HP thực sự đã hồi phục (0 nếu công trình đã đầy máu hoặc đã vỡ)
     */
    public int repair(int amount) {
        if (!alive || amount <= 0 || hp >= maxHp) {
            return 0;
        }
        int before = hp;
        hp = Math.min(maxHp, hp + amount);
        return hp - before;
    }

    public void onDamageBy(Monster monster, int damage) {
        // Lớp con override để phản dame hoặc giảm sát thương
    }

    /** Số coin hoàn lại (50%) khi tháo dỡ công trình. */
    public int getRefundCost() {
        return Math.max(1, cost / 2);
    }

    /**
     * Tầm hoạt động tính theo pixel (0 nếu là công trình chắn đường thuần túy như Sandbag).
     * Dùng để vẽ vòng tròn tầm bắn khi preview hoặc debug.
     */
    public int getRange() {
        return 0;
    }

    /**
     * Công trình có chặn bước đi của quái hay không.
     * Mặc định true; các bẫy đặt sàn (như mìn/bẫy keo mở rộng sau này) có thể override trả về false.
     */
    public boolean blocksMonsters() {
        return true;
    }

    /** Tên hiển thị tiếng Việt trên gợi ý tương tác và UI. */
    public String getDisplayName() {
        return getClass().getSimpleName();
    }

    /** Chuỗi thông số tóm tắt hiển thị khi người chơi đứng gần công trình. */
    public String getStatusText() {
        return getDisplayName() + " Lv." + level + " (" + hp + "/" + maxHp + " HP)";
    }

    protected int towerSpriteY(int size) {
        int ground = (Viewport.TILE * 4) / 5;
        return y + ground - Math.round(ground * size / (float) Viewport.TILE);
    }

    protected void drawTowerSprite(Graphics2D g2, BufferedImage image, int size, boolean facingLeft) {
        Graphics2D sprite = (Graphics2D) g2.create();
        sprite.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        int left = x + (Viewport.TILE - size) / 2;
        sprite.drawImage(image, facingLeft ? left + size : left, towerSpriteY(size),
                facingLeft ? -size : size, size, null);
        sprite.dispose();
    }

    /** True nếu công trình luôn hiện thanh máu kể cả khi còn đầy (các tháp chiến đấu). */
    protected boolean alwaysShowsHealthBar() {
        return false;
    }

    /** Vẽ thanh máu căn giữa ngay phía trên đỉnh sprite công trình và huy hiệu cấp độ. */
    protected void drawHpBar(Graphics2D g2) {
        drawHpBar(g2, y);
    }

    protected void drawHpBar(Graphics2D g2, int spriteTop) {
        int barWidth = 40;
        int barHeight = 5;
        int barX = x + (Viewport.TILE - barWidth) / 2;
        int barY = spriteTop - barHeight - 4;

        boolean showHealth = hp < maxHp || alwaysShowsHealthBar();
        if (showHealth) {
            double ratio = Math.max(0.0, (double) hp / maxHp);

            g2.setColor(new Color(20, 20, 28, 200));
            g2.fillRect(barX - 1, barY - 1, barWidth + 2, barHeight + 2);

            g2.setColor(new Color(90, 25, 25));
            g2.fillRect(barX, barY, barWidth, barHeight);

            Color fillColor = ratio > 0.5
                    ? new Color(65, 205, 95)
                    : (ratio > 0.25 ? new Color(240, 180, 45) : new Color(225, 65, 65));
            g2.setColor(fillColor);
            g2.fillRect(barX, barY, (int) Math.round(ratio * barWidth), barHeight);
        }

        // Huy hiệu cấp độ nhỏ khi đã nâng cấp từ Lv.2 trở lên
        if (level > 1) {
            Graphics2D badgeG = (Graphics2D) g2.create();
            ui.UIFont.enableTextAntialiasing(badgeG);
            badgeG.setFont(ui.UIFont.bold(10));
            String tag = "Lv" + level;
            int badgeY = showHealth ? (barY - 3) : (spriteTop - 3);
            badgeG.setColor(new Color(18, 18, 31, 210));
            badgeG.drawString(tag, x + 3, badgeY + 1);
            badgeG.setColor(new Color(255, 220, 90));
            badgeG.drawString(tag, x + 2, badgeY);
            badgeG.dispose();
        }
    }

    /** Vẽ vòng tròn thể hiện tầm bắn quanh tâm công trình (nếu getRange() > 0). */
    public void drawRange(Graphics2D g2, Color fillColor, Color borderColor) {
        int range = getRange();
        if (range <= 0) {
            return;
        }
        int cx = (int) Math.round(getCenterX());
        int cy = (int) Math.round(getCenterY());
        int diameter = range * 2;

        Graphics2D rangeG = (Graphics2D) g2.create();
        rangeG.setColor(fillColor);
        rangeG.fillOval(cx - range, cy - range, diameter, diameter);
        rangeG.setColor(borderColor);
        rangeG.setStroke(new BasicStroke(1.5f));
        rangeG.drawOval(cx - range, cy - range, diameter, diameter);
        rangeG.dispose();
    }
}
