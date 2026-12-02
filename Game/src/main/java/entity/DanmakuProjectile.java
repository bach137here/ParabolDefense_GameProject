package entity;

import entity.defense.BattleMecha;
import entity.defense.Defense;
import game.GamePanel;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

/**
 * Đạn chuyên dụng cho cơ chế Bullet-Hell (Touhou) và vũ khí của {@link BattleMecha}.
 *
 * <p>Mở rộng từ {@link Projectile} để hỗ trợ:
 * <ul>
 *     <li>Tọa độ thực {@code (exactX, exactY)} cho quỹ đạo cong ({@code angularVelocity}) và tăng/giảm tốc ({@code acceleration}).</li>
 *     <li>Xoay sprite theo hướng bay ({@code rotateWithVelocity}) cho dao tím, đạn plasma, đạn pháo Mecha.</li>
 *     <li>Đạn bay trên không ({@code passesOverDefenses = true}) buộc người chơi né trực tiếp theo style Touhou.</li>
 *     <li>Hitbox lõi nhỏ công bằng ({@code coreHitboxSize}) và cơ chế <b>Graze</b> (sượt đạn hồi năng lượng).</li>
 * </ul>
 *
 * <p>Các asset đã vẽ sẵn:
 * <ul>
 *     <li>Đạn Boss Touhou: {@code "projectile/danmaku_orb_red"}, {@code "projectile/danmaku_orb_blue"},
 *         {@code "projectile/danmaku_star_gold"}, {@code "projectile/danmaku_knife_purple"} (static, {@code animated = false}).</li>
 *     <li>Đạn Mecha: {@code "projectile/mecha_plasma_"}, {@code "projectile/mecha_cannon_"} (2 frame, {@code animated = true}).</li>
 * </ul>
 */
public class DanmakuProjectile extends Projectile {

    protected double exactX;
    protected double exactY;
    protected double exactSpeed;
    protected double angularVelocity;
    protected double acceleration;
    protected double minSpeed = 1.2;
    protected double maxSpeed = 12.0;

    protected boolean rotateWithVelocity;
    protected boolean passesOverDefenses = true;
    protected boolean hitsGate = false;
    protected boolean grazed = false;
    protected int coreHitboxSize = 10;
    protected int grazeRadius = 26;

    public DanmakuProjectile(
            GamePanel gp,
            double centerX,
            double centerY,
            double angleRad,
            double speed,
            Team team,
            String spriteKey,
            boolean animated,
            int damage
    ) {
        super(
                gp,
                (int) Math.round(centerX - gp.tileSize / 2.0),
                (int) Math.round(centerY - gp.tileSize / 2.0),
                Math.cos(angleRad),
                Math.sin(angleRad),
                team,
                spriteKey,
                animated,
                Math.max(1, (int) Math.round(speed)),
                damage
        );
        this.exactX = centerX - gp.tileSize / 2.0;
        this.exactY = centerY - gp.tileSize / 2.0;
        this.exactSpeed = speed;
        this.maxLife = 300; // Đạn Touhou tồn tại lâu hơn (5 giây) để bay hết màn hình
        setCoreHitboxSize(10);
    }

    public DanmakuProjectile setMotion(double angularVelocity, double acceleration, double minSpeed, double maxSpeed) {
        this.angularVelocity = angularVelocity;
        this.acceleration = acceleration;
        this.minSpeed = minSpeed;
        this.maxSpeed = maxSpeed;
        return this;
    }

    public DanmakuProjectile setRotateWithVelocity(boolean rotateWithVelocity) {
        this.rotateWithVelocity = rotateWithVelocity;
        return this;
    }

    public DanmakuProjectile setPassesOverDefenses(boolean passesOverDefenses, boolean hitsGate) {
        this.passesOverDefenses = passesOverDefenses;
        this.hitsGate = hitsGate;
        return this;
    }

    public DanmakuProjectile setCoreHitboxSize(int size) {
        this.coreHitboxSize = Math.max(4, size);
        int offset = (gp.tileSize - this.coreHitboxSize) / 2;
        this.solidArea = new Rectangle(offset, offset, this.coreHitboxSize, this.coreHitboxSize);
        return this;
    }

    public DanmakuProjectile setRenderSize(int renderSize) {
        this.renderSize = renderSize;
        return this;
    }

    @Override
    public void move() {
        // TODO (Danmaku Step 1): Tự cài đặt chuyển động mượt theo tọa độ thực (exactX, exactY)
        // Gợi ý:
        //   1. Cập nhật tốc độ: exactSpeed = Math.clamp(exactSpeed + acceleration, minSpeed, maxSpeed);
        //   2. Nếu angularVelocity != 0: tính góc hiện tại angle = Math.atan2(dy, dx) + angularVelocity,
        //      rồi gán lại dx = Math.cos(angle); dy = Math.sin(angle);
        //   3. Tiến vị trí thực: exactX += dx * exactSpeed; exactY += dy * exactSpeed;
        //   4. Đồng bộ tọa độ vẽ/hitbox: x = (int) Math.round(exactX); y = (int) Math.round(exactY);
        super.move();
    }

    @Override
    protected void checkHitTargets() {
        if (team == Team.PLAYER_SIDE) {
            // Tái sử dụng logic bắn quái từ lớp cha Projectile
            super.checkHitTargets();
            return;
        }

        // TODO (Danmaku Step 2): Tự cài đặt va chạm đạn Touhou theo hitbox lõi & cơ chế Graze
        // Gợi ý thứ tự kiểm tra khi team == Team.ENEMY_SIDE:
        //   1. Nếu !passesOverDefenses: kiểm tra gp.defenses (bỏ qua BattleMecha đang được lái để xử lý riêng ở bước 2).
        //   2. Nếu có BattleMecha đang được người chơi lái (gp.isInCourtyard()):
        //      - Lấy hitbox lõi chính xác của Mecha: mecha.getPrecisionHitbox() (10x10 ở tâm Mecha).
        //      - Nếu getHitbox().intersects(mecha.getPrecisionHitbox()) -> mecha.takeDamage(attackPower); alive = false; return;
        //      - Ngược lại gọi checkGraze(mecha) để thưởng Graze khi đạn sượt sát tâm Mecha!
        //   3. Nếu người chơi đi bộ ngoài sân (không ngồi trong Mecha): kiểm tra va chạm với gp.player.
        //   4. Nếu hitsGate: kiểm tra va chạm với gp.gate.
        if (!passesOverDefenses) {
            for (Defense defense : gp.defenses) {
                if (defense.alive && !(defense instanceof BattleMecha m && m.isPiloted())
                        && gp.cChecker.isColliding(this, defense)) {
                    defense.takeDamage(attackPower);
                    alive = false;
                    return;
                }
            }
        }
        if (gp.isInCourtyard() && gp.player.alive && gp.cChecker.isColliding(this, gp.player)) {
            gp.player.takeDamage(attackPower);
            alive = false;
            return;
        }
        if (hitsGate && gp.gate.alive && gp.cChecker.isColliding(this, gp.gate)) {
            gp.gate.takeDamage(attackPower);
            alive = false;
        }
    }

    /**
     * TODO (Danmaku Step 3 - Graze): Kiểm tra đạn sượt sát lõi Mecha nhưng chưa trúng.
     * Gợi ý:
     *   if (grazed) return;
     *   double dist = Math.hypot(getCenterX() - mecha.getCenterX(), getCenterY() - mecha.getCenterY());
     *   if (dist <= grazeRadius) { grazed = true; mecha.onGraze(); }
     */
    protected void checkGraze(BattleMecha mecha) {
        // TODO: Triển khai Graze theo gợi ý Javadoc ở trên
    }

    @Override
    public void draw(Graphics2D g2) {
        if (!alive) return;
        String key = animated ? (spriteKey + spriteNum) : spriteKey;
        BufferedImage image = gp.assets.getImage(key);

        int drawX = x + (gp.tileSize - renderSize) / 2;
        int drawY = y + (gp.tileSize - renderSize) / 2;

        if (!rotateWithVelocity) {
            g2.drawImage(image, drawX, drawY, renderSize, renderSize, null);
            return;
        }

        Graphics2D rotated = (Graphics2D) g2.create();
        int cx = (int) Math.round(getCenterX());
        int cy = (int) Math.round(getCenterY());
        rotated.rotate(Math.atan2(dy, dx), cx, cy);
        rotated.drawImage(image, drawX, drawY, renderSize, renderSize, null);
        rotated.dispose();
    }
}
