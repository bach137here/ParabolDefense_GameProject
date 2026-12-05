package entity;

import entity.defense.Defense;
import entity.monster.Specialist;
import item.weapon.Weapon;
import entity.monster.Monster;
import game.GamePanel;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;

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
    protected Team team;
    protected final String spriteKey;
    protected final boolean animated;
    private final double slowFactor;
    private final int slowDuration;
    protected int life = 0;
    protected int maxLife = MAX_LIFE;
    protected int renderSize = 48;
    private boolean piercing;
    private final Set<Monster> hitMonsters = new HashSet<>();

    private Weapon sourceWeapon;

    public Team getTeam() { return team; }

    public void setSourceWeapon(Weapon weapon) { setSourceWeapon(weapon, 1); }

    public void setSourceWeapon(Weapon weapon, int level) {
        sourceWeapon = weapon;
        if (weapon == null) return;
        renderSize = weapon.projectileRenderSize(level);
        int hitboxSize = weapon.projectileHitboxSize(level);
        solidArea = new Rectangle((gp.tileSize - hitboxSize) / 2, (gp.tileSize - hitboxSize) / 2,
                hitboxSize, hitboxSize);
        piercing = weapon.projectilePiercing(level);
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
        if (collisionOn || life >= maxLife
                || x < -gp.tileSize || x > gp.screenWidth
                || y < -gp.tileSize || y > gp.screenHeight) {
            alive = false;
            return;
        }
        if (!inWorkshop) checkHitTargets();
    }

    protected void checkHitTargets() {
        if (inWorkshop) {
            return;
        }
        if (team == Team.PLAYER_SIDE) {
            hitMonster();
            return;
        }

        // Đạn địch ưu tiên bị chặn bởi công trình phòng thủ trước khi chạm người chơi/cổng
        for (Defense defense : gp.defenses) {
            if (defense instanceof entity.defense.BattleMecha mecha && mecha.isPiloted() && mecha.isDodgeActive()) {
                continue;
            }
            if (defense instanceof entity.defense.BattleMecha mecha && mecha.isPiloted()
                    && mecha.isShieldActive() && gp.cChecker.isColliding(this, mecha)) {
                mecha.absorbShieldDamage(attackPower);
                alive = false;
                return;
            }
            if (gp.cChecker.isColliding(this, defense)) {
                defense.takeDamage(attackPower);
                alive = false;
                return;
            }
        }
        if (gp.isInCourtyard() && !gp.player.isDodgeActive() && gp.cChecker.isColliding(this, gp.player)) {
            gp.player.takeDamage(attackPower);
            alive = false;
            return;
        }
        if (gp.cChecker.isColliding(this, gp.gate)) {
            gp.gate.takeDamage(attackPower);
            alive = false;
        }
    }

    private void hitMonster() {
        for (Monster monster : gp.waveManager.getMonsters()) {
            if (piercing && hitMonsters.contains(monster)) continue;
            if (monster instanceof Specialist specialist && specialist.airborne()) continue;
            if (!gp.cChecker.isColliding(this, monster)) continue;

            if (monster instanceof Specialist specialist && specialist.shieldsShots()) {
                hitShield(monster);
                return;
            }
            monster.takeDamage(attackPower);
            if (piercing) hitMonsters.add(monster);
            if (sourceWeapon != null) sourceWeapon.onProjectileHit(gp, monster, attackPower);
            if (slowDuration > 0 && monster.isAlive()) monster.applySlow(slowFactor, slowDuration);
            if (!piercing) {
                alive = false;
                return;
            }
        }
    }

    private void hitShield(Monster monster) {
        Entity facingTarget = gp.isInCourtyard() ? gp.player : gp.gate;
        double facingX = facingTarget.getCenterX() - monster.getCenterX();
        double facingY = facingTarget.getCenterY() - monster.getCenterY();
        if (dx * facingX + dy * facingY > 0) {
            alive = false;
            return;
        }

        team = Team.ENEMY_SIDE;
        dx = -dx;
        dy = -dy;
        life = 0;
    }

    @Override
    public void draw(Graphics2D g2) {
        String key = animated ? (spriteKey + spriteNum) : spriteKey;
        BufferedImage image = gp.assets.getImage(key);
        int drawX = x + (gp.tileSize - renderSize) / 2;
        int drawY = y + (gp.tileSize - renderSize) / 2;
        g2.drawImage(image, drawX, drawY, renderSize, renderSize, null);
        if (team==Team.ENEMY_SIDE && (spriteKey.startsWith("projectile/player") || spriteKey.contains("electric")
                || spriteKey.contains("turret"))) {
            g2.setColor(java.awt.Color.ORANGE);
            g2.drawOval(x+15,y+15,18,18);
        }
    }
}
