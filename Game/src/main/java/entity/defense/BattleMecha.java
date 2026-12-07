package entity.defense;

import entity.DanmakuProjectile;
import entity.Player;
import entity.Projectile;
import entity.monster.Monster;
import game.GamePanel;
import game.SoundEffect;
import item.ItemType;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * <b>Chiến Giáp Mecha ({@code BattleMecha})</b> — công trình cỡ lớn (96x96) cho phép người chơi leo lên lái.
 *
 * <p>Khi người chơi ngồi vào buồng lái:
 * <ul>
 *     <li><b>WASD</b>: di chuyển tự do trong sân để né đạn Touhou.</li>
 *     <li><b>Chuột</b>: xoay tháp pháo 360° ngắm theo con trỏ ({@code aimAngle}).</li>
 *     <li><b>Chuột trái / Space</b>: bắn đạn Plasma đôi liên thanh.</li>
 *     <li><b>Chuột phải / F</b>: bắn Pháo Năng Lượng hạng nặng (có hồi chiêu, xuyên mục tiêu).</li>
 *     <li><b>Shift (Focus Mode)</b>: giảm tốc di chuyển để luồn khe đạn hẹp, hiện lõi hitbox chính xác
 *         ({@code defense/mecha_core_hitbox}) và gom tia đạn bắn chụm sát thương cao hơn.</li>
 *     <li><b>C (Thruster Dash)</b>: lướt nhanh theo hướng di chuyển kèm bất tử ngắn (i-frame).</li>
 * </ul>
 *
 * <p>Tất cả asset hình ảnh đã được vẽ và gắn sẵn trong {@link #draw(Graphics2D)}.
 */
public class BattleMecha extends Defense {

    public static final int MAX_HP = 180;
    public static final int COST = 120;
    public static final int DRAW_SIZE = 96;

    protected static final double NORMAL_SPEED = 4.8;
    protected static final double FOCUS_SPEED = 2.6;
    protected static final double DASH_SPEED = 12.5;
    protected static final int DASH_DURATION = 12;
    protected static final int DASH_COOLDOWN = 42;
    public static final int POST_DASH_INVULN_FRAMES = 24;
    protected static final int PRIMARY_COOLDOWN = 7;
    protected static final int CANNON_COOLDOWN = 150;
    protected static final int FOCUS_CORE_SIZE = 8;
    protected static final int EMP_COST = 50;
    protected static final double EMP_RADIUS = 260.0;
    protected static final int EMP_COOLDOWN = 45;
    protected static final int EMP_DAMAGE = 18;
    protected static final int SHIELD_DURATION = 150;
    protected static final int SHIELD_MAX_HP = 60;
    protected static final int SHIELD_COOLDOWN = 270;
    protected static final double SHIELD_RADIUS = 54.0;
    protected static final int MISSILE_COOLDOWN = 210;
    protected static final int MISSILE_DAMAGE = 8;

    protected boolean piloted;
    protected Player pilot;

    protected double aimAngle = 0.0;
    private double lastMouseX, lastMouseY;

    private void updateFacing() {
        double x = gp.mouseH.mouseX, y = gp.mouseH.mouseY;
        if (x != lastMouseX || y != lastMouseY || gp.mouseH.leftClicked || gp.mouseH.rightClicked) {
            aimAngle = Math.atan2(y - getCenterY(), x - getCenterX());
        } else if (gp.keyH.movementX() != 0 || gp.keyH.movementY() != 0) {
            aimAngle = Math.atan2(gp.keyH.movementY(), gp.keyH.movementX());
        }
        lastMouseX = x;
        lastMouseY = y;
    }
    protected boolean focusMode = false;

    protected int dashFrames = 0;
    protected int dashCooldown = 0;
    protected double dashDirX = 1.0;
    protected double dashDirY = 0.0;

    protected int primaryCooldown = 0;
    protected int cannonCooldown = 0;
    protected int empCooldown = 0;
    protected int empShockwaveFrames = 0;
    protected int muzzleFlashFrames = 0;
    protected int shieldActiveFrames = 0;
    protected int shieldHp = 0;
    protected int shieldCooldown = 0;
    protected int shieldHitFlashFrames = 0;
    protected int shieldCounterCooldown = 0;
    protected int missileCooldown = 0;

    protected int energy = 50;
    protected int maxEnergy = 100;
    protected int grazeCount = 0;
    protected int grazeFlashFrames = 0;
    private final double[][] dashTrail = new double[4][2];
    private int dashTrailCount = 0;

    protected int plasmaDamage = 2;
    protected int cannonDamage = 14;
    protected boolean autoFirePrimary = false;

    public BattleMecha(GamePanel gp, int x, int y) {
        super(gp, x, y, MAX_HP, COST, new Rectangle(0, 6, 48, 42));
        this.maxLevel = 3;
        this.speed = (int) Math.round(NORMAL_SPEED);
        // Mecha cần va chạm với biên sân lát đá khi người chơi lái di chuyển
        this.boundToPavement = true;
    }

    public boolean isPiloted() {
        return piloted && alive;
    }

    public Player getPilot() {
        return pilot;
    }

    public boolean isFocusMode() {
        return focusMode;
    }

    public boolean isAutoFireEnabled() {
        return autoFirePrimary;
    }

    public double getAimAngle() {
        return aimAngle;
    }

    public int getEnergy() {
        return energy;
    }

    public int getMaxEnergy() {
        return maxEnergy;
    }

    public boolean canCastEmpBomb() {
        return piloted && alive && energy >= EMP_COST && empCooldown == 0;
    }

    public boolean isShieldActive() {
        return piloted && alive && shieldActiveFrames > 0 && shieldHp > 0;
    }

    public int getShieldHp() {
        return shieldHp;
    }

    public int getShieldMaxHp() {
        return SHIELD_MAX_HP;
    }

    public int getShieldCooldown() {
        return shieldCooldown;
    }

    public int getShieldMaxCooldown() {
        return SHIELD_COOLDOWN;
    }

    public int getMissileCooldown() {
        return missileCooldown;
    }

    public int getMissileMaxCooldown() {
        return MISSILE_COOLDOWN;
    }

    public int getCannonCooldown() {
        return cannonCooldown;
    }

    public int getCannonMaxCooldown() {
        return CANNON_COOLDOWN;
    }

    public int getDashCooldown() {
        return dashCooldown;
    }

    public int getDashMaxCooldown() {
        return DASH_COOLDOWN;
    }

    @Override
    public boolean isDashing() {
        return dashFrames > 0;
    }

    /** Kích hoạt Dash ngay đầu frame (trước WaveManager.update) để tránh lệch nhịp 1 frame. */
    public boolean tryConsumeEarlyDash() {
        if (!piloted || !alive || isStunned() || isAirborne() || dashFrames > 0 || dashCooldown > 0
                || !gp.keyH.dashPressed) {
            return false;
        }
        if (gp.crafting.isOpen() || gp.items.isInventoryOpen() || gp.stations.isOpen()
                || gp.getStoryOverlay().isActive()) {
            return false;
        }
        int mx = gp.keyH.movementX();
        int my = gp.keyH.movementY();
        tryDash(mx, my);
        return true;
    }

    /** Hồi đầy máu, năng lượng EMP và xóa hồi chiêu (dùng trong chế độ test Boss). */
    public void refillFull() {
        this.alive = true;
        this.hp = this.maxHp;
        this.energy = this.maxEnergy;
        this.cannonCooldown = 0;
        this.dashCooldown = 0;
        this.empCooldown = 0;
        this.shieldCooldown = 0;
        this.shieldActiveFrames = 0;
        this.shieldHp = 0;
        this.missileCooldown = 0;
        this.stunTimer = 0;
        this.airborneTimer = 0;
        this.invincibleCounter = Math.max(this.invincibleCounter, 30);
    }

    /**
     * Hitbox lõi siêu nhỏ kiểu Touhou (10x10px ở chính tâm Mecha),
     * dùng để kiểm tra trúng đạn công bằng khi né mưa đạn dày đặc.
     */
    public Rectangle getPrecisionHitbox() {
        int cx = (int) Math.round(getCenterX());
        int cy = (int) Math.round(getCenterY());
        int half = FOCUS_CORE_SIZE / 2;
        return new Rectangle(cx - half, cy - half, FOCUS_CORE_SIZE, FOCUS_CORE_SIZE);
    }

    /** Cho người chơi ngồi vào buồng lái Mecha. */
    public void mount(Player player) {
        if (player == null || !alive || piloted) return;
        if (player.mannedMachineGun() != null) {
            player.leaveMachineGun();
        }
        this.pilot = player;
        this.piloted = true;
        lastMouseX = gp.mouseH.mouseX;
        lastMouseY = gp.mouseH.mouseY;
        aimAngle = Math.atan2(player.facingY, player.facingX);
        player.mountMecha(this);
        SoundEffect.play("place");
    }

    /** Đưa người chơi rời buồng lái ra vị trí đi bộ an toàn cạnh Mecha. */
    public void dismount() {
        if (!piloted) return;
        Player p = this.pilot;
        focusMode = false;
        autoFirePrimary = false;
        dashFrames = 0;
        dx = 0;
        dy = 0;
        moving = false;
        piloted = false;
        pilot = null;
        if (p != null) {
            p.leaveMecha();
            int[][] offsets = {{-46, 0}, {0, 44}, {0, -44}, {46, 0}};
            boolean placed = false;
            for (int[] off : offsets) {
                p.x = (int) Math.round(getCenterX() + off[0] - p.solidArea.x - p.solidArea.width / 2.0);
                p.y = (int) Math.round(getCenterY() + off[1] - p.solidArea.y - p.solidArea.height / 2.0);
                if (!gp.cChecker.willCollide(p, 0, 0)) {
                    placed = true;
                    break;
                }
            }
            if (!placed) {
                p.syncToMecha(this);
            }
        }
    }

    @Override
    protected double movementSpeed() {
        if (!piloted) return 0;
        if (dashFrames > 0) return DASH_SPEED;
        return focusMode ? FOCUS_SPEED : NORMAL_SPEED;
    }

    @Override
    public void move() {
        super.move();
        if (piloted && pilot != null && pilot.alive) {
            pilot.syncToMecha(this);
        }
    }

    @Override
    public void setAction() {
        if (primaryCooldown > 0) primaryCooldown--;
        if (cannonCooldown > 0) cannonCooldown--;
        if (dashCooldown > 0) dashCooldown--;
        if (empCooldown > 0) empCooldown--;
        if (shieldCooldown > 0) shieldCooldown--;
        if (shieldHitFlashFrames > 0) shieldHitFlashFrames--;
        if (shieldCounterCooldown > 0) shieldCounterCooldown--;
        if (missileCooldown > 0) missileCooldown--;
        if (empShockwaveFrames > 0) empShockwaveFrames--;
        if (muzzleFlashFrames > 0) muzzleFlashFrames--;
        if (grazeFlashFrames > 0) grazeFlashFrames--;
        if (shieldActiveFrames > 0) {
            if (--shieldActiveFrames == 0) {
                shieldHp = 0;
            }
        }

        if (!piloted || pilot == null || !pilot.alive) {
            dx = 0;
            dy = 0;
            moving = false;
            focusMode = false;
            return;
        }

        if (dashFrames > 0) {
            for (int i = dashTrail.length - 1; i > 0; i--) {
                dashTrail[i][0] = dashTrail[i - 1][0];
                dashTrail[i][1] = dashTrail[i - 1][1];
            }
            dashTrail[0][0] = getCenterX();
            dashTrail[0][1] = getCenterY();
            dashTrailCount = Math.min(dashTrail.length, dashTrailCount + 1);
            updateFacing();
            dx = dashDirX;
            dy = dashDirY;
            moving = true;
            dashFrames--;
            if (dashFrames == 0) {
                grantPostDashInvulnerability(POST_DASH_INVULN_FRAMES);
            }
            return;
        }
        dashTrailCount = 0;

        if (gp.keyH.empBombPressed && canCastEmpBomb() && !gp.crafting.isOpen()
                && !gp.items.isInventoryOpen() && !gp.stations.isOpen() && !gp.getStoryOverlay().isActive()) {
            triggerEmpBomb();
        }

        if (isStunned() || isAirborne()) {
            dx = 0;
            dy = 0;
            moving = false;
            focusMode = false;
            return;
        }

        updatePilotedControls();
    }

    /** Đọc bàn phím WASD/Shift/C/F và chuột 360° để vừa né đạn vừa bắn trả. */
    protected void updatePilotedControls() {
        if (gp.crafting.isOpen() || gp.items.isInventoryOpen() || gp.stations.isOpen()
                || gp.getStoryOverlay().isActive()) {
            dx = 0;
            dy = 0;
            moving = false;
            focusMode = false;
            return;
        }

        updateFacing();
        pilot.facingX = Math.cos(aimAngle);
        pilot.facingY = Math.sin(aimAngle);
        focusMode = gp.keyH.focusPressed;

        int mx = gp.keyH.movementX();
        int my = gp.keyH.movementY();
        if (mx != 0 || my != 0) {
            double len = Math.hypot(mx, my);
            dx = mx / len;
            dy = my / len;
            moving = true;
        } else {
            dx = 0;
            dy = 0;
            moving = false;
        }

        if (gp.keyH.dashPressed && dashCooldown == 0 && dashFrames == 0) {
            tryDash(dx, dy);
            return;
        }

        if (gp.mouseH.leftClicked) {
            autoFirePrimary = !autoFirePrimary;
            SoundEffect.play("ui_click");
        }
        if ((autoFirePrimary || gp.keyH.shootPressed)
                && primaryCooldown == 0 && gp.isInCourtyard()) {
            firePrimaryTwinCannons();
        }
        if ((gp.mouseH.rightPressed || gp.mouseH.rightClicked || gp.keyH.cannonPressed)
                && cannonCooldown == 0 && gp.isInCourtyard()) {
            fireHeavyCannon();
        }
        if (gp.keyH.shieldPressed && shieldCooldown == 0 && !isShieldActive()) {
            activateAegisShield();
        }
        if (gp.keyH.missilePressed && missileCooldown == 0 && gp.isInCourtyard()) {
            fireHomingMissileSalvo();
        }
    }

    /** Kích hoạt Khiên Phản Đạn Aegis (V): chặn đạn, chặn choáng & phản tia năng lượng. */
    public boolean activateAegisShield() {
        if (!piloted || !alive || shieldCooldown > 0 || isShieldActive()) {
            return false;
        }
        shieldActiveFrames = SHIELD_DURATION;
        shieldHp = SHIELD_MAX_HP;
        shieldCooldown = SHIELD_COOLDOWN;
        shieldHitFlashFrames = 10;
        SoundEffect.play("shoot_electric");
        return true;
    }

    /** Đánh chặn đạn Danmaku khi Khiên Aegis đang bật và bắn tia phản công. */
    public boolean tryInterceptBulletWithShield(DanmakuProjectile bullet) {
        if (!isShieldActive() || bullet == null) {
            return false;
        }
        if (Math.hypot(bullet.getCenterX() - getCenterX(), bullet.getCenterY() - getCenterY()) > SHIELD_RADIUS) {
            return false;
        }
        absorbShieldDamage(4);
        energy = Math.min(maxEnergy, energy + 4);
        if (shieldCounterCooldown == 0 && gp.isInCourtyard()) {
            fireShieldCounterBolt();
            shieldCounterCooldown = 6;
        }
        return true;
    }

    /** Trừ độ bền Khiên Aegis; phát flash hoặc cấp i-frame ngắn nếu khiên vỡ. */
    public void absorbShieldDamage(int amount) {
        if (!isShieldActive() || amount <= 0) {
            return;
        }
        shieldHp -= amount;
        shieldHitFlashFrames = 10;
        if (shieldHp <= 0) {
            shieldHp = 0;
            shieldActiveFrames = 0;
            invincibleCounter = Math.max(invincibleCounter, 18);
            SoundEffect.play("ui_click");
        }
    }

    private void fireShieldCounterBolt() {
        double angle = aimAngle;
        Monster best = null;
        double bestDist = Double.MAX_VALUE;
        for (Monster m : gp.waveManager.getMonsters()) {
            if (!m.alive || (m instanceof entity.monster.Specialist sp && sp.airborne())) {
                continue;
            }
            double dist = Math.hypot(m.getCenterX() - getCenterX(), m.getCenterY() - getCenterY());
            if (dist < bestDist) {
                bestDist = dist;
                best = m;
            }
        }
        if (best != null) {
            angle = Math.atan2(best.getCenterY() - getCenterY(), best.getCenterX() - getCenterX());
        }
        DanmakuProjectile bolt = new DanmakuProjectile(
                gp, getCenterX(), getCenterY(), angle, 11.5,
                Projectile.Team.PLAYER_SIDE, "projectile/mecha_plasma_", true, 4
        ).setRotateWithVelocity(true).setHoming(0.06, false).setCoreHitboxSize(14).setRenderSize(30);
        gp.projectiles.add(bolt);
    }

    /** Phóng loạt Tên Lửa Tự Dẫn (R) tỏa ra hai vai rồi khóa mục tiêu gần nhất. */
    public int fireHomingMissileSalvo() {
        if (!piloted || !alive || missileCooldown > 0 || !gp.isInCourtyard()) {
            return 0;
        }
        int count = 3 + level;
        int dmg = MISSILE_DAMAGE + (level - 1) * 2;
        double perpX = -Math.sin(aimAngle);
        double perpY = Math.cos(aimAngle);
        for (int i = 0; i < count; i++) {
            double side = (i % 2 == 0) ? -1.0 : 1.0;
            double spread = (i - (count - 1) / 2.0) * 0.28;
            double sx = getCenterX() + perpX * side * 22.0;
            double sy = getCenterY() + perpY * side * 22.0;
            DanmakuProjectile missile = new DanmakuProjectile(
                    gp, sx, sy, aimAngle + spread, 7.5,
                    Projectile.Team.PLAYER_SIDE, "projectile/mecha_cannon_", true, dmg
            ).setRotateWithVelocity(true).setHoming(0.11, true).setCoreHitboxSize(16).setRenderSize(34);
            gp.projectiles.add(missile);
        }
        missileCooldown = MISSILE_COOLDOWN;
        muzzleFlashFrames = 6;
        SoundEffect.play("turret_shoot");
        return count;
    }

    @Override
    public void applyStun(int durationFrames) {
        if (isShieldActive()) {
            shieldHitFlashFrames = 10;
            return;
        }
        super.applyStun(durationFrames);
    }

    @Override
    public void applyKnockup(int durationFrames, double pushX, double pushY) {
        if (isShieldActive()) {
            shieldHitFlashFrames = 10;
            return;
        }
        super.applyKnockup(durationFrames, pushX, pushY);
    }

    /** Kích hoạt lướt né Thruster Dash kèm miễn nhiễm đạn ngắn (i-frame). */
    protected void tryDash(double dirX, double dirY) {
        double len = Math.hypot(dirX, dirY);
        if (len < 0.001) {
            dashDirX = Math.cos(aimAngle);
            dashDirY = Math.sin(aimAngle);
        } else {
            dashDirX = dirX / len;
            dashDirY = dirY / len;
        }
        dashFrames = DASH_DURATION;
        dashCooldown = DASH_COOLDOWN;
        dashTrailCount = 0;
        focusMode = false;
        dashInvulnFrames = Math.max(dashInvulnFrames, DASH_DURATION + POST_DASH_INVULN_FRAMES + 1);
        invincibleCounter = Math.max(invincibleCounter, DASH_DURATION + POST_DASH_INVULN_FRAMES + 1);
        dx = dashDirX;
        dy = dashDirY;
        moving = true;
        SoundEffect.play("ui_click");
    }

    /** Kích hoạt phản hồi khi Dash né thành công kỹ năng / tia Laser / đường đạn. */
    @Override
    public void onPerfectSkillDodge() {
        if (dodgeRewardCooldown == 0) {
            super.onPerfectSkillDodge();
            onGraze();
        }
    }

    /** Kích hoạt phản hồi khi Dash lướt xuyên qua đạn / chiêu của Boss. */
    public void onDashPhaseDodge() {
        onPerfectSkillDodge();
    }

    /**
     * Xung EMP / Touhou Bomb (Q): tiêu 50 năng lượng Graze để quét sạch đạn địch quanh Mecha,
     * giải khống chế (choáng/hất tung), nhận bất tử ngắn và gây sát thương xung quanh khi bị ép góc.
     */
    public int triggerEmpBomb() {
        if (!canCastEmpBomb()) {
            return 0;
        }
        energy = Math.max(0, energy - EMP_COST);
        empCooldown = EMP_COOLDOWN;
        empShockwaveFrames = 22;
        stunTimer = 0;
        airborneTimer = 0;
        invincibleCounter = Math.max(invincibleCounter, 45);

        double cx = getCenterX();
        double cy = getCenterY();
        int[] cleared = {0};
        gp.projectiles.removeIf(p -> {
            if (p instanceof DanmakuProjectile dp && dp.isEnemyDanmaku()
                    && Math.hypot(dp.getCenterX() - cx, dp.getCenterY() - cy) <= EMP_RADIUS) {
                cleared[0]++;
                return true;
            }
            return false;
        });

        for (Monster monster : gp.waveManager.getMonsters()) {
            if (monster.alive && Math.hypot(monster.getCenterX() - cx, monster.getCenterY() - cy) <= EMP_RADIUS) {
                monster.takeDamage(EMP_DAMAGE);
            }
        }
        SoundEffect.play("shoot_electric");
        return cleared[0];
    }

    /** Bắn súng Plasma đôi hội tụ chuẩn về tâm ngắm / Boss; giữ Shift (Focus) thu hẹp nòng và tăng sát thương. */
    protected void firePrimaryTwinCannons() {
        double cos = Math.cos(aimAngle);
        double sin = Math.sin(aimAngle);
        double perpX = -sin;
        double perpY = cos;
        double barrelOffset = focusMode ? 5.0 : 9.0;
        double cursorDist = Math.hypot(gp.mouseH.mouseX - getCenterX(), gp.mouseH.mouseY - getCenterY());
        double convergeDist = Math.max(200.0, cursorDist);
        double aimX = getCenterX() + cos * convergeDist;
        double aimY = getCenterY() + sin * convergeDist;

        for (Monster m : gp.waveManager.getMonsters()) {
            if (!m.alive || (m instanceof entity.monster.Specialist sp && sp.airborne())) {
                continue;
            }
            if (Math.hypot(m.getCenterX() - gp.mouseH.mouseX, m.getCenterY() - gp.mouseH.mouseY) <= 56.0) {
                aimX = m.getCenterX();
                aimY = m.getCenterY();
                break;
            }
        }

        double spd = focusMode ? 12.5 : 11.2;
        int dmg = plasmaDamage + (focusMode ? 1 : 0);

        for (int side : new int[]{-1, 1}) {
            double spawnX = getCenterX() + cos * 26 + perpX * side * barrelOffset;
            double spawnY = getCenterY() + sin * 26 + perpY * side * barrelOffset;
            double shotAngle = Math.atan2(aimY - spawnY, aimX - spawnX);
            DanmakuProjectile shot = new DanmakuProjectile(
                    gp, spawnX, spawnY, shotAngle, spd,
                    Projectile.Team.PLAYER_SIDE, "projectile/mecha_plasma_", true, dmg
            ).setRotateWithVelocity(true).setCoreHitboxSize(16).setRenderSize(36);
            gp.projectiles.add(shot);
        }
        primaryCooldown = PRIMARY_COOLDOWN;
        muzzleFlashFrames = 3;
        SoundEffect.play("shoot");
    }

    /** Bắn Pháo Năng Lượng hạng nặng xuyên quái từ nòng trung tâm. */
    protected void fireHeavyCannon() {
        double cos = Math.cos(aimAngle);
        double sin = Math.sin(aimAngle);
        double spawnX = getCenterX() + cos * 30;
        double spawnY = getCenterY() + sin * 30;
        DanmakuProjectile cannon = new DanmakuProjectile(
                gp, spawnX, spawnY, aimAngle, 10.0,
                Projectile.Team.PLAYER_SIDE, "projectile/mecha_cannon_", true, cannonDamage
        ).setRotateWithVelocity(true).setPiercing(true).setCoreHitboxSize(24).setRenderSize(56);
        gp.projectiles.add(cannon);
        cannonCooldown = CANNON_COOLDOWN;
        muzzleFlashFrames = 5;
        SoundEffect.play("shoot_electric");
    }

    /** Thưởng Graze khi đạn sượt sát lõi Mecha: hồi năng lượng, giảm hồi chiêu Pháo và cộng điểm. */
    public void onGraze() {
        grazeCount++;
        grazeFlashFrames = 10;
        energy = Math.min(maxEnergy, energy + 8);
        cannonCooldown = Math.max(0, cannonCooldown - 10);
        gp.waveManager.addBonusScore(15);
    }

    @Override
    public void takeDamage(int amount) {
        if (isDodgeInvulnerable() || !alive || amount <= 0) {
            return;
        }
        if (isShieldActive()) {
            absorbShieldDamage(amount);
            return;
        }
        if (gp.isBossTestLocked()) {
            return;
        }
        boolean wasPiloted = piloted;
        Player currentPilot = pilot;
        super.takeDamage(amount);
        if (piloted) {
            // I-frame ngắn kiểu Touhou khi trúng đạn để không bị mất máu dồn trong 1 frame
            invincibleCounter = Math.max(invincibleCounter, 35);
        }
        if (!alive && wasPiloted) {
            dismount();
            if (currentPilot != null && currentPilot.alive) {
                currentPilot.invincibleCounter = Math.max(currentPilot.invincibleCounter, 60);
            }
        }
    }

    @Override
    protected void onUpgrade() {
        maxHp += 45;
        plasmaDamage += 1;
        cannonDamage += 6;
        maxEnergy += 25;
        energy = maxEnergy;
    }

    @Override
    public ItemType getItemType() {
        return ItemType.BATTLE_MECHA;
    }

    @Override
    public String getDisplayName() {
        return "Chiến Giáp Mecha";
    }

    @Override
    public String getStatusText() {
        return String.format("%s Lv.%d (%d/%d HP · Graze %d)",
                getDisplayName(), level, hp, maxHp, grazeCount);
    }

    @Override
    public void draw(Graphics2D g2) {
        if (!alive) return;

        // 1. Chọn sprite thân Mecha theo trạng thái (đứng yên / đi bộ / dash)
        String bodyKey;
        if (dashFrames > 0) {
            bodyKey = "defense/mecha_dash";
        } else if (piloted && moving) {
            bodyKey = "defense/mecha_walk_" + spriteNum;
        } else {
            bodyKey = piloted ? "defense/mecha_idle_2" : "defense/mecha_idle_1";
        }
        BufferedImage bodyImg = gp.assets.getImage(bodyKey);
        BufferedImage turretImg = gp.assets.getImage("defense/mecha_turret");

        int airOffset = getAirborneVisualOffsetY();
        int drawX = x + (gp.tileSize - DRAW_SIZE) / 2;
        int drawY = y + (gp.tileSize - DRAW_SIZE) / 2 + airOffset;
        int cx = (int) Math.round(getCenterX());
        int cy = (int) Math.round(getCenterY()) + airOffset;

        if (dashFrames > 0 && dashTrailCount > 0) {
            Graphics2D trailG = (Graphics2D) g2.create();
            for (int i = 0; i < dashTrailCount; i++) {
                int alpha = Math.max(25, 150 - i * 32);
                int r = Math.max(12, 26 - i * 3);
                trailG.setColor(new Color(92, 242, 255, alpha));
                trailG.fillOval((int) Math.round(dashTrail[i][0] - r), (int) Math.round(dashTrail[i][1] - r), r * 2, r * 2);
            }
            trailG.dispose();
        }

        Graphics2D mechaG = (Graphics2D) g2.create();
        if (invincibleCounter > 0 && (invincibleCounter / 4) % 2 == 0) {
            mechaG.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f));
        }

        // Vẽ hào quang Focus, nhịp Graze & sóng xung kích EMP quanh Mecha
        if (empShockwaveFrames > 0) {
            double progress = 1.0 - (empShockwaveFrames / 22.0);
            int empR = (int) Math.round(32 + (EMP_RADIUS - 32) * progress);
            int alpha = Math.clamp(empShockwaveFrames * 10, 20, 210);
            mechaG.setColor(new Color(140, 220, 255, alpha / 3));
            mechaG.fillOval(cx - empR, cy - empR, empR * 2, empR * 2);
            mechaG.setColor(new Color(175, 115, 255, alpha));
            mechaG.setStroke(new BasicStroke(3.0f));
            mechaG.drawOval(cx - empR, cy - empR, empR * 2, empR * 2);
        }
        if (grazeFlashFrames > 0) {
            mechaG.setColor(new Color(92, 242, 255, Math.min(220, grazeFlashFrames * 22)));
            mechaG.setStroke(new BasicStroke(2.5f));
            int ringR = 44 + (10 - grazeFlashFrames) * 2;
            mechaG.drawOval(cx - ringR, cy - ringR, ringR * 2, ringR * 2);
        }
        if (piloted && focusMode) {
            mechaG.setColor(new Color(92, 242, 255, 38));
            mechaG.fillOval(cx - 42, cy - 42, 84, 84);
            mechaG.setColor(new Color(92, 242, 255, 130));
            mechaG.setStroke(new BasicStroke(1.5f));
            mechaG.drawOval(cx - 42, cy - 42, 84, 84);
        }
        if (isDodgeActive()) {
            int shieldAlpha = isDashing() ? 155 : Math.clamp(dashInvulnFrames * 7, 35, 160);
            mechaG.setColor(new Color(92, 242, 255, shieldAlpha / 5));
            mechaG.fillOval(cx - 48, cy - 48, 96, 96);
            mechaG.setColor(new Color(92, 242, 255, shieldAlpha));
            mechaG.setStroke(new BasicStroke(2.5f));
            mechaG.drawOval(cx - 48, cy - 48, 96, 96);
        }
        if (isShieldActive()) {
            Graphics2D sg = (Graphics2D) g2.create();
            sg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int r = (int) Math.round(SHIELD_RADIUS);
            Polygon hex = new Polygon();
            double rot = (shieldActiveFrames * 0.03);
            for (int i = 0; i < 6; i++) {
                double a = rot + i * (Math.PI / 3.0);
                hex.addPoint((int) Math.round(cx + Math.cos(a) * r), (int) Math.round(cy + Math.sin(a) * r));
            }
            boolean flash = shieldHitFlashFrames > 0;
            sg.setColor(flash ? new Color(180, 255, 255, 85) : new Color(72, 235, 215, 45));
            sg.fillPolygon(hex);
            sg.setColor(flash ? new Color(235, 255, 255, 240) : new Color(92, 245, 225, 205));
            sg.setStroke(new BasicStroke(flash ? 3.5f : 2.4f));
            sg.drawPolygon(hex);
            sg.setColor(new Color(92, 245, 225, 130));
            sg.drawOval(cx - r + 7, cy - r + 7, (r - 7) * 2, (r - 7) * 2);
            sg.dispose();
        }

        // 2. Vẽ thân Mecha (96x96)
        mechaG.drawImage(bodyImg, drawX, drawY, DRAW_SIZE, DRAW_SIZE, null);

        // 3. Vẽ tháp pháo đôi xoay 360° quanh tâm Mecha
        Graphics2D turretG = (Graphics2D) mechaG.create();
        turretG.rotate(aimAngle, cx, cy);
        turretG.drawImage(turretImg, cx - DRAW_SIZE / 2, cy - DRAW_SIZE / 2, DRAW_SIZE, DRAW_SIZE, null);
        if (muzzleFlashFrames > 0) {
            turretG.setColor(new Color(120, 245, 255, 210));
            turretG.fillOval(cx + 32, cy - 22, 12, 12);
            turretG.fillOval(cx + 32, cy + 10, 12, 12);
        }
        turretG.dispose();
        mechaG.dispose();

        // 4. Luôn hiển thị tâm lõi hitbox khi lái để dễ căn khe đạn (sáng rõ khi giữ Shift)
        if (piloted) {
            Graphics2D coreG = (Graphics2D) g2.create();
            if (!focusMode) {
                coreG.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.45f));
            }
            BufferedImage coreImg = gp.assets.getImage("defense/mecha_core_hitbox");
            int coreSize = focusMode ? 24 : 18;
            coreG.drawImage(coreImg, cx - coreSize / 2, cy - coreSize / 2, coreSize, coreSize, null);
            coreG.dispose();
        }

        // 5. Thanh máu Mecha, thanh hồi chiêu Pháo, chữ DODGE / sao choáng
        drawMechaBars(g2, cx, drawY);
        if (dodgeFeedbackFrames > 0) {
            Graphics2D df = (Graphics2D) g2.create();
            df.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
            df.setColor(new Color(92, 245, 255, Math.min(255, dodgeFeedbackFrames * 16)));
            df.drawString("DODGE!", cx - 22, drawY - 18);
            df.dispose();
        }
        if (isStunned()) {
            drawStunIndicator(g2, cx, drawY);
        }
    }

    private void drawMechaBars(Graphics2D g2, int cx, int drawY) {
        int barW = 64;
        int barX = cx - barW / 2;
        int barY = Math.max(4, drawY - 12);

        if (hp < maxHp || piloted) {
            double hpRatio = Math.clamp((double) hp / maxHp, 0.0, 1.0);
            g2.setColor(new Color(18, 22, 32, 215));
            g2.fillRect(barX - 1, barY - 1, barW + 2, 7);
            g2.setColor(new Color(85, 28, 34));
            g2.fillRect(barX, barY, barW, 5);
            g2.setColor(hpRatio > 0.5 ? new Color(85, 228, 132)
                    : (hpRatio > 0.25 ? new Color(245, 185, 60) : new Color(235, 70, 70)));
            g2.fillRect(barX, barY, (int) Math.round(barW * hpRatio), 5);
        }

        if (piloted) {
            int cdY = barY + 7;
            double ready = 1.0 - Math.clamp((double) cannonCooldown / CANNON_COOLDOWN, 0.0, 1.0);
            g2.setColor(new Color(18, 22, 32, 215));
            g2.fillRect(barX - 1, cdY - 1, barW + 2, 5);
            g2.setColor(new Color(45, 62, 82));
            g2.fillRect(barX, cdY, barW, 3);
            g2.setColor(ready >= 1.0 ? new Color(255, 212, 82) : new Color(92, 242, 255));
            g2.fillRect(barX, cdY, (int) Math.round(barW * ready), 3);

            int empY = cdY + 5;
            double energyRatio = Math.clamp((double) energy / Math.max(1, maxEnergy), 0.0, 1.0);
            g2.setColor(new Color(18, 22, 32, 215));
            g2.fillRect(barX - 1, empY - 1, barW + 2, 5);
            g2.setColor(new Color(42, 34, 64));
            g2.fillRect(barX, empY, barW, 3);
            g2.setColor(energy >= EMP_COST ? new Color(175, 115, 255) : new Color(110, 125, 155));
            g2.fillRect(barX, empY, (int) Math.round(barW * energyRatio), 3);
            g2.setColor(new Color(18, 22, 32));
            g2.fillRect(barX + barW / 2, empY, 1, 3);
        }

        if (level > 1) {
            Graphics2D badge = (Graphics2D) g2.create();
            badge.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
            badge.setColor(new Color(255, 220, 90));
            badge.drawString("Lv" + level, barX - 22, barY + 6);
            badge.dispose();
        }
    }
}
