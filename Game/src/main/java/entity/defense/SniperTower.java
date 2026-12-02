package entity.defense;

import game.GamePanel;
import item.ItemType;
import entity.Entity;
import entity.monster.Monster;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;
import java.awt.geom.Line2D;
import java.awt.BasicStroke;
import java.awt.Font;

public class SniperTower extends Defense {
    public static final int MAX_HP = 15;
    public static final int COST = 40;
    private int range = 500;
    private int fireInterval = 110;
    private int flashTimer = 0; // Đếm frame đổi sang sprite sniper_tower_2 khi vừa bắn
    private static final int FLASH_DURATION = 12;
    private double criticalChance = 0.45; // 45% cơ hội bắn chí mạng
    private double criticalMultiplier = 2.5; // Bắn chí mạng gây sát thương gấp 2.5 lần
    private int maxPiercing = 3;
    private final Random rng = new Random(); //Xác suất crit
    private Monster aimTarget = null; //Khóa mục tiêu
    private boolean facingLeft = false;
    private int shotStartX, shotStartY, shotEndX, shotEndY;
    private boolean lastShotCrit = false; //Vết đạn
    private final List<int[]> hitPoints = new CopyOnWriteArrayList<>();

    public SniperTower(GamePanel gp, int x, int y) {
        super(gp, x, y, MAX_HP, COST);
        this.attackPower = 10; // Gây sát thương trực tiếp
    }

    @Override
    public ItemType getItemType() {
        return ItemType.SNIPER_TOWER;
    }

    @Override
    public int getRange() {
        return range;
    }

    @Override
    public String getDisplayName() {
        return "Tháp Bắn Tỉa";
    }

    @Override
    protected void onUpgrade() {
        maxHp += 5;
        range += 20;
        fireInterval = Math.max(40, fireInterval - 10);
        attackPower += 3;
        criticalChance = Math.min(0.75, criticalChance + 0.10);
        maxPiercing += 1;
    }

    @Override
    public String getStatusText() {
        return String.format("%s Lv.%d (%d/%d HP, Sát thương %d)",
                getDisplayName(), level, hp, maxHp, attackPower);
    }
    
    @Override
    public void setAction() {
        if(shootCooldown > 0) {
            shootCooldown--;
        }
        if(flashTimer > 0) {
            flashTimer--;

            if(flashTimer == 0) {
                hitPoints.clear(); // Xóa vết đạn sau khi kết thúc flash
            }
        }
        
        aimTarget = findPrimaryTarget(getTargetsInRange());
        if(aimTarget == null) {
            return;
        }

        facingLeft = aimTarget.getCenterX() < getCenterX();

        if(shootCooldown > 0) {
            return;
        }
        
        // Bắn vào mục tiêu chính
        shootAt(aimTarget);
        shootCooldown = fireInterval;
        flashTimer = FLASH_DURATION;
    }

    @Override
    public void draw(Graphics2D g2) {
        if(gp.debugMode){
            drawRange(g2, new Color(255, 199, 60, 24), new Color(255, 190, 60, 110));
        }

        String imageKey = (flashTimer > 0) ? "defense/sniper_tower_2" : "defense/sniper_tower_1";
        BufferedImage image = gp.assets.getImage(imageKey);

        if(facingLeft) {
            g2.drawImage(image, x + gp.tileSize, y, -gp.tileSize, gp.tileSize, null); // Lật hình ảnh sang trái
        } else {
            g2.drawImage(image, x, y, gp.tileSize, gp.tileSize, null); // Vẽ hình ảnh bình thường
        }

        if(flashTimer == 0 && aimTarget != null && aimTarget.alive) {
            drawAimLaser(g2);
        }

        if(flashTimer > 0) {
            drawShotTracer(g2);
        }

        drawHpBar(g2);
    }

    private void drawAimLaser(Graphics2D g2) {
        Graphics2D fx = (Graphics2D) g2.create();
        int startX = (int)Math.round(getCenterX());
        int startY = (int)Math.round(getCenterY());

        int targetX = (int)Math.round(aimTarget.getCenterX());
        int targetY = (int)Math.round(aimTarget.getCenterY());

        double readyRatio = 1.0 - Math.min(1.0, (double)shootCooldown / fireInterval); // Tỷ lệ sẵn sàng bắn (0.0 đến 1.0)
        int alpha = (int)(readyRatio * 255);
        fx.setColor(new Color(255, 65, 65, alpha));
        
        if(shootCooldown > 25){
            fx.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10.0f, new float[]{6.0f, 6.0f}, 0.0f));
        } else {
            fx.setStroke(new BasicStroke(1.2f));
        }
        fx.drawLine(startX, startY, targetX, targetY);
        fx.setStroke(new BasicStroke(1.2f));
        fx.drawOval(targetX - 6, targetY - 6, 12, 12); //Vẽ vòng tròn xung quanh mục tiêu

        fx.dispose();
    }

    private void drawShotTracer(Graphics2D g2) {
        Graphics2D fx = (Graphics2D) g2.create();
        float alpha = (float)flashTimer / FLASH_DURATION; // Tỷ lệ mờ dần theo thời gian
        Color glowColor;
        if(lastShotCrit) {
            glowColor = new Color(255, 215, 0, (int)(alpha * 255)); // Vàng cho bắn chí mạng
        } else {
            glowColor = new Color(255, 65, 65, Math.round(alpha * 190)); // Đỏ cho bắn thường
        }
        
        fx.setColor(glowColor);
        fx.setStroke(new BasicStroke(lastShotCrit ? 5.5f : 4.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        fx.drawLine(shotStartX, shotStartY, shotEndX, shotEndY);

        fx.setColor(new Color(255,255,255, Math.round(245*alpha)));
        fx.setStroke(new BasicStroke(lastShotCrit ? 2.2f : 1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        fx.drawLine(shotStartX, shotStartY, shotEndX, shotEndY);

        int radius = 4 + (FLASH_DURATION - flashTimer); // Tăng dần bán kính theo thời gian
        fx.setColor(glowColor);
        fx.setStroke(new BasicStroke(1.5f));

        // Vẽ các vòng tròn tại các điểm trúng đạn
        for(int[] point : hitPoints) {
            int hitX = point[0];
            int hitY = point[1];
            fx.drawOval(hitX - radius, hitY - radius, radius * 2, radius * 2);
        }

        // Vẽ chữ "CRIT!" nếu bắn chí mạng
        if(lastShotCrit && !hitPoints.isEmpty()) {
            int[] prmaryHitPoint = hitPoints.get(0);
            int drifty = FLASH_DURATION - flashTimer; // Hiệu ứng nhấp nhô
            int textX = prmaryHitPoint[0] - 16;
            int textY = prmaryHitPoint[1] - 20 - drifty;
            fx.setFont(new Font("SansSerif", Font.BOLD, 12));
            // Vẽ bóng chữ để tạo hiệu ứng nổi
            fx.setColor(new Color(20, 16, 10, Math.round(alpha * 220)));
            fx.drawString("CRIT!", textX + 1, textY + 1);

            // Vẽ chữ chính
            fx.setColor(new Color(255, 215, 0, Math.round(alpha * 255)));
            fx.drawString("CRIT!", textX, textY);
        }

        fx.dispose();
    }

    private void shootAt(Monster primaMonster){
        double startX = getCenterX();
        double startY = getCenterY();
        double vx = primaMonster.getCenterX() - startX;
        double vy = primaMonster.getCenterY() - startY;
        double dist = Math.hypot(vx, vy);
        if(dist == 0) return;

        double dirX = vx/dist;
        double dirY = vy/dist;

        double rayEndX = startX + dirX * range;
        double rayEndY = startY + dirY * range;

        Line2D.Double ray = new Line2D.Double(startX, startY, rayEndX, rayEndY);
        
        boolean isCritical = rng.nextDouble() < criticalChance;

        int primaryDamage = isCritical ? (int)Math.round(attackPower * criticalMultiplier) : attackPower;
        int pierceDamage = Math.max(1, (int)(primaryDamage * 0.7)); // Sát thương xuyên giảm 30%

        List<Monster> piercingTargets = getPiercingTargets(primaMonster, ray, startX, startY, dirX, dirY);
        hitPoints.clear();

        int primaryHitX = (int)Math.round(primaMonster.getCenterX());
        int primaryHitY = (int)Math.round(primaMonster.getCenterY());

        hitPoints.add(new int[]{primaryHitX, primaryHitY}); // Thêm thông tin vết đạn của mục tiêu chính

        primaMonster.takeDamage(primaryDamage);

        double maxProj = (primaryHitX - startX) * dirX + (primaryHitY - startY) * dirY;
        int endX = (int)Math.round(startX + dirX * maxProj);
        int endY = (int)Math.round(startY + dirY * maxProj);

        int extraHits = Math.min(maxPiercing - 1, piercingTargets.size()); // Số lượng quái vật bị xuyên tối đa là maxPiercing - 1 (vì đã có 1 mục tiêu chính)


        for(int i = 0; i < extraHits; i++) {
            Monster monster = piercingTargets.get(i);
            int pierceHitX = (int)Math.round(monster.getCenterX());
            int pierceHitY = (int)Math.round(monster.getCenterY());
            hitPoints.add(new int[]{pierceHitX, pierceHitY}); // Thêm thông tin vết đạn của quái vật bị xuyên
            monster.takeDamage(pierceDamage);
            double proj = (pierceHitX - startX) * dirX + (pierceHitY - startY) * dirY;
            if(proj > maxProj) {
                maxProj = proj;
                endX = pierceHitX;
                endY = pierceHitY;
            }
        }

        shotStartX = (int)Math.round(startX);
        shotStartY = (int)Math.round(startY);
        shotEndX = endX;
        shotEndY = endY;
        lastShotCrit = isCritical;
    }

    //Hàm tạo danh sách quái vật bị nhận sát thương xuyên
    private List<Monster> getPiercingTargets(Monster primaryTarget, Line2D.Double ray, double startX, double startY, double dirX, double dirY) {
        List<Monster> piercingTargets = new ArrayList<>();

        for (Monster monster : getTargetsInRange()) {
            if(monster == primaryTarget) {
                continue; // Bỏ qua mục tiêu chính
            }

            double projectionLength = ((monster.getCenterX() - startX) * dirX + (monster.getCenterY() - startY) * dirY);
            if(projectionLength < 0 || projectionLength > range) {
                continue; // Quái vật nằm ngoài đoạn thẳng từ tháp đến mục tiêu chính, ngược hướng với mục tiêu chính hoặc quá xa
            }

            Rectangle hitbox = monster.getHitbox();
            hitbox.grow(4,4); // Mở rộng hitbox để dễ dàng phát hiện va chạm

            if (ray.intersects(hitbox)) {
                piercingTargets.add(monster);
            }
        }

        piercingTargets.sort(Comparator.comparingDouble(m -> (m.getCenterX()-startX)*(m.getCenterX()-startX) + (m.getCenterY()-startY)*(m.getCenterY()-startY))); // Sắp xếp theo khoảng cách từ tháp đến quái vật
        if (piercingTargets.size() > maxPiercing) {
            piercingTargets = piercingTargets.subList(0, maxPiercing);
        }

        return piercingTargets;
    }

    public List<Monster> getTargetsInRange() {
        List<Monster> targets = new ArrayList<>();
        for (Monster monster : gp.waveManager.getMonsters()) {
            if (monster.alive && isInRange(monster)) {
                targets.add(monster);
            }
        }
        return targets;
    }

    public boolean isInRange(Monster monster) {

        if(monster == null || !monster.alive) {
            return false;
        }

        double dx = monster.getCenterX() - getCenterX();
        double dy = monster.getCenterY() - getCenterY();
        double distance = Math.sqrt(dx * dx + dy * dy);

        return distance <= range;
    }

    public Monster findPrimaryTarget(List<Monster> targets) {
        if (targets.isEmpty()) {
            return null;
        }

        // Sắp xếp các quái vật ưu tiên theo khoảng máu  cách từ gần đến xa cổng
        targets.sort(
            Comparator.comparingInt((Monster m) -> m.hp).reversed().thenComparingDouble(Monster::getCenterX));

        Monster primaryTarget = targets.get(0); // Quái vật gần nhất
        
        return primaryTarget;
    }

}
