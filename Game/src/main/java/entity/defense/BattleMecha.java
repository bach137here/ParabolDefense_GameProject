package entity.defense;

import entity.DanmakuProjectile;
import entity.Player;
import entity.Projectile;
import game.GamePanel;
import item.ItemType;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

/**
 * <b>Chiến Giáp Mecha ({@code BattleMecha})</b> — công trình cỡ lớn (96x96) cho phép người chơi leo lên lái.
 *
 * <p>Khi người chơi ngồi vào buồng lái:
 * <ul>
 *     <li><b>WASD</b>: di chuyển tự do trong sân để né đạn Touhou.</li>
 *     <li><b>Chuột</b>: xoay tháp pháo 360° ngắm theo con trỏ ({@code aimAngle}).</li>
 *     <li><b>Chuột trái / Space</b>: bắn đạn Plasma đôi liên thanh.</li>
 *     <li><b>Chuột phải / F</b>: bắn Pháo Năng Lượng hạng nặng (có hồi chiêu, xuyên mục tiêu).</li>
 *     <li><b>Shift (Focus Mode)</b>: giảm tốc di chuyển để luồn khe đạn hẹp, hiện lõi hitbox chính xác
 *         ({@code defense/mecha_core_hitbox}) và gom tia đạn bắn chụm sát thương cao hơn.</li>
 *     <li><b>C (Thruster Dash)</b>: lướt nhanh theo hướng di chuyển kèm bất tử ngắn (i-frame).</li>
 * </ul>
 *
 * <p>Tất cả asset hình ảnh đã được vẽ và gắn sẵn trong {@link #draw(Graphics2D)}.
 * Phần logic điều khiển và bắn đạn được chia thành các {@code TODO} có gợi ý chi tiết để bạn tự hoàn thiện.
 */
public class BattleMecha extends Defense {

    public static final int MAX_HP = 180;
    public static final int COST = 120;
    public static final int DRAW_SIZE = 96;

    protected static final double NORMAL_SPEED = 4.2;
    protected static final double FOCUS_SPEED = 2.0;
    protected static final double DASH_SPEED = 11.0;
    protected static final int DASH_DURATION = 10;
    protected static final int DASH_COOLDOWN = 75;
    protected static final int PRIMARY_COOLDOWN = 7;
    protected static final int CANNON_COOLDOWN = 150;
    protected static final int FOCUS_CORE_SIZE = 10;

    protected boolean piloted;
    protected Player pilot;

    protected double aimAngle = 0.0;
    protected boolean focusMode = false;

    protected int dashFrames = 0;
    protected int dashCooldown = 0;
    protected double dashDirX = 1.0;
    protected double dashDirY = 0.0;

    protected int primaryCooldown = 0;
    protected int cannonCooldown = 0;
    protected int muzzleFlashFrames = 0;

    protected int energy = 100;
    protected int maxEnergy = 100;
    protected int grazeCount = 0;

    protected int plasmaDamage = 2;
    protected int cannonDamage = 14;

    public BattleMecha(GamePanel gp, int x, int y) {
        super(gp, x, y, MAX_HP, COST, new Rectangle(24, 34, 48, 48));
        this.maxLevel = 3;
        this.speed = (int) Math.round(NORMAL_SPEED);
        // Mecha cần va chạm với biên sân lát đá khi người chơi lái di chuyển
        this.boundToPavement = true;
    }

    public boolean isPiloted() {
        return piloted && alive;
    }

    public Player getPilot() {
        return pilot;
    }

    public boolean isFocusMode() {
        return focusMode;
    }

    public double getAimAngle() {
        return aimAngle;
    }

    /**
     * Hitbox lõi siêu nhỏ kiểu Touhou (10x10px ở chính tâm Mecha),
     * dùng để kiểm tra trúng đạn công bằng khi né mưa đạn dày đặc.
     */
    public Rectangle getPrecisionHitbox() {
        int cx = (int) Math.round(getCenterX());
        int cy = (int) Math.round(getCenterY());
        int half = FOCUS_CORE_SIZE / 2;
        return new Rectangle(cx - half, cy - half, FOCUS_CORE_SIZE, FOCUS_CORE_SIZE);
    }

    /**
     * TODO (Mecha Step 1 - Lên/Xuống Mecha):
     * Gọi khi người chơi nhấn [E] cạnh Mecha.
     * Gợi ý:
     *   - Gán this.pilot = player; this.piloted = true;
     *   - Lưu/đồng bộ trạng thái trên Player (ví dụ player.mountMecha(this)) để Player ẩn đi và không tự đi bộ rời khỏi Mecha.
     *   - Đặt aimAngle ban đầu theo hướng nhìn của player: Math.atan2(player.facingY, player.facingX).
     */
    public void mount(Player player) {
        if (player == null || !alive || piloted) return;
        this.pilot = player;
        this.piloted = true;
        this.aimAngle = Math.atan2(player.facingY, player.facingX);
        // TODO: Gọi player.mountMecha(this) sau khi bạn thêm getter/setter trên Player
    }

    /**
     * TODO (Mecha Step 1b - Rời Mecha):
     * Gọi khi người chơi nhấn [E] lần nữa hoặc khi Mecha bị phá hủy.
     * Gợi ý:
     *   - Đưa pilot ra cạnh Mecha (kiểm tra vị trí hợp lệ trên sân hoặc đặt về tâm Mecha).
     *   - Reset focusMode = false; dashFrames = 0; dx = dy = 0; moving = false;
     *   - Gán piloted = false; pilot = null;
     */
    public void dismount() {
        if (!piloted) return;
        // TODO: Cập nhật vị trí pilot an toàn và gọi pilot.leaveMecha()
        focusMode = false;
        dashFrames = 0;
        dx = 0;
        dy = 0;
        moving = false;
        piloted = false;
        pilot = null;
    }

    @Override
    protected double movementSpeed() {
        if (!piloted) return 0;
        if (dashFrames > 0) return DASH_SPEED;
        return focusMode ? FOCUS_SPEED : NORMAL_SPEED;
    }

    @Override
    public void setAction() {
        if (primaryCooldown > 0) primaryCooldown--;
        if (cannonCooldown > 0) cannonCooldown--;
        if (dashCooldown > 0) dashCooldown--;
        if (muzzleFlashFrames > 0) muzzleFlashFrames--;

        if (!piloted || pilot == null || !pilot.alive) {
            dx = 0;
            dy = 0;
            moving = false;
            focusMode = false;
            return;
        }

        if (dashFrames > 0) {
            dx = dashDirX;
            dy = dashDirY;
            moving = true;
            dashFrames--;
            return;
        }

        updatePilotedControls();
    }

    /**
     * TODO (Mecha Step 2 - Điều khiển né & ngắm bắn đồng thời):
     * Đọc input từ {@code gp.keyH} và {@code gp.mouseH} để điều khiển Mecha mỗi frame:
     * <ol>
     *     <li><b>Ngắm 360° theo chuột</b>:
     *         {@code aimAngle = Math.atan2(gp.mouseH.mouseY - getCenterY(), gp.mouseH.mouseX - getCenterX());}</li>
     *     <li><b>Chế độ Focus (SHIFT)</b>:
     *         {@code focusMode = gp.keyH.focusPressed;} (thêm {@code focusPressed} cho VK_SHIFT trong KeyHandler).</li>
     *     <li><b>Di chuyển 8 hướng (WASD)</b>:
     *         tính {@code mx = (right ? 1 : 0) - (left ? 1 : 0)}, {@code my = (down ? 1 : 0) - (up ? 1 : 0)},
     *         chuẩn hóa vector {@code (dx, dy)} chia cho {@code Math.hypot(mx, my)} nếu khác 0, đặt {@code moving = true}.</li>
     *     <li><b>Lướt né (C)</b>: nếu {@code gp.keyH.dashPressed && dashCooldown == 0} -> gọi {@link #tryDash(double, double)}.</li>
     *     <li><b>Bắn chính (Chuột trái hoặc Space)</b>: nếu {@code primaryCooldown == 0} -> gọi {@link #firePrimaryTwinCannons()}.</li>
     *     <li><b>Pháo nặng (Chuột phải hoặc F)</b>: nếu {@code cannonCooldown == 0} -> gọi {@link #fireHeavyCannon()}.</li>
     *     <li><b>Đồng bộ tọa độ pilot</b>: giữ {@code pilot.x, pilot.y} ở tâm Mecha để camera/AI nhận biết vị trí người chơi.</li>
     * </ol>
     */
    protected void updatePilotedControls() {
        // TODO: Triển khai điều khiển theo hướng dẫn Javadoc ở trên
        dx = 0;
        dy = 0;
        moving = false;
    }

    /**
     * TODO (Mecha Step 3 - Thruster Dash có i-frame):
     * Kích hoạt lướt né nhanh qua khe đạn:
     *   - Nếu (dirX, dirY) == (0, 0), lấy hướng ngược hoặc hướng aimAngle: (Math.cos(aimAngle), Math.sin(aimAngle)).
     *   - Chuẩn hóa (dashDirX, dashDirY).
     *   - Gán dashFrames = DASH_DURATION; dashCooldown = DASH_COOLDOWN;
     *   - Bật miễn nhiễm đạn trong lúc lướt: invincibleCounter = Math.max(invincibleCounter, DASH_DURATION + 4);
     */
    protected void tryDash(double dirX, double dirY) {
        // TODO: Triển khai lướt né Dash
    }

    /**
     * TODO (Mecha Step 4 - Bắn súng Plasma đôi):
     * Bắn 2 tia {@link DanmakuProjectile} từ nòng trái/phải của tháp pháo:
     *   - Vector pháp tuyến của nòng: perpX = -Math.sin(aimAngle), perpY = Math.cos(aimAngle).
     *   - Hai điểm xuất phát lệch +-14px theo (perpX, perpY) và tiến 26px theo (Math.cos(aimAngle), Math.sin(aimAngle)).
     *   - Khi focusMode == true: góc lệch gần như 0 (bắn chụm xuyên tâm); khi thường: tỏa nhẹ +-0.06 rad.
     *   - Sprite: "projectile/mecha_plasma_" (animated = true), setRotateWithVelocity(true).
     *   - Thêm vào gp.projectiles, đặt primaryCooldown = PRIMARY_COOLDOWN, muzzleFlashFrames = 3.
     */
    protected void firePrimaryTwinCannons() {
        // TODO: Tạo 2 DanmakuProjectile và thêm vào gp.projectiles
    }

    /**
     * TODO (Mecha Step 5 - Pháo Năng Lượng hạng nặng):
     * Bắn 1 quả cầu năng lượng lớn từ nòng giữa:
     *   - Sprite: "projectile/mecha_cannon_" (animated = true), renderSize = 56, setRotateWithVelocity(true).
     *   - Gây sát thương lớn (cannonDamage), tốc độ 10, hoặc kèm hiệu ứng nổ lan/xuyên mục tiêu.
     *   - Đặt cannonCooldown = CANNON_COOLDOWN (hoặc tiêu hao energy).
     */
    protected void fireHeavyCannon() {
        // TODO: Tạo DanmakuProjectile hạng nặng và thêm vào gp.projectiles
    }

    /**
     * TODO (Mecha Step 6 - Thưởng Graze khi né sát đạn):
     * Được {@link DanmakuProjectile#checkGraze(BattleMecha)} gọi khi đạn sượt qua lõi Mecha.
     * Gợi ý: tăng grazeCount++, hồi +6 energy (tối đa maxEnergy) và giảm cannonCooldown đi 8 frame!
     */
    public void onGraze() {
        grazeCount++;
        energy = Math.min(maxEnergy, energy + 6);
        cannonCooldown = Math.max(0, cannonCooldown - 8);
    }

    @Override
    public void takeDamage(int amount) {
        if (invincibleCounter > 0 || !alive || amount <= 0) {
            return;
        }
        boolean wasPiloted = piloted;
        Player currentPilot = pilot;
        super.takeDamage(amount);
        if (piloted) {
            // I-frame ngắn kiểu Touhou khi trúng đạn để không bị mất máu dồn trong 1 frame
            invincibleCounter = Math.max(invincibleCounter, 35);
        }
        if (!alive && wasPiloted) {
            dismount();
            if (currentPilot != null && currentPilot.alive) {
                currentPilot.invincibleCounter = Math.max(currentPilot.invincibleCounter, 60);
            }
        }
    }

    @Override
    protected void onUpgrade() {
        maxHp += 45;
        plasmaDamage += 1;
        cannonDamage += 6;
        maxEnergy += 25;
        energy = maxEnergy;
    }

    @Override
    public ItemType getItemType() {
        return ItemType.BATTLE_MECHA;
    }

    @Override
    public String getDisplayName() {
        return "Chiến Giáp Mecha";
    }

    @Override
    public String getStatusText() {
        return String.format("%s Lv.%d (%d/%d HP · Graze %d)",
                getDisplayName(), level, hp, maxHp, grazeCount);
    }

    @Override
    public void draw(Graphics2D g2) {
        if (!alive) return;

        // 1. Chọn sprite thân Mecha theo trạng thái (đứng yên / đi bộ / dash)
        String bodyKey;
        if (dashFrames > 0) {
            bodyKey = "defense/mecha_dash";
        } else if (piloted && moving) {
            bodyKey = "defense/mecha_walk_" + spriteNum;
        } else {
            bodyKey = piloted ? "defense/mecha_idle_2" : "defense/mecha_idle_1";
        }
        BufferedImage bodyImg = gp.assets.getImage(bodyKey);
        BufferedImage turretImg = gp.assets.getImage("defense/mecha_turret");

        int drawX = x + (gp.tileSize - DRAW_SIZE) / 2;
        int drawY = y + (gp.tileSize - DRAW_SIZE) / 2;
        int cx = (int) Math.round(getCenterX());
        int cy = (int) Math.round(getCenterY());

        Graphics2D mechaG = (Graphics2D) g2.create();
        if (invincibleCounter > 0 && (invincibleCounter / 4) % 2 == 0) {
            mechaG.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f));
        }

        // Vẽ hào quang Focus nhẹ quanh Mecha
        if (piloted && focusMode) {
            mechaG.setColor(new Color(92, 242, 255, 38));
            mechaG.fillOval(cx - 42, cy - 42, 84, 84);
            mechaG.setColor(new Color(92, 242, 255, 130));
            mechaG.setStroke(new BasicStroke(1.5f));
            mechaG.drawOval(cx - 42, cy - 42, 84, 84);
        }

        // 2. Vẽ thân Mecha (96x96)
        mechaG.drawImage(bodyImg, drawX, drawY, DRAW_SIZE, DRAW_SIZE, null);

        // 3. Vẽ tháp pháo đôi xoay 360° quanh tâm Mecha
        Graphics2D turretG = (Graphics2D) mechaG.create();
        turretG.rotate(aimAngle, cx, cy);
        turretG.drawImage(turretImg, cx - DRAW_SIZE / 2, cy - DRAW_SIZE / 2, DRAW_SIZE, DRAW_SIZE, null);
        if (muzzleFlashFrames > 0) {
            turretG.setColor(new Color(120, 245, 255, 210));
            turretG.fillOval(cx + 32, cy - 22, 12, 12);
            turretG.fillOval(cx + 32, cy + 10, 12, 12);
        }
        turretG.dispose();
        mechaG.dispose();

        // 4. Khi giữ Shift (Focus Mode), vẽ lõi hitbox Touhou nổi bật trên cùng
        if (piloted && focusMode) {
            BufferedImage coreImg = gp.assets.getImage("defense/mecha_core_hitbox");
            int coreSize = 24;
            g2.drawImage(coreImg, cx - coreSize / 2, cy - coreSize / 2, coreSize, coreSize, null);
        }

        // 5. Thanh máu Mecha & thanh hồi chiêu Pháo nặng
        drawMechaBars(g2, cx, drawY);
    }

    private void drawMechaBars(Graphics2D g2, int cx, int drawY) {
        int barW = 64;
        int barX = cx - barW / 2;
        int barY = Math.max(4, drawY - 12);

        if (hp < maxHp || piloted) {
            double hpRatio = Math.clamp((double) hp / maxHp, 0.0, 1.0);
            g2.setColor(new Color(18, 22, 32, 215));
            g2.fillRect(barX - 1, barY - 1, barW + 2, 7);
            g2.setColor(new Color(85, 28, 34));
            g2.fillRect(barX, barY, barW, 5);
            g2.setColor(hpRatio > 0.5 ? new Color(85, 228, 132)
                    : (hpRatio > 0.25 ? new Color(245, 185, 60) : new Color(235, 70, 70)));
            g2.fillRect(barX, barY, (int) Math.round(barW * hpRatio), 5);
        }

        if (piloted) {
            int cdY = barY + 7;
            double ready = 1.0 - Math.clamp((double) cannonCooldown / CANNON_COOLDOWN, 0.0, 1.0);
            g2.setColor(new Color(18, 22, 32, 215));
            g2.fillRect(barX - 1, cdY - 1, barW + 2, 5);
            g2.setColor(new Color(45, 62, 82));
            g2.fillRect(barX, cdY, barW, 3);
            g2.setColor(ready >= 1.0 ? new Color(255, 212, 82) : new Color(92, 242, 255));
            g2.fillRect(barX, cdY, (int) Math.round(barW * ready), 3);
        }

        if (level > 1) {
            Graphics2D badge = (Graphics2D) g2.create();
            badge.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
            badge.setColor(new Color(255, 220, 90));
            badge.drawString("Lv" + level, barX - 22, barY + 6);
            badge.dispose();
        }
    }
}
