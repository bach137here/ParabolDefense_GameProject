package entity;

import entity.defense.Defense;
import entity.monster.Monster;
import game.GamePanel;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

/**
 * Đạn bay thẳng theo một hướng cố định, phân biệt phe bắn ({@link Team}) để dùng chung đa hình
 * cho đạn của Player, AutoTurret, PointFMonster và BulletHellBoss.
 *
 * <p>Cải tiến:
 * <ul>
 *     <li>Đạn phe {@code ENEMY_SIDE} kiểm tra va chạm với {@code gp.defenses} trước, giúp bao cát và công trình thực sự che chắn cho cổng.</li>
 *     <li>Hỗ trợ gắn thêm hiệu ứng làm chậm ({@code slowFactor}, {@code slowDuration}) cho các tháp mở rộng như {@code SlowTower}.</li>
 * </ul>
 */
public class Projectile extends Entity {

    public enum Team {
        PLAYER_SIDE, ENEMY_SIDE
    }

    /** Đạn tự biến mất sau bấy nhiêu frame (60 frame = 1 giây) để không bay mãi. */
    private static final int MAX_LIFE = 120;

    public final boolean inWorkshop;
    private Team team;
    private final String spriteKey;
    private final boolean animated;
    private final double slowFactor;
    private final int slowDuration;
    private int life = 0;
    private int extraSize;

    public void setCharge(double fraction) {
        extraSize = (int)Math.round(gp.tileSize * .65 * fraction);
        int padding = extraSize / 6;
        solidArea.grow(padding, padding);
    }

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
        this(gp, x, y, dirX, dirY, team, spriteKey, animated, speed, damage, 1.0, 0);
    }

    /** Constructor đầy đủ có hỗ trợ hiệu ứng làm chậm khi trúng mục tiêu. */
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
            int damage,
            double slowFactor,
            int slowDuration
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
        this.slowFactor = slowFactor;
        this.slowDuration = slowDuration;
        this.moving = animated;
        this.boundToPavement = false;
        this.inWorkshop = gp.gameState == game.GameState.WORKSHOP
                && team == Team.PLAYER_SIDE
                && (spriteKey.startsWith("projectile/player_bullet")
                    || spriteKey.startsWith("projectile/paper_shot")
                    || spriteKey.startsWith("projectile/electric_bullet"));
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
        if (inWorkshop) {
            return;
        }
        if (team == Team.PLAYER_SIDE) {
            for (Monster monster : gp.waveManager.getMonsters()) {
                if (monster instanceof entity.monster.Specialist specialist && specialist.airborne()) continue;
                if (gp.cChecker.isColliding(this, monster)) {
                    if (monster instanceof entity.monster.Specialist specialist && specialist.shieldsShots()) {
                        // The shield absorbs side shots and returns incoming fire from its facing side.
                        double fx = gp.isInCourtyard() ? gp.player.getCenterX() : gp.gate.getCenterX();
                        double fy = gp.isInCourtyard() ? gp.player.getCenterY() : gp.gate.getCenterY();
                        if (dx*(fx-monster.getCenterX())+dy*(fy-monster.getCenterY()) <= 0) {
                            team=Team.ENEMY_SIDE; dx=-dx; dy=-dy; life=0;
                        } else alive=false;
                        return;
                    }
                    monster.takeDamage(attackPower);
                    if (spriteKey.equals("projectile/electric_bullet_")) {
                        Monster nearest=null;
                        double range=100;
                        for (var next : gp.waveManager.getMonsters()) {
                            if (!next.alive || next==monster || next instanceof entity.monster.Specialist spec
                                    && (spec.shieldsShots() || spec.airborne())) continue;
                            double distance=Math.hypot(next.getCenterX()-monster.getCenterX(),next.getCenterY()-monster.getCenterY());
                            if (distance<range) { nearest=next; range=distance; }
                        }
                        if (nearest!=null) nearest.takeDamage(Math.max(1,attackPower/2));
                    }
                    if (slowDuration > 0 && monster.isAlive()) {
                        monster.applySlow(slowFactor, slowDuration);
                    }
                    alive = false;
                    return;
                }
            }
            return;
        }

        // Đạn địch ưu tiên bị chặn bởi công trình phòng thủ trước khi chạm người chơi/cổng
        for (Defense defense : gp.defenses) {
            if (gp.cChecker.isColliding(this, defense)) {
                defense.takeDamage(attackPower);
                alive = false;
                return;
            }
        }
        if (gp.isInCourtyard() && gp.cChecker.isColliding(this, gp.player)) {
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
        int size = gp.tileSize + extraSize;
        if (extraSize > 3) {
            Graphics2D trail = (Graphics2D) g2.create();
            trail.setComposite(java.awt.AlphaComposite.SrcOver.derive(.28f));
            trail.drawImage(image, x - extraSize/2 - (int)(dx*12), y - extraSize/2 - (int)(dy*12), size, size, null);
            trail.dispose();
        }
        g2.drawImage(image, x-extraSize/2, y-extraSize/2, size, size, null);
        if (team==Team.ENEMY_SIDE && (spriteKey.startsWith("projectile/player") || spriteKey.contains("electric")
                || spriteKey.contains("turret"))) {
            g2.setColor(java.awt.Color.ORANGE);
            g2.drawOval(x+15,y+15,18,18);
        }
    }
}
