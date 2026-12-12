package entity.monster;


import view.Viewport;
import entity.DanmakuProjectile;
import entity.Entity;
import entity.Projectile;
import entity.defense.BattleMecha;
import entity.defense.Defense;
import game.GamePanel;
import game.GameState;
import game.SoundEffect;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * <b>Siêu Boss Chúa Tể 23:59 ({@code ChronosOverlordBoss})</b> — Raid Boss kích thước 168x168
 * sở hữu 5 kỹ năng phối hợp buộc người chơi vừa né AOE, vừa phá mục tiêu ưu tiên, vừa giao chiến bằng Mecha:
 * <ol>
 *     <li><b>Khiên Thời Không · Tam Lõi</b>: Tạo khiên bất tử + 3 {@link ChronoMinionNode.NodeKind#SHIELD_ANCHOR} quay quanh.</li>
 *     <li><b>Mưa Thiên Thạch 23:59</b>: Rải nhiều vùng nổ cảnh báo ({@link ChronoSkillEffect.Kind#METEOR_STRIKE}) khắp sân.</li>
 *     <li><b>Vùng Bẻ Cong Thời Gian</b>: Đặt vòng xoáy ({@link ChronoSkillEffect.Kind#TIME_WARP_ZONE}) làm chậm & hút nhẹ.</li>
 *     <li><b>Dịch Chuyển · Song Kim Quét Sân</b>: Mở {@link ChronoSkillEffect.Kind#TELEPORT_RIFT} dịch chuyển rồi quét 2 tia Laser kim đồng hồ.</li>
 *     <li><b>Trụ Đồng Hồ Hồi Sinh</b>: Dựng {@link ChronoMinionNode.NodeKind#HEALING_PYLON} hồi máu cho Boss & gọi thêm đệ.</li>
 * </ol>
 *
 * <p>Toàn bộ 14 asset pixel-art, hình ảnh vòng đồng hồ xoay, lớp khiên, tia Laser và thanh máu Raid Boss
 * ({@link #drawSuperBossHud(Graphics2D)}) đã được dựng sẵn.
 */
public class ChronosOverlordBoss extends Monster {

    public enum SkillState {
        IDLE_DRIFT("Chờ Thời Khắc"),
        CAST_SHIELD_ANCHORS("Khiên Thời Không · Tam Lõi"),
        CHASE_CHRONO_CLEAVE("Truy Đuổi · Chém Hất Tung"),
        PARRY_STANCE("Thế Phản Đòn · Ngưng Bắn!"),
        TEMPORAL_SHOCKWAVE_SLAM("Búa Thời Gian · Choáng Diện Rộng"),
        CAST_METEOR_BARRAGE("Mưa Thiên Thạch 23:59"),
        CAST_TIME_WARP("Vùng Bẻ Cong Thời Gian"),
        CAST_TELEPORT_SWEEP("Dịch Chuyển · Tứ Kim Quét Sân"),
        CAST_SUMMON_PYLON("Trụ Đồng Hồ Hồi Sinh"),
        EVADE_SIDESTEP("Bước Nhảy Thời Không");

        public final String displayName;

        SkillState(String displayName) {
            this.displayName = displayName;
        }
    }

    /** 2 Tư thế chiến đấu luân phiên rõ quy luật: Áp sát cận chiến & Đứng xa nã kỹ năng. */
    public enum CombatStance {
        MELEE_VANGUARD("TƯ THẾ CẬN CHIẾN", new Color(255, 92, 110)),
        RANGED_ARTILLERY("TƯ THẾ TẦM XA", new Color(165, 110, 255));

        public final String label;
        public final Color color;

        CombatStance(String label, Color color) {
            this.label = label;
            this.color = color;
        }
    }

    /** Trạng thái hoạt ảnh riêng cho từng hành động: đứng yên, đi bộ 3/4, lao truy đuổi, tụ phép, chém và thủ phản đòn. */
    public enum AnimState {
        IDLE, WALK, CHASE, CAST, ATTACK, PARRY
    }

    /** Cơ chế tự Buff của Siêu Boss 23:59: Giáp Thời Không, Gia Tốc Thời Gian và Tua Ngược Hồi Máu. */
    public enum ChronoBuff {
        NONE("", new Color(255, 255, 255)),
        TEMPORAL_ARMOR("GIÁP THỜI KHÔNG (-55% DMG)", new Color(245, 200, 86)),
        TIME_ACCELERATION("GIA TỐC 23:59 (+TỐC SKILL)", new Color(205, 95, 255)),
        CHRONO_REWIND("TUA NGƯỢC THỜI GIAN (+HP)", new Color(76, 240, 255));

        public final String label;
        public final Color color;

        ChronoBuff(String label, Color color) {
            this.label = label;
            this.color = color;
        }
    }

    public static final int DRAW_SIZE = 168;
    public static final int DEFAULT_MAX_HP = 1800;
    protected static final int ARENA_HOME_X = 720;
    private static final double CLEAVE_RANGE = 140.0;
    private static final double SLAM_RADIUS = 155.0;

    protected SkillState skillState = SkillState.IDLE_DRIFT;
    protected int stateTicks = 0;
    protected int globalSkillCooldown = 70;

    protected boolean shieldPhaseTriggered1 = false; // Mốc 80% HP
    protected boolean shieldPhaseTriggered2 = false; // Mốc 50% HP
    protected boolean shieldPhaseTriggered3 = false; // Mốc 20% HP

    protected ChronoBuff activeBuff = ChronoBuff.NONE;
    protected int buffTicks = 0;
    protected int buffMaxTicks = 1;
    protected int buffCooldown = 170;
    protected boolean rewindTriggered = false;
    private boolean hadActiveShieldLastTick = false;
    private int rewindHealTimer = 0;
    private int buffCycleIndex = 0;
    private int danmakuTimer = 0;
    private double clockBurstAngle = 0.0;

    protected int hoverTick = 0;
    protected double haloAngle = 0.0;
    protected double hourHandAngle = -Math.PI / 2.0 - 0.15;
    protected double minuteHandAngle = -Math.PI / 2.0 - 0.03;

    protected float teleportFadeAlpha = 1.0f;
    protected int teleportTargetX = ARENA_HOME_X;
    protected int teleportTargetY = 200;

    protected int sweepWarningTicks = 0;
    protected int sweepActiveTicks = 0;
    protected double[] sweepAngles = new double[0];
    private boolean sweepHitGate = false;
    private final Set<Defense> sweepHitDefenses = new HashSet<>();
    private static final int WORKSHOP_GATE_DAMAGE = 2;

    protected int meleeWindupTicks = 0;
    protected int meleeActiveTicks = 0;
    protected double meleeAimAngle = Math.PI;
    protected boolean meleeHitApplied = false;

    protected int slamWindupTicks = 0;
    protected int slamActiveTicks = 0;
    protected boolean slamHitApplied = false;

    protected CombatStance combatStance = CombatStance.MELEE_VANGUARD;
    private int stanceStepIndex = 0;
    protected int parryWindowTicks = 0;
    protected boolean parryCounterTriggered = false;
    protected int parryFeedbackTicks = 0;
    protected int staggerVulnerableTicks = 0;
    protected int evadeTicks = 0;
    protected int evadeCooldown = 60;
    private double evadeDirY = 1.0;
    private double evadeGhostX = 0.0;
    private double evadeGhostY = 0.0;
    protected int evadeFeedbackTicks = 0;

    private double visualTilt = 0.0;
    private int castAnimTicks = 0;
    private final double[][] motionTrail = new double[5][2];
    private int motionTrailCount = 0;
    private AnimState animState = AnimState.IDLE;
    private int animTick = 0;
    private boolean facingRight = false;

    protected int skillBannerTicks = 120;
    protected String activeSkillBanner = "CHÚA TỂ 23:59 · KẺ CANH ĐỒNG HỒ";
    protected int shieldFlashTicks = 0;
    private int recoveryTicks = 0;
    private int recoveryMaxTicks = 1;
    private boolean pendingStanceRecovery = false;

    protected final List<ChronoSkillEffect> activeEffects = new ArrayList<>();
    protected final List<ChronoMinionNode> activeAnchors = new ArrayList<>();
    protected final List<ChronoMinionNode> activePylons = new ArrayList<>();
    private final Random rng = new Random();
    private int sweepSpinDir = 1;

    public ChronosOverlordBoss(GamePanel gp, int x, int y) {
        super(gp, MonsterType.BOSS, x, y);
        this.drawSize = DRAW_SIZE;
        this.solidArea = new Rectangle(32, 22, 104, 128);
        this.maxHp = this.hp = DEFAULT_MAX_HP;
        this.speed = 2;
        this.attackPower = 5;
        this.coinReward = 3500;
        this.animationRate = 18;
    }

    /** Trạng thái Thức Tỉnh (HP <= 50%): đổi sang bộ sprite p2 và tăng tốc độ tung skill. */
    public boolean isOverdrive() {
        return hp * 2 <= maxHp;
    }

    public ChronoBuff getActiveBuff() {
        return activeBuff;
    }

    public SkillState getSkillState() {
        return skillState;
    }

    public CombatStance getCombatStance() {
        return combatStance;
    }

    public boolean isParrying() {
        return skillState == SkillState.PARRY_STANCE && parryWindowTicks > 0;
    }

    public boolean isEvading() {
        return evadeTicks > 0 || skillState == SkillState.EVADE_SIDESTEP;
    }

    public boolean isStaggered() {
        return staggerVulnerableTicks > 0;
    }

    public AnimState getAnimState() {
        return animState;
    }

    public boolean isFacingRight() {
        return facingRight;
    }

    protected AnimState resolveAnimState() {
        if (isParrying()) {
            return AnimState.PARRY;
        }
        if (meleeWindupTicks > 0 || slamWindupTicks > 0 || meleeActiveTicks > 0 || slamActiveTicks > 0) {
            return AnimState.ATTACK;
        }
        if (castAnimTicks > 0 || sweepWarningTicks > 0 || sweepActiveTicks > 0
                || skillState == SkillState.CAST_TELEPORT_SWEEP) {
            return AnimState.CAST;
        }
        if (skillState == SkillState.CHASE_CHRONO_CLEAVE
                || skillState == SkillState.EVADE_SIDESTEP
                || (skillState == SkillState.TEMPORAL_SHOCKWAVE_SLAM && stateTicks <= 24)) {
            return AnimState.CHASE;
        }
        if (!hasEnteredMap() || Math.hypot(dx, dy) > 0.15) {
            return AnimState.WALK;
        }
        return AnimState.IDLE;
    }

    protected String resolveSpriteKey() {
        int phaseIdx = isOverdrive() ? 2 : 1;
        String base = "monster/chronos_boss_p" + phaseIdx;
        return switch (animState) {
            case PARRY -> base + "_parry_" + (((animTick / 8) % 2) + 1);
            case ATTACK -> base + "_attack_" + ((meleeActiveTicks > 0 || slamActiveTicks > 0) ? 2 : 1);
            case CAST -> base + "_cast_" + (((animTick / 9) % 2) + 1);
            case CHASE -> base + "_chase_" + (((animTick / 4) % 4) + 1);
            case WALK -> base + "_walk_" + (((animTick / 6) % 6) + 1);
            case IDLE -> base + "_" + spriteNum;
        };
    }

    private void updateAnimationState() {
        if (dx > 0.15) {
            facingRight = true;
        } else if (dx < -0.15) {
            facingRight = false;
        } else {
            double[] target = getTargetCenter();
            facingRight = target[0] > getCenterX();
        }
        AnimState next = resolveAnimState();
        if (next != animState) {
            animState = next;
            animTick = 0;
        } else {
            animTick++;
        }
    }

    /** Boss đang bật Khiên Thời Không miễn nhiễm sát thương nếu còn ít nhất 1 Lõi Khiên sống. */
    public boolean hasActiveShield() {
        for (ChronoMinionNode anchor : activeAnchors) {
            if (anchor.alive) return true;
        }
        return false;
    }

    public boolean isInRecoveryWindow() {
        return recoveryTicks > 0;
    }

    public int getAliveAnchorCount() {
        int count = 0;
        for (ChronoMinionNode anchor : activeAnchors) {
            if (anchor.alive) count++;
        }
        return count;
    }

    public List<ChronoSkillEffect> getActiveEffects() {
        return activeEffects;
    }

    @Override
    public boolean canDamageGate() {
        return gp.gameState == GameState.WORKSHOP;
    }

    @Override
    public void attack() {
        if (!canDamageGate() || attackCooldown > 0 || gp.gate == null || !gp.gate.isAlive()) {
            return;
        }
        gp.gate.takeDamage(WORKSHOP_GATE_DAMAGE);
        attackCooldown = attackInterval;
        attackAnimation = 12;
        SoundEffect.play("claw");
    }

    private static double distanceToRect(double px, double py, Rectangle rect) {
        double nx = Math.clamp(px, rect.x, rect.x + rect.width);
        double ny = Math.clamp(py, rect.y, rect.y + rect.height);
        return Math.hypot(px - nx, py - ny);
    }

    @Override
    protected void dropLoot() {
        dropBossLoot();
    }

    @Override
    public void knockbackFrom(double sourceX, double sourceY, int distance) {
        // Raid Boss miễn nhiễm đẩy lùi
    }

    @Override
    public void applySlow(double factor, int durationFrames) {
        // Kháng làm chậm: giữ ít nhất 80% tốc độ và giảm nửa thời gian bị slow
        super.applySlow(Math.max(0.80, factor), Math.max(1, durationFrames / 2));
    }

    @Override
    protected int resolveIncomingDamage(int amount) {
        if (amount <= 0) {
            return 0;
        }
        // Miễn nhiễm sát thương khi đang bật Khiên Tam Lõi hoặc đang tàng hình dịch chuyển
        if (hasActiveShield()) {
            shieldFlashTicks = 12;
            return 0;
        }
        if (teleportFadeAlpha < 0.5f) {
            return 0;
        }
        // Giữ nguyên sát thương one-shot (>= maxHp) cho kiểm thử tự động
        if (amount >= maxHp) {
            return amount;
        }
        // Né đòn tức thời (Evade Sidestep) miễn nhiễm đòn đánh
        if (evadeTicks > 0 || skillState == SkillState.EVADE_SIDESTEP) {
            evadeFeedbackTicks = Math.max(evadeFeedbackTicks, 24);
            return 0;
        }
        // Đang thủ thế Parry: chặn sát thương và phản đòn chùm dao + tăng tốc
        if (skillState == SkillState.PARRY_STANCE && parryWindowTicks > 0) {
            triggerParryCounter();
            return 0;
        }
        double mult;
        if (staggerVulnerableTicks > 0) {
            mult = 1.35; // Trừng phạt khi Boss Parry hụt: nhận thêm 35% sát thương
        } else if (recoveryTicks > 0) {
            mult = 1.15; // Đang trong khoảng nghỉ hồi nhịp: nhận thêm 15% sát thương
        } else {
            mult = switch (activeBuff) {
                case TEMPORAL_ARMOR -> 0.45;
                case CHRONO_REWIND -> 0.60;
                default -> 0.80;
            };
        }
        return Math.max(1, (int) Math.round(amount * mult));
    }

    @Override
    public void setAction() {
        hoverTick++;
        stateTicks++;
        double handDir = (activeBuff == ChronoBuff.CHRONO_REWIND) ? -2.2 : 1.0;
        haloAngle += handDir * (isOverdrive() ? 0.024 : 0.014);
        hourHandAngle += handDir * (isOverdrive() ? 0.009 : 0.0045);
        minuteHandAngle += handDir * (isOverdrive() ? 0.04 : 0.02);
        if (shieldFlashTicks > 0) shieldFlashTicks--;
        if (skillBannerTicks > 0) skillBannerTicks--;
        if (globalSkillCooldown > 0) globalSkillCooldown--;
        if (parryFeedbackTicks > 0) parryFeedbackTicks--;
        if (evadeFeedbackTicks > 0) evadeFeedbackTicks--;
        if (staggerVulnerableTicks > 0) staggerVulnerableTicks--;
        if (evadeCooldown > 0) evadeCooldown--;
        if (castAnimTicks > 0) castAnimTicks--;
        if (recoveryTicks > 0) recoveryTicks--;

        // Dọn các node đã bị bắn vỡ và cập nhật hiệu ứng mặt sân
        activeAnchors.removeIf(node -> !node.alive);
        activePylons.removeIf(node -> !node.alive);
        for (ChronoSkillEffect effect : activeEffects) {
            effect.update(gp);
        }
        activeEffects.removeIf(effect -> !effect.isAlive());

        if (!hasEnteredMap() || (skillState == SkillState.IDLE_DRIFT && x > ARENA_HOME_X && combatStance == CombatStance.RANGED_ARTILLERY)) {
            dx = -1;
            dy = 0;
            moving = true;
            updateAnimationState();
            return;
        }

        // Cập nhật hệ thống tự buff; chỉ bắn nhịp đồng hồ ở Tư thế Tầm xa lúc Idle và ngoài khoảng nghỉ
        updateChronoBuff();
        if (recoveryTicks == 0 && skillState == SkillState.IDLE_DRIFT
                && combatStance == CombatStance.RANGED_ARTILLERY && teleportFadeAlpha >= 0.9f) {
            updateClockworkDanmaku();
        }

        // Điều phối máy trạng thái kỹ năng
        switch (skillState) {
            case IDLE_DRIFT -> {
                if (tryReactiveEvade()) {
                    return;
                }
                updateDriftMovement();
                if (globalSkillCooldown == 0 && staggerVulnerableTicks == 0 && recoveryTicks == 0) {
                    chooseNextSkill();
                }
            }
            case CAST_SHIELD_ANCHORS -> castShieldAnchors();
            case CHASE_CHRONO_CLEAVE -> updateChaseChronoCleave();
            case PARRY_STANCE -> updateParryStance();
            case TEMPORAL_SHOCKWAVE_SLAM -> updateTemporalShockwaveSlam();
            case CAST_METEOR_BARRAGE -> castMeteorBarrage();
            case CAST_TIME_WARP -> castTimeWarpField();
            case CAST_TELEPORT_SWEEP -> updateTeleportAndClockSweep();
            case CAST_SUMMON_PYLON -> castSummonPylon();
            case EVADE_SIDESTEP -> updateEvadeSidestep();
        }

        // Cập nhật góc nghiêng & dư ảnh chuyển động khi Boss lướt / truy đuổi
        visualTilt += (Math.clamp(dx * 0.10, -0.24, 0.24) - visualTilt) * 0.20;
        boolean fastMotion = hasEnteredMap() && (skillState == SkillState.EVADE_SIDESTEP
                || (skillState == SkillState.CHASE_CHRONO_CLEAVE && meleeWindupTicks == 0 && meleeActiveTicks == 0)
                || (skillState == SkillState.TEMPORAL_SHOCKWAVE_SLAM && stateTicks <= 24)
                || Math.hypot(dx, dy) > 0.8);
        if (fastMotion) {
            if (hoverTick % 2 == 0) {
                for (int i = motionTrail.length - 1; i > 0; i--) {
                    motionTrail[i][0] = motionTrail[i - 1][0];
                    motionTrail[i][1] = motionTrail[i - 1][1];
                }
                motionTrail[0][0] = x;
                motionTrail[0][1] = y;
                motionTrailCount = Math.min(motionTrail.length, motionTrailCount + 1);
            }
        } else if (motionTrailCount > 0 && hoverTick % 2 == 0) {
            motionTrailCount--;
        }
        updateAnimationState();
    }

    private void drawSpriteOriented(Graphics2D g2, BufferedImage img, int drawX, int drawY, int size) {
        if (facingRight) {
            g2.drawImage(img, drawX + size, drawY, -size, size, null);
        } else {
            g2.drawImage(img, drawX, drawY, size, size, null);
        }
    }

    @Override
    public void move() {
        if (!hasEnteredMap()) {
            super.move();
            return;
        }
        if (dx == 0 && dy == 0) {
            return;
        }
        if (skillState == SkillState.CHASE_CHRONO_CLEAVE
                || skillState == SkillState.TEMPORAL_SHOCKWAVE_SLAM
                || skillState == SkillState.IDLE_DRIFT
                || skillState == SkillState.EVADE_SIDESTEP) {
            double effSpd = movementSpeed();
            x = Math.clamp(x + Math.round(dx * effSpd), 210, 790);
            y = Math.clamp(y + Math.round(dy * effSpd), 75, 330);
            return;
        }
        super.move();
    }

    protected void activateBuff(ChronoBuff buff, int duration) {
        this.activeBuff = buff;
        this.buffTicks = Math.max(1, duration);
        this.buffMaxTicks = this.buffTicks;
        this.rewindHealTimer = 0;
    }

    protected void updateChronoBuff() {
        boolean shieldNow = hasActiveShield();
        if (hadActiveShieldLastTick && !shieldNow) {
            activateBuff(ChronoBuff.TEMPORAL_ARMOR, 210);
            activeSkillBanner = "GIÁP THỜI KHÔNG KÍCH HOẠT!";
            skillBannerTicks = 100;
            SoundEffect.play("shield");
        }
        hadActiveShieldLastTick = shieldNow;

        if (!rewindTriggered && hp * 10 <= maxHp * 4) {
            rewindTriggered = true;
            activateBuff(ChronoBuff.CHRONO_REWIND, 180);
            activeSkillBanner = "TUA NGƯỢC THỜI GIAN · HỒI PHỤC!";
            skillBannerTicks = 120;
            SoundEffect.play("heal");
            return;
        }

        if (activeBuff != ChronoBuff.NONE) {
            if (activeBuff == ChronoBuff.CHRONO_REWIND && ++rewindHealTimer >= 15) {
                rewindHealTimer = 0;
                if (hp < maxHp) {
                    hp = Math.min(maxHp, hp + 25);
                }
            }
            if (--buffTicks <= 0) {
                activeBuff = ChronoBuff.NONE;
                buffCooldown = isOverdrive() ? 160 : 220;
            }
            return;
        }

        if (!shieldNow && --buffCooldown <= 0) {
            ChronoBuff chosen = (buffCycleIndex++ % 2 == 0)
                    ? ChronoBuff.TEMPORAL_ARMOR
                    : ChronoBuff.TIME_ACCELERATION;
            activateBuff(chosen, 220);
            SoundEffect.play("shield");
        }
    }

    protected DanmakuProjectile spawnClockDanmaku(
            double cx,
            double cy,
            double angle,
            double spd,
            String sprite,
            int dmg,
            boolean rotate,
            double angVel,
            double accel
    ) {
        double effectiveSpd = (activeBuff == ChronoBuff.TIME_ACCELERATION) ? spd * 1.18 : spd;
        DanmakuProjectile proj = new DanmakuProjectile(
                gp, cx, cy, angle, effectiveSpd, Projectile.Team.ENEMY_SIDE, sprite, false, dmg
        )
                .setRotateWithVelocity(rotate)
                .setMotion(angVel, accel, 1.4, 7.6)
                .setPassesOverDefenses(false, false)
                .setWorkshopGateDamage(WORKSHOP_GATE_DAMAGE)
                .setCoreHitboxSize(8)
                .setRenderSize(28);
        gp.world.projectiles().add(proj);
        return proj;
    }

    /** Bắn nhịp đồng hồ 12 giờ + chùm dao trong Tư thế Tầm xa (nhịp thoáng để đọc né đạn). */
    protected void updateClockworkDanmaku() {
        danmakuTimer++;
        int pulseInterval = (activeBuff == ChronoBuff.TIME_ACCELERATION)
                ? 28
                : (isOverdrive() ? 34 : 46);
        if (danmakuTimer % pulseInterval == 0) {
            double cx = getCenterX();
            double cy = getCenterY();
            boolean flip = ((danmakuTimer / pulseInterval) % 2 == 0);
            for (int i = 0; i < 12; i++) {
                double ang = clockBurstAngle + (Math.PI * 2.0 * i) / 12.0;
                String sprite = (i % 2 == 0) ? "projectile/danmaku_orb_red" : "projectile/danmaku_star_gold";
                double spd = (i % 2 == 0) ? 3.2 : 3.6;
                double angVel = flip ? 0.009 : -0.009;
                spawnClockDanmaku(cx, cy, ang, spd, sprite, 2, false, angVel, 0.006);
            }
            clockBurstAngle += 0.22;
        }
        if (danmakuTimer % (pulseInterval * 2) == 0) {
            double cx = getCenterX();
            double cy = getCenterY();
            double[] target = getTargetCenter();
            double aim = Math.atan2(target[1] - cy, target[0] - cx);
            int fanCount = isOverdrive() ? 5 : 3;
            for (int i = 0; i < fanCount; i++) {
                double ang = aim + (i - (fanCount - 1) / 2.0) * 0.16;
                spawnClockDanmaku(cx, cy, ang, 5.4,
                        "projectile/danmaku_knife_purple", 3, true, 0.0, 0.0);
            }
            SoundEffect.play("shoot");
        }
    }

    /** Di chuyển có quy luật theo Tư thế: Cận chiến áp sát cự ly 130px; Tầm xa lùi về trục ARENA_HOME_X. */
    protected void updateDriftMovement() {
        if (staggerVulnerableTicks > 0) {
            dx = 0;
            dy = 0;
            moving = true;
            return;
        }
        double[] target = getTargetCenter();
        double desiredX = (combatStance == CombatStance.MELEE_VANGUARD)
                ? Math.clamp(target[0] + 130.0, 250.0, 740.0)
                : ARENA_HOME_X;
        double desiredY = Math.clamp(target[1] - solidArea.y - solidArea.height / 2.0, 75.0, 315.0);
        double diffX = desiredX - x;
        double diffY = desiredY - y;
        dx = (Math.abs(diffX) <= 6.0) ? 0.0 : Math.clamp(diffX * 0.04, -1.8, 1.8);
        dy = (Math.abs(diffY) <= 4.0) ? 0.0 : Math.clamp(diffY * 0.04, -1.4, 1.4);
        moving = true;
    }

    /**
     * Điều phối chiêu theo quy luật 2 Tư thế:
     * <ul>
     *     <li>Mốc HP 80%, 50%, 20% luôn ưu tiên bật Khiên Tam Lõi.</li>
     *     <li><b>Tư thế Cận Chiến</b>: Truy Đuổi Chém Hất Tung -> Thế Phản Đòn Parry -> Búa Choáng Diện Rộng.</li>
     *     <li><b>Tư thế Tầm Xa</b>: Mưa Thiên Thạch -> Vùng Bẻ Cong -> Dịch Chuyển Tứ Kim -> Trụ Hồi Máu.</li>
     * </ul>
     */
    protected void chooseNextSkill() {
        if (!shieldPhaseTriggered1 && hp <= maxHp * 0.80) {
            shieldPhaseTriggered1 = true;
            enterSkillState(SkillState.CAST_SHIELD_ANCHORS);
            return;
        }
        if (!shieldPhaseTriggered2 && hp <= maxHp * 0.50) {
            shieldPhaseTriggered2 = true;
            enterSkillState(SkillState.CAST_SHIELD_ANCHORS);
            return;
        }
        if (!shieldPhaseTriggered3 && hp <= maxHp * 0.20) {
            shieldPhaseTriggered3 = true;
            enterSkillState(SkillState.CAST_SHIELD_ANCHORS);
            return;
        }

        if (combatStance == CombatStance.MELEE_VANGUARD) {
            SkillState[] meleeSeq = {
                    SkillState.CHASE_CHRONO_CLEAVE,
                    SkillState.PARRY_STANCE,
                    SkillState.TEMPORAL_SHOCKWAVE_SLAM
            };
            SkillState next = meleeSeq[stanceStepIndex++];
            if (stanceStepIndex >= meleeSeq.length) {
                combatStance = CombatStance.RANGED_ARTILLERY;
                stanceStepIndex = 0;
                pendingStanceRecovery = true;
            }
            enterSkillState(next);
        } else {
            SkillState[] rangedSeq = {
                    SkillState.CAST_METEOR_BARRAGE,
                    SkillState.CAST_TIME_WARP,
                    SkillState.CAST_TELEPORT_SWEEP,
                    SkillState.CAST_SUMMON_PYLON
            };
            SkillState next = rangedSeq[stanceStepIndex++];
            if (next == SkillState.CAST_SUMMON_PYLON && activePylons.size() >= 2) {
                next = SkillState.CAST_METEOR_BARRAGE;
            }
            if (stanceStepIndex >= rangedSeq.length) {
                combatStance = CombatStance.MELEE_VANGUARD;
                stanceStepIndex = 0;
                pendingStanceRecovery = true;
            }
            enterSkillState(next);
        }
    }

    protected void enterSkillState(SkillState next) {
        skillState = next;
        stateTicks = 0;
        meleeWindupTicks = 0;
        meleeActiveTicks = 0;
        meleeHitApplied = false;
        slamWindupTicks = 0;
        slamActiveTicks = 0;
        slamHitApplied = false;
        parryWindowTicks = (next == SkillState.PARRY_STANCE) ? 50 : 0;
        parryCounterTriggered = false;
        evadeTicks = 0;
        activeSkillBanner = next.displayName;
        skillBannerTicks = 110;
    }

    protected void finishSkill() {
        skillState = SkillState.IDLE_DRIFT;
        stateTicks = 0;
        if (pendingStanceRecovery) {
            pendingStanceRecovery = false;
            recoveryMaxTicks = isOverdrive() ? 75 : 95;
            recoveryTicks = recoveryMaxTicks;
            globalSkillCooldown = 0;
            return;
        }
        int cd = isOverdrive() ? 46 : 72;
        if (activeBuff == ChronoBuff.TIME_ACCELERATION) {
            cd = Math.max(22, cd / 2);
        }
        globalSkillCooldown = cd;
    }

    /** Skill 1: Triệu hồi 3 Lõi Khiên quay quanh Boss cách đều 120°. */
    protected void castShieldAnchors() {
        castAnimTicks = 22;
        for (int i = 0; i < 3; i++) {
            double angle = i * (2.0 * Math.PI / 3.0);
            int ax = (int) Math.round(getCenterX() + Math.cos(angle) * 112 - 24);
            int ay = (int) Math.round(getCenterY() + Math.sin(angle) * 112 - 24);
            ChronoMinionNode anchor = new ChronoMinionNode(
                    gp, this, ChronoMinionNode.NodeKind.SHIELD_ANCHOR, ax, ay, angle
            );
            activeAnchors.add(anchor);
            gp.waveManager.spawnMinion(anchor);
        }
        hadActiveShieldLastTick = true;
        SoundEffect.play("boss_spawn");
        finishSkill();
    }

    /** Skill 2: Mưa Thiên Thạch 23:59 — 2 quả khóa mục tiêu, còn lại rải dày và vỡ ra mảnh đạn. */
    protected void castMeteorBarrage() {
        castAnimTicks = 22;
        int count = isOverdrive() ? 9 : 6;
        double[] target = getTargetCenter();
        for (int i = 0; i < count; i++) {
            double mx;
            double my;
            if (i == 0) {
                mx = target[0];
                my = target[1];
            } else if (i == 1) {
                mx = Math.clamp(target[0] + (rng.nextBoolean() ? 65 : -65), 220, 860);
                my = Math.clamp(target[1] + (rng.nextBoolean() ? 55 : -55), 110, 420);
            } else {
                mx = 220 + rng.nextInt(640);
                my = 115 + rng.nextInt(315);
            }
            activeEffects.add(new ChronoSkillEffect(
                    ChronoSkillEffect.Kind.METEOR_STRIKE, mx, my, 72, 5, 40 + i * 6, 14
            ).bindAssets(gp.assets));
        }
        SoundEffect.play("wave_start");
        finishSkill();
    }

    /** Skill 3: Vùng Bẻ Cong Thời Gian làm chậm, hút về tâm và bắn xoáy đạn. */
    protected void castTimeWarpField() {
        castAnimTicks = 22;
        double[] target = getTargetCenter();
        activeEffects.add(new ChronoSkillEffect(
                ChronoSkillEffect.Kind.TIME_WARP_ZONE, target[0], target[1], 98, 0, 0, 320
        ).bindAssets(gp.assets));
        if (isOverdrive()) {
            double secondX = Math.clamp(target[0] + (target[0] < 500 ? 170 : -170), 220, 820);
            activeEffects.add(new ChronoSkillEffect(
                    ChronoSkillEffect.Kind.TIME_WARP_ZONE, secondX, target[1], 98, 0, 0, 320
            ).bindAssets(gp.assets));
        }
        SoundEffect.play("boss_charge");
        finishSkill();
    }

    /** Skill 4: Dịch Chuyển -> Sóng 16 dao Beat-Drop -> Quét Song/Tứ Kim Đồng Hồ Laser. */
    protected void updateTeleportAndClockSweep() {
        dx = dy = 0;
        moving = true;

        if (stateTicks == 1) {
            int[][] spots = {{740, 100}, {740, 290}, {520, 195}};
            int[] chosen = spots[0];
            for (int[] s : spots) {
                if (Math.hypot(s[0] - x, s[1] - y) > 90) {
                    chosen = s;
                    if (rng.nextBoolean()) break;
                }
            }
            teleportTargetX = chosen[0];
            teleportTargetY = chosen[1];
            activeEffects.add(new ChronoSkillEffect(
                    ChronoSkillEffect.Kind.TELEPORT_RIFT,
                    teleportTargetX + solidArea.x + solidArea.width / 2.0,
                    teleportTargetY + solidArea.y + solidArea.height / 2.0,
                    60, 0, 35, 25
            ).bindAssets(gp.assets));
            SoundEffect.play("shoot_electric");
        }

        if (stateTicks <= 25) {
            teleportFadeAlpha = Math.max(0.0f, 1.0f - stateTicks / 25.0f);
            if (stateTicks == 25) {
                x = teleportTargetX;
                y = teleportTargetY;
            }
            return;
        }

        if (stateTicks <= 40) {
            teleportFadeAlpha = Math.min(1.0f, (stateTicks - 25) / 15.0f);
            if (stateTicks == 40) {
                // Sóng 16 dao Beat-Drop bung ra ngay lúc vừa dịch chuyển xong
                double cx = getCenterX();
                double cy = getCenterY();
                for (int i = 0; i < 16; i++) {
                    double ang = (Math.PI * 2.0 * i) / 16.0;
                    spawnClockDanmaku(cx, cy, ang, 4.0,
                            "projectile/danmaku_knife_purple", 3, true, 0.0, 0.0)
                            .setBeatDrop(18, 20, 5.8, 0.45);
                }

                double[] target = getTargetCenter();
                double aim = Math.atan2(target[1] - cy, target[0] - cx);
                if (isOverdrive() || activeBuff == ChronoBuff.TIME_ACCELERATION) {
                    sweepAngles = new double[]{
                            aim - 0.50, aim + 0.50,
                            aim + Math.PI / 2.0 - 0.35, aim + Math.PI / 2.0 + 0.35
                    };
                } else {
                    sweepAngles = new double[]{aim - 0.52, aim + 0.52};
                }
                sweepWarningTicks = isOverdrive() ? 32 : 40;
                sweepSpinDir = -sweepSpinDir;
            }
            return;
        }

        if (sweepWarningTicks > 0) {
            if (--sweepWarningTicks == 0) {
                sweepHitGate = false;
                sweepHitDefenses.clear();
                sweepActiveTicks = 55;
                SoundEffect.play("shoot_electric");
            }
            return;
        }

        if (sweepActiveTicks > 0) {
            sweepActiveTicks--;
            for (int i = 0; i < sweepAngles.length; i++) {
                double sign = (i % 2 == 0) ? 1.0 : -1.0;
                sweepAngles[i] += 0.025 * sweepSpinDir * sign;
            }

            double cx = getCenterX();
            double cy = getCenterY() + Math.sin(hoverTick * 0.07) * 5;
            double[] target = getTargetCenter();
            BattleMecha mecha = gp.controlledMecha();
            for (double ang : sweepAngles) {
                double ex = cx + Math.cos(ang) * 1200.0;
                double ey = cy + Math.sin(ang) * 1200.0;
                if (Line2D.ptSegDist(cx, cy, ex, ey, target[0], target[1]) <= 16.0) {
                    if (mecha != null) {
                        if (mecha.isDodgeActive()) {
                            mecha.onPerfectSkillDodge();
                        } else {
                            mecha.takeDamage(5);
                        }
                    } else if (gp.isInCourtyard() && gp.player.alive) {
                        if (gp.player.isDodgeActive()) {
                            gp.player.onPerfectSkillDodge();
                        } else {
                            gp.player.takeDamage(5);
                        }
                    }
                }
                for (Defense defense : gp.world.defenses()) {
                    if (!defense.alive || (defense instanceof BattleMecha m && m.isPiloted())
                            || sweepHitDefenses.contains(defense)) {
                        continue;
                    }
                    if (Line2D.ptSegDist(cx, cy, ex, ey, defense.getCenterX(), defense.getCenterY()) <= 22.0) {
                        defense.takeDamage(4);
                        sweepHitDefenses.add(defense);
                    }
                }
                if (canDamageGate() && !sweepHitGate && gp.gate != null && gp.gate.isAlive()
                        && gp.gate.getHitbox().intersectsLine(cx, cy, ex, ey)) {
                    gp.gate.takeDamage(WORKSHOP_GATE_DAMAGE);
                    sweepHitGate = true;
                }
            }
            if (sweepActiveTicks == 0) {
                finishSkill();
            }
            return;
        }

        finishSkill();
    }

    /** Skill 6: Truy đuổi mục tiêu -> Tụ lực chém cung 120° gây sát thương & hất tung ra sau. */
    protected void updateChaseChronoCleave() {
        double cx = getCenterX();
        double cy = getCenterY();
        double[] target = getTargetCenter();

        if (meleeWindupTicks == 0 && meleeActiveTicks == 0 && !meleeHitApplied) {
            double desiredX = Math.clamp(target[0] + 45.0, 210.0, 790.0);
            double desiredY = Math.clamp(target[1], 100.0, 325.0);
            double vx = desiredX - cx;
            double vy = desiredY - cy;
            double moveDist = Math.hypot(vx, vy);
            double targetDist = Math.hypot(target[0] - cx, target[1] - cy);

            if (targetDist <= 118.0 || stateTicks >= 75) {
                dx = 0;
                dy = 0;
                meleeAimAngle = Math.atan2(target[1] - cy, target[0] - cx);
                meleeWindupTicks = 30;
                SoundEffect.play("boss_charge");
                return;
            }

            double chaseFactor = (isOverdrive() ? 5.0 : 4.2) / Math.max(1.0, speed);
            dx = (vx / Math.max(1.0, moveDist)) * chaseFactor;
            dy = (vy / Math.max(1.0, moveDist)) * chaseFactor;
            moving = true;
            return;
        }

        dx = 0;
        dy = 0;
        moving = true;

        if (meleeWindupTicks > 0) {
            if (--meleeWindupTicks == 0) {
                meleeActiveTicks = 12;
                SoundEffect.play("boss_impact");
            }
            return;
        }

        if (meleeActiveTicks > 0) {
            if (!meleeHitApplied) {
                meleeHitApplied = true;
                double dist = Math.hypot(target[0] - cx, target[1] - cy);
                double angToTarget = Math.atan2(target[1] - cy, target[0] - cx);
                double delta = Math.abs(Math.atan2(Math.sin(angToTarget - meleeAimAngle),
                        Math.cos(angToTarget - meleeAimAngle)));
                if (dist <= CLEAVE_RANGE && delta <= Math.PI / 3.0) {
                    Entity targetEnt = getTargetEntity();
                    if (targetEnt != null && targetEnt != gp.gate) {
                        if (targetEnt.isDodgeActive()) {
                            targetEnt.onPerfectSkillDodge();
                        } else if (!targetEnt.isDodgeInvulnerable()) {
                            targetEnt.applyKnockup(32, Math.cos(meleeAimAngle) * 48.0,
                                    Math.sin(meleeAimAngle) * 48.0);
                            targetEnt.takeDamage(8);
                        }
                    }
                }
                for (Defense defense : gp.world.defenses()) {
                    if (!defense.alive || (defense instanceof BattleMecha m && m.isPiloted())) continue;
                    double dDist = Math.hypot(defense.getCenterX() - cx, defense.getCenterY() - cy);
                    double dAng = Math.atan2(defense.getCenterY() - cy, defense.getCenterX() - cx);
                    double dDelta = Math.abs(Math.atan2(Math.sin(dAng - meleeAimAngle),
                            Math.cos(dAng - meleeAimAngle)));
                    if (dDist <= CLEAVE_RANGE && dDelta <= Math.PI / 3.0) {
                        defense.takeDamage(5);
                    }
                }
                if (canDamageGate() && gp.gate != null && gp.gate.isAlive()
                        && distanceToRect(cx, cy, gp.gate.getHitbox()) <= CLEAVE_RANGE) {
                    gp.gate.takeDamage(WORKSHOP_GATE_DAMAGE);
                }
            }
            meleeActiveTicks--;
            return;
        }

        if (stateTicks >= 135 || meleeHitApplied) {
            if (meleeHitApplied && meleeActiveTicks == 0) {
                if (meleeWindupTicks == 0 && ++meleeRecoveryTicks < 18) {
                    return;
                }
            }
            meleeRecoveryTicks = 0;
            finishSkill();
        }
    }

    private int meleeRecoveryTicks = 0;
    private int slamRecoveryTicks = 0;

    /** Skill 7: Áp sát -> Tụ lực Búa Thời Gian -> Giáng xuống làm choáng diện rộng + bắn vòng sao. */
    protected void updateTemporalShockwaveSlam() {
        double cx = getCenterX();
        double cy = getCenterY();
        double[] target = getTargetCenter();

        if (stateTicks <= 24 && slamWindupTicks == 0 && slamActiveTicks == 0 && !slamHitApplied) {
            double destX = Math.clamp(target[0] + 65.0, 230.0, 780.0);
            double destY = Math.clamp(target[1], 110.0, 330.0);
            double vx = destX - cx;
            double vy = destY - cy;
            double dist = Math.hypot(vx, vy);
            if (dist > 8.0) {
                double leapFactor = 5.2 / Math.max(1.0, speed);
                dx = (vx / dist) * leapFactor;
                dy = (vy / dist) * leapFactor;
            } else {
                dx = dy = 0;
            }
            moving = true;
            if (stateTicks == 24) {
                dx = dy = 0;
                slamWindupTicks = 34;
                SoundEffect.play("boss_charge");
            }
            return;
        }

        dx = dy = 0;
        moving = true;

        if (slamWindupTicks > 0) {
            if (--slamWindupTicks == 0) {
                slamActiveTicks = 14;
                SoundEffect.play("boss_impact");
            }
            return;
        }

        if (slamActiveTicks > 0) {
            if (!slamHitApplied) {
                slamHitApplied = true;
                double dist = Math.hypot(target[0] - cx, target[1] - cy);
                if (dist <= SLAM_RADIUS) {
                    Entity targetEnt = getTargetEntity();
                    if (targetEnt != null && targetEnt != gp.gate) {
                        if (targetEnt.isDodgeActive()) {
                            targetEnt.onPerfectSkillDodge();
                        } else if (!targetEnt.isDodgeInvulnerable()) {
                            targetEnt.applyStun(55);
                            targetEnt.takeDamage(6);
                        }
                    }
                }
                for (Defense defense : gp.world.defenses()) {
                    if (!defense.alive || (defense instanceof BattleMecha m && m.isPiloted())) continue;
                    if (Math.hypot(defense.getCenterX() - cx, defense.getCenterY() - cy) <= SLAM_RADIUS) {
                        defense.takeDamage(4);
                    }
                }
                if (canDamageGate() && gp.gate != null && gp.gate.isAlive()
                        && distanceToRect(cx, cy, gp.gate.getHitbox()) <= SLAM_RADIUS) {
                    gp.gate.takeDamage(WORKSHOP_GATE_DAMAGE);
                }
                for (int i = 0; i < 8; i++) {
                    double ang = (Math.PI * 2.0 * i) / 8.0;
                    spawnClockDanmaku(cx, cy, ang, 3.2,
                            "projectile/danmaku_star_gold", 2, false, 0.01, 0.0);
                }
            }
            slamActiveTicks--;
            return;
        }

        if (slamHitApplied && ++slamRecoveryTicks < 18) {
            return;
        }
        slamRecoveryTicks = 0;
        finishSkill();
    }

    /** Phản xạ né đạn mạnh / pháo xuyên của người chơi bằng Bước Nhảy Thời Không. */
    protected boolean tryReactiveEvade() {
        if (staggerVulnerableTicks > 0 || hasActiveShield() || evadeCooldown > 0) {
            return false;
        }
        double cx = getCenterX();
        double cy = getCenterY();
        for (Projectile p : gp.world.projectiles()) {
            if (!p.alive || p.getTeam() != Projectile.Team.PLAYER_SIDE) continue;
            boolean dangerous = p.attackPower >= 4 || p.speed >= 7
                    || (p instanceof DanmakuProjectile dp && dp.isPiercing());
            if (!dangerous) continue;
            double dist = Math.hypot(cx - p.getCenterX(), cy - p.getCenterY());
            if (dist <= 145.0) {
                double dot = (cx - p.getCenterX()) * p.dx + (cy - p.getCenterY()) * p.dy;
                if (dot > 0.0) {
                    evadeGhostX = x;
                    evadeGhostY = y;
                    evadeDirY = (y > 205) ? -1.0 : 1.0;
                    evadeTicks = 16;
                    evadeCooldown = isOverdrive() ? 150 : 210;
                    evadeFeedbackTicks = 26;
                    skillState = SkillState.EVADE_SIDESTEP;
                    stateTicks = 0;
                    SoundEffect.play("dash");
                    return true;
                }
            }
        }
        return false;
    }

    protected void updateEvadeSidestep() {
        dx = 0;
        dy = evadeDirY * (6.2 / Math.max(1.0, speed));
        moving = true;
        if (--evadeTicks <= 0) {
            evadeTicks = 0;
            dx = 0;
            dy = 0;
            skillState = SkillState.IDLE_DRIFT;
            stateTicks = 0;
            globalSkillCooldown = Math.min(globalSkillCooldown, 28);
        }
    }

    /** Skill 8: Thế Phản Đòn Parry — bắn trúng Boss lúc này sẽ bị phản chùm dao; ngừng bắn để Boss hở sườn. */
    protected void updateParryStance() {
        dx = 0;
        dy = 0;
        moving = true;
        if (parryWindowTicks == 50) {
            SoundEffect.play("shield");
        }
        if (--parryWindowTicks <= 0) {
            if (!parryCounterTriggered) {
                staggerVulnerableTicks = 40;
                activeSkillBanner = "PHẢN ĐÒN HỤT · HỞ SƯỜN (+35% DMG)!";
                skillBannerTicks = 75;
            }
            finishSkill();
        }
    }

    protected void triggerParryCounter() {
        if (parryCounterTriggered) {
            return;
        }
        parryCounterTriggered = true;
        parryWindowTicks = 0;
        parryFeedbackTicks = 32;
        activeSkillBanner = "PHẢN ĐÒN THÀNH CÔNG!";
        skillBannerTicks = 75;

        double cx = getCenterX();
        double cy = getCenterY();
        double[] target = getTargetCenter();
        double aim = Math.atan2(target[1] - cy, target[0] - cx);
        for (int i = 0; i < 5; i++) {
            double ang = aim + (i - 2.0) * 0.13;
            spawnClockDanmaku(cx, cy, ang, 6.2,
                    "projectile/danmaku_knife_purple", 3, true, 0.0, 0.0);
        }
        activateBuff(ChronoBuff.TIME_ACCELERATION, 140);
        SoundEffect.play("shoot_electric");
        finishSkill();
    }

    /** Trả về Entity mục tiêu hiện tại để gây sát thương & khống chế (không bao giờ nhắm Cổng Parabol). */
    protected Entity getTargetEntity() {
        BattleMecha mecha = gp.controlledMecha();
        if (mecha != null) {
            return mecha;
        }
        if (gp.isInCourtyard() && gp.player != null && gp.player.alive) {
            return gp.player;
        }
        return null;
    }

    /** Skill 5: Dựng Trụ Đồng Hồ Hồi Máu trên sân & gọi Hồn Ma Deadline + Điểm F hộ vệ. */
    protected void castSummonPylon() {
        castAnimTicks = 22;
        if (activePylons.size() < 2) {
            int px = 560 + rng.nextInt(160);
            int py = 170 + rng.nextInt(180);
            ChronoMinionNode pylon = new ChronoMinionNode(
                    gp, this, ChronoMinionNode.NodeKind.HEALING_PYLON, px, py, 0.0
            );
            activePylons.add(pylon);
            gp.waveManager.spawnMinion(pylon);
        }
        gp.waveManager.spawnMinion(new DeadlineGhost(gp, Math.max(240, x - 36), Math.max(120, y)));
        gp.waveManager.spawnMinion(new DeadlineGhost(gp, Math.max(240, x - 36), Math.min(420, y + 96)));
        if (isOverdrive()) {
            gp.waveManager.spawnMinion(new PointFMonster(gp, Math.max(260, x - 56), Math.clamp(y + 42, 130, 400)));
        }
        SoundEffect.play("boss_spawn");
        finishSkill();
    }

    /** Tiện ích tìm tọa độ tâm mục tiêu hiện tại: ưu tiên BattleMecha đang lái -> Player -> Cổng Parabol. */
    protected double[] getTargetCenter() {
        for (var defense : gp.world.defenses()) {
            if (defense instanceof BattleMecha mecha && mecha.isPiloted()) {
                return new double[]{mecha.getCenterX(), mecha.getCenterY()};
            }
        }
        if (gp.isInCourtyard() && gp.player != null && gp.player.alive) {
            return new double[]{gp.player.getCenterX(), gp.player.getCenterY()};
        }
        return new double[]{gp.gate.getCenterX(), gp.gate.getCenterY()};
    }

    @Override
    public void draw(Graphics2D g2) {
        if (!alive) return;

        // 1. Vẽ các hiệu ứng kỹ năng trên mặt sân (Vùng chậm, Khe nứt, Thiên thạch)
        for (ChronoSkillEffect effect : activeEffects) {
            effect.draw(g2);
        }

        double cx = getCenterX();
        double cy = getCenterY();
        int floatOffset = (int) Math.round(Math.sin(hoverTick * 0.07) * 5);
        double drawCy = cy + floatOffset;

        Graphics2D g = (Graphics2D) g2.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (teleportFadeAlpha < 0.99f) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.clamp(teleportFadeAlpha, 0f, 1f)));
        }

        // 2. Vẽ vầng hào quang đồng hồ khổng lồ xoay sau lưng Boss + 2 kim giờ/phút
        BufferedImage haloImg = gp.assets.getImage("monster/chronos_clock_halo");
        Graphics2D haloG = (Graphics2D) g.create();
        haloG.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                (isOverdrive() ? 0.72f : 0.52f) * Math.clamp(teleportFadeAlpha, 0f, 1f)));
        haloG.rotate(haloAngle, cx, drawCy);
        int haloSize = 216;
        haloG.drawImage(haloImg, (int) Math.round(cx - haloSize / 2.0),
                (int) Math.round(drawCy - haloSize / 2.0), haloSize, haloSize, null);
        haloG.dispose();

        drawClockHands(g, cx, drawCy);

        // 3. Vẽ tia Song/Tứ Kim Quét Sân & vùng cảnh báo Chém/Choáng cận chiến
        drawClockSweepLasers(g2, cx, drawCy);
        drawMeleeAndSlamTelegraphs(g2, cx, drawCy);
        drawEvadeAndParryEffects(g2, cx, drawCy, floatOffset);

        // 4. Vẽ hào quang Self-Buff nếu Siêu Boss đang tự cường hóa
        if (activeBuff != ChronoBuff.NONE) {
            Color bc = activeBuff.color;
            int pulse = (int) Math.round(Math.sin(hoverTick * 0.18) * 7);
            int auraR = 92 + pulse;
            g.setColor(new Color(bc.getRed(), bc.getGreen(), bc.getBlue(), 40));
            g.fillOval((int) Math.round(cx - auraR), (int) Math.round(drawCy - auraR), auraR * 2, auraR * 2);
            g.setColor(new Color(bc.getRed(), bc.getGreen(), bc.getBlue(), 210));
            g.setStroke(new BasicStroke(3.2f));
            g.drawOval((int) Math.round(cx - auraR), (int) Math.round(drawCy - auraR), auraR * 2, auraR * 2);
        }

        // 5. Tính toán animation di chuyển / tung chiêu động cho Siêu Boss
        double bodyOffX = 0.0;
        double bodyOffY = 0.0;
        double bodyTilt = visualTilt;
        double scaleX = 1.0;
        double scaleY = 1.0;

        if (skillState == SkillState.CHASE_CHRONO_CLEAVE) {
            if (meleeWindupTicks > 0) {
                double windProg = 1.0 - (meleeWindupTicks / 30.0);
                bodyOffX = -Math.cos(meleeAimAngle) * (12.0 * windProg);
                bodyOffY = -Math.sin(meleeAimAngle) * (12.0 * windProg);
                bodyTilt = -0.18 * windProg;
            } else if (meleeActiveTicks > 0) {
                double lunge = meleeActiveTicks / 12.0;
                bodyOffX = Math.cos(meleeAimAngle) * (24.0 * lunge);
                bodyOffY = Math.sin(meleeAimAngle) * (24.0 * lunge);
                bodyTilt = 0.16 * lunge;
                scaleX = 1.14;
                scaleY = 0.92;
            }
        } else if (skillState == SkillState.TEMPORAL_SHOCKWAVE_SLAM) {
            if (stateTicks <= 24 && slamWindupTicks == 0 && slamActiveTicks == 0) {
                double leapProg = Math.clamp(stateTicks / 24.0, 0.0, 1.0);
                bodyOffY = -Math.sin(Math.PI * leapProg) * 42.0;
                scaleX = 0.94;
                scaleY = 1.08;
            } else if (slamWindupTicks > 0) {
                bodyOffY = -34.0;
                bodyOffX = (hoverTick % 2 == 0) ? -2.0 : 2.0;
                scaleX = 1.10;
                scaleY = 0.88;
            } else if (slamActiveTicks > 0) {
                bodyOffY = 6.0;
                scaleX = 1.18;
                scaleY = 0.84;
            }
        } else if (castAnimTicks > 0) {
            double cProg = 1.0 - (castAnimTicks / 22.0);
            bodyOffY = -Math.sin(Math.PI * Math.clamp(cProg, 0.0, 1.0)) * 10.0;
            scaleX = 1.04;
            scaleY = 0.97;
        } else if (isParrying()) {
            scaleX = 0.96;
            scaleY = 1.05;
        } else if (staggerVulnerableTicks > 0) {
            bodyOffX = (hoverTick % 4 < 2) ? -3.0 : 3.0;
            bodyTilt = 0.15;
            scaleY = 0.93;
        }

        BufferedImage bossImg = gp.assets.getImage(resolveSpriteKey());

        // 5a. Dư ảnh chuyển động khi lướt / truy đuổi / nhảy búa
        if (motionTrailCount > 0 && teleportFadeAlpha >= 0.85f) {
            Graphics2D tg = (Graphics2D) g2.create();
            for (int i = 0; i < motionTrailCount; i++) {
                float alpha = Math.max(0.06f, 0.30f - i * 0.05f);
                tg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
                drawSpriteOriented(tg, bossImg, (int) Math.round(motionTrail[i][0]),
                        (int) Math.round(motionTrail[i][1] + floatOffset), drawSize);
            }
            tg.dispose();
        }

        // 5b. Sóng năng lượng khi Boss tung chiêu tầm xa
        if (castAnimTicks > 0) {
            Graphics2D cg = (Graphics2D) g2.create();
            cg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double rProg = 1.0 - (castAnimTicks / 22.0);
            int ringR = (int) Math.round(52 + rProg * 64);
            cg.setColor(new Color(245, 200, 86, Math.clamp(castAnimTicks * 10, 10, 210)));
            cg.setStroke(new BasicStroke(2.8f));
            cg.drawOval((int) Math.round(cx - ringR), (int) Math.round(drawCy + bodyOffY - ringR), ringR * 2, ringR * 2);
            cg.dispose();
        }

        // 5c. Vẽ thân Siêu Boss với biến đổi nghiêng, lật hướng di chuyển, chém lướt & giáng búa
        Graphics2D bodyG = (Graphics2D) g.create();
        bodyG.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, damageFlashAlpha()));
        bodyG.translate(cx + bodyOffX, drawCy + bodyOffY);
        bodyG.rotate(bodyTilt);
        bodyG.scale(facingRight ? -scaleX : scaleX, scaleY);
        bodyG.drawImage(bossImg, (int) Math.round(x - cx), (int) Math.round(y - cy), drawSize, drawSize, null);
        bodyG.dispose();

        // 6. Vẽ Khiên Thời Không nếu vẫn còn Lõi Khiên sống
        if (hasActiveShield()) {
            BufferedImage shieldImg = gp.assets.getImage("monster/chronos_shield");
            float shieldAlpha = shieldFlashTicks > 0 ? 0.95f : 0.65f;
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, shieldAlpha));
            int shieldSize = 192;
            g.drawImage(shieldImg, (int) Math.round(cx + bodyOffX - shieldSize / 2.0),
                    (int) Math.round(drawCy + bodyOffY - shieldSize / 2.0), shieldSize, shieldSize, null);
        }

        g.dispose();
    }

    private void drawClockHands(Graphics2D g, double cx, double cy) {
        Graphics2D hands = (Graphics2D) g.create();
        hands.setColor(new Color(245, 200, 86, 170));
        hands.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        hands.drawLine((int) Math.round(cx), (int) Math.round(cy),
                (int) Math.round(cx + Math.cos(hourHandAngle) * 58),
                (int) Math.round(cy + Math.sin(hourHandAngle) * 58));

        hands.setColor(isOverdrive() ? new Color(255, 85, 115, 210) : new Color(76, 240, 255, 200));
        hands.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        hands.drawLine((int) Math.round(cx), (int) Math.round(cy),
                (int) Math.round(cx + Math.cos(minuteHandAngle) * 86),
                (int) Math.round(cy + Math.sin(minuteHandAngle) * 86));
        hands.dispose();
    }

    private void drawClockSweepLasers(Graphics2D g2, double cx, double cy) {
        if ((sweepWarningTicks <= 0 && sweepActiveTicks <= 0) || sweepAngles.length == 0) return;
        Graphics2D lg = (Graphics2D) g2.create();
        lg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        for (double ang : sweepAngles) {
            int ex = (int) Math.round(cx + Math.cos(ang) * 1200);
            int ey = (int) Math.round(cy + Math.sin(ang) * 1200);
            if (sweepWarningTicks > 0) {
                lg.setColor(new Color(245, 200, 86, 180));
                lg.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                        10f, new float[]{10f, 6f}, 0f));
                lg.drawLine((int) Math.round(cx), (int) Math.round(cy), ex, ey);
            } else {
                lg.setColor(new Color(142, 58, 232, 165));
                lg.setStroke(new BasicStroke(24f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                lg.drawLine((int) Math.round(cx), (int) Math.round(cy), ex, ey);
                lg.setColor(new Color(255, 240, 180));
                lg.setStroke(new BasicStroke(8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                lg.drawLine((int) Math.round(cx), (int) Math.round(cy), ex, ey);
            }
        }
        lg.dispose();
    }

    private void drawMeleeAndSlamTelegraphs(Graphics2D g2, double cx, double cy) {
        if (meleeWindupTicks > 0 || meleeActiveTicks > 0) {
            Graphics2D mg = (Graphics2D) g2.create();
            mg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double startDeg = -Math.toDegrees(meleeAimAngle) - 60.0;
            Arc2D sector = new Arc2D.Double(cx - CLEAVE_RANGE, cy - CLEAVE_RANGE,
                    CLEAVE_RANGE * 2.0, CLEAVE_RANGE * 2.0, startDeg, 120.0, Arc2D.PIE);
            if (meleeWindupTicks > 0) {
                double prog = 1.0 - (meleeWindupTicks / 30.0);
                mg.setColor(new Color(230, 46, 77, 55));
                mg.fill(sector);
                double innerR = CLEAVE_RANGE * Math.clamp(prog, 0.0, 1.0);
                mg.setColor(new Color(245, 200, 86, 110));
                mg.fill(new Arc2D.Double(cx - innerR, cy - innerR,
                        innerR * 2.0, innerR * 2.0, startDeg, 120.0, Arc2D.PIE));
                mg.setColor(new Color(255, 110, 130, 210));
                mg.setStroke(new BasicStroke(2.2f));
                mg.draw(sector);
            } else {
                int alpha = Math.clamp(meleeActiveTicks * 18, 30, 220);
                mg.setColor(new Color(255, 210, 90, alpha));
                mg.fill(sector);
                // Vệt kiếm cong rực sáng khi chém
                mg.setColor(new Color(255, 245, 200, alpha));
                mg.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                double slashR = CLEAVE_RANGE - 8.0;
                mg.draw(new Arc2D.Double(cx - slashR, cy - slashR,
                        slashR * 2.0, slashR * 2.0, startDeg, 120.0, Arc2D.OPEN));
            }
            mg.dispose();
        }

        if (slamWindupTicks > 0 || slamActiveTicks > 0) {
            Graphics2D sg = (Graphics2D) g2.create();
            sg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int ix = (int) Math.round(cx);
            int iy = (int) Math.round(cy);
            int r = (int) Math.round(SLAM_RADIUS);
            if (slamWindupTicks > 0) {
                double prog = 1.0 - (slamWindupTicks / 34.0);
                sg.setColor(new Color(165, 82, 245, 48));
                sg.fillOval(ix - r, iy - r, r * 2, r * 2);
                int innerR = (int) Math.round(r * Math.clamp(prog, 0.0, 1.0));
                sg.setColor(new Color(245, 200, 86, 95));
                sg.fillOval(ix - innerR, iy - innerR, innerR * 2, innerR * 2);
                sg.setColor(new Color(245, 200, 86, 210));
                sg.setStroke(new BasicStroke(2.5f));
                sg.drawOval(ix - r, iy - r, r * 2, r * 2);
            } else {
                int alpha = Math.clamp(slamActiveTicks * 16, 30, 220);
                int burstR = r + (14 - slamActiveTicks) * 2;
                sg.setColor(new Color(165, 82, 245, alpha / 2));
                sg.fillOval(ix - burstR, iy - burstR, burstR * 2, burstR * 2);
                sg.setColor(new Color(245, 200, 86, alpha));
                sg.setStroke(new BasicStroke(3.2f));
                sg.drawOval(ix - burstR, iy - burstR, burstR * 2, burstR * 2);
            }
            sg.dispose();
        }
    }

    private void drawEvadeAndParryEffects(Graphics2D g2, double cx, double cy, int floatOffset) {
        if (isEvading()) {
            Graphics2D eg = (Graphics2D) g2.create();
            eg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
            BufferedImage ghost = gp.assets.getImage(resolveSpriteKey());
            drawSpriteOriented(eg, ghost, (int) Math.round(evadeGhostX), (int) Math.round(evadeGhostY + floatOffset),
                    drawSize);
            eg.dispose();
        }
        if (evadeFeedbackTicks > 0) {
            Graphics2D ef = (Graphics2D) g2.create();
            ui.UIFont.enableTextAntialiasing(ef);
            ef.setFont(ui.UIFont.bold(13));
            ef.setColor(new Color(76, 240, 255, Math.min(255, evadeFeedbackTicks * 12)));
            ef.drawString("EVADE!", (int) Math.round(cx) - 24, y + 6);
            ef.dispose();
        }
        if (isParrying()) {
            Graphics2D pg = (Graphics2D) g2.create();
            pg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            ui.UIFont.enableTextAntialiasing(pg);
            int pr = 86 + (int) Math.round(Math.sin(hoverTick * 0.35) * 4);
            pg.setColor(new Color(255, 225, 110, 55));
            pg.fillOval((int) Math.round(cx - pr), (int) Math.round(cy - pr), pr * 2, pr * 2);
            pg.setColor(new Color(255, 240, 175, 235));
            pg.setStroke(new BasicStroke(4f));
            pg.drawOval((int) Math.round(cx - pr), (int) Math.round(cy - pr), pr * 2, pr * 2);
            pg.setFont(ui.UIFont.bold(12));
            pg.setColor(new Color(255, 236, 130));
            pg.drawString("PARRY! NGƯNG BẮN", (int) Math.round(cx) - 64, y);
            pg.dispose();
        }
        if (parryFeedbackTicks > 0) {
            Graphics2D pf = (Graphics2D) g2.create();
            ui.UIFont.enableTextAntialiasing(pf);
            pf.setFont(ui.UIFont.bold(15));
            pf.setColor(new Color(255, 92, 115, Math.min(255, parryFeedbackTicks * 10)));
            pf.drawString("PARRIED!", (int) Math.round(cx) - 32, y - 4);
            pf.dispose();
        }
        if (staggerVulnerableTicks > 0) {
            Graphics2D sf = (Graphics2D) g2.create();
            ui.UIFont.enableTextAntialiasing(sf);
            sf.setFont(ui.UIFont.bold(12));
            sf.setColor(new Color(120, 245, 255));
            sf.drawString("STAGGER +35% DMG", (int) Math.round(cx) - 58, y + 6);
            sf.dispose();
        }
    }

    /**
     * Vẽ thanh máu Raid Boss + trạng thái Khiên Tam Lõi & banner tên kỹ năng ở đầu màn hình.
     * Gọi hàm này trong {@code GamePanel.paintComponent} tương tự {@code TouhouBoss.drawBossHud}.
     */
    public void drawSuperBossHud(Graphics2D g2) {
        if (!alive) return;
        Graphics2D hud = (Graphics2D) g2.create();
        hud.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int barW = 580;
        int barX = (Viewport.WIDTH - barW) / 2;
        int barY = 54;
        double ratio = Math.clamp((double) hp / maxHp, 0.0, 1.0);
        Color frameBg = new Color(0x17272A);
        Color ink = new Color(0x101D20);

        Color barColor = hasActiveShield()
                ? new Color(76, 240, 255)
                : (isOverdrive() ? new Color(230, 46, 77) : new Color(165, 82, 245));
        ui.GameMenu.pixelBox(hud, barX - 6, barY - 5, barW + 12, 20, barColor, frameBg);
        hud.setColor(ink);
        hud.fillRect(barX - 1, barY - 1, barW + 2, 12);
        hud.setColor(new Color(44, 28, 54));
        hud.fillRect(barX, barY, barW, 10);
        int fillW = (int) Math.round(barW * ratio);
        if (fillW > 0) {
            hud.setColor(barColor);
            hud.fillRect(barX, barY, fillW, 10);
            hud.setColor(new Color(255, 255, 255, 70));
            hud.fillRect(barX, barY, fillW, 2);
        }

        // Vạch chia các mốc Khiên (80%, 50% thức tỉnh, 20%)
        hud.setColor(new Color(249, 201, 118));
        for (double mark : new double[]{0.20, 0.50, 0.80}) {
            int mx = barX + (int) Math.round(barW * mark);
            hud.fillRect(mx - 1, barY, 2, 10);
        }

        String status = hasActiveShield()
                ? "KHIÊN BẤT TỬ (Phá " + getAliveAnchorCount() + " Lõi Khiên!)"
                : combatStance.label + (isOverdrive() ? " · THỨC TỈNH 23:59" : "");
        String title = "CHÚA TỂ 23:59  •  " + status + "  (" + hp + "/" + maxHp + ")";
        hud.setColor(ink);
        ui.UIFont.draw(hud, title, barX + 1, barY + 29, Font.BOLD, 13);
        hud.setColor(hasActiveShield() ? new Color(115, 245, 255) : combatStance.color);
        ui.UIFont.draw(hud, title, barX, barY + 28, Font.BOLD, 13);

        int badgeY = barY + 36;
        if (activeBuff != ChronoBuff.NONE) {
            int bw = ui.UIFont.stringWidth(hud, activeBuff.label, Font.BOLD, 11) + 22;
            int bx = (Viewport.WIDTH - bw) / 2;
            ui.GameMenu.pixelBox(hud, bx, badgeY, bw, 20, activeBuff.color, frameBg);
            hud.setColor(activeBuff.color);
            ui.UIFont.draw(hud, activeBuff.label, bx + 11, badgeY + 13, Font.BOLD, 11);
            double buffRatio = Math.clamp((double) buffTicks / Math.max(1, buffMaxTicks), 0.0, 1.0);
            hud.fillRect(bx + 6, badgeY + 16, (int) Math.round((bw - 12) * buffRatio), 2);
            badgeY += 24;
        }
        if (recoveryTicks > 0) {
            String recText = "HỒI NHỊP ĐỒNG HỒ • SƠ HỞ (+15% DMG)";
            int rw = ui.UIFont.stringWidth(hud, recText, Font.BOLD, 11) + 22;
            int rx = (Viewport.WIDTH - rw) / 2;
            Color recColor = new Color(92, 245, 215);
            ui.GameMenu.pixelBox(hud, rx, badgeY, rw, 20, recColor, frameBg);
            hud.setColor(recColor);
            ui.UIFont.draw(hud, recText, rx + 11, badgeY + 13, Font.BOLD, 11);
            double recRatio = Math.clamp((double) recoveryTicks / Math.max(1, recoveryMaxTicks), 0.0, 1.0);
            hud.fillRect(rx + 6, badgeY + 16, (int) Math.round((rw - 12) * recRatio), 2);
        }

        if (skillBannerTicks > 0 && activeSkillBanner != null) {
            float alpha = Math.min(1.0f, skillBannerTicks / 25.0f);
            hud.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            int bw = ui.UIFont.stringWidth(hud, activeSkillBanner, Font.BOLD, 17) + 40;
            int bx = (Viewport.WIDTH - bw) / 2;
            int by = 104;
            Color gold = new Color(249, 201, 118);
            ui.GameMenu.pixelBox(hud, bx, by, bw, 32, gold, frameBg);
            hud.setColor(gold);
            hud.fillRect(bx + 8, by + 8, 3, 16);
            hud.fillRect(bx + bw - 11, by + 8, 3, 16);
            ui.UIFont.draw(hud, activeSkillBanner, bx + 20, by + 22, Font.BOLD, 17);
        }
        hud.dispose();
    }
}
