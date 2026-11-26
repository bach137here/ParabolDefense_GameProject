package entity;

import game.GamePanel;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/** Lớp cha của mọi thứ di chuyển được trong game (Player, Monster, Projectile...). */
public abstract class Entity implements Damageable {

    public GamePanel gp;

    public int x, y;
    public double dx, dy;   // hướng đi đã chuẩn hoá
    public int speed;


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

    /** Lớp con override: Player đọc bàn phím, Monster tự tìm đường. */
    public void setAction() {
    }

    /** Di chuyển theo vector (dx, dy), kiểm tra va chạm riêng từng trục để trượt dọc tường. */
    public void move() {
        collisionOn = false;

        if (dx == 0 && dy == 0) return;

        double stepX = dx * speed;
        if (gp.cChecker.willCollide(this, stepX, 0)) {
            collisionOn = true;
        } else {
            x += (int) Math.round(stepX);
        }

        double stepY = dy * speed;
        if (gp.cChecker.willCollide(this, 0, stepY)) {
            collisionOn = true;
        } else {
            y += (int) Math.round(stepY);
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

    /** Khung cập nhật mỗi frame: giảm miễn nhiễm -> hành động -> di chuyển -> animation. */
    public void update() {
        if (invincibleCounter > 0) {
            invincibleCounter--;
        }
        setAction();
        move();
        animate();
    }

    /** Mỗi lớp con tự vẽ mình. */
    public abstract void draw(Graphics2D g2);

    public void takeDamage(int amount) {
        if (invincibleCounter > 0 || !alive) return;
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
