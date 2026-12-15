package entity.monster;


import view.Viewport;
import entity.DanmakuProjectile;
import entity.Projectile;
import game.GamePanel;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * Thực thể phụ có thanh máu riêng do Siêu Boss {@link ChronosOverlordBoss} triệu hồi trên sân:
 * <ul>
 *     <li>{@link NodeKind#SHIELD_ANCHOR}: Lõi khiên quay quanh Boss — khi còn ít nhất 1 lõi sống,
 *         {@link ChronosOverlordBoss} bật Khiên Thời Không miễn nhiễm sát thương.</li>
 *     <li>{@link NodeKind#HEALING_PYLON}: Trụ Đồng Hồ đặt trên sân liên tục hồi máu cho Boss và
 *         định kỳ triệu hồi quái phụ gây áp lực buộc người chơi phải bắn phá trước.</li>
 * </ul>
 */
public class ChronoMinionNode extends Monster {

    public enum NodeKind {
        SHIELD_ANCHOR("LÕI KHIÊN", new Color(76, 240, 255)),
        HEALING_PYLON("TRỤ HỒI MÁU", new Color(61, 232, 158));

        public final String label;
        public final Color tetherColor;

        NodeKind(String label, Color tetherColor) {
            this.label = label;
            this.tetherColor = tetherColor;
        }
    }

    protected final NodeKind nodeKind;
    protected final ChronosOverlordBoss owner;

    protected double orbitAngle;
    protected double orbitRadius = 112.0;
    protected int healTimer = 0;
    protected int summonTimer = 0;
    protected int attackTimer = 0;
    protected int pulseTick = 0;

    public ChronoMinionNode(
            GamePanel gp,
            ChronosOverlordBoss owner,
            NodeKind nodeKind,
            int x,
            int y,
            double initialOrbitAngle
    ) {
        super(gp, x, y);
        this.owner = owner;
        this.nodeKind = nodeKind;
        this.orbitAngle = initialOrbitAngle;
        this.boundToPavement = false;
        this.speed = 0;
        this.attackPower = 0;
        this.animationRate = 14;
        this.moving = true; // Giữ spriteNum luân phiên 1 <-> 2 để lõi/trụ nhấp nháy

        if (nodeKind == NodeKind.SHIELD_ANCHOR) {
            this.maxHp = this.hp = 120;
            this.drawSize = 48;
            this.solidArea = new Rectangle(6, 6, 36, 36);
            this.coinReward = 250;
        } else {
            this.maxHp = this.hp = 160;
            this.drawSize = 72;
            this.solidArea = new Rectangle(14, 14, 44, 50);
            this.coinReward = 400;
        }
    }

    public NodeKind getNodeKind() {
        return nodeKind;
    }

    public ChronosOverlordBoss getOwner() {
        return owner;
    }

    @Override
    public boolean canDamageGate() {
        return gp.gameState == game.GameState.WORKSHOP;
    }

    @Override
    public void move() {
        // Node tự cập nhật vị trí quỹ đạo (SHIELD_ANCHOR) hoặc đứng cố định trên sân (HEALING_PYLON)
        dx = 0;
        dy = 0;
    }

    @Override
    public void knockbackFrom(double sourceX, double sourceY, int distance) {
        // Lõi khiên và Trụ đồng hồ không bị đẩy lùi
    }

    @Override
    public void setAction() {
        pulseTick++;
        if (owner == null || !owner.alive) {
            alive = false;
            return;
        }

        if (nodeKind == NodeKind.SHIELD_ANCHOR) {
            updateAnchorOrbit();
        } else {
            updatePylonHealingAndSummon();
        }
    }

    /** Lõi Khiên quay đều quanh tâm Siêu Boss và bắn đạn nhắm mục tiêu định kỳ. */
    protected void updateAnchorOrbit() {
        orbitAngle += 0.036;
        double cx = owner.getCenterX() + Math.cos(orbitAngle) * orbitRadius;
        double cy = owner.getCenterY() + Math.sin(orbitAngle) * orbitRadius;
        x = (int) Math.round(cx - solidArea.x - solidArea.width / 2.0);
        y = (int) Math.round(cy - solidArea.y - solidArea.height / 2.0);

        if (++attackTimer >= 85) {
            attackTimer = 0;
            double[] target = owner.getTargetCenter();
            double aim = Math.atan2(target[1] - cy, target[0] - cx);
            DanmakuProjectile proj = new DanmakuProjectile(
                    gp, cx, cy, aim, 3.6, Projectile.Team.ENEMY_SIDE, "projectile/danmaku_orb_blue", false, 2
            )
                    .setMotion(0.0, 0.0, 1.5, 6.2)
                    .setPassesOverDefenses(false, false)
                    .setWorkshopGateDamage(2)
                    .setCoreHitboxSize(8)
                    .setRenderSize(26);
            gp.world.projectiles().add(proj);
        }
    }

    /** Trụ Hồi Máu định kỳ hồi +35 HP cho Boss, gọi đệ hộ vệ và bắn chùm sao 4 hướng. */
    protected void updatePylonHealingAndSummon() {
        if (++healTimer >= 75) {
            healTimer = 0;
            if (owner.alive && owner.hp < owner.maxHp) {
                owner.hp = Math.min(owner.maxHp, owner.hp + 35);
            }
        }
        if (++summonTimer >= 200) {
            summonTimer = 0;
            if (gp.waveManager.getMonsters().size() < 16) {
                int spawnX = Math.clamp(x - 24, 220, Viewport.WIDTH - 96);
                int spawnY = Math.clamp(y, 120, 420);
                gp.waveManager.spawnMinion(new Monster(gp, MonsterType.DEADLINE_GHOST, spawnX, spawnY));
            }
        }
        if (++attackTimer >= 95) {
            attackTimer = 0;
            double cx = getCenterX();
            double cy = getCenterY();
            double base = pulseTick * 0.04;
            for (int i = 0; i < 4; i++) {
                double ang = base + i * (Math.PI / 2.0);
                DanmakuProjectile star = new DanmakuProjectile(
                        gp, cx, cy, ang, 2.9, Projectile.Team.ENEMY_SIDE, "projectile/danmaku_star_gold", false, 2
                )
                        .setMotion(0.012, 0.01, 1.5, 6.0)
                        .setPassesOverDefenses(false, false)
                        .setWorkshopGateDamage(2)
                        .setCoreHitboxSize(8)
                        .setRenderSize(26);
                gp.world.projectiles().add(star);
            }
        }
    }

    @Override
    public void draw(Graphics2D g2) {
        if (!alive) return;

        Graphics2D g = (Graphics2D) g2.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // 1. Vẽ tia liên kết năng lượng từ Node về Siêu Boss
        if (owner != null && owner.alive) {
            int nx = (int) Math.round(getCenterX());
            int ny = (int) Math.round(getCenterY());
            int ox = (int) Math.round(owner.getCenterX());
            int oy = (int) Math.round(owner.getCenterY());
            int alpha = (int) (135 + 65 * Math.sin(pulseTick * 0.16));
            Color c = nodeKind.tetherColor;
            g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.clamp(alpha, 40, 230)));
            g.setStroke(new BasicStroke(nodeKind == NodeKind.SHIELD_ANCHOR ? 2.5f : 3.0f,
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(nx, ny, ox, oy);
        }

        // 2. Vẽ sprite Lõi Khiên (48x48) hoặc Trụ Hồi Máu (72x72)
        String key = (nodeKind == NodeKind.SHIELD_ANCHOR
                ? "monster/chronos_anchor_"
                : "monster/chronos_pylon_") + spriteNum;
        BufferedImage img = gp.assets.getImage(key);
        int bob = (nodeKind == NodeKind.SHIELD_ANCHOR) ? (int) Math.round(Math.sin(pulseTick * 0.12) * 3) : 0;
        g.drawImage(img, x, y + bob, drawSize, drawSize, null);

        // 3. Vẽ thanh máu & nhãn loại node
        int barW = drawSize;
        int barY = y + bob - 10;
        g.setColor(new Color(18, 20, 30, 215));
        g.fillRect(x - 1, barY - 1, barW + 2, 7);
        g.setColor(new Color(65, 32, 42));
        g.fillRect(x, barY, barW, 5);
        g.setColor(nodeKind.tetherColor);
        g.fillRect(x, barY, (int) Math.round(barW * Math.clamp((double) hp / maxHp, 0.0, 1.0)), 5);

        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
        int tw = g.getFontMetrics().stringWidth(nodeKind.label);
        int tx = x + (drawSize - tw) / 2;
        g.setColor(Color.BLACK);
        g.drawString(nodeKind.label, tx + 1, barY - 3);
        g.setColor(nodeKind.tetherColor);
        g.drawString(nodeKind.label, tx, barY - 4);
        g.dispose();
    }
}
