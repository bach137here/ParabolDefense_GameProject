package entity;


import view.Viewport;
import entity.defense.Defense;
import entity.monster.Specialist;
import item.weapon.Weapon;
import entity.monster.Monster;
import game.GamePanel;
import game.SoundEffect;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;

/**
 * Đạn bay thẳng theo một hướng cố định, phân biệt phe bắn ({@link Team}) để dùng chung đa hình
 * cho đạn của Player, AutoTurret,
 FMonster và BulletHellBoss.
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
    protected boolean hitsGate = true;
    protected boolean hitsGateOnlyInWorkshop = false;
    protected int gateDamage = -1;
    private boolean piercing;
    private boolean overcharged;
    private final Set<Monster> hitMonsters = new HashSet<>();

    private Weapon sourceWeapon;

    public Team getTeam() { return team; }

    public Projectile setHitsGate(boolean hitsGate) {
        this.hitsGate = hitsGate;
        this.hitsGateOnlyInWorkshop = false;
        this.gateDamage = -1;
        return this;
    }

    /** Cho phép đạn boss chỉ đánh cổng khi người chơi ở Workshop với sát thương cố định. */
    public Projectile setWorkshopGateDamage(int gateDamage) {
        this.hitsGate = false;
        this.hitsGateOnlyInWorkshop = true;
        this.gateDamage = Math.max(1, gateDamage);
        return this;
    }

    public boolean isEnemyProjectile() {
        return team == Team.ENEMY_SIDE;
    }

    public void setSourceWeapon(Weapon weapon) { setSourceWeapon(weapon, 1); }

    public void setSourceWeapon(Weapon weapon, int level) {
        sourceWeapon = weapon;
        if (weapon == null) return;
        renderSize = weapon.projectileRenderSize(level);
        int hitboxSize = weapon.projectileHitboxSize(level);
        overcharged = weapon == item.weapon.Weapons.ELECTRIC && gp.ultimate.active(weapon);
        if (overcharged) { renderSize *= 3; hitboxSize *= 3; }
        solidArea = new Rectangle((Viewport.TILE - hitboxSize) / 2, (Viewport.TILE - hitboxSize) / 2,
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
        this.inWorkshop = false;
        this.solidArea = new Rectangle(16, 16, 16, 16);
    }

    /** Đạn chết khi chạm mục tiêu, ra ngoài màn hình hoặc hết tuổi thọ. */
    @Override
    public void update() {
        super.update();
        life++;
        if (collisionOn || life >= maxLife
                || x < -Viewport.TILE || x > Viewport.WIDTH
                || y < -Viewport.TILE || y > Viewport.HEIGHT) {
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
                if (gp.cChecker.isColliding(this, mecha)) {
                    mecha.onPerfectSkillDodge();
                }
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
        if (gp.isInCourtyard()) {
            for (Ally ally : gp.support.allies()) {
                if (ally.alive && gp.cChecker.isColliding(this, ally)) {
                    ally.takeDamage(attackPower);
                    alive = false;
                    return;
                }
            }
            if (gp.controlledMecha() == null && !gp.player.isDodgeActive() && gp.cChecker.isColliding(this, gp.player)) {
                gp.player.takeDamage(attackPower);
                alive = false;
                return;
            }
        }
        boolean canHitGate = hitsGate
                || (hitsGateOnlyInWorkshop && gp.gameState == game.GameState.WORKSHOP);
        if (canHitGate && gp.gate.alive && gp.cChecker.isColliding(this, gp.gate)) {
            gp.gate.takeDamage(gateDamage > 0 ? gateDamage : attackPower);
            alive = false;
        }
    }

    private void hitMonster() {
        for (Monster monster : gp.waveManager.getMonsters()) {
            if (piercing && hitMonsters.contains(monster)) continue;
            if (monster instanceof Specialist specialist && specialist.airborne()) continue;
            if (!gp.cChecker.isColliding(this, monster)) continue;

            if (monster.shieldsShots()) {
                hitShield(monster);
                return;
            }
            if (sourceWeapon != null) monster.takeDamage(attackPower, sourceWeapon);
            else monster.takeDamage(attackPower);
            if (sourceWeapon != null) gp.player.equipment.practice(sourceWeapon);
            if (piercing) hitMonsters.add(monster);
            if (overcharged) chainLightning(monster);
            if (sourceWeapon != null) sourceWeapon.onProjectileHit(gp, monster, attackPower);
            if (slowDuration > 0 && monster.isAlive()) monster.applySlow(slowFactor, slowDuration);
            if (!piercing) {
                alive = false;
                return;
            }
        }
    }

    private void chainLightning(Monster first) {
        Monster last = first;
        for (int hop = 0; hop < 3; hop++) {
            Monster next = null;
            double radius = 155;
            for (Monster m : gp.waveManager.getMonsters()) {
                if (!m.alive || hitMonsters.contains(m)
                        || m instanceof Specialist s && s.airborne() || m.shieldsShots()) continue;
                double distance = Math.hypot(m.getCenterX()-last.getCenterX(),m.getCenterY()-last.getCenterY());
                if (distance < radius) { radius=distance; next=m; }
            }
            if (next == null) break;
            hitMonsters.add(next);
            gp.support.arc(last,next);
            if (sourceWeapon != null) next.takeDamage(Math.max(1, attackPower/2), sourceWeapon);
            else next.takeDamage(Math.max(1, attackPower/2));
            last=next;
        }
    }

    private void hitShield(Monster monster) {
        SoundEffect.play("shield");
        Entity facingTarget = gp.isInCourtyard() ? gp.player : gp.gate;
        double facingX = facingTarget.getCenterX() - monster.getCenterX();
        double facingY = facingTarget.getCenterY() - monster.getCenterY();
        if (dx * facingX + dy * facingY > 0) {
            alive = false;
            return;
        }

        team = Team.ENEMY_SIDE;
        if (attackPower > 0) {
            attackPower = Math.max(1, attackPower / 2);
        }
        if (!monster.canDamageGate()) {
            hitsGate = false;
            hitsGateOnlyInWorkshop = false;
        } else if (monster instanceof entity.monster.BulletHellBoss) {
            setWorkshopGateDamage(2);
        }
        dx = -dx;
        dy = -dy;
        life = 0;
    }

    @Override
    public void draw(Graphics2D g2) {
        if (sourceWeapon != null) {
            Graphics2D shot = (Graphics2D) g2.create();
            shot.translate(getCenterX(), getCenterY());
            shot.rotate(Math.atan2(dy, dx));
            boolean electric = sourceWeapon instanceof item.weapon.ElectricGun;
            int radius = Math.max(3, solidArea.width / 2);
            java.awt.Color tint = team == Team.ENEMY_SIDE ? java.awt.Color.RED :
                    electric ? java.awt.Color.CYAN : new java.awt.Color(255, 185, 70);
            shot.setColor(new java.awt.Color(tint.getRed(), tint.getGreen(), tint.getBlue(), 78));
            shot.fillOval(-radius * 3, -radius, radius * 4, radius * 2);
            shot.setColor(tint);
            shot.fillPolygon(new int[]{-radius*3,0,radius,0}, new int[]{0,-radius/2,0,radius/2},4);
            shot.setColor(java.awt.Color.WHITE);
            shot.fillOval(-radius/2,-2,radius,4);
            shot.dispose();
            return;
        }
        String key = animated ? (spriteKey + spriteNum) : spriteKey;
        BufferedImage image = gp.assets.getImage(key);
        int drawX = x + (Viewport.TILE - renderSize) / 2;
        int drawY = y + (Viewport.TILE - renderSize) / 3;
        g2.drawImage(image, drawX, drawY, renderSize, renderSize, null);
        if (team==Team.ENEMY_SIDE && (spriteKey.startsWith("projectile/player") || spriteKey.contains("electric")
                || spriteKey.contains("turret"))) {
            g2.setColor(java.awt.Color.ORANGE);
            g2.drawOval(x+15,y+12,18,18);
        }
    }
}
