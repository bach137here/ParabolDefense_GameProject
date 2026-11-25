package entity;

import game.GamePanel;
import game.GameState;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Cổng Parabol HUST ở lối vào bên trái bản đồ (góc nhìn top-down 3/4).
 * - Đỉnh vòm hướng thẳng lên trên theo phối cảnh 2.5D khớp với sân trường.
 * - Hai chân đế đá nằm thẳng hàng dọc trên cùng một tọa độ x ở mép đường nhựa.
 */
public class ParabolGate extends Entity {

    public static final int DRAW_WIDTH = 90;
    public static final int DRAW_HEIGHT = 250;

    /** Hai chân đế đá thẳng hàng dọc (cùng tọa độ x). */
    private final List<Rectangle> pillarHitboxes;

    /** Vùng trên sân lát đá cho phép Player đứng gần để bấm E vào Xưởng. */
    private final Rectangle interactZone;

    public ParabolGate(GamePanel gp) {
        super(gp);
        this.x = 40;
        this.y = (gp.screenHeight - DRAW_HEIGHT) / 2;
        this.maxHp = 100;
        this.hp = maxHp;
        this.speed = 0;

        // Vùng cổng dọc theo mép đường bên trái để quái tiếp cận và tấn công.
        this.solidArea = new Rectangle(4, 87, 74, 273);


        this.pillarHitboxes = List.of(
                new Rectangle(x + 4, y + 87, 60, 65),   // Chân trụ sau (trên đường bên trái)
                new Rectangle(x + 4, y + 295, 60, 65)   // Chân trụ trước (cùng tọa độ x với trụ sau)
        );

        // Vùng đứng trên sân lát đá ngay cạnh lối cổng để tương tác (E).
        this.interactZone = new Rectangle(102, y + 120, 96, 220);
    }

    public boolean collidesWithPillars(Rectangle hitbox) {
        for (Rectangle pillar : pillarHitboxes) {
            if (pillar.intersects(hitbox)) {
                return true;
            }
        }
        return false;
    }

    public Rectangle getInteractZone() {
        return new Rectangle(interactZone);
    }

    public boolean isPlayerNear(Player player) {
        Rectangle hitbox = new Rectangle(player.solidArea);
        hitbox.translate(player.x, player.y);
        return interactZone.intersects(hitbox);
    }

    public int getRenderBaselineY() {
        // Mép dưới chân trụ trước làm mốc Y-sorting để vòm cổng che đúng chiều sâu top-down.
        return y + DRAW_HEIGHT - 8;
    }

    @Override
    public void update() {
        // Cổng đứng yên, không cần di chuyển.
    }

    @Override
    public void takeDamage(int amount) {
        super.takeDamage(amount);
        if (!alive) {
            gp.gameState = GameState.GAME_OVER;
        }
    }

    @Override
    public void draw(Graphics2D g2) {
        double ratio = (double) hp / maxHp;
        String imageKey;
        if (ratio > 0.5) {
            imageKey = "gate/parabol_gate_hust";
        } else if (ratio > 0.25) {
            imageKey = "gate/parabol_gate_hust_damaged";
        } else {
            imageKey = "gate/parabol_gate_hust_critical";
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
        for (Rectangle pillar : pillarHitboxes) {
            g2.fillRect(pillar.x, pillar.y, pillar.width, pillar.height);
        }
        g2.setColor(new Color(80, 220, 120, 180));
        g2.drawRect(interactZone.x, interactZone.y, interactZone.width, interactZone.height);
    }
}
