package entity;

import entity.monster.Monster;
import game.GamePanel;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

/**
 * Đạn bay thẳng theo một hướng cố định, phân biệt phe bắn để dùng chung đa hình
 * cho đạn của Player, AutoTurret và BulletHellBoss.
 */
public class Projectile extends Entity {

    public enum Team {
        PLAYER_SIDE, ENEMY_SIDE
    }

    /** Đạn tự biến mất sau bấy nhiêu frame (60 frame = 1 giây) để không bay mãi. */
    private static final int MAX_LIFE = 120;

    public final boolean inWorkshop;
    private final Team team;
    private final String spriteKey;
    private final boolean animated;
    private int life = 0;

    /**
     * @param x    toạ độ x (góc trên trái) nơi đạn xuất hiện
     * @param y    toạ độ y
     * @param dirX hướng bay theo trục x, đã chuẩn hoá (độ dài vector (dirX, dirY) = 1)
     * @param dirY hướng bay theo trục y
     */
    public Projectile(GamePanel gp, int x, int y, double dirX, double dirY) {
        this(gp, x, y, dirX, dirY, Team.PLAYER_SIDE, "projectile/player_bullet_", true, 8, 1);
    }

    public Projectile(
            GamePanel gp,
            int x,
            int y,
            double dirX,
            double dirY,
            Team team,
            String spriteKey,
            boolean animated,
            int speed,
            int damage
    ) {
        super(gp, animated ? 2 : 1);
        this.x = x;
        this.y = y;
        this.dx = dirX;
        this.dy = dirY;
        this.team = team;
        this.spriteKey = spriteKey;
        this.animated = animated;
        this.speed = speed;
        this.attackPower = damage;
        this.moving = animated;
        this.inWorkshop = gp.gameState == game.GameState.WORKSHOP && (spriteKey.startsWith("projectile/player_bullet") || spriteKey.startsWith("projectile/paper_shot") || spriteKey.startsWith("projectile/electric_bullet"));
        this.solidArea = new Rectangle(16, 16, 16, 16);
    }

    /** Đạn chết khi chạm mục tiêu, ra ngoài màn hình hoặc hết tuổi thọ. */
    @Override
    public void update() {
        super.update();
        life++;
        if (collisionOn || life >= MAX_LIFE
                || x < -gp.tileSize || x > gp.screenWidth
                || y < -gp.tileSize || y > gp.screenHeight) {
            alive = false;
            return;
        }
        if (!inWorkshop) checkHitTargets();
    }

    private void checkHitTargets() {
        if (team == Team.PLAYER_SIDE) {
            for (Monster monster : gp.waveManager.getMonsters()) {
                if (gp.cChecker.isColliding(this, monster)) {
                    monster.takeDamage(attackPower);
                    alive = false;
                    return;
                }
            }
            return;
        }

        if (gp.gameState == game.GameState.PLAYING && gp.cChecker.isColliding(this, gp.player)) {
            gp.player.takeDamage(attackPower);
            alive = false;
            return;
        }
        if (gp.cChecker.isColliding(this, gp.gate)) {
            gp.gate.takeDamage(attackPower);
            alive = false;
        }
    }

    @Override
    public void draw(Graphics2D g2) {
        String key = animated ? (spriteKey + spriteNum) : spriteKey;
        BufferedImage image = gp.assets.getImage(key);
        g2.drawImage(image, x, y, gp.tileSize, gp.tileSize, null);
    }
}
