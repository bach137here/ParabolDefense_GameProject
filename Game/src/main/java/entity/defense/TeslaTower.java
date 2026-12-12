package entity.defense;


import view.Viewport;
import game.GamePanel;
import game.SoundEffect;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import item.ItemType;
import entity.monster.Monster;

import java.awt.Color;
import java.awt.Graphics2D;

public class TeslaTower extends Defense {
    public static final int MAX_HP = 20;
    public static final int COST = 50;
    private int range = 160;
    private int fireInterval = 55;
    private int maxTargets = 3; // Số lượng mục tiêu tối đa có thể tấn công cùng lúc
    private int flashTimer = 0; // Đếm frame đổi sang sprite tesla_tower_2 khi vừa bắn

    private final List<int[]> activeArcs = new ArrayList<>();

    public TeslaTower(GamePanel gp, int x, int y) {
        super(gp, x, y, MAX_HP, COST);
        this.attackPower = 3; // Gây sát thương trực tiếp
    }

    @Override
    public ItemType getItemType() {
        return ItemType.TESLA_TOWER;
    }

    @Override
    public int getRange() {
        return range;
    }

    @Override
    public String getDisplayName() {
        return "Tháp Tesla";
    }

    @Override
    protected void onUpgrade() {
        maxHp += 10;
        range += 20;
        fireInterval = Math.max(35, fireInterval - 8);
        attackPower += 2;
        maxTargets += 1; // Tăng số lượng mục tiêu tối đa có thể tấn công cùng lúc
    }

    @Override
    public String getStatusText() {
        return String.format("%s Lv.%d (%d/%d HP, Sát thương %d)",
                getDisplayName(), level, hp, maxHp, attackPower);
    }
    
    @Override
    public void draw(Graphics2D g2) {
        String imageKey = (flashTimer > 0) ? "defense/tesla_tower_2" : "defense/tesla_tower_1";
        BufferedImage image = gp.assets.getImage(imageKey);
        int spriteSize = 62;
        int spriteTop = towerSpriteY(spriteSize);
        drawTowerSprite(g2, image, spriteSize, false);
        if(flashTimer >0 && !activeArcs.isEmpty()) {
            Graphics2D arcG = (Graphics2D) g2.create();
            int  startX =(int) Math.round(getCenterX());
            int startY = spriteTop + Math.round(spriteSize * 10 / (float) Viewport.TILE);
            for(int[] target : activeArcs) {
                int midX = (startX + target[0]) / 2 + ((flashTimer % 2 == 0) ? 5 : -5); // Tạo hiệu ứng nhấp nháy
                int midY = (startY + target[1]) / 2 + ((flashTimer % 2 == 0) ? 5 : -5);
                arcG.setColor(new Color(13, 220, 255, 145));
                arcG.setStroke(new java.awt.BasicStroke(3));
                arcG.drawLine(startX, startY, midX, midY);
                arcG.drawLine(midX, midY, target[0], target[1]);

                arcG.setColor(java.awt.Color.WHITE);
                arcG.setStroke(new java.awt.BasicStroke(1.2f));
                arcG.drawLine(startX, startY, midX, midY);
                arcG.drawLine(midX, midY, target[0], target[1]);
            }

            arcG.dispose();
        }
        drawHpBar(g2, spriteTop);
    }

    @Override
    public void setAction() {
        if (shootCooldown > 0) {
            shootCooldown--;
        }
        if (flashTimer > 0) {
            flashTimer--;
            if(flashTimer == 0) {
                // Khi flashTimer về 0, xóa các tia điện
                activeArcs.clear();
            }
        }

        if(shootCooldown > 0) {
            return; // Nếu đang trong thời gian cooldown, không thực hiện hành động bắn
        }

        List<Monster> targets = findTargetsInRange();
        if (targets.isEmpty()) {
            return;
        }

        activeArcs.clear(); // Xóa các tia điện cũ trước khi tạo mới
        int targetsToAttack = Math.min(maxTargets, targets.size());
        for (int i = 0; i < targetsToAttack; i++) {
            Monster target = targets.get(i);
            if (target != null) {
                target.takeDamage(attackPower);
                activeArcs.add(new int[]{(int) Math.round(target.getCenterX()), (int) Math.round(target.getCenterY())});
            }
        }

        shootCooldown = fireInterval;
        SoundEffect.play("shoot_electric");
        flashTimer = 10;

    }

    public List<Monster> findTargetsInRange() {
        List <Monster> targets = new ArrayList<>();

        for(Monster monster : gp.waveManager.getMonsters()) {
            if(!monster.isAlive()
                    || (monster instanceof entity.monster.Specialist s && s.airborne())){
                continue;
            }
            double distance = Math.hypot(monster.getCenterX() - getCenterX(), monster.getCenterY() - getCenterY());
            if(distance <= range) {
                targets.add(monster);
            }
        }

        targets.sort(Comparator.comparingDouble(m -> Math.hypot(m.getCenterX() - getCenterX(), m.getCenterY() - getCenterY())));
        return targets;

    }
}
