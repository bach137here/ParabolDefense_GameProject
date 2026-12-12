package entity;


import view.Viewport;
import entity.defense.BattleMecha;
import entity.defense.Defense;
import game.GamePanel;
import entity.monster.Monster;
import entity.monster.Specialist;

import java.util.HashSet;
import java.util.Set;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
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

    //Đạn Mecha có thể xuyên qua quái (ví dụ: đạn plasma) hoặc không (ví dụ: đạn pháo)
    protected boolean piercing = false;
    protected final Set<Monster> hitMonsters = new HashSet<>();

    // Hỗ trợ hiệu ứng Beat-Drop (đạn bay ra tạo hình -> khựng đúng 1 nhịp -> bẻ góc lao đi)
    protected int phaseSwitchTick = -1;   // Frame bắt đầu khựng (-1 = bay bình thường)
    protected int freezeTicks = 0;        // Thời gian đứng yên tạo hình (ví dụ 24 frame = 1 beat)
    protected double nextSpeed = 0.0;     // Tốc độ mới sau khi hết khựng
    protected double nextAngleOffset = 0.0; // Góc bẻ lái (radian) khi nổ nhịp

    // Hỗ trợ cơ chế Graze (sượt đạn hồi năng lượng) cho đạn Touhou
    protected boolean grazed = false;
    protected int coreHitboxSize = 10;
    protected int grazeRadius = 26;

    // Hỗ trợ Tên Lửa Tự Dẫn của Chiến Giáp Mecha
    protected double homingTurnRate = 0.0;
    protected boolean missileVisual = false;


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
                (int) Math.round(centerX - Viewport.TILE / 2.0),
                (int) Math.round(centerY - Viewport.TILE / 2.0),
                Math.cos(angleRad),
                Math.sin(angleRad),
                team,
                spriteKey,
                animated,
                Math.max(1, (int) Math.round(speed)),
                damage
        );
        this.exactX = centerX - Viewport.TILE / 2.0;
        this.exactY = centerY - Viewport.TILE / 2.0;
        this.exactSpeed = speed;
        this.maxLife = 300; // Đạn Touhou tồn tại lâu hơn (5 giây) để bay hết màn hình
        this.hitsGate = false;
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
        this.hitsGateOnlyInWorkshop = false;
        this.gateDamage = -1;
        return this;
    }

    @Override
    public DanmakuProjectile setWorkshopGateDamage(int gateDamage) {
        super.setWorkshopGateDamage(gateDamage);
        return this;
    }

    public DanmakuProjectile setCoreHitboxSize(int size) {
        this.coreHitboxSize = Math.max(4, size);
        int offset = (Viewport.TILE - this.coreHitboxSize) / 2;
        this.solidArea = new Rectangle(offset, offset, this.coreHitboxSize, this.coreHitboxSize);
        return this;
    }

    public DanmakuProjectile setRenderSize(int renderSize) {
        this.renderSize = renderSize;
        return this;
    }

    //Bật/tắt cơ chế Piercing cho đạn Touhou, cho đạn Mecha (ví dụ: đạn plasma xuyên quái, đạn pháo không xuyên)
    public DanmakuProjectile setPiercing(boolean piercing) {
        this.piercing = piercing;
        return this;
    }

    public boolean isPiercing() {
        return piercing;
    }

    // Hỗ trợ hiệu ứng Beat-Drop (đạn bay ra tạo hình -> khựng đúng 1 nhịp -> bẻ góc lao đi)
    public DanmakuProjectile setBeatDrop(int switchTicks, int freezeTicks, double nextSpeed, double nextAngleOffset) {
        this.phaseSwitchTick = switchTicks;
        this.freezeTicks = freezeTicks;
        this.nextSpeed = nextSpeed;
        this.nextAngleOffset = nextAngleOffset;
        return this;
    }

    /** Bật cơ chế tên lửa tự dẫn hướng về quái / Boss gần nhất. */
    public DanmakuProjectile setHoming(double turnRate, boolean missileVisual) {
        this.homingTurnRate = Math.max(0.0, turnRate);
        this.missileVisual = missileVisual;
        return this;
    }

    // Trả về true nếu đạn là của địch (team == Team.ENEMY_SIDE), false nếu là đạn của người chơi. Dùng để Bullet Clear của boss Touhou.
    public boolean isEnemyDanmaku() {
        return team == Team.ENEMY_SIDE;
    }

    // Tìm BattleMecha đang được người chơi lái (nếu có) để xử lý va chạm đạn Touhou
    private BattleMecha findPilotedMecha() {
        if(!gp.isInCourtyard()) return null;

        for (Defense defense : gp.defenses) {
            if (defense instanceof BattleMecha m && m.isPiloted()) return m;
        }
        return null;
    }

    @Override
    public void move() {
        collisionOn = false;
        if (phaseSwitchTick > 0) {
            if(life >= phaseSwitchTick && life < phaseSwitchTick + freezeTicks) {
                // Đạn đang khựng tạo hình, không di chuyển
                return;
            } else if (life == phaseSwitchTick + freezeTicks) {
                // Đạn vừa hết khựng, bẻ góc và tăng tốc
                double currentAngle = Math.atan2(dy, dx);
                double newAngle = currentAngle + nextAngleOffset;
                dx = Math.cos(newAngle);
                dy = Math.sin(newAngle);
                exactSpeed = nextSpeed;
                angularVelocity = 0.0;
                phaseSwitchTick = -1; // Tắt cơ chế Beat-Drop sau khi bẻ góc
            }
        }

        // Cập nhật tốc độ và giới hạn trong minSpeed/maxSpeed
        exactSpeed = Math.clamp(exactSpeed + acceleration, minSpeed, maxSpeed);

        //Bẻ hướng bay theo angularVelocity (radian/frame) nếu != 0.0
        if(angularVelocity != 0.0) {
            double currentAngle = Math.atan2(dy, dx);
            double newAngle = currentAngle + angularVelocity;
            dx = Math.cos(newAngle);
            dy = Math.sin(newAngle);
        } else if (homingTurnRate > 0.0 && team == Team.PLAYER_SIDE && gp.isInCourtyard()) {
            steerTowardNearestMonster();
        }
        
        // Cập nhật tọa độ thực và làm tròn về tọa độ pixel
        exactX += dx * exactSpeed;
        exactY += dy * exactSpeed;
        x = (int) Math.round(exactX);
        y = (int) Math.round(exactY);
    }

    @Override
    protected void checkHitTargets() {
        //Người chơi điều khiển Mecha
        if (team == Team.PLAYER_SIDE) {
            if (!piercing) {
                // Tái sử dụng logic bắn quái từ lớp cha Projectile
                super.checkHitTargets();
                return;
            }

            for(Monster monster : gp.waveManager.getMonsters()) {
                if (!monster.alive || hitMonsters.contains(monster)) continue;
                if (monster instanceof Specialist specialist && specialist.airborne()) continue;
                if (!gp.cChecker.isColliding(this, monster)) continue;
                if (monster.shieldsShots()) {
                    alive = false;
                    return;
                }
                monster.takeDamage(attackPower);
                hitMonsters.add(monster);
            }
            return;
        }

        // --- NHÁNH 2: ĐẠN CỦA BOSS TOUHOU ---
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

        BattleMecha mecha = findPilotedMecha();
        if (mecha != null) {
            if (mecha.isDodgeActive()) {
                if (!grazed && getHitbox().intersects(mecha.getHitbox())) {
                    grazed = true;
                    mecha.onPerfectSkillDodge();
                }
                return;
            }
            if (mecha.tryInterceptBulletWithShield(this)) {
                alive = false;
                return;
            }
            if(getHitbox().intersects(mecha.getPrecisionHitbox())) {
                mecha.takeDamage(attackPower);
                alive = false;
                return;
            }
            checkGraze(mecha);
        } else if (gp.isInCourtyard() && gp.player.alive && gp.cChecker.isColliding(this, gp.player)) {
            if (gp.player.isDodgeActive()) {
                if (!grazed) {
                    grazed = true;
                    gp.player.onPerfectSkillDodge();
                }
                return;
            }
            // Người chơi đi bộ ngoài sân, chưa ngồi trong Mecha
            gp.player.takeDamage(attackPower);
            alive = false;
            return;
        }

        // Kiểm tra va chạm với cổng nếu được phép (hoặc khi người chơi ở Workshop)
        boolean canHitGate = hitsGate
                || (hitsGateOnlyInWorkshop && gp.gameState == game.GameState.WORKSHOP);
        if (canHitGate && gp.gate.alive && gp.cChecker.isColliding(this, gp.gate)) {
            gp.gate.takeDamage(gateDamage > 0 ? gateDamage : attackPower);
            alive = false;
        }
    }

    /** Kiểm tra đạn sượt sát lõi Mecha nhưng chưa trúng để cộng điểm Graze và hồi năng lượng. */
    protected void checkGraze(BattleMecha mecha) {
        if (grazed || mecha == null || !mecha.isPiloted()) return;
        double dist = Math.hypot(getCenterX() - mecha.getCenterX(), getCenterY() - mecha.getCenterY());
        if(dist <= grazeRadius) {
            grazed = true;
            mecha.onGraze();
        }
    }

    private static final Color MISSILE_OUTER_GLOW = new Color(255, 165, 55, 210);
    private static final Color MISSILE_INNER_GLOW = new Color(255, 240, 175, 230);

    @Override
    public void draw(Graphics2D g2) {
        if (!alive) return;
        String key = animated ? (spriteKey + spriteNum) : spriteKey;
        BufferedImage image = gp.assets.getImage(key);

        int drawX = x + (Viewport.TILE - renderSize) / 2;
        int drawY = y + (Viewport.TILE - renderSize) / 2;

        if (!rotateWithVelocity) {
            g2.drawImage(image, drawX, drawY, renderSize, renderSize, null);
            return;
        }

        AffineTransform prevTx = g2.getTransform();
        int cx = (int) Math.round(getCenterX());
        int cy = (int) Math.round(getCenterY());
        g2.rotate(Math.atan2(dy, dx), cx, cy);
        if (missileVisual) {
            Color prevColor = g2.getColor();
            g2.setColor(MISSILE_OUTER_GLOW);
            g2.fillOval(cx - renderSize / 2 - 4, cy - 4, 12, 8);
            g2.setColor(MISSILE_INNER_GLOW);
            g2.fillOval(cx - renderSize / 2, cy - 2, 7, 4);
            g2.setColor(prevColor);
        }
        g2.drawImage(image, drawX, drawY, renderSize, renderSize, null);
        g2.setTransform(prevTx);
    }

    private void steerTowardNearestMonster() {
        Monster best = null;
        double bestScore = Double.MAX_VALUE;
        double cx = getCenterX();
        double cy = getCenterY();
        for (Monster m : gp.waveManager.getMonsters()) {
            if (!m.alive || (m instanceof Specialist sp && sp.airborne())) {
                continue;
            }
            double dist = Math.hypot(m.getCenterX() - cx, m.getCenterY() - cy);
            double score = (m.maxHp >= 100) ? dist * 0.75 : dist;
            if (score < bestScore) {
                bestScore = score;
                best = m;
            }
        }
        if (best == null) {
            return;
        }
        double currentAngle = Math.atan2(dy, dx);
        double desiredAngle = Math.atan2(best.getCenterY() - cy, best.getCenterX() - cx);
        double delta = Math.atan2(Math.sin(desiredAngle - currentAngle), Math.cos(desiredAngle - currentAngle));
        double clampedDelta = Math.clamp(delta, -homingTurnRate, homingTurnRate);
        double nextAngle = currentAngle + clampedDelta;
        dx = Math.cos(nextAngle);
        dy = Math.sin(nextAngle);
    }
}
