package entity.monster;

import entity.DanmakuProjectile;
import entity.Projectile;
import game.GamePanel;
import item.ItemType;
import item.LootTable;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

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
 * Phần AI di chuyển, chuyển phase và bắn các pattern được tổ chức thành {@code TODO} gợi ý chi tiết.
 */
public class TouhouBoss extends Monster {

    public enum Phase {
        PHASE_1(1, "Phù Chú: Tích Phân Vô Tận", new Color(85, 210, 255)),
        PHASE_2(2, "Huyết Phù: Ma Trận Cuồng Phong", new Color(255, 78, 105)),
        PHASE_3(3, "Tinh Phù: Quỹ Đạo Âm Dương", new Color(255, 212, 85)),
        PHASE_4_FINAL(4, "Tuyệt Kỹ: Giải Tích Tận Thế", new Color(205, 110, 255));

        public final int spritePhaseIndex;
        public final String spellCardName;
        public final Color accentColor;

        Phase(int spritePhaseIndex, String spellCardName, Color accentColor) {
            this.spritePhaseIndex = spritePhaseIndex;
            this.spellCardName = spellCardName;
            this.accentColor = accentColor;
        }
    }

    protected static final int DRAW_SIZE = 144;
    protected static final int ARENA_HOVER_X = 760;
    protected static final int TRANSITION_DURATION = 60;
    protected static final int FAMILIAR_COUNT = 4;

    protected final boolean finalWave;
    protected final int maxPhaseCount;

    protected Phase currentPhase = Phase.PHASE_1;
    protected int phaseTransitionTicks = 0;
    protected int spellBannerTicks = 120;

    protected int hoverTick = 0;
    protected int patternTimer = 0;
    protected double spiralAngle = 0.0;
    protected double magicCircleAngle = 0.0;
    protected double familiarOrbitAngle = 0.0;

    // Trạng thái tia Laser cảnh báo (telegraphed) cho Phase 2 & Phase 4
    protected int laserWarningTicks = 0;
    protected int laserActiveTicks = 0;
    protected double laserAngle = Math.PI;

    public TouhouBoss(GamePanel gp, int x, int y, boolean finalWave) {
        super(gp, MonsterType.BOSS, x, y);
        this.finalWave = finalWave;
        this.maxPhaseCount = finalWave ? 4 : 3;
        this.drawSize = DRAW_SIZE;
        this.solidArea = new Rectangle(30, 20, 84, 108);
        this.maxHp = this.hp = finalWave ? 560 : 320;
        this.speed = 2;
        this.attackPower = 2;
        this.coinReward = finalWave ? 120 : 75;
        this.animationRate = 16;
    }

    public Phase getCurrentPhase() {
        return currentPhase;
    }

    public int getRemainingPhases() {
        return Math.max(0, maxPhaseCount - currentPhase.ordinal());
    }

    @Override
    protected void dropLoot() {
        gp.items.spawnAll(LootTable.BOSS.roll(), x, y);
        int dropX = Math.clamp(x, 180, gp.screenWidth - 64);
        int dropY = Math.clamp(y, 200, 350);
        gp.items.spawn(ItemType.CORE, dropX, dropY);
        gp.items.spawn(ItemType.CIRCUIT, dropX + 14, dropY);
    }

    @Override
    public void takeDamage(int amount) {
        // Bất tử ngắn trong lúc đang chuyển Spell Card / Bullet Clear
        if (phaseTransitionTicks > 0) {
            return;
        }
        super.takeDamage(amount);
    }

    @Override
    public void setAction() {
        hoverTick++;
        patternTimer++;
        magicCircleAngle += 0.025;
        familiarOrbitAngle += 0.035;
        if (spellBannerTicks > 0) {
            spellBannerTicks--;
        }

        // 1. Kiểm tra chuyển Phase theo ngưỡng HP
        updatePhaseTransition();
        if (phaseTransitionTicks > 0) {
            phaseTransitionTicks--;
            dx = dy = 0;
            moving = true;
            return;
        }

        // 2. Di chuyển lơ lửng kiểu Touhou ở bên phải sân (không đi bộ đâm thẳng vào cổng)
        updateHoverMovement();

        // 3. Bắn đạn danmaku khi đã bước vào sân
        if (hasEnteredMap()) {
            updateDanmakuPattern();
        }
    }

    /**
     * TODO (Boss Step 1 - Chuyển Phase & Bullet Clear):
     * Tính phase mục tiêu theo phần trăm máu còn lại:
     * <ul>
     *     <li>Wave 5 ({@code maxPhaseCount == 3}): Phase 1 (>66% HP), Phase 2 (33%..66%), Phase 3 (<=33%).</li>
     *     <li>Wave 10 ({@code maxPhaseCount == 4}): Phase 1 (>75%), Phase 2 (50%..75%), Phase 3 (25%..50%), Phase 4 (<=25%).</li>
     * </ul>
     * Khi {@code nextPhase != currentPhase}:
     * <ol>
     *     <li>Gán {@code currentPhase = nextPhase;}</li>
     *     <li>Đặt {@code phaseTransitionTicks = TRANSITION_DURATION; spellBannerTicks = 135; patternTimer = 0;}</li>
     *     <li>Xóa toàn bộ laser đang chờ và gọi {@link #clearEnemyDanmaku()} (Bullet Clear!).</li>
     * </ol>
     */
    protected void updatePhaseTransition() {
        // TODO: Triển khai logic kiểm tra HP và chuyển Phase ở đây
    }

    /**
     * TODO (Boss Step 2 - Di chuyển lơ lửng Touhou):
     *   - Nếu {@code x > ARENA_HOVER_X}: đi sang trái tới {@code ARENA_HOVER_X} (gán {@code dx = -1; dy = 0; moving = true;}).
     *   - Khi đã vào vị trí: dao động lên xuống hình sin quanh giữa sân {@code targetY = 230 + Math.sin(hoverTick * 0.03) * 95},
     *     tính {@code dy = Math.clamp((targetY - y) * 0.06, -1.0, 1.0); dx = 0; moving = true;}.
     */
    protected void updateHoverMovement() {
        if (!hasEnteredMap() || x > ARENA_HOVER_X) {
            dx = -1;
            dy = 0;
            moving = true;
            return;
        }
        // TODO: Cho Boss bay lượn lên xuống mượt mà và thỉnh thoảng đảo vị trí theo Phase
        dx = 0;
        dy = 0;
        moving = true;
    }

    /**
     * TODO (Boss Step 3 - Điều phối Pattern Danmaku theo Phase):
     * Gọi hàm bắn tương ứng với {@code currentPhase}:
     * <ul>
     *     <li>{@code PHASE_1} -> {@link #firePhase1SpiralAndAimed()}</li>
     *     <li>{@code PHASE_2} -> {@link #firePhase2PetalRingsAndLaser()}</li>
     *     <li>{@code PHASE_3} -> {@link #firePhase3FamiliarCurving()}</li>
     *     <li>{@code PHASE_4_FINAL} -> {@link #firePhase4FinalSpell()}</li>
     * </ul>
     */
    protected void updateDanmakuPattern() {
        switch (currentPhase) {
            case PHASE_1 -> firePhase1SpiralAndAimed();
            case PHASE_2 -> firePhase2PetalRingsAndLaser();
            case PHASE_3 -> firePhase3FamiliarCurving();
            case PHASE_4_FINAL -> firePhase4FinalSpell();
        }
    }

    /**
     * TODO (Pattern Phase 1):
     * - Cứ 18 frame: bắn vòng xoáy 8 viên {@code "projectile/danmaku_orb_red"} (tăng {@code spiralAngle += 0.22})
     *   và vòng 8 viên {@code "projectile/danmaku_orb_blue"} xoay ngược chiều ({@code -spiralAngle}).
     * - Cứ 75 frame: nhắm về phía Mecha/Player (dùng {@code Math.atan2(targetY - getCenterY(), targetX - getCenterX())})
     *   bắn quạt 3 lưỡi dao tím {@code "projectile/danmaku_knife_purple"} (góc lệch -0.2, 0, +0.2 rad,
     *   {@code setRotateWithVelocity(true)}).
     */
    protected void firePhase1SpiralAndAimed() {
        // TODO: Triển khai pattern Phase 1 bằng new DanmakuProjectile(...)
    }

    /**
     * TODO (Pattern Phase 2):
     * - Cứ 35 frame: bắn vòng 14 viên {@code "projectile/danmaku_orb_red"} (tốc độ 4.2) xen kẽ với
     *   vòng 14 viên {@code "projectile/danmaku_orb_blue"} (tốc độ 2.6, lệch nửa bước góc {@code Math.PI / 14})
     *   để tạo hiệu ứng cánh hoa đan xen bắt người chơi giữ Shift luồn khe.
     * - Cứ 180 frame: khóa góc hướng về người chơi vào {@code laserAngle}, bật {@code laserWarningTicks = 45},
     *   sau khi hết cảnh báo thì bật {@code laserActiveTicks = 20} và kiểm tra sát thương đường thẳng!
     */
    protected void firePhase2PetalRingsAndLaser() {
        // TODO: Triển khai pattern Phase 2 & Laser cảnh báo
    }

    /**
     * TODO (Pattern Phase 3 - Familiar bắn đạn sao cong):
     * - Lấy tọa độ 4 Familiar quay quanh Boss bằng {@link #getFamiliarPosition(int)}:
     *   {@code double[] pos = getFamiliarPosition(i);}
     * - Cứ 24 frame: mỗi Familiar bắn 2 viên {@code "projectile/danmaku_star_gold"}
     *   với {@code setMotion(0.015, 0.03, 1.5, 6.0)} (đạn cong + tăng tốc dần!).
     * - Kèm vòng đạn tím nhắm mục tiêu mỗi 90 frame.
     */
    protected void firePhase3FamiliarCurving() {
        // TODO: Triển khai pattern Phase 3 từ 4 Familiar
    }

    /**
     * TODO (Pattern Phase 4 - Tuyệt kỹ Wave 10):
     * Kết hợp mật độ cao hơn: vòng sao vàng 16 tia cong, quạt 5 dao tím nhắm người chơi,
     * và các đợt laser cảnh báo nhanh hơn.
     */
    protected void firePhase4FinalSpell() {
        // TODO: Triển khai pattern Phase 4 (Wave 10)
    }

    /**
     * TODO (Bullet Clear): Xóa toàn bộ đạn {@link DanmakuProjectile} phe {@code ENEMY_SIDE}
     * trong {@code gp.projectiles} mỗi khi chuyển Phase (để người chơi có nhịp thở kiểu Touhou).
     */
    protected void clearEnemyDanmaku() {
        gp.projectiles.removeIf(p -> p instanceof DanmakuProjectile && p.alive);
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
        int floatOffset = (int) Math.round(Math.sin(hoverTick * 0.08) * 5);

        // 1. Vẽ vòng ma pháp Touhou xoay phía sau Boss
        BufferedImage circleImg = gp.assets.getImage("monster/touhou_magic_circle");
        Graphics2D mcG = (Graphics2D) g2.create();
        mcG.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                phaseTransitionTicks > 0 ? 0.85f : 0.55f));
        mcG.rotate(magicCircleAngle, cx, cy + floatOffset);
        int circleSize = 186;
        mcG.drawImage(circleImg, (int) Math.round(cx - circleSize / 2.0),
                (int) Math.round(cy + floatOffset - circleSize / 2.0), circleSize, circleSize, null);
        mcG.dispose();

        // 2. Vẽ tia Laser cảnh báo / kích hoạt nếu có
        drawTelegraphedLaser(g2, cx, cy + floatOffset);

        // 3. Vẽ sprite Boss theo Phase hiện tại (p1 / p2 / p3)
        int spritePhase = Math.min(3, currentPhase.spritePhaseIndex);
        String bossKey = "monster/touhou_boss_p" + spritePhase + "_" + spriteNum;
        BufferedImage bossImg = gp.assets.getImage(bossKey);

        Graphics2D bossG = (Graphics2D) g2.create();
        if (phaseTransitionTicks > 0 && (phaseTransitionTicks / 4) % 2 == 0) {
            bossG.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f));
        }
        bossG.drawImage(bossImg, x, y + floatOffset, drawSize, drawSize, null);
        bossG.dispose();

        // 4. Vẽ 4 Familiar quay quanh từ Phase 2 trở đi
        if (currentPhase.ordinal() >= Phase.PHASE_2.ordinal()) {
            BufferedImage familiarImg = gp.assets.getImage("monster/touhou_familiar");
            for (int i = 0; i < FAMILIAR_COUNT; i++) {
                double[] pos = getFamiliarPosition(i);
                g2.drawImage(familiarImg, (int) Math.round(pos[0] - 20), (int) Math.round(pos[1] - 20 + floatOffset),
                        40, 40, null);
            }
        }
    }

    private void drawTelegraphedLaser(Graphics2D g2, double cx, double cy) {
        if (laserWarningTicks <= 0 && laserActiveTicks <= 0) return;
        Graphics2D lg = (Graphics2D) g2.create();
        lg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int endX = (int) Math.round(cx + Math.cos(laserAngle) * 1200);
        int endY = (int) Math.round(cy + Math.sin(laserAngle) * 1200);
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
        hud.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int barW = 540;
        int barX = (gp.screenWidth - barW) / 2;
        int barY = 52;
        double ratio = Math.clamp((double) hp / maxHp, 0.0, 1.0);

        hud.setColor(new Color(18, 16, 30, 220));
        hud.fillRoundRect(barX - 4, barY - 4, barW + 8, 16, 8, 8);
        hud.setColor(new Color(55, 32, 48));
        hud.fillRoundRect(barX, barY, barW, 8, 5, 5);
        hud.setColor(currentPhase.accentColor);
        hud.fillRoundRect(barX, barY, (int) Math.round(barW * ratio), 8, 5, 5);

        // Vạch chia ngưỡng Phase trên thanh máu
        hud.setColor(new Color(18, 16, 30));
        for (int p = 1; p < maxPhaseCount; p++) {
            int divX = barX + barW * p / maxPhaseCount;
            hud.fillRect(divX - 1, barY, 2, 8);
        }

        // Tên Boss & sao số Phase còn lại
        hud.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        String title = (finalWave ? "NỮ HOÀNG GIẢI TÍCH (EX)" : "HỘI ĐỒNG ĐỀ THI")
                + "  •  " + currentPhase.spellCardName;
        hud.setColor(Color.BLACK);
        hud.drawString(title, barX + 1, barY + 25);
        hud.setColor(currentPhase.accentColor);
        hud.drawString(title, barX, barY + 24);

        // Chấm sao đại diện cho số Phase còn lại
        int stars = getRemainingPhases();
        for (int i = 0; i < stars; i++) {
            hud.setColor(new Color(255, 225, 110));
            hud.fillOval(barX + barW - 14 - i * 16, barY + 14, 10, 10);
        }

        // Banner Spell Card xuất hiện đầu mỗi Phase
        if (spellBannerTicks > 0) {
            float alpha = Math.min(1.0f, spellBannerTicks / 30.0f);
            hud.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            hud.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
            int bannerW = hud.getFontMetrics().stringWidth(currentPhase.spellCardName) + 36;
            int bx = (gp.screenWidth - bannerW) / 2;
            int by = 92;
            hud.setColor(new Color(22, 14, 34, 210));
            hud.fillRoundRect(bx, by, bannerW, 34, 10, 10);
            hud.setColor(currentPhase.accentColor);
            hud.drawRoundRect(bx, by, bannerW, 34, 10, 10);
            hud.drawString(currentPhase.spellCardName, bx + 18, by + 23);
        }
        hud.dispose();
    }
}
