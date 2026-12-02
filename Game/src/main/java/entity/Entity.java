package entity;

import game.GamePanel;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * Lớp cha trừu tượng của mọi thực thể trong thế giới game
 * (Player, Monster, Defense, ParabolGate, Projectile).
 *
 * <p>Cung cấp bộ khung vòng đời chuẩn mỗi frame thông qua {@link #update()}:
 * giảm bộ đếm miễn nhiễm/hiệu ứng -> {@link #setAction()} -> {@link #move()} -> {@link #animate()}.
 *
 * <p>TODO (Mở rộng): Có thể bổ sung thêm trạng thái đốt cháy (burnTimer),
 * choáng (stunTimer) tại đây để mọi lớp con dùng chung.
 */
public abstract class Entity implements Damageable {

    public GamePanel gp;

    public int x, y;
    public double dx, dy;   // hướng đi đã chuẩn hoá
    public int speed;

    /** Hệ số tốc độ hiện tại (< 1.0 khi đang bị làm chậm), tự hồi về 1.0 khi hết slowTimer. */
    protected double speedMultiplier = 1.0;
    /** Số frame còn lại của hiệu ứng làm chậm. */
    protected int slowTimer = 0;
    private double slowRemainderX, slowRemainderY;

    public String direction = "down";   // chỉ dùng để chọn sprite

    public int spriteCounter = 0;
    public int spriteNum = 1;
    public int animationRate = 10;      // cứ N frame đổi hình 1 lần

    public int maxHp = 10;
    public int hp = 10;
    public int attackPower = 1;
    public boolean alive = true;
    public int invincibleCounter = 0;

    public boolean moving = false;

    public int shootCooldown = 0;

    /** Hitbox, toạ độ tương đối so với (x, y) của entity. */
    public Rectangle solidArea = new Rectangle(8, 16, 32, 32);
    public int solidAreaDefaultX = 8;
    public int solidAreaDefaultY = 16;

    public boolean collisionOn = false;
    public boolean boundToPavement = true;
    private final int walkFrameCount;

    public Entity(GamePanel gp) {
        this(gp, 2);
    }

    protected Entity(GamePanel gp, int walkFrameCount) {
        this.gp = gp;
        this.walkFrameCount = walkFrameCount;
    }

    /** Lớp con override: Player đọc bàn phím, Monster tự tìm đường, Defense tìm mục tiêu. */
    public void setAction() {
    }

    /**
     * Áp dụng hiệu ứng làm chậm lên thực thể (ví dụ từ đạn băng SlowTower).
     *
     * @param factor         hệ số nhân tốc độ (0.2 .. 1.0), ví dụ 0.5 là giảm 50% tốc độ
     * @param durationFrames thời gian hiệu lực tính theo frame (60 frame = 1 giây)
     */
    public void applySlow(double factor, int durationFrames) {
        if (durationFrames <= 0) {
            return;
        }
        double clampedFactor = Math.max(0.2, Math.min(1.0, factor));
        // Giữ mức làm chậm mạnh hơn nếu đang có sẵn hiệu ứng khác
        if (!isSlowed() || clampedFactor < speedMultiplier) {
            speedMultiplier = clampedFactor;
        }
        slowTimer = Math.max(slowTimer, durationFrames);
    }

    /** Trả về true nếu thực thể đang chịu hiệu ứng làm chậm. */
    public boolean isSlowed() {
        return slowTimer > 0;
    }

    protected double movementSpeed() {
        return speed * speedMultiplier;
    }

    /** Di chuyển theo vector (dx, dy), kiểm tra va chạm riêng từng trục để trượt dọc vật cản. */
    public void move() {
        collisionOn = false;

        if (dx == 0 && dy == 0) return;

        double effectiveSpeed = movementSpeed();
        // Carry fractional movement across ticks so even a one-pixel walker can be slowed.
        double exactX = dx * effectiveSpeed + (isSlowed() ? slowRemainderX : 0);
        double exactY = dy * effectiveSpeed + (isSlowed() ? slowRemainderY : 0);
        int stepX = (int)Math.round(exactX);
        int stepY = (int)Math.round(exactY);
        slowRemainderX = isSlowed() ? exactX - stepX : 0;
        slowRemainderY = isSlowed() ? exactY - stepY : 0;
        if (gp.cChecker.willCollide(this, stepX, 0)) {
            collisionOn = true;
        } else {
            x += stepX;
        }

        if (gp.cChecker.willCollide(this, 0, stepY)) {
            collisionOn = true;
        } else {
            y += stepY;
        }
    }

    /** Chạy tuần tự các khung bước và về khung đầu khi đứng yên. */
    public void animate() {
        if (!moving) {
            spriteNum = 1;
            spriteCounter = 0;
            return;
        }
        spriteCounter++;
        if (spriteCounter > animationRate) {
            spriteNum = spriteNum % walkFrameCount + 1;
            spriteCounter = 0;
        }
    }

    /** Khung cập nhật mỗi frame: giảm miễn nhiễm & hiệu ứng -> hành động -> di chuyển -> animation. */
    public void update() {
        if (invincibleCounter > 0) {
            invincibleCounter--;
        }
        if (slowTimer > 0) {
            slowTimer--;
            if (slowTimer == 0) {
                speedMultiplier = 1.0;
            }
        }
        setAction();
        move();
        animate();
    }

    /** Mỗi lớp con tự vẽ mình. */
    public abstract void draw(Graphics2D g2);

    @Override
    public void takeDamage(int amount) {
        if (invincibleCounter > 0 || !alive || amount <= 0) return;
        hp -= amount;
        if (hp <= 0) {
            hp = 0;
            alive = false;
        }
        System.out.println(getClass().getSimpleName() + " HP: " + hp);
    }

    @Override
    public Rectangle getHitbox() {
        return new Rectangle(x + solidArea.x, y + solidArea.y, solidArea.width, solidArea.height);
    }

    /** Tọa độ tâm X của hitbox (dùng để ngắm bắn và tính khoảng cách chính xác). */
    public double getCenterX() {
        return x + solidArea.x + solidArea.width / 2.0;
    }

    /** Tọa độ tâm Y của hitbox (dùng để ngắm bắn và tính khoảng cách chính xác). */
    public double getCenterY() {
        return y + solidArea.y + solidArea.height / 2.0;
    }

    @Override
    public boolean isAlive() {
        return alive;
    }

    /**
     * Tọa độ Y của chân đế dùng để sắp xếp thứ tự vẽ top-down (Y-sorting).
     * Thực thể đứng thấp hơn trên màn hình sẽ được vẽ sau (nằm phía trước).
     */
    public int getRenderBaselineY() {
        return y + solidArea.y + solidArea.height;
    }

    public void drawDebugHitbox(Graphics2D g2) {
        g2.setColor(new Color(255, 0, 0, 128));
        g2.fillRect(x + solidArea.x, y + solidArea.y, solidArea.width, solidArea.height);
    }
}
