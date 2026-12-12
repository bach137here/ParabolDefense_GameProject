package entity.monster;


import view.Viewport;
import entity.DanmakuProjectile;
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
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;

/**
 * <b>Boss Touhou đa Phase ({@code TouhouBoss})</b> — kích thước 144x144.
 *
 * <p>Hỗ trợ xuất hiện ở cả <b>Wave 5</b> (3 Phase) và <b>Wave 10</b> (4 Phase tối thượng):
 * <ul>
 *     <li><b>Phase 1</b>: Vòng xoáy đạn đỏ/xanh ngược chiều + chùm dao tím nhắm người chơi.</li>
 *     <li><b>Phase 2</b>: Đạn hoa nở xen kẽ nhanh/chậm + Laser cảnh báo quét ngang.</li>
 *     <li><b>Phase 3</b>: 4 Familiar âm-dương quay quanh Boss bắn đạn sao vàng quỹ đạo cong.</li>
 *     <li><b>Phase 4 (chỉ Wave 10)</b>: Spell Card tối thượng kết hợp vòng hoa đạn, sao cong và tia chéo.</li>
 * </ul>
 *
 * <p>Mọi asset (3 bộ sprite phase x 2 frame, vòng ma pháp xoay, 4 familiar, 4 loại đạn danmaku)
 * và thanh máu Touhou trên đỉnh màn hình ({@link #drawBossHud(Graphics2D)}) đã được vẽ sẵn.
 */
public class TouhouBoss extends Monster {

    public enum Phase {
        PHASE_1(1, "Từ Phù: Mưa Mảnh Thép", new Color(85, 210, 255)),
        PHASE_2(2, "Cực Phù: Lốc Xoáy Từ Trường", new Color(255, 78, 125)),
        PHASE_3(3, "Hợp Kim Phù: Phán Quyết Thiên Thạch", new Color(255, 212, 85)),
        PHASE_4_FINAL(4, "Tuyệt Kỹ: Bá Vương Từ Trường", new Color(205, 110, 255));

        public final int spritePhaseIndex;
        public final String spellCardName;
        public final Color accentColor;

        Phase(int spritePhaseIndex, String spellCardName, Color accentColor) {
            this.spritePhaseIndex = spritePhaseIndex;
            this.spellCardName = spellCardName;
            this.accentColor = accentColor;
        }
    }

    /** Cơ chế tự Buff luân phiên của Ferro-Sovereign: Kết Giới Từ Trường, Quá Tải Cực Tính, Tái Tạo Hợp Kim. */
    public enum SpellBuff {
        NONE("", new Color(255, 255, 255)),
        IRON_BARRIER("KẾT GIỚI TỪ TRƯỜNG (-62% DMG)", new Color(90, 235, 255)),
        OVERCLOCK_TEMPO("QUÁ TẢI CỰC TÍNH (+TỐC ĐẠN)", new Color(255, 85, 135)),
        SOUL_REGEN("TÁI TẠO HỢP KIM (+HP)", new Color(90, 245, 160));

        public final String label;
        public final Color color;

        SpellBuff(String label, Color color) {
            this.label = label;
            this.color = color;
        }
    }

    /** Trạng thái hoạt ảnh: đứng lơ lửng, lướt trên không, triệu hồi kim loại hoặc khai hỏa Railgun. */
    public enum AnimState {
        IDLE, FLY, CAST, LASER
    }

    private static final class PendingMetalShard {
        final double x, y;
        final double targetAngle;
        int delayTicks;
        final int maxDelay;
        final double speed;

        PendingMetalShard(double x, double y, double targetAngle, int delayTicks, double speed) {
            this.x = x;
            this.y = y;
            this.targetAngle = targetAngle;
            this.delayTicks = Math.max(1, delayTicks);
            this.maxDelay = this.delayTicks;
            this.speed = speed;
        }
    }

    private static final class IronMeteorStrike {
        final double x, y;
        final double radius;
        int warnTicks;
        final int maxWarn;
        int explodeTicks;
        boolean impacted;

        IronMeteorStrike(double x, double y, double radius, int warnTicks) {
            this.x = x;
            this.y = y;
            this.radius = radius;
            this.warnTicks = Math.max(1, warnTicks);
            this.maxWarn = this.warnTicks;
        }
    }

    protected static final int DRAW_SIZE = 168;
    protected static final int ARENA_HOVER_X = 760;
    protected static final int TRANSITION_DURATION = 60;
    protected static final int FAMILIAR_COUNT = 4;
    private static final int WORKSHOP_GATE_DAMAGE = 2;

    private boolean laserHitGate = false;
    private final Set<Defense> laserHitDefenses = new HashSet<>();

    protected final boolean finalWave;
    protected final int maxPhaseCount;

    protected Phase currentPhase = Phase.PHASE_1;
    protected int phaseTransitionTicks = 0;
    protected int spellBannerTicks = 120;

    protected SpellBuff activeBuff = SpellBuff.NONE;
    protected int buffTicks = 0;
    protected int buffMaxTicks = 1;
    protected int buffCooldown = 180;
    private int buffCycleIndex = 0;
    private int regenAccumulator = 0;

    protected int hoverTick = 0;
    protected int patternTimer = 0;
    protected double spiralAngle = 0.0;
    protected double magicCircleAngle = 0.0;
    protected double familiarOrbitAngle = 0.0;

    // Trạng thái tia Laser cảnh báo (telegraphed) & nhịp điệu
    protected int laserWarningTicks = 0;
    protected int laserActiveTicks = 0;
    protected double[] multiLaserAngles = new double[0];
    protected double laserSpinSpeed = 0.0;
    protected double beatPulse = 0.0;
    private double visualTilt = 0.0;
    private int castAnimTicks = 0;
    private int laserRecoilTicks = 0;
    private final double[][] motionTrail = new double[4][2];
    private int motionTrailCount = 0;
    private AnimState animState = AnimState.IDLE;
    private int animTick = 0;
    private boolean facingRight = false;

    // Kỹ năng điều khiển kim loại (Ferrokinesis) lấy cảm hứng từ Magneto
    private final java.util.List<PendingMetalShard> pendingShards = new java.util.ArrayList<>();
    private final java.util.List<IronMeteorStrike> ironMeteors = new java.util.ArrayList<>();
    private int polarityWarningTicks = 0;
    private int polarityActiveTicks = 0;
    private boolean polarityPull = true;
    private int polarityCooldown = 60;
    private int volleyTicks = 0;
    private int recoveryTicks = 0;
    private int recoveryMaxTicks = 1;

    public TouhouBoss(GamePanel gp, int x, int y, boolean finalWave) {
        super(gp, MonsterType.BOSS, x, y);
        this.finalWave = finalWave;
        this.maxPhaseCount = finalWave ? 4 : 3;
        this.drawSize = DRAW_SIZE;
        this.solidArea = new Rectangle(34, 24, 100, 124);
        this.maxHp = this.hp = finalWave ? 1150 : 720;
        this.speed = 2;
        this.attackPower = 3;
        this.coinReward = finalWave ? 1800 : 1100;
        this.animationRate = 16;
    }

    public boolean isFinalWave() {
        return finalWave;
    }

    public Phase getCurrentPhase() {
        return currentPhase;
    }

    public SpellBuff getActiveBuff() {
        return activeBuff;
    }

    public int getRemainingPhases() {
        return Math.max(0, maxPhaseCount - currentPhase.ordinal());
    }

    public AnimState getAnimState() {
        return animState;
    }

    public boolean isFacingRight() {
        return facingRight;
    }

    public boolean isPolarityFieldActive() {
        return polarityActiveTicks > 0;
    }

    public int getPendingShardCount() {
        return pendingShards.size();
    }

    public int getActiveIronMeteorCount() {
        return ironMeteors.size();
    }

    public boolean hasActiveFerroSkills() {
        return !pendingShards.isEmpty() || !ironMeteors.isEmpty()
                || polarityWarningTicks > 0 || polarityActiveTicks > 0;
    }

    public boolean isInRecoveryWindow() {
        return recoveryTicks > 0;
    }

    protected AnimState resolveAnimState() {
        if (laserWarningTicks > 0 || laserActiveTicks > 0 || laserRecoilTicks > 0) {
            return AnimState.LASER;
        }
        if (castAnimTicks > 0 || phaseTransitionTicks > 0) {
            return AnimState.CAST;
        }
        if (!hasEnteredMap() || Math.hypot(dx, dy) > 0.12) {
            return AnimState.FLY;
        }
        return AnimState.IDLE;
    }

    protected String resolveSpriteKey() {
        int spritePhase = Math.min(3, currentPhase.spritePhaseIndex);
        String base = "monster/touhou_boss_p" + spritePhase;
        return switch (animState) {
            case LASER -> base + "_laser_" + ((laserActiveTicks > 0 || laserRecoilTicks > 0) ? 2 : 1);
            case CAST -> base + "_cast_" + (((animTick / 4) % 4) + 1);
            case FLY -> base + "_fly_" + (((animTick / 6) % 4) + 1);
            case IDLE -> base + "_" + spriteNum;
        };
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

    @Override
    protected void dropLoot() {
        dropBossLoot();
    }

    @Override
    public void knockbackFrom(double sourceX, double sourceY, int distance) {
        // Boss Touhou miễn nhiễm đẩy lùi để giữ quỹ đạo bay và lưới đạn ổn định
    }

    @Override
    public void applySlow(double factor, int durationFrames) {
        // Kháng làm chậm từ SlowTower: giữ tối thiểu 78% tốc độ gốc và giảm nửa thời gian tác dụng
        super.applySlow(Math.max(0.78, factor), Math.max(1, durationFrames / 2));
    }

    @Override
    protected int resolveIncomingDamage(int amount) {
        // Bất tử ngắn trong lúc đang chuyển Spell Card / Bullet Clear
        if (phaseTransitionTicks > 0 || amount <= 0) {
            return 0;
        }
        // Giữ nguyên sát thương one-shot (>= maxHp) phục vụ kiểm thử wave tự động
        if (amount >= maxHp) {
            return amount;
        }
        double mult = (currentPhase.ordinal() >= Phase.PHASE_3.ordinal()) ? 0.80 : 0.85;
        if (activeBuff == SpellBuff.IRON_BARRIER) {
            mult = 0.38;
        } else if (recoveryTicks > 0) {
            mult = 1.15;
        }
        return Math.max(1, (int) Math.round(amount * mult));
    }

    @Override
    public void setAction() {
        hoverTick++;
        patternTimer++;
        magicCircleAngle += (currentPhase == Phase.PHASE_4_FINAL) ? 0.04 : 0.025;
        familiarOrbitAngle += (currentPhase == Phase.PHASE_4_FINAL) ? 0.045 : 0.035;
        if (spellBannerTicks > 0) {
            spellBannerTicks--;
        }
        if (castAnimTicks > 0) {
            castAnimTicks--;
        }
        if (laserRecoilTicks > 0) {
            laserRecoilTicks--;
        }

        int beatFrames = currentBeatFrames();
        if (patternTimer % beatFrames == 0) {
            beatPulse = 1.0;
        } else {
            beatPulse = Math.max(0.0, beatPulse - 0.08);
        }

        // 1. Kiểm tra chuyển Phase theo ngưỡng HP
        updatePhaseTransition();
        if (phaseTransitionTicks > 0) {
            phaseTransitionTicks--;
            dx = dy = 0;
            visualTilt *= 0.85;
            motionTrailCount = 0;
            moving = true;
            updateAnimationState();
            return;
        }

        // 2. Di chuyển lơ lửng thẳng người theo điểm neo sân khấu & cập nhật dư ảnh từ trường
        updateHoverMovement();
        visualTilt += (Math.clamp(dx * 0.03, -0.04, 0.04) - visualTilt) * 0.16;
        if (hasEnteredMap() && Math.hypot(dx, dy) > 0.35) {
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

        // 3. Tự buff & Bắn đạn danmaku / Laser theo nhịp khi đã bước vào sân
        if (hasEnteredMap()) {
            updateSelfBuff();
            updateDanmakuPattern();
        }
        updateAnimationState();
    }

    private void updateAnimationState() {
        if (dx > 0.18) {
            facingRight = true;
        } else if (dx < -0.18) {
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

    private void drawSpriteOriented(Graphics2D g2, BufferedImage img, int drawX, int drawY, int size) {
        if (facingRight) {
            g2.drawImage(img, drawX + size, drawY, -size, size, null);
        } else {
            g2.drawImage(img, drawX, drawY, size, size, null);
        }
    }

    protected void activateBuff(SpellBuff buff, int duration) {
        this.activeBuff = buff;
        this.buffTicks = Math.max(1, duration);
        this.buffMaxTicks = this.buffTicks;
        this.regenAccumulator = 0;
    }

    protected void updateSelfBuff() {
        if (activeBuff != SpellBuff.NONE) {
            if (activeBuff == SpellBuff.SOUL_REGEN && ++regenAccumulator >= 15) {
                regenAccumulator = 0;
                if (hp < maxHp) {
                    hp = Math.min(maxHp, hp + 6);
                }
            }
            if (--buffTicks <= 0) {
                activeBuff = SpellBuff.NONE;
                buffCooldown = (currentPhase.ordinal() >= Phase.PHASE_3.ordinal()) ? 165 : 220;
            }
            return;
        }
        if (--buffCooldown <= 0) {
            SpellBuff[] cycle = {SpellBuff.IRON_BARRIER, SpellBuff.OVERCLOCK_TEMPO, SpellBuff.SOUL_REGEN};
            SpellBuff chosen = cycle[buffCycleIndex++ % cycle.length];
            int duration = (chosen == SpellBuff.SOUL_REGEN) ? 180 : 220;
            activateBuff(chosen, duration);
            SoundEffect.play("heal");
        }
    }

    protected int currentBeatFrames() {
        int base = (currentPhase == Phase.PHASE_4_FINAL) ? 24 : 30;
        if (activeBuff == SpellBuff.OVERCLOCK_TEMPO) {
            base = Math.max(20, base - 3);
        }
        return base;
    }

    /** Tìm tọa độ mục tiêu ưu tiên: BattleMecha đang lái -> Player -> Cổng Parabol. */
    protected double[] getTargetCenter() {
        BattleMecha mecha = gp.controlledMecha();
        if (mecha != null) {
            return new double[]{mecha.getCenterX(), mecha.getCenterY()};
        }
        if (gp.isInCourtyard() && gp.player != null && gp.player.alive) {
            return new double[]{gp.player.getCenterX(), gp.player.getCenterY()};
        }
        return new double[]{gp.gate.getCenterX(), gp.gate.getCenterY()};
    }

    /** Helper tạo đạn Danmaku phe Boss và đưa vào danh sách chung gp.world.projectiles(). */
    protected DanmakuProjectile spawnDanmaku(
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
        double effectiveSpd = (activeBuff == SpellBuff.OVERCLOCK_TEMPO) ? spd * 1.10 : spd;
        DanmakuProjectile proj = new DanmakuProjectile(
                gp, cx, cy, angle, effectiveSpd, Projectile.Team.ENEMY_SIDE, sprite, false, dmg
        )
                .setRotateWithVelocity(rotate)
                .setMotion(angVel, accel, 1.0, 7.6)
                .setPassesOverDefenses(false, false)
                .setWorkshopGateDamage(WORKSHOP_GATE_DAMAGE)
                .setCoreHitboxSize(6)
                .setRenderSize(30);
        gp.world.projectiles().add(proj);
        return proj;
    }

    /**
     * Phóng đội hình Đa Giác Đều co giãn chuẩn hình học: vận tốc tỉ lệ thuận khoảng cách tới cạnh
     * giúp các cạnh đa giác giữ nguyên hình dạng sắc nét khi lan ra và chừa khe an toàn có chủ đích.
     */
    protected void spawnRegularPolygonWave(
            int sides,
            int bulletsPerEdge,
            double baseSpeed,
            double rotAngle,
            String sprite,
            int dmg,
            boolean rotateSprite,
            boolean leaveEdgeGate
    ) {
        double cx = getCenterX();
        double cy = getCenterY();
        for (int k = 0; k < sides; k++) {
            double a0 = rotAngle + (2.0 * Math.PI * k) / sides;
            double a1 = rotAngle + (2.0 * Math.PI * (k + 1)) / sides;
            double x0 = Math.cos(a0), y0 = Math.sin(a0);
            double x1 = Math.cos(a1), y1 = Math.sin(a1);
            for (int j = 0; j < bulletsPerEdge; j++) {
                if (leaveEdgeGate && (k % 2 == 1) && j == bulletsPerEdge / 2) {
                    continue;
                }
                double t = (double) j / bulletsPerEdge;
                double px = (1.0 - t) * x0 + t * x1;
                double py = (1.0 - t) * y0 + t * y1;
                double radius = Math.hypot(px, py);
                double ang = Math.atan2(py, px);
                spawnDanmaku(cx, cy, ang, baseSpeed * radius, sprite, dmg, rotateSprite, 0.0, 0.0);
            }
        }
    }

    /**
     * Phóng đội hình Ngôi Sao Hình Học N cánh với đỉnh ngoài và khe lõm trong sâu,
     * tạo nhịp né khe hẹp độ khó cao nhưng luôn có khoang trống đều giữa các cánh sao.
     */
    protected void spawnStarPolygonWave(
            int points,
            int perSegment,
            double innerRatio,
            double baseSpeed,
            double rotAngle,
            String sprite,
            int dmg,
            boolean rotateSprite,
            double angularVel
    ) {
        double cx = getCenterX();
        double cy = getCenterY();
        int totalVerts = points * 2;
        for (int k = 0; k < totalVerts; k++) {
            double r0 = (k % 2 == 0) ? 1.0 : innerRatio;
            double r1 = ((k + 1) % 2 == 0) ? 1.0 : innerRatio;
            double a0 = rotAngle + (2.0 * Math.PI * k) / totalVerts;
            double a1 = rotAngle + (2.0 * Math.PI * (k + 1)) / totalVerts;
            double x0 = r0 * Math.cos(a0), y0 = r0 * Math.sin(a0);
            double x1 = r1 * Math.cos(a1), y1 = r1 * Math.sin(a1);
            for (int j = 0; j < perSegment; j++) {
                double t = (double) j / perSegment;
                double px = (1.0 - t) * x0 + t * x1;
                double py = (1.0 - t) * y0 + t * y1;
                double radius = Math.hypot(px, py);
                double ang = Math.atan2(py, px);
                spawnDanmaku(cx, cy, ang, baseSpeed * radius, sprite, dmg, rotateSprite, angularVel, 0.0);
            }
        }
    }

    /**
     * Phóng Đa Giác / Sao Tái Cắt Nhịp (Beat-Drop Geometry): giữ nguyên hình khối khi bay ra,
     * khựng lại trên không rồi đồng loạt bẻ góc cắt chéo.
     */
    protected void spawnBeatDropPolygon(
            int sides,
            int bulletsPerEdge,
            double initialSpeed,
            double rotAngle,
            int switchTicks,
            int freezeTicks,
            double burstSpeed,
            double angleShift
    ) {
        double cx = getCenterX();
        double cy = getCenterY();
        for (int k = 0; k < sides; k++) {
            double a0 = rotAngle + (2.0 * Math.PI * k) / sides;
            double a1 = rotAngle + (2.0 * Math.PI * (k + 1)) / sides;
            double x0 = Math.cos(a0), y0 = Math.sin(a0);
            double x1 = Math.cos(a1), y1 = Math.sin(a1);
            for (int j = 0; j < bulletsPerEdge; j++) {
                double t = (double) j / bulletsPerEdge;
                double px = (1.0 - t) * x0 + t * x1;
                double py = (1.0 - t) * y0 + t * y1;
                double radius = Math.hypot(px, py);
                double ang = Math.atan2(py, px);
                spawnDanmaku(cx, cy, ang, initialSpeed * radius,
                        "projectile/danmaku_knife_purple", 3, true, 0.0, 0.0)
                        .setBeatDrop(switchTicks, freezeTicks, burstSpeed, angleShift);
            }
        }
    }

    /** Phóng mũi tên V-Chevron nhắm mục tiêu có tốc độ giật cấp tạo hình chữ V sắc bén. */
    protected void spawnGeometricChevron(
            int halfWings,
            double angleStep,
            double baseSpeed,
            double speedStep,
            String sprite,
            int dmg
    ) {
        double[] target = getTargetCenter();
        double cx = getCenterX();
        double cy = getCenterY();
        double aim = Math.atan2(target[1] - cy, target[0] - cx);
        for (int i = -halfWings; i <= halfWings; i++) {
            double spd = Math.max(2.6, baseSpeed - Math.abs(i) * speedStep);
            spawnDanmaku(cx, cy, aim + i * angleStep, spd, sprite, dmg, true, 0.0, 0.0);
        }
    }

    /** Chuyển Phase theo ngưỡng máu, xóa sạch đạn địch (Bullet Clear) và kích hoạt Spell Buff mới. */
    protected void updatePhaseTransition() {
        double ratio = (double) hp / maxHp;
        Phase next;
        if (maxPhaseCount == 3) {
            next = ratio > 2.0 / 3.0 ? Phase.PHASE_1
                    : (ratio > 1.0 / 3.0 ? Phase.PHASE_2 : Phase.PHASE_3);
        } else {
            next = ratio > 0.75 ? Phase.PHASE_1
                    : (ratio > 0.50 ? Phase.PHASE_2
                    : (ratio > 0.25 ? Phase.PHASE_3 : Phase.PHASE_4_FINAL));
        }
        if (next.ordinal() > currentPhase.ordinal()) {
            currentPhase = next;
            phaseTransitionTicks = TRANSITION_DURATION;
            spellBannerTicks = 135;
            patternTimer = 0;
            laserWarningTicks = 0;
            laserActiveTicks = 0;
            multiLaserAngles = new double[0];
            pendingShards.clear();
            ironMeteors.clear();
            polarityWarningTicks = 0;
            polarityActiveTicks = 0;
            polarityCooldown = 50;
            volleyTicks = 0;
            recoveryTicks = 0;
            clearEnemyDanmaku();
            switch (currentPhase) {
                case PHASE_2 -> activateBuff(SpellBuff.IRON_BARRIER, 240);
                case PHASE_3 -> activateBuff(SpellBuff.SOUL_REGEN, 210);
                case PHASE_4_FINAL -> activateBuff(SpellBuff.OVERCLOCK_TEMPO, 260);
                default -> { /* no-op */ }
            }
            SoundEffect.play("boss_spawn");
        }
    }

    /** Di chuyển có nhịp điệu qua các điểm neo sân khấu theo từng Phase; đứng vững khi khóa tia Laser. */
    protected void updateHoverMovement() {
        if (!hasEnteredMap() || x > ARENA_HOVER_X + 35) {
            dx = -1;
            dy = 0;
            moving = true;
            return;
        }
        if (laserWarningTicks > 0 || laserActiveTicks > 0) {
            dx = 0;
            dy = 0;
            moving = true;
            return;
        }

        int barLen = Math.max(1, currentBeatFrames() * 4);
        double[][] anchors;
        int switchBars;
        switch (currentPhase) {
            case PHASE_1 -> {
                anchors = new double[][]{{765, 130}, {750, 215}, {765, 305}};
                switchBars = 2;
            }
            case PHASE_2 -> {
                anchors = new double[][]{{775, 115}, {775, 320}};
                switchBars = 2;
            }
            case PHASE_3 -> {
                anchors = new double[][]{{790, 215}, {705, 120}, {635, 215}, {705, 310}};
                switchBars = 2;
            }
            case PHASE_4_FINAL -> {
                anchors = new double[][]{{780, 115}, {675, 215}, {780, 320}};
                switchBars = 1;
            }
            default -> {
                anchors = new double[][]{{760, 215}};
                switchBars = 2;
            }
        }
        int step = (patternTimer / (barLen * switchBars)) % anchors.length;
        double targetX = anchors[step][0];
        double targetY = anchors[step][1];
        double diffX = targetX - x;
        double diffY = targetY - y;
        dx = (Math.abs(diffX) <= 3.0) ? 0.0 : Math.clamp(diffX * 0.04, -1.1, 1.1);
        dy = (Math.abs(diffY) <= 3.0) ? 0.0 : Math.clamp(diffY * 0.04, -1.1, 1.1);
        moving = true;
    }

    /** Điều phối tia Laser đa nhánh, kỹ năng kim loại theo từng đợt tấn công và mở khoảng nghỉ phản công. */
    protected void updateDanmakuPattern() {
        updateLasers();
        updateFerroSkills();
        if (recoveryTicks > 0) {
            recoveryTicks--;
            return;
        }
        volleyTicks++;
        int waveLen = (currentPhase.ordinal() >= Phase.PHASE_3.ordinal()) ? 195 : 185;
        if (volleyTicks >= waveLen && laserWarningTicks == 0 && laserActiveTicks == 0
                && polarityWarningTicks == 0 && polarityActiveTicks == 0) {
            volleyTicks = 0;
            recoveryMaxTicks = (currentPhase.ordinal() >= Phase.PHASE_3.ordinal()) ? 75 : 95;
            recoveryTicks = recoveryMaxTicks;
            return;
        }
        switch (currentPhase) {
            case PHASE_1 -> firePhase1SpiralAndAimed();
            case PHASE_2 -> firePhase2PetalRingsAndLaser();
            case PHASE_3 -> firePhase3FamiliarCurving();
            case PHASE_4_FINAL -> firePhase4FinalSpell();
        }
    }

    /** Cập nhật toàn bộ kỹ năng điều khiển kim loại: Mưa Mảnh Thép, Lốc Xoáy Từ Trường (Kéo/Đẩy) và Thiên Thạch Sắt. */
    protected void updateFerroSkills() {
        // 1. Mảnh sắt lơ lửng khóa mục tiêu -> phóng lao
        for (int i = pendingShards.size() - 1; i >= 0; i--) {
            PendingMetalShard shard = pendingShards.get(i);
            if (--shard.delayTicks <= 0) {
                spawnDanmaku(shard.x, shard.y, shard.targetAngle, shard.speed,
                        "projectile/danmaku_metal_shard", 3, true, 0.0, 0.0)
                        .setCoreHitboxSize(8)
                        .setRenderSize(36);
                SoundEffect.play("shoot");
                pendingShards.remove(i);
            }
        }

        // 2. Xoáy Cực Tính Từ Trường (hút hoặc đẩy mạnh Chiến Giáp kim loại từ Phase 2 trở đi)
        if (polarityWarningTicks > 0) {
            if (--polarityWarningTicks == 0) {
                polarityActiveTicks = 48;
                polarityCooldown = (currentPhase == Phase.PHASE_4_FINAL) ? 135 : 175;
                SoundEffect.play("shoot_electric");
            }
        } else if (polarityActiveTicks > 0) {
            polarityActiveTicks--;
            applyMagneticForceToTarget();
        } else if (recoveryTicks == 0 && currentPhase.ordinal() >= Phase.PHASE_2.ordinal()
                && laserWarningTicks == 0 && laserActiveTicks == 0 && --polarityCooldown <= 0) {
            polarityPull = !polarityPull;
            polarityWarningTicks = 32;
            castAnimTicks = Math.max(castAnimTicks, 18);
            SoundEffect.play("boss_charge");
        }

        // 3. Thiên Thạch Hợp Kim nén từ trên cao rơi xuống phát tán mảnh sắt (Phase 3+)
        for (int i = ironMeteors.size() - 1; i >= 0; i--) {
            IronMeteorStrike meteor = ironMeteors.get(i);
            if (meteor.warnTicks > 0) {
                meteor.warnTicks--;
                if (meteor.warnTicks == 0 && !meteor.impacted) {
                    detonateIronMeteor(meteor);
                    meteor.impacted = true;
                    meteor.explodeTicks = 18;
                }
            } else if (--meteor.explodeTicks <= 0) {
                ironMeteors.remove(i);
            }
        }
    }

    protected void summonFerroShardArc(int count, double radius, int delayTicks, double shardSpeed) {
        double[] target = getTargetCenter();
        double cx = getCenterX();
        double cy = getCenterY();
        double aimToTarget = Math.atan2(target[1] - cy, target[0] - cx);
        for (int i = 0; i < count; i++) {
            double offsetAng = (i - (count - 1) / 2.0) * 0.42;
            double sx = cx + Math.cos(aimToTarget + offsetAng) * radius;
            double sy = cy + Math.sin(aimToTarget + offsetAng) * radius;
            double shotAng = Math.atan2(target[1] - sy, target[0] - sx);
            pendingShards.add(new PendingMetalShard(sx, sy, shotAng, delayTicks + i * 3, shardSpeed));
        }
        castAnimTicks = Math.max(castAnimTicks, 20);
        SoundEffect.play("boss_charge");
    }

    protected void summonIronMeteorAtTarget(double radius, int warnTicks) {
        if (ironMeteors.size() >= 2) {
            return;
        }
        double[] target = getTargetCenter();
        ironMeteors.add(new IronMeteorStrike(target[0], target[1], radius, warnTicks));
        castAnimTicks = Math.max(castAnimTicks, 20);
        SoundEffect.play("boss_charge");
    }

    private void applyMagneticForceToTarget() {
        BattleMecha mecha = gp.controlledMecha();
        entity.Entity targetEnt = (mecha != null) ? mecha
                : ((gp.isInCourtyard() && gp.player.alive) ? gp.player : null);
        if (targetEnt == null) {
            return;
        }
        if (targetEnt.isDodgeActive()) {
            targetEnt.onPerfectSkillDodge();
            return;
        }
        double dxVec = getCenterX() - targetEnt.getCenterX();
        double dyVec = getCenterY() - targetEnt.getCenterY();
        double dist = Math.hypot(dxVec, dyVec);
        if (dist < 1.0) {
            return;
        }
        double strength = (mecha != null) ? 1.15 : 0.60; // Mecha làm bằng kim loại nên chịu lực từ mạnh hơn
        double sign = polarityPull ? 1.0 : -1.0;
        if (polarityPull && dist < 110.0) {
            return;
        }
        double stepX = (dxVec / dist) * strength * sign;
        double stepY = (dyVec / dist) * strength * sign;
        if (!gp.cChecker.willCollide(targetEnt, stepX, 0)) {
            targetEnt.x += (int) Math.round(stepX);
        }
        if (!gp.cChecker.willCollide(targetEnt, 0, stepY)) {
            targetEnt.y += (int) Math.round(stepY);
        }
        if (mecha != null && gp.player.pilotedMecha() == mecha) {
            gp.player.syncToMecha(mecha);
        }
    }

    private void detonateIronMeteor(IronMeteorStrike meteor) {
        BattleMecha mecha = gp.controlledMecha();
        entity.Entity targetEnt = (mecha != null) ? mecha
                : ((gp.isInCourtyard() && gp.player.alive) ? gp.player : null);
        if (targetEnt != null && Math.hypot(targetEnt.getCenterX() - meteor.x,
                targetEnt.getCenterY() - meteor.y) <= meteor.radius) {
            if (targetEnt.isDodgeActive()) {
                targetEnt.onPerfectSkillDodge();
            } else if (!targetEnt.isDodgeInvulnerable()) {
                double pDx = targetEnt.getCenterX() - meteor.x;
                double pDy = targetEnt.getCenterY() - meteor.y;
                double len = Math.max(1.0, Math.hypot(pDx, pDy));
                targetEnt.applyKnockup(14, (pDx / len) * 26.0, (pDy / len) * 26.0);
                targetEnt.takeDamage(6);
            }
        }
        // Đánh các công trình phòng thủ trong bán kính vụ nổ thiên thạch sắt
        for (Defense defense : gp.world.defenses()) {
            if (!defense.alive || (defense instanceof BattleMecha m && m.isPiloted())) continue;
            if (Math.hypot(defense.getCenterX() - meteor.x, defense.getCenterY() - meteor.y) <= meteor.radius) {
                defense.takeDamage(3);
            }
        }
        // Khi người chơi ở Workshop, thiên thạch rơi gần cổng gây 2 sát thương lên cổng
        if (canDamageGate() && gp.gate != null && gp.gate.isAlive()) {
            Rectangle gateBox = gp.gate.getHitbox();
            double nx = Math.clamp(meteor.x, gateBox.x, gateBox.x + gateBox.width);
            double ny = Math.clamp(meteor.y, gateBox.y, gateBox.y + gateBox.height);
            if (Math.hypot(meteor.x - nx, meteor.y - ny) <= meteor.radius) {
                gp.gate.takeDamage(WORKSHOP_GATE_DAMAGE);
            }
        }
        // Nổ văng 6 mảnh thép từ tính tỏa tròn
        for (int i = 0; i < 6; i++) {
            double ang = (Math.PI * 2.0 * i) / 6.0 + spiralAngle * 0.5;
            spawnDanmaku(meteor.x, meteor.y, ang, 4.1,
                    "projectile/danmaku_metal_shard", 2, true, 0.0, 0.0)
                    .setCoreHitboxSize(7)
                    .setRenderSize(32);
        }
        SoundEffect.play("shoot");
    }

    protected void updateLasers() {
        if (laserWarningTicks > 0) {
            if (laserWarningTicks == 60 || laserWarningTicks == 48 || laserWarningTicks == 45
                    || laserWarningTicks == 38 || laserWarningTicks == 30 || laserWarningTicks == 24
                    || laserWarningTicks == 19) {
                SoundEffect.play("shoot_electric");
            }
            if (--laserWarningTicks == 0) {
                laserHitGate = false;
                laserHitDefenses.clear();
                laserRecoilTicks = 14;
                castAnimTicks = Math.max(castAnimTicks, 14);
                laserActiveTicks = switch (currentPhase) {
                    case PHASE_1 -> 24;
                    case PHASE_3 -> 22;
                    case PHASE_4_FINAL -> 28;
                    default -> 36;
                };
                SoundEffect.play("shoot_electric");
            }
            return;
        }
        if (laserActiveTicks <= 0) {
            return;
        }
        laserActiveTicks--;

        double cx = getCenterX();
        double cy = getCenterY() + Math.sin(hoverTick * 0.08) * 5;
        double[] target = getTargetCenter();
        BattleMecha mecha = gp.controlledMecha();

        for (int i = 0; i < multiLaserAngles.length; i++) {
            multiLaserAngles[i] += laserSpinSpeed;
            double endX = cx + Math.cos(multiLaserAngles[i]) * 1200.0;
            double endY = cy + Math.sin(multiLaserAngles[i]) * 1200.0;
            double dist = Line2D.ptSegDist(cx, cy, endX, endY, target[0], target[1]);
            if (dist <= 12.0) {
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
                        || laserHitDefenses.contains(defense)) {
                    continue;
                }
                if (Line2D.ptSegDist(cx, cy, endX, endY, defense.getCenterX(), defense.getCenterY()) <= 20.0) {
                    defense.takeDamage(3);
                    laserHitDefenses.add(defense);
                }
            }
            if (canDamageGate() && !laserHitGate && gp.gate != null && gp.gate.isAlive()
                    && gp.gate.getHitbox().intersectsLine(cx, cy, endX, endY)) {
                gp.gate.takeDamage(WORKSHOP_GATE_DAMAGE);
                laserHitGate = true;
            }
        }
    }

    /** Phase 1: Đa giác Ngũ Giác / Lục Giác co giãn chuẩn hình học + Chùm V-Chevron + Cặp tia Rail-Laser. */
    protected void firePhase1SpiralAndAimed() {
        int beatFrames = currentBeatFrames();
        if (patternTimer % (beatFrames * 8) == 0 && laserWarningTicks == 0 && laserActiveTicks == 0) {
            double[] target = getTargetCenter();
            double aim = Math.atan2(target[1] - getCenterY(), target[0] - getCenterX());
            multiLaserAngles = new double[]{aim - 0.22, aim + 0.22};
            laserWarningTicks = beatFrames * 2;
            laserSpinSpeed = 0.0;
        }

        if (patternTimer % beatFrames != 0) return;

        int barBeat = (patternTimer / beatFrames) % 4;
        boolean pentagonBeat = (barBeat % 2 == 0);
        if (pentagonBeat) {
            spawnRegularPolygonWave(5, 4, 3.05, spiralAngle,
                    "projectile/danmaku_orb_red", 2, false, false);
        } else {
            spawnRegularPolygonWave(6, 3, 2.85, -spiralAngle,
                    "projectile/danmaku_orb_blue", 2, false, true);
        }

        spiralAngle += pentagonBeat ? 0.28 : -0.22;
        castAnimTicks = 18;
        SoundEffect.play("boss_volley");

        if (barBeat == 1) {
            summonFerroShardArc(3, 68.0, 34, 5.2);
        }
        if (barBeat == 3) {
            spawnGeometricChevron(2, 0.17, 5.3, 0.45, "projectile/danmaku_knife_purple", 3);
            castAnimTicks = 20;
            SoundEffect.play("shoot");
        }
    }

    /** Phase 2: Mạng lưới Kim Cương đan chéo ngược chiều + Hình Vuông xoay mở cửa + Lồng 4 tia Laser. */
    protected void firePhase2PetalRingsAndLaser() {
        int beatFrames = currentBeatFrames();
        if (patternTimer % (beatFrames * 6) == 0 && laserWarningTicks == 0 && laserActiveTicks == 0) {
            double[] target = getTargetCenter();
            double base = Math.atan2(target[1] - getCenterY(), target[0] - getCenterX());
            multiLaserAngles = new double[]{
                    base - 0.30, base + 0.30,
                    base - 1.05, base + 1.05
            };
            laserWarningTicks = 48;
            laserSpinSpeed = ((patternTimer / (beatFrames * 6)) % 2 == 0) ? 0.009 : -0.009;
        }

        // Luồng 4 nhánh đối xứng bẻ cong ngược chiều tạo lưới ô thoi đều nhau để lách qua
        int halfBeat = Math.max(1, beatFrames / 2);
        if (patternTimer % halfBeat == 0) {
            double latticeRot = spiralAngle * 0.55;
            for (int arm = 0; arm < 4; arm++) {
                double baseArm = latticeRot + arm * (Math.PI / 2.0);
                spawnDanmaku(getCenterX(), getCenterY(), baseArm, 3.15,
                        "projectile/danmaku_orb_red", 2, false, 0.011, 0.0);
                spawnDanmaku(getCenterX(), getCenterY(), -baseArm + Math.PI / 4.0, 3.15,
                        "projectile/danmaku_orb_blue", 2, false, -0.011, 0.0);
            }
            spiralAngle += 0.15;
        }

        if (patternTimer % (beatFrames * 2) == 0) {
            int barBeat = (patternTimer / (beatFrames * 2)) % 2;
            if (barBeat == 0) {
                spawnRegularPolygonWave(4, 5, 3.10, spiralAngle,
                        "projectile/danmaku_orb_blue", 2, false, true);
                spiralAngle += Math.PI / 8.0;
                castAnimTicks = 18;
            } else {
                spawnGeometricChevron(2, 0.18, 5.2, 0.42, "projectile/danmaku_knife_purple", 3);
                summonFerroShardArc(4, 74.0, 32, 5.4);
                castAnimTicks = 20;
                SoundEffect.play("shoot");
            }
        }
    }

    /** Phase 3: Ngôi Sao 5 Cánh + Familiar đan bím hình học + Lục Giác Beat-Drop tái cắt + Chữ thập Laser. */
    protected void firePhase3FamiliarCurving() {
        int beatFrames = currentBeatFrames();
        if (patternTimer % (beatFrames * 5) == 0 && laserWarningTicks == 0 && laserActiveTicks == 0) {
            double offset = ((patternTimer / (beatFrames * 5)) % 2 == 0) ? 0.0 : (Math.PI / 4.0);
            multiLaserAngles = new double[]{
                    offset, offset + Math.PI / 2.0, offset + Math.PI, offset + 1.5 * Math.PI
            };
            laserWarningTicks = 45;
            laserSpinSpeed = 0.0;
        }

        int halfBeat = Math.max(1, beatFrames / 2);
        if (patternTimer % halfBeat == 0) {
            for (int i = 0; i < FAMILIAR_COUNT; i++) {
                double[] pos = getFamiliarPosition(i);
                double ang = familiarOrbitAngle + i * (Math.PI / 2.0);
                double angVel = (i % 2 == 0) ? 0.014 : -0.014;
                spawnDanmaku(pos[0], pos[1], ang, 2.15,
                        "projectile/danmaku_star_gold", 2, false, angVel, 0.018);
                spawnDanmaku(pos[0], pos[1], ang + Math.PI / 6.0, 2.15,
                        "projectile/danmaku_orb_blue", 2, false, -angVel, 0.018);
            }
        }

        if (patternTimer % (beatFrames * 3) == 0) {
            spawnStarPolygonWave(5, 2, 0.46, 3.35, spiralAngle,
                    "projectile/danmaku_orb_red", 2, false, 0.0);
            summonFerroShardArc(4, 78.0, 30, 5.6);
            spiralAngle += 0.31;
            castAnimTicks = 20;
            SoundEffect.play("shoot");
        }

        if (patternTimer % (beatFrames * 5) == 0) {
            summonIronMeteorAtTarget(76.0, 46);
        }

        if (patternTimer % 150 == 0) {
            spawnBeatDropPolygon(6, 3, 3.55, spiralAngle, 22, 24, 5.0, 0.50);
            spiralAngle += 0.24;
            castAnimTicks = 20;
            SoundEffect.play("boss_volley");
        }
    }

    /** Phase 4: Đa Giác Lồng Đồng Tâm (Lục Giác + Tam Giác), Sao 6 Cánh, Bát Giác Mở Cửa & Sao Tái Cắt Beat-Drop. */
    protected void firePhase4FinalSpell() {
        int beatFrames = currentBeatFrames();
        if (patternTimer % beatFrames != 0) return;

        int barBeat = (patternTimer / beatFrames) % 4;
        switch (barBeat) {
            case 0 -> {
                // Đa giác lồng đồng tâm: Lục giác ngoài có cửa an toàn + Tam giác trong xoay ngược
                spawnRegularPolygonWave(6, 3, 3.45, spiralAngle,
                        "projectile/danmaku_orb_red", 2, false, true);
                spawnRegularPolygonWave(3, 4, 2.45, -spiralAngle + Math.PI / 6.0,
                        "projectile/danmaku_orb_blue", 2, false, false);
                if (((patternTimer / (beatFrames * 4)) % 2) == 1 && laserWarningTicks == 0 && laserActiveTicks == 0) {
                    double[] target = getTargetCenter();
                    double aim = Math.atan2(target[1] - getCenterY(), target[0] - getCenterX());
                    multiLaserAngles = new double[]{aim - 0.16, aim + 0.16};
                    laserWarningTicks = 36;
                    laserSpinSpeed = 0.0;
                    SoundEffect.play("boss_charge");
                }
                spiralAngle += 0.24;
                castAnimTicks = 20;
                SoundEffect.play("turret_shoot");
            }
            case 1 -> {
                castAnimTicks = 20;
                spawnStarPolygonWave(6, 2, 0.48, 3.45, spiralAngle,
                        "projectile/danmaku_star_gold", 2, false, 0.0);
                for (int i = 0; i < FAMILIAR_COUNT; i++) {
                    double[] pos = getFamiliarPosition(i);
                    double baseAng = familiarOrbitAngle + i * (Math.PI / 2.0);
                    spawnDanmaku(pos[0], pos[1], baseAng, 2.15,
                            "projectile/danmaku_star_gold", 2, false, 0.015, 0.02);
                    spawnDanmaku(pos[0], pos[1], baseAng + Math.PI / 4.0, 2.15,
                            "projectile/danmaku_star_gold", 2, false, -0.015, 0.02);
                }
                summonFerroShardArc(5, 80.0, 28, 5.8);
                if (((patternTimer / (beatFrames * 4)) % 2) == 1) {
                    summonIronMeteorAtTarget(82.0, 44);
                }
            }
            case 2 -> {
                spawnRegularPolygonWave(8, 2, 3.25, -spiralAngle,
                        "projectile/danmaku_orb_blue", 2, false, true);
                castAnimTicks = 18;
                if (laserWarningTicks == 0 && laserActiveTicks == 0) {
                    double[] target = getTargetCenter();
                    double base = Math.atan2(target[1] - getCenterY(), target[0] - getCenterX());
                    multiLaserAngles = new double[]{
                            base - 0.36, base + 0.36,
                            base + Math.PI / 2.0 - 0.36, base + Math.PI / 2.0 + 0.36
                    };
                    laserWarningTicks = 38;
                    laserSpinSpeed = ((patternTimer / (beatFrames * 4)) % 2 == 0) ? 0.010 : -0.010;
                    SoundEffect.play("boss_charge");
                }
            }
            case 3 -> {
                spawnGeometricChevron(2, 0.16, 5.4, 0.42, "projectile/danmaku_knife_purple", 3);
                if (((patternTimer / (beatFrames * 4)) % 2) == 0) {
                    spawnBeatDropPolygon(5, 3, 3.60, spiralAngle, 22, 24, 5.1, 0.48);
                }
                castAnimTicks = 20;
                SoundEffect.play("shoot");
            }
        }
    }

    /** Bullet Clear: chỉ xóa đạn của Boss khi chuyển Phase, giữ nguyên đạn Mecha/Player. */
    protected void clearEnemyDanmaku() {
        gp.world.projectiles().removeIf(p -> p instanceof DanmakuProjectile dp && dp.isEnemyDanmaku());
    }

    /** Tính tọa độ tâm (x, y) của Familiar thứ {@code index} (0..3) quay quanh Boss. */
    protected double[] getFamiliarPosition(int index) {
        double angle = familiarOrbitAngle + (Math.PI * 2.0 * index / FAMILIAR_COUNT);
        double radius = 84.0;
        return new double[]{
                getCenterX() + Math.cos(angle) * radius,
                getCenterY() + Math.sin(angle) * radius
        };
    }

    @Override
    public void draw(Graphics2D g2) {
        if (!alive) return;

        double cx = getCenterX();
        double cy = getCenterY();
        int floatOffset = (int) Math.round(Math.sin(hoverTick * 0.07) * 6);

        // 0. Bóng mặt đất tách biệt phía dưới & vòng điện từ nâng Boss lơ lửng trên không
        double liftRatio = (6.0 - floatOffset) / 12.0;
        int shadowW = (int) Math.round(82 - liftRatio * 14);
        int shadowH = (int) Math.round(18 - liftRatio * 4);
        Graphics2D sg = (Graphics2D) g2.create();
        sg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        sg.setColor(new Color(10, 14, 24, (int) Math.round(92 - liftRatio * 24)));
        sg.fillOval((int) Math.round(cx - shadowW / 2.0), y + drawSize - 10, shadowW, shadowH);
        Color phaseTint = currentPhase.accentColor;
        sg.setColor(new Color(172, 82, 255, animState == AnimState.FLY ? 135 : 95));
        sg.setStroke(new BasicStroke(1.6f));
        sg.drawOval((int) Math.round(cx - 32), (int) Math.round(cy + floatOffset + 56), 64, 12);
        sg.setColor(new Color(phaseTint.getRed(), phaseTint.getGreen(), phaseTint.getBlue(), 110));
        sg.drawOval((int) Math.round(cx - 21), (int) Math.round(cy + floatOffset + 61), 42, 7);
        sg.dispose();

        // 0b. Hiệu ứng kỹ năng điều khiển kim loại (Vortex cực tính, Mảnh sắt khóa mục tiêu, Thiên thạch sắt)
        drawFerroSkills(g2, cx, cy + floatOffset);

        // 1. Vẽ vòng ma pháp Touhou xoay phía sau Boss
        BufferedImage circleImg = gp.assets.getImage("monster/touhou_magic_circle");
        Graphics2D mcG = (Graphics2D) g2.create();
        mcG.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                phaseTransitionTicks > 0 ? 0.85f : 0.55f));
        mcG.rotate(magicCircleAngle, cx, cy + floatOffset);
        int circleSize = 186 + (int) Math.round(beatPulse * 24);
        mcG.drawImage(circleImg, (int) Math.round(cx - circleSize / 2.0),
                (int) Math.round(cy + floatOffset - circleSize / 2.0), circleSize, circleSize, null);
        mcG.dispose();

        // 2. Vẽ tia Laser cảnh báo / kích hoạt nếu có
        drawTelegraphedLaser(g2, cx, cy + floatOffset);

        // 3. Vẽ hào quang Self-Buff nếu Boss đang tự cường hóa
        if (activeBuff != SpellBuff.NONE) {
            drawBuffAura(g2, cx, cy + floatOffset);
        }

        // 4. Hiệu ứng chuyển động + tung chiêu & Sprite Boss theo Phase + AnimState hiện tại
        BufferedImage bossImg = gp.assets.getImage(resolveSpriteKey());

        double castLift = 0.0;
        if (castAnimTicks > 0) {
            double prog = 1.0 - (castAnimTicks / 16.0);
            castLift = -Math.sin(Math.PI * Math.clamp(prog, 0.0, 1.0)) * 7.0;
        }
        double transLift = (phaseTransitionTicks > 0)
                ? -Math.sin(Math.PI * (1.0 - (double) phaseTransitionTicks / TRANSITION_DURATION)) * 16.0
                : 0.0;
        double chargeJitterX = (laserWarningTicks > 0) ? ((hoverTick % 2 == 0) ? -1.5 : 1.5) : 0.0;
        double drawCy = cy + floatOffset + castLift + transLift;

        // 4a. Dư ảnh chuyển động khi Boss lướt giữa các điểm neo
        if (motionTrailCount > 0) {
            Graphics2D tg = (Graphics2D) g2.create();
            for (int i = 0; i < motionTrailCount; i++) {
                float alpha = Math.max(0.06f, 0.28f - i * 0.06f);
                tg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
                drawSpriteOriented(tg, bossImg, (int) Math.round(motionTrail[i][0]),
                        (int) Math.round(motionTrail[i][1] + floatOffset), drawSize);
            }
            tg.dispose();
        }

        // 4b. Vòng tụ lực tia Laser & sóng giải phóng phép thuật
        if (laserWarningTicks > 0) {
            Graphics2D cg = (Graphics2D) g2.create();
            cg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            cg.setColor(new Color(255, 110, 150, 175));
            cg.setStroke(new BasicStroke(2.0f));
            for (int i = 0; i < 6; i++) {
                double ang = hoverTick * 0.14 + (Math.PI * 2.0 * i) / 6.0;
                double rOut = 28 + (laserWarningTicks % 18) * 3.0;
                cg.drawLine((int) Math.round(cx + Math.cos(ang) * rOut),
                        (int) Math.round(drawCy + Math.sin(ang) * rOut),
                        (int) Math.round(cx + Math.cos(ang) * 14),
                        (int) Math.round(drawCy + Math.sin(ang) * 14));
            }
            cg.dispose();
        }
        if (castAnimTicks > 0) {
            Graphics2D ringG = (Graphics2D) g2.create();
            ringG.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double rProg = 1.0 - (castAnimTicks / 20.0);
            int hexR = (int) Math.round(48 + Math.clamp(rProg, 0.0, 1.0) * 52);
            int sqR = (int) Math.round(hexR * 0.72);
            Color ac = currentPhase.accentColor;
            int alpha = Math.clamp(castAnimTicks * 11, 20, 200);
            ringG.setColor(new Color(ac.getRed(), ac.getGreen(), ac.getBlue(), alpha));
            ringG.setStroke(new BasicStroke(2.2f));
            java.awt.Polygon hex = new java.awt.Polygon();
            for (int i = 0; i < 6; i++) {
                double a = magicCircleAngle * 1.4 + i * (Math.PI / 3.0);
                int vx = (int) Math.round(cx + Math.cos(a) * hexR);
                int vy = (int) Math.round(drawCy + Math.sin(a) * hexR);
                hex.addPoint(vx, vy);
                ringG.fillOval(vx - 3, vy - 3, 6, 6);
            }
            ringG.drawPolygon(hex);

            java.awt.Polygon diamond = new java.awt.Polygon();
            ringG.setColor(new Color(185, 95, 255, Math.min(220, alpha)));
            for (int i = 0; i < 4; i++) {
                double a = -magicCircleAngle * 1.8 + i * (Math.PI / 2.0);
                diamond.addPoint((int) Math.round(cx + Math.cos(a) * sqR),
                        (int) Math.round(drawCy + Math.sin(a) * sqR));
            }
            ringG.drawPolygon(diamond);
            ringG.dispose();
        }
        if (phaseTransitionTicks > 0) {
            Graphics2D pg = (Graphics2D) g2.create();
            pg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double tp = 1.0 - (double) phaseTransitionTicks / TRANSITION_DURATION;
            int ringR = (int) Math.round(35 + tp * 140);
            Color ac = currentPhase.accentColor;
            pg.setColor(new Color(ac.getRed(), ac.getGreen(), ac.getBlue(), Math.clamp((int) ((1.0 - tp) * 210), 10, 210)));
            pg.setStroke(new BasicStroke(3.5f));
            pg.drawOval((int) Math.round(cx - ringR), (int) Math.round(drawCy - ringR), ringR * 2, ringR * 2);
            pg.dispose();
        }

        // 4c. Vẽ thân Boss với nhịp squash-stretch, nghiêng người khi bay & giật khi bắn Laser
        double scaleX = 1.0 + beatPulse * 0.05;
        double scaleY = 1.0 - beatPulse * 0.03;
        if (laserWarningTicks > 0) {
            scaleX *= 0.94;
            scaleY *= 0.94;
        } else if (laserRecoilTicks > 0) {
            double snap = 1.0 + laserRecoilTicks * 0.008;
            scaleX *= snap;
            scaleY *= snap;
        }

        Graphics2D bossG = (Graphics2D) g2.create();
        float bodyAlpha = damageFlashAlpha();
        if (phaseTransitionTicks > 0 && (phaseTransitionTicks / 4) % 2 == 0) {
            bodyAlpha *= 0.5f;
        }
        bossG.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, bodyAlpha));
        bossG.translate(cx + chargeJitterX, drawCy);
        bossG.rotate(visualTilt);
        bossG.scale(facingRight ? -scaleX : scaleX, scaleY);
        bossG.drawImage(bossImg, (int) Math.round(x - cx), (int) Math.round(y - cy), drawSize, drawSize, null);
        bossG.dispose();

        // 5. Vẽ 4 Familiar quay quanh từ Phase 2 trở đi
        if (currentPhase.ordinal() >= Phase.PHASE_2.ordinal()) {
            BufferedImage familiarImg = gp.assets.getImage("monster/touhou_familiar");
            for (int i = 0; i < FAMILIAR_COUNT; i++) {
                double[] pos = getFamiliarPosition(i);
                g2.drawImage(familiarImg, (int) Math.round(pos[0] - 20), (int) Math.round(pos[1] - 20 + floatOffset),
                        40, 40, null);
            }
        }
    }

    private void drawBuffAura(Graphics2D g2, double cx, double cy) {
        Graphics2D ag = (Graphics2D) g2.create();
        ag.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color bc = activeBuff.color;
        int pulse = (int) Math.round(Math.sin(hoverTick * 0.2) * 6);
        int auraR = 76 + pulse;
        ag.setColor(new Color(bc.getRed(), bc.getGreen(), bc.getBlue(), 45));
        ag.fillOval((int) Math.round(cx - auraR), (int) Math.round(cy - auraR), auraR * 2, auraR * 2);
        ag.setColor(new Color(bc.getRed(), bc.getGreen(), bc.getBlue(), 210));
        ag.setStroke(new BasicStroke(3f));
        ag.drawOval((int) Math.round(cx - auraR), (int) Math.round(cy - auraR), auraR * 2, auraR * 2);
        for (int i = 0; i < 6; i++) {
            double ang = hoverTick * 0.06 + (Math.PI * 2.0 * i) / 6.0;
            int rx = (int) Math.round(cx + Math.cos(ang) * (auraR + 5));
            int ry = (int) Math.round(cy + Math.sin(ang) * (auraR + 5));
            ag.fillOval(rx - 4, ry - 4, 8, 8);
        }
        ag.dispose();
    }

    private void drawTelegraphedLaser(Graphics2D g2, double cx, double cy) {
        if ((laserWarningTicks <= 0 && laserActiveTicks <= 0) || multiLaserAngles.length == 0) return;
        Graphics2D lg = (Graphics2D) g2.create();
        lg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        for (double ang : multiLaserAngles) {
            int endX = (int) Math.round(cx + Math.cos(ang) * 1200);
            int endY = (int) Math.round(cy + Math.sin(ang) * 1200);
            if (laserWarningTicks > 0) {
                lg.setColor(new Color(255, 80, 120, 165));
                lg.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                        10f, new float[]{8f, 6f}, 0f));
                lg.drawLine((int) Math.round(cx), (int) Math.round(cy), endX, endY);
            } else {
                lg.setColor(new Color(255, 65, 110, 145));
                lg.setStroke(new BasicStroke(22f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                lg.drawLine((int) Math.round(cx), (int) Math.round(cy), endX, endY);
                lg.setColor(Color.WHITE);
                lg.setStroke(new BasicStroke(8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                lg.drawLine((int) Math.round(cx), (int) Math.round(cy), endX, endY);
            }
        }
        lg.dispose();
    }

    /**
     * Vẽ thanh máu Boss phong cách Touhou trên cạnh trên màn hình và tên Spell Card.
     *
     * <p><b>Gợi ý tích hợp:</b> gọi {@code boss.drawBossHud(g2);} trong {@code GamePanel.paintComponent}
     * (hoặc {@code HUD.draw}) khi trong {@code gp.waveManager.getMonsters()} có {@link TouhouBoss}.
     */
    public void drawBossHud(Graphics2D g2) {
        if (!alive) return;
        Graphics2D hud = (Graphics2D) g2.create();
        hud.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int barW = 540;
        int barX = (Viewport.WIDTH - barW) / 2;
        int barY = 54;
        double ratio = Math.clamp((double) hp / maxHp, 0.0, 1.0);
        Color frameBg = new Color(0x17272A);
        Color ink = new Color(0x101D20);

        ui.GameMenu.pixelBox(hud, barX - 6, barY - 5, barW + 12, 18, currentPhase.accentColor, frameBg);
        hud.setColor(ink);
        hud.fillRect(barX - 1, barY - 1, barW + 2, 10);
        hud.setColor(new Color(42, 30, 44));
        hud.fillRect(barX, barY, barW, 8);
        int fillW = (int) Math.round(barW * ratio);
        if (fillW > 0) {
            hud.setColor(currentPhase.accentColor);
            hud.fillRect(barX, barY, fillW, 8);
            hud.setColor(new Color(255, 255, 255, 70));
            hud.fillRect(barX, barY, fillW, 2);
        }

        // Vạch chia ngưỡng Phase trên thanh máu
        hud.setColor(ink);
        for (int p = 1; p < maxPhaseCount; p++) {
            int divX = barX + barW * p / maxPhaseCount;
            hud.fillRect(divX - 1, barY, 2, 8);
        }

        // Tên Boss, HP & ô số Phase còn lại
        String title = (finalWave ? "THỐNG SOÁI TỪ TRƯỜNG (EX)" : "CHỦ TỂ TỪ LỰC")
                + "  •  " + currentPhase.spellCardName + "  (" + hp + "/" + maxHp + ")";
        hud.setColor(ink);
        ui.UIFont.draw(hud, title, barX + 1, barY + 27, Font.BOLD, 13);
        hud.setColor(currentPhase.accentColor);
        ui.UIFont.draw(hud, title, barX, barY + 26, Font.BOLD, 13);

        // Ô vuông pixel đại diện cho số Phase còn lại
        int stars = getRemainingPhases();
        for (int i = 0; i < stars; i++) {
            int px = barX + barW - 12 - i * 15;
            int py = barY + 16;
            hud.setColor(ink);
            hud.fillRect(px - 1, py - 1, 11, 11);
            hud.setColor(new Color(249, 201, 118));
            hud.fillRect(px, py, 9, 9);
            hud.setColor(new Color(255, 231, 166));
            hud.fillRect(px + 1, py + 1, 7, 2);
        }

        // Huy hiệu Self-Buff & Khoảng nghỉ phản công (khung pixel)
        int badgeY = barY + 34;
        if (activeBuff != SpellBuff.NONE) {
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
            String recText = "KHOẢNG NGHỈ • PHẢN CÔNG (+15% DMG)";
            int rw = ui.UIFont.stringWidth(hud, recText, Font.BOLD, 11) + 22;
            int rx = (Viewport.WIDTH - rw) / 2;
            Color recColor = new Color(92, 245, 215);
            ui.GameMenu.pixelBox(hud, rx, badgeY, rw, 20, recColor, frameBg);
            hud.setColor(recColor);
            ui.UIFont.draw(hud, recText, rx + 11, badgeY + 13, Font.BOLD, 11);
            double recRatio = Math.clamp((double) recoveryTicks / Math.max(1, recoveryMaxTicks), 0.0, 1.0);
            hud.fillRect(rx + 6, badgeY + 16, (int) Math.round((rw - 12) * recRatio), 2);
        }

        // Banner Spell Card xuất hiện đầu mỗi Phase (khung pixel)
        if (spellBannerTicks > 0) {
            float alpha = Math.min(1.0f, spellBannerTicks / 30.0f);
            hud.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            int bannerW = ui.UIFont.stringWidth(hud, currentPhase.spellCardName, Font.BOLD, 18) + 40;
            int bx = (Viewport.WIDTH - bannerW) / 2;
            int by = 104;
            ui.GameMenu.pixelBox(hud, bx, by, bannerW, 34, currentPhase.accentColor, frameBg);
            hud.setColor(currentPhase.accentColor);
            hud.fillRect(bx + 8, by + 9, 3, 16);
            hud.fillRect(bx + bannerW - 11, by + 9, 3, 16);
            ui.UIFont.draw(hud, currentPhase.spellCardName, bx + 20, by + 23, Font.BOLD, 18);
        }
        hud.dispose();
    }

    private void drawFerroSkills(Graphics2D g2, double cx, double cy) {
        Graphics2D fg = (Graphics2D) g2.create();
        fg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // 1. Vẽ Lốc Xoáy Cực Tính Từ Trường (Kéo tím / Đẩy xanh lam)
        if (polarityWarningTicks > 0 || polarityActiveTicks > 0) {
            Color polCol = polarityPull ? new Color(185, 82, 255) : new Color(82, 232, 255);
            if (polarityWarningTicks > 0) {
                fg.setColor(new Color(polCol.getRed(), polCol.getGreen(), polCol.getBlue(), 140));
                fg.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                        10f, new float[]{8f, 6f}, hoverTick * 0.5f));
                int r = 135;
                fg.drawOval((int) Math.round(cx - r), (int) Math.round(cy - r), r * 2, r * 2);
            } else {
                double[] target = getTargetCenter();
                for (int k = 0; k < 3; k++) {
                    double phaseOff = ((hoverTick * 0.06) + k * 0.33) % 1.0;
                    double ringFactor = polarityPull ? (1.0 - phaseOff) : phaseOff;
                    int r = (int) Math.round(45 + ringFactor * 145);
                    fg.setColor(new Color(polCol.getRed(), polCol.getGreen(), polCol.getBlue(),
                            Math.clamp((int) ((1.0 - ringFactor * 0.65) * 140), 25, 160)));
                    fg.setStroke(new BasicStroke(2.2f));
                    fg.drawOval((int) Math.round(cx - r), (int) Math.round(cy - r), r * 2, r * 2);
                }
                fg.setColor(new Color(polCol.getRed(), polCol.getGreen(), polCol.getBlue(), 125));
                float phaseShift = (hoverTick * 0.7f) % 12.0f;
                float dashPhase = polarityPull ? phaseShift : (12.0f - phaseShift);
                fg.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                        8f, new float[]{6f, 6f}, dashPhase));
                fg.drawLine((int) Math.round(cx), (int) Math.round(cy),
                        (int) Math.round(target[0]), (int) Math.round(target[1]));
            }
        }

        // 2. Vẽ các mảnh thép đang lơ lửng khóa đường bắn trước khi phóng
        if (!pendingShards.isEmpty()) {
            BufferedImage shardImg = gp.assets.getImage("projectile/danmaku_metal_shard");
            for (PendingMetalShard s : pendingShards) {
                float progress = 1.0f - (float) s.delayTicks / Math.max(1, s.maxDelay);
                fg.setColor(new Color(180, 95, 255, Math.clamp((int) (60 + progress * 115), 40, 175)));
                fg.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                        6f, new float[]{5f, 5f}, 0f));
                fg.drawLine((int) Math.round(s.x), (int) Math.round(s.y),
                        (int) Math.round(s.x + Math.cos(s.targetAngle) * 240),
                        (int) Math.round(s.y + Math.sin(s.targetAngle) * 240));
                Graphics2D sg = (Graphics2D) fg.create();
                sg.rotate(s.targetAngle, s.x, s.y);
                sg.drawImage(shardImg, (int) Math.round(s.x - 16), (int) Math.round(s.y - 16), 32, 32, null);
                sg.dispose();
            }
        }

        // 3. Vẽ Thiên Thạch Hợp Kim (cảnh báo tụ kim loại -> giáng nổ)
        for (IronMeteorStrike m : ironMeteors) {
            if (m.warnTicks > 0) {
                double prog = 1.0 - (double) m.warnTicks / Math.max(1, m.maxWarn);
                int r = (int) Math.round(m.radius);
                fg.setColor(new Color(175, 85, 255, 42));
                fg.fillOval((int) Math.round(m.x - r), (int) Math.round(m.y - r), r * 2, r * 2);
                fg.setColor(new Color(220, 145, 255, 195));
                fg.setStroke(new BasicStroke(2.2f));
                fg.drawOval((int) Math.round(m.x - r), (int) Math.round(m.y - r), r * 2, r * 2);
                int shrinkR = Math.max(8, (int) Math.round(m.radius * (1.0 - prog)));
                fg.setColor(new Color(140, 235, 255, 210));
                fg.drawOval((int) Math.round(m.x - shrinkR), (int) Math.round(m.y - shrinkR),
                        shrinkR * 2, shrinkR * 2);
                // Khối sắt hợp kim rơi từ trên cao xuống
                int dropY = (int) Math.round(m.y - (1.0 - prog) * 165.0);
                fg.setColor(new Color(75, 86, 112));
                fg.fillOval((int) Math.round(m.x - 18), dropY - 18, 36, 36);
                fg.setColor(new Color(195, 115, 255));
                fg.drawOval((int) Math.round(m.x - 18), dropY - 18, 36, 36);
            } else {
                int r = (int) Math.round(m.radius);
                int alpha = Math.clamp(m.explodeTicks * 12, 20, 200);
                fg.setColor(new Color(175, 95, 255, alpha / 2));
                fg.fillOval((int) Math.round(m.x - r), (int) Math.round(m.y - r), r * 2, r * 2);
                fg.setColor(new Color(130, 240, 255, alpha));
                fg.setStroke(new BasicStroke(3.0f));
                fg.drawOval((int) Math.round(m.x - r), (int) Math.round(m.y - r), r * 2, r * 2);
            }
        }
        fg.dispose();
    }
}
