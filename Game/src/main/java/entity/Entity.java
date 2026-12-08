package entity;

import game.GamePanel;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * Lớp cha trừu tượng của mọi thực thể trong thế giới game
 * (Player, Monster, Defense, ParabolGate, Projectile).
 *
 * <p>Cung cấp bộ khung vòng đời chuẩn mỗi frame thông qua {@link #update()}:
 * giảm bộ đếm miễn nhiễm/hiệu ứng -> {@link #setAction()} -> {@link #move()} -> {@link #animate()}.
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
    /** Số frame còn lại của hiệu ứng choáng (bị khóa hành động & di chuyển). */
    protected int stunTimer = 0;
    /** Số frame còn lại của hiệu ứng hất tung lên không trung. */
    protected int airborneTimer = 0;
    protected int airborneMaxTicks = 1;
    /** Cửa sổ i-frame chủ động khi Dash để né kỹ năng / AOE / đạn. */
    protected int dashInvulnFrames = 0;
    /** Thời gian hiển thị chữ "DODGE!" khi vừa Dash xuyên đòn/chiêu. */
    protected int dodgeFeedbackFrames = 0;
    /** Cooldown chống cộng thưởng né lặp lại nhiều lần trong cùng 1 cú Dash. */
    protected int dodgeRewardCooldown = 0;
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
        /* subclasses override */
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

    /** Trả về true nếu thực thể đang bị choáng. */
    public boolean isStunned() {
        return stunTimer > 0;
    }

    /** Trả về true nếu thực thể đang bị hất tung lên không trung. */
    public boolean isAirborne() {
        return airborneTimer > 0;
    }

    /** Lớp con override (Player, BattleMecha) khi đang lướt né Dash. */
    public boolean isDashing() {
        return false;
    }

    /** Trả về true trong toàn bộ cửa sổ né kỹ năng & đạn của cú Dash. */
    public boolean isDodgeActive() {
        return isDashing() || dashInvulnFrames > 0;
    }

    /** Trả về true nếu đang miễn nhiễm sát thương và khống chế nhờ Dash hoặc i-frame. */
    public boolean isDodgeInvulnerable() {
        return isDodgeActive() || invincibleCounter > 0;
    }

    /** Trả về số frame bất tử còn lại của cửa sổ né Dash. */
    public int getDashInvulnFrames() {
        return dashInvulnFrames;
    }

    /** Trả về true khi cú Dash vừa kết thúc nhưng hiệu ứng bất tử hậu Dash vẫn đang kích hoạt. */
    public boolean isPostDashInvulnerable() {
        return !isDashing() && dashInvulnFrames > 0;
    }

    /** Cấp thêm cửa sổ bất tử ngay sau khi kết thúc cú Dash để tránh dính đòn đột ngột ở cuối pha lướt. */
    protected void grantPostDashInvulnerability(int frames) {
        if (frames <= 0) {
            return;
        }
        dashInvulnFrames = Math.max(dashInvulnFrames, frames);
        invincibleCounter = Math.max(invincibleCounter, frames);
    }

    /** Phản hồi khi Dash né thành công một kỹ năng / tia Laser / đường đạn. */
    public void onPerfectSkillDodge() {
        if (dodgeRewardCooldown == 0) {
            dodgeFeedbackFrames = 20;
            dodgeRewardCooldown = 14;
        }
    }

    /** Gây hiệu ứng choáng (bị bỏ qua nếu đang lướt né Dash / có i-frame). */
    public void applyStun(int durationFrames) {
        if (!alive || durationFrames <= 0 || isDodgeInvulnerable()) {
            return;
        }
        stunTimer = Math.max(stunTimer, durationFrames);
    }

    /** Hất tung và đẩy lùi theo bước an toàn (bị bỏ qua nếu đang lướt né Dash / có i-frame). */
    public void applyKnockup(int durationFrames, double pushX, double pushY) {
        if (!alive || durationFrames <= 0 || isDodgeInvulnerable()) {
            return;
        }
        airborneTimer = Math.max(airborneTimer, durationFrames);
        airborneMaxTicks = Math.max(airborneMaxTicks, airborneTimer);
        stunTimer = Math.max(stunTimer, Math.max(12, durationFrames / 2));

        double dist = Math.hypot(pushX, pushY);
        if (dist <= 0.001) {
            return;
        }
        int steps = Math.max(1, (int) Math.ceil(dist / 4.0));
        double stepX = pushX / steps;
        double stepY = pushY / steps;
        for (int i = 0; i < steps; i++) {
            int ix = (int) Math.round(stepX);
            int iy = (int) Math.round(stepY);
            if (ix != 0 && !gp.cChecker.willCollide(this, ix, 0)) {
                x += ix;
            }
            if (iy != 0 && !gp.cChecker.willCollide(this, 0, iy)) {
                y += iy;
            }
        }
    }

    /** Độ lệch Y tạo quỹ đạo bay lên rồi rơi xuống khi bị hất tung. */
    public int getAirborneVisualOffsetY() {
        if (airborneTimer <= 0) {
            return 0;
        }
        double t = 1.0 - (double) airborneTimer / Math.max(1, airborneMaxTicks);
        return (int) -Math.round(Math.sin(Math.PI * t) * 28.0);
    }

    /** Vẽ 3 ngôi sao xoay trên đầu khi thực thể đang bị choáng. */
    protected void drawStunIndicator(Graphics2D g2, double cx, double topY) {
        if (!isStunned()) {
            return;
        }
        Graphics2D sg = (Graphics2D) g2.create();
        sg.setStroke(new BasicStroke(1.5f));
        for (int i = 0; i < 3; i++) {
            double ang = (stunTimer * 0.2) + (Math.PI * 2.0 * i) / 3.0;
            int sx = (int) Math.round(cx + Math.cos(ang) * 18.0);
            int sy = (int) Math.round(topY - 8 + Math.sin(ang) * 6.0);
            sg.setColor(new Color(255, 224, 92));
            sg.fillOval(sx - 4, sy - 4, 8, 8);
            sg.setColor(new Color(18, 22, 32));
            sg.drawOval(sx - 4, sy - 4, 8, 8);
        }
        sg.dispose();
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
        if (stunTimer > 0) {
            stunTimer--;
        }
        if (airborneTimer > 0) {
            airborneTimer--;
            if (airborneTimer == 0) {
                airborneMaxTicks = 1;
            }
        }
        if (dashInvulnFrames > 0) {
            dashInvulnFrames--;
        }
        if (dodgeFeedbackFrames > 0) {
            dodgeFeedbackFrames--;
        }
        if (dodgeRewardCooldown > 0) {
            dodgeRewardCooldown--;
        }
        setAction();
        move();
        animate();
    }

    /** Mỗi lớp con tự vẽ mình. */
    public abstract void draw(Graphics2D g2);

    /** Hồi HP trong giới hạn hiện tại, giữ nguyên trạng thái sống hoặc chết. */
    public final void heal(int amount) {
        hp = Math.min(maxHp, hp + amount);
    }

    public final void restoreHealth() {
        hp = maxHp;
    }

    public final void reviveAtFullHealth() {
        restoreHealth();
        alive = true;
    }

    @Override
    public void takeDamage(int amount) {
        if (isDodgeInvulnerable() || !alive || amount <= 0) return;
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
