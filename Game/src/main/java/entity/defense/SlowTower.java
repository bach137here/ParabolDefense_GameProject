package entity.defense;



import entity.combat.TargetScan;
import view.Viewport;
import entity.Projectile;
import entity.monster.Monster;
import game.GamePanel;
import game.SoundEffect;
import item.ItemType;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

public class SlowTower extends Defense {
    public static final int MAX_HP = 15;
    public static final int COST = 25;
    private int range = 200;
    private int fireInterval = 60;
    private double slowFactor = 0.55;   // Giảm còn 55% tốc độ
    private int slowDuration = 150;     // 2.5 giây (60 FPS)
    private int flashTimer = 0;         // Đếm frame đổi sang sprite slow_tower_2 khi vừa bắn

    public SlowTower(GamePanel gp, int x, int y) {
        super(gp, x, y, MAX_HP, COST);
        this.attackPower = 0; // Không gây sát thương trực tiếp
    }

    @Override
    public ItemType getItemType() {
        return ItemType.SLOW_TOWER;
    }

    @Override
    public int getRange() {
        return range;
    }

    @Override
    public String getDisplayName() {
        return "Tháp làm chậm";
    }

    @Override
    protected void onUpgrade() {
        maxHp += 6;
        range += 25;
        fireInterval = Math.max(30, fireInterval - 10);
        slowFactor = Math.max(0.35, slowFactor - 0.1);
        slowDuration += 30;
    }

    @Override
    public String getStatusText() {
        return String.format("%s Lv.%d (%d/%d HP, Chậm %.0f%%)",
                getDisplayName(), level, hp, maxHp, (1.0 - slowFactor) * 100);
    }

    @Override
    public void setAction() {
        if (shootCooldown > 0) {
            shootCooldown--;
        }
        if (flashTimer > 0) {
            flashTimer--;
        }
        if (shootCooldown > 0) {
            return;
        }

        Monster target = findTarget();
        if (target == null) {
            return;
        }

        double vx = target.getCenterX() - getCenterX();
        double vy = target.getCenterY() - getCenterY();
        double dist = Math.hypot(vx, vy);
        if (dist == 0) {
            return;
        }

        int spawnX = (int) Math.round(getCenterX() - Viewport.TILE / 2.0);
        int spawnY = (int) Math.round(getCenterY() - Viewport.TILE / 2.0);
        gp.world.projectiles().add(new Projectile(
                gp, spawnX, spawnY, vx / dist, vy / dist,
                Projectile.Team.PLAYER_SIDE, "projectile/ice_shot_", true,
                7, attackPower, slowFactor, slowDuration
        ));
        shootCooldown = fireInterval;
        SoundEffect.play("shoot_electric");
        flashTimer = 10;
    }

    @Override
    public void draw(Graphics2D g2) {
        if (gp.debugMode) {
            drawRange(g2, new Color(80, 210, 255, 28), new Color(80, 210, 255, 110));
        }
        String imageKey = (flashTimer > 0) ? "defense/slow_tower_2" : "defense/slow_tower_1";
        BufferedImage image = gp.assets.getImage(imageKey);
        int spriteSize = 62;
        drawTowerSprite(g2, image, spriteSize, false);
        drawHpBar(g2, towerSpriteY(spriteSize));
    }

    /** Điểm cộng cho quái đã bị làm chậm: đủ lớn để mọi quái chưa chậm luôn được chọn trước. */
    private static final double SLOWED_PENALTY = 1_000_000.0;

    /** Ưu tiên quái chưa bị làm chậm, sau đó tới quái gần tháp nhất. */
    private Monster findTarget() {
        return TargetScan.best(gp.waveManager.getMonsters(), getCenterX(), getCenterY(), range,
                monster -> (monster.isSlowed() ? SLOWED_PENALTY : 0.0)
                        + TargetScan.distanceTo(monster, getCenterX(), getCenterY()));
    }
}
