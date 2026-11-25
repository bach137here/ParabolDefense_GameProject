package entity;

import game.GamePanel;
import entity.Player;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

/**
 * Đạn bay thẳng theo một hướng cố định.
 *
 * Kế thừa Entity nên đã có sẵn: x, y, dx, dy, speed, alive, solidArea, collisionOn, update()...
 * Entity.update() chạy: setAction() -> move() -> animate().
 * Entity.move() tự di chuyển theo (dx, dy) * speed và đặt collisionOn = true nếu đụng tường.
 */
public class Projectile extends Entity {

    /** Đạn tự biến mất sau bấy nhiêu frame (60 frame = 1 giây) để không bay mãi. */
    private static final int MAX_LIFE = 90;

    private int life = 0;
    public final boolean inWorkshop;

    /**
     * @param x    toạ độ x (góc trên trái) nơi đạn xuất hiện
     * @param y    toạ độ y
     * @param dirX hướng bay theo trục x, đã chuẩn hoá (độ dài vector (dirX, dirY) = 1)
     * @param dirY hướng bay theo trục y
     */
    public Projectile(GamePanel gp, int x, int y, double dirX, double dirY) {
        super(gp, 2);
        inWorkshop = gp.gameState == game.GameState.WORKSHOP;
        this.x = x;
        this.y = y;
        this.dx = dirX;
        this.dy = dirY;
        this.speed = 8;
        this.attackPower = 1;
        this.moving = true;                          // để animate() đổi giữa 2 khung hình
        this.solidArea = new Rectangle(16, 16, 16, 16);
    }

    /** Đạn chết khi đụng tường hoặc hết tuổi thọ. GamePanel sẽ xoá đạn có alive = false. */
    @Override
    public void update() {
        super.update();
        life += 1;
        if(life >= MAX_LIFE){
            alive = false;
        }
        if(collisionOn == true){
            moving = false;
            alive = false;
        }

    }

    @Override
    public void draw(Graphics2D g2) {
        BufferedImage image = gp.assets.getImage("projectile/player_bullet_" + spriteNum);
        g2.drawImage(image, x, y, gp.tileSize, gp.tileSize, null);
    }
}
