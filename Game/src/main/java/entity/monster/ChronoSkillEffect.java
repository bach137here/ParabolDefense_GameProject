package entity.monster;

import entity.DanmakuProjectile;
import entity.Entity;
import entity.Projectile;
import entity.defense.BattleMecha;
import entity.defense.Defense;
import game.GamePanel;
import game.SoundEffect;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * Hiệu ứng kỹ năng trên mặt sân của Siêu Boss {@link ChronosOverlordBoss}.
 *
 * <p>Gồm 3 loại hiệu ứng chính (tách riêng theo mô hình tương tự {@link FieldAttack}):
 * <ul>
 *     <li>{@link Kind#METEOR_STRIKE}: Vùng cảnh báo + thiên thạch rơi từ trên cao gây nổ AOE.</li>
 *     <li>{@link Kind#TIME_WARP_ZONE}: Vùng bẻ cong thời gian xoay tròn làm chậm và hút nhẹ người chơi/Mecha.</li>
 *     <li>{@link Kind#TELEPORT_RIFT}: Khe nứt không-thời gian báo trước vị trí Boss sắp dịch chuyển tới.</li>
 * </ul>
 *
 * <p>Phần vẽ hoạt ảnh và asset đã được cài sẵn trong {@link #draw(Graphics2D)}.
 */
public class ChronoSkillEffect {

    public enum Kind {
        METEOR_STRIKE,
        TIME_WARP_ZONE,
        TELEPORT_RIFT
    }

    protected final Kind kind;
    protected final double x;
    protected final double y;
    protected final int radius;
    protected final int damage;
    protected final int warningDuration;
    protected final int activeDuration;

    protected int age = 0;
    protected boolean detonated = false;
    protected int flashTicks = 0;
    protected double spinAngle = 0.0;
    protected boolean alive = true;

    public ChronoSkillEffect(
            Kind kind,
            double centerX,
            double centerY,
            int radius,
            int damage,
            int warningDuration,
            int activeDuration
    ) {
        this.kind = kind;
        this.x = centerX;
        this.y = centerY;
        this.radius = radius;
        this.damage = damage;
        this.warningDuration = warningDuration;
        this.activeDuration = activeDuration;
    }

    public boolean isAlive() {
        return alive;
    }

    public Kind getKind() {
        return kind;
    }

    /** Cập nhật vòng đời hiệu ứng mỗi frame, trả về {@code false} khi đã kết thúc. */
    public boolean update(GamePanel gp) {
        if (!alive) return false;
        age++;
        spinAngle += (kind == Kind.TIME_WARP_ZONE) ? 0.045 : 0.07;

        switch (kind) {
            case METEOR_STRIKE -> updateMeteor(gp);
            case TIME_WARP_ZONE -> updateTimeWarp(gp);
            case TELEPORT_RIFT -> updateTeleportRift();
        }
        return alive;
    }

    /** Khi thiên thạch chạm đất: gây nổ AOE lên Mecha, Player và công trình trong bán kính. */
    protected void updateMeteor(GamePanel gp) {
        if (detonated) {
            if (--flashTicks <= 0) {
                alive = false;
            }
            return;
        }
        if (age < warningDuration) {
            return;
        }
        detonated = true;
        flashTicks = 14;
        SoundEffect.play("hit");

        BattleMecha mecha = gp.controlledMecha();
        if (mecha != null && mecha.isAlive()) {
            if (Math.hypot(mecha.getCenterX() - x, mecha.getCenterY() - y) <= radius) {
                if (mecha.isDodgeActive()) {
                    mecha.onPerfectSkillDodge();
                } else {
                    mecha.takeDamage(damage);
                }
            }
        } else if (gp.isInCourtyard() && gp.player.alive
                && Math.hypot(gp.player.getCenterX() - x, gp.player.getCenterY() - y) <= radius) {
            if (gp.player.isDodgeActive()) {
                gp.player.onPerfectSkillDodge();
            } else {
                gp.player.takeDamage(damage);
            }
        }

        int defenseDmg = Math.max(1, damage / 2);
        for (Defense defense : gp.world.defenses()) {
            if (!defense.alive || (defense instanceof BattleMecha m && m.isPiloted())) continue;
            if (Math.hypot(defense.getCenterX() - x, defense.getCenterY() - y) <= radius) {
                defense.takeDamage(defenseDmg);
            }
        }
        if (gp.gameState == game.GameState.WORKSHOP && gp.gate != null && gp.gate.alive) {
            java.awt.Rectangle gateBox = gp.gate.getHitbox();
            double nx = Math.clamp(x, gateBox.x, gateBox.x + gateBox.width);
            double ny = Math.clamp(y, gateBox.y, gateBox.y + gateBox.height);
            if (Math.hypot(x - nx, y - ny) <= radius) {
                gp.gate.takeDamage(2);
            }
        }

        // Bắn vòng 6 mảnh đạn sao tỏa ra từ tâm vụ nổ thiên thạch
        for (int i = 0; i < 6; i++) {
            double ang = spinAngle + (Math.PI * 2.0 * i) / 6.0;
            DanmakuProjectile shard = new DanmakuProjectile(
                    gp, x, y, ang, 3.4, Projectile.Team.ENEMY_SIDE, "projectile/danmaku_star_gold", false, 2
            )
                    .setMotion(0.012, 0.01, 1.5, 5.8)
                    .setPassesOverDefenses(false, false)
                    .setWorkshopGateDamage(2)
                    .setCoreHitboxSize(8)
                    .setRenderSize(26);
            gp.world.projectiles().add(shard);
        }
    }

    /** Vùng bẻ cong thời gian: làm chậm 52% tốc độ, hút mạnh về tâm và phát xoáy đạn xanh. */
    protected void updateTimeWarp(GamePanel gp) {
        if (age > warningDuration + activeDuration) {
            alive = false;
            return;
        }
        if (age > warningDuration && age % 45 == 0) {
            for (int i = 0; i < 6; i++) {
                double ang = spinAngle + (Math.PI * 2.0 * i) / 6.0;
                DanmakuProjectile orb = new DanmakuProjectile(
                        gp, x, y, ang, 2.4, Projectile.Team.ENEMY_SIDE, "projectile/danmaku_orb_blue", false, 2
                )
                        .setMotion(0.025, 0.01, 1.5, 6.0)
                        .setPassesOverDefenses(false, false)
                        .setWorkshopGateDamage(2)
                        .setCoreHitboxSize(8)
                        .setRenderSize(26);
                gp.world.projectiles().add(orb);
            }
        }

        Entity target = gp.controlledMecha();
        if (target == null && gp.isInCourtyard() && gp.player.alive) {
            target = gp.player;
        }
        if (target == null || !target.alive || target.isDodgeActive()) {
            return;
        }
        double cx = target.getCenterX();
        double cy = target.getCenterY();
        double dist = Math.hypot(x - cx, y - cy);
        if (dist <= radius) {
            target.applySlow(0.48, 10);
            if (dist > 14.0) {
                double stepX = (x - cx) / dist * 1.6;
                double stepY = (y - cy) / dist * 1.6;
                int ix = (int) Math.round(stepX);
                int iy = (int) Math.round(stepY);
                if (ix != 0 && !gp.cChecker.willCollide(target, ix, 0)) {
                    target.x += ix;
                }
                if (iy != 0 && !gp.cChecker.willCollide(target, 0, iy)) {
                    target.y += iy;
                }
                if (target instanceof BattleMecha mecha && mecha.getPilot() != null) {
                    mecha.getPilot().syncToMecha(mecha);
                }
            }
        }
    }

    /** Giữ khe nứt dịch chuyển mở trong suốt thời gian cảnh báo & chuyển vị. */
    protected void updateTeleportRift() {
        if (age >= warningDuration + activeDuration) {
            alive = false;
        }
    }

    public void draw(Graphics2D g2) {
        if (!alive) return;
        Graphics2D g = (Graphics2D) g2.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        switch (kind) {
            case METEOR_STRIKE -> drawMeteor(g);
            case TIME_WARP_ZONE -> drawTimeWarp(g);
            case TELEPORT_RIFT -> drawTeleportRift(g);
        }
        g.dispose();
    }

    private void drawMeteor(Graphics2D g) {
        int ix = (int) Math.round(x);
        int iy = (int) Math.round(y);
        if (detonated) {
            int alpha = Math.clamp(flashTicks * 16, 0, 220);
            int burstR = radius + (14 - flashTicks) * 2;
            g.setColor(new Color(142, 58, 232, alpha / 2));
            g.fillOval(ix - burstR, iy - burstR, burstR * 2, burstR * 2);
            g.setColor(new Color(255, 200, 90, alpha));
            g.setStroke(new BasicStroke(3f));
            g.drawOval(ix - burstR, iy - burstR, burstR * 2, burstR * 2);
            return;
        }

        double progress = Math.clamp((double) age / Math.max(1, warningDuration), 0.0, 1.0);
        // Vòng cảnh báo đỏ-vàng thu hẹp dần bên trong vùng nổ
        g.setColor(new Color(230, 46, 77, 45));
        g.fillOval(ix - radius, iy - radius, radius * 2, radius * 2);
        g.setColor(new Color(255, 110, 130, 210));
        g.setStroke(new BasicStroke(2f));
        g.drawOval(ix - radius, iy - radius, radius * 2, radius * 2);

        int innerR = (int) Math.round(radius * progress);
        g.setColor(new Color(245, 200, 86, 175));
        g.drawOval(ix - innerR, iy - innerR, innerR * 2, innerR * 2);

        // Thiên thạch lao từ trên trái xuống tâm vùng cảnh báo
        double startX = x - 140;
        double startY = y - 280;
        int mx = (int) Math.round(startX + (x - startX) * progress);
        int my = (int) Math.round(startY + (y - startY) * progress);
        int frame = (age / 4) % 2 + 1;
        g.drawImage(getMeteorFrame(frame), mx - 36, my - 36, 72, 72, null);
    }

    private void drawTimeWarp(Graphics2D g) {
        if (cachedAssets == null) return;
        float alpha = age < 12 ? age / 12.0f
                : (age > warningDuration + activeDuration - 15
                ? Math.max(0f, (warningDuration + activeDuration - age) / 15.0f) : 0.78f);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.clamp(alpha, 0f, 1f)));
        g.rotate(spinAngle, x, y);
        int size = radius * 2;
        BufferedImage img = cachedAssets.getImage("monster/chronos_warp_zone");
        g.drawImage(img, (int) Math.round(x - radius), (int) Math.round(y - radius), size, size, null);
    }

    private void drawTeleportRift(Graphics2D g) {
        if (cachedAssets == null) return;
        double pulse = 0.85 + 0.15 * Math.sin(age * 0.25);
        int w = (int) Math.round(120 * pulse);
        int h = (int) Math.round(144 * pulse);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.88f));
        BufferedImage img = cachedAssets.getImage("monster/chronos_teleport_rift");
        g.drawImage(img, (int) Math.round(x - w / 2.0), (int) Math.round(y - h / 2.0), w, h, null);
    }

    // Tham chiếu nhẹ AssetManager khi GamePanel vẽ hiệu ứng
    private game.AssetManager cachedAssets;

    public ChronoSkillEffect bindAssets(game.AssetManager assets) {
        this.cachedAssets = assets;
        return this;
    }

    private BufferedImage getMeteorFrame(int frame) {
        if (cachedAssets == null) {
            return new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        }
        return cachedAssets.getImage("projectile/chronos_meteor_" + frame);
    }
}
