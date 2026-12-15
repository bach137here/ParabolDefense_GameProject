package entity;


import view.Viewport;
import game.GamePanel;
import game.SoundEffect;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;

/** Cổng Parabol và hàng rào dọc theo mép trái của sân. */
public class ParabolGate extends Entity {

    private static final int DRAW_WIDTH = 200;
    private static final int DRAW_HEIGHT = 630;
    private static final int SPRITE_WIDTH = 724;
    private static final int SPRITE_HEIGHT = 2172;

    private final List<Rectangle> structureHitboxes;

    /** Lối đi giữa hai chân trụ, kéo dài vào sân. */
    private final Rectangle interactZone;

    public ParabolGate(GamePanel gp) {
        super(gp);
        // Ảnh có lề trong suốt và phần hàng rào kéo dài đến mép trên, dưới của sân.
        this.x = -5;
        this.y = -40;
        this.maxHp = 100;
        this.hp = maxHp;
        this.speed = 0;

        // Vùng vòm cổng có thể nhận sát thương.
        this.solidArea = spriteBounds(110, 640, 433, 1482);
        this.solidArea.translate(-x, -y);

        // Tọa độ chân trụ và hàng rào trên ảnh gốc Gate_1.png.
        Rectangle rearPillar = spriteBounds(260, 893, 433, 1012);
        Rectangle frontPillar = spriteBounds(300, 1338, 433, 1482);
        int fenceLeft = spriteX(220);
        int fenceRight = spriteX(363);
        int openingTop = rearPillar.y + rearPillar.height;
        int openingBottom = frontPillar.y;
        this.structureHitboxes = List.of(
                new Rectangle(fenceLeft, 0, fenceRight - fenceLeft, openingTop),
                rearPillar,
                frontPillar,
                new Rectangle(fenceLeft, openingBottom, fenceRight - fenceLeft, Viewport.HEIGHT - openingBottom)
        );
        this.interactZone = new Rectangle(fenceRight, openingTop, 96, openingBottom - openingTop);
    }

    private Rectangle spriteBounds(int left, int top, int right, int bottom) {
        int worldX = spriteX(left);
        int worldY = spriteY(top);
        return new Rectangle(worldX, worldY, spriteX(right) - worldX, spriteY(bottom) - worldY);
    }

    private int spriteX(int spriteX) {
        return x + Math.round((float) spriteX * DRAW_WIDTH / SPRITE_WIDTH);
    }

    private int spriteY(int spriteY) {
        return y + Math.round((float) spriteY * DRAW_HEIGHT / SPRITE_HEIGHT);
    }

    public boolean collidesWithStructure(int rx, int ry, int rw, int rh) {
        if (rw <= 0 || rh <= 0) {
            return false;
        }
        int rx2 = rx + rw;
        int ry2 = ry + rh;
        for (int i = 0; i < structureHitboxes.size(); i++) {
            Rectangle o = structureHitboxes.get(i);
            if (o.width > 0 && o.height > 0
                    && rx < o.x + o.width && rx2 > o.x
                    && ry < o.y + o.height && ry2 > o.y) {
                return true;
            }
        }
        return false;
    }

    public boolean collidesWithStructure(Rectangle hitbox) {
        return collidesWithStructure(hitbox.x, hitbox.y, hitbox.width, hitbox.height);
    }

    public Rectangle getInteractZone() {
        return new Rectangle(interactZone);
    }

    public boolean isPlayerNear(Player player) {
        if (player == null) {
            return false;
        }
        int px = player.x + player.solidArea.x;
        int py = player.y + player.solidArea.y;
        int pw = player.solidArea.width;
        int ph = player.solidArea.height;
        return pw > 0 && ph > 0
                && px < interactZone.x + interactZone.width && px + pw > interactZone.x
                && py < interactZone.y + interactZone.height && py + ph > interactZone.y;
    }

    @Override
    public void update() {
        // Cổng đứng yên, không cần di chuyển.
    }

    @Override
    public void takeDamage(int amount) {
        if (gp.isBossTestLocked()) {
            return;
        }
        int previousHp = hp;
        super.takeDamage(amount);
        if (gp.demoShowMode && hp < 1) {
            hp = 1;
            alive = true;
        }
        if (!alive) {
            gp.endBattle(false);
        } else if (hp < previousHp) {
            SoundEffect.play("gate_hit");
        }
    }

    @Override
    public void draw(Graphics2D g2) {
        double ratio = (double) hp / maxHp;
        String imageKey;
        if (ratio > 0.5) {
            imageKey = "gate/Gate_1";
        } else if (ratio > 0.25) {
            imageKey = "gate/Gate_2";
        } else {
            imageKey = "gate/Gate_3";
        }

        BufferedImage image = gp.assets.getImage(imageKey);
        Graphics2D gateG = (Graphics2D) g2.create();
        gateG.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        gateG.drawImage(image, x, y, DRAW_WIDTH, DRAW_HEIGHT, null);
        gateG.dispose();
    }

    @Override
    public void drawDebugHitbox(Graphics2D g2) {
        g2.setColor(new Color(255, 60, 60, 150));
        for (Rectangle obstacle : structureHitboxes) {
            g2.fillRect(obstacle.x, obstacle.y, obstacle.width, obstacle.height);
        }
        Rectangle damageArea = getHitbox();
        g2.setColor(new Color(255, 190, 50, 200));
        g2.drawRect(damageArea.x, damageArea.y, damageArea.width, damageArea.height);
        g2.setColor(new Color(80, 220, 120, 180));
        g2.drawRect(interactZone.x, interactZone.y, interactZone.width, interactZone.height);
    }
}
