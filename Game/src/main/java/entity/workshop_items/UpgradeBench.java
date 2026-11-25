package entity.workshop_items;

import game.GamePanel;

import java.awt.Graphics2D;

public class UpgradeBench extends Items {
    public UpgradeBench(GamePanel gp) {
        super(gp, 131, 144, 239, 47);
    }

    @Override
    public void draw(Graphics2D g2) {
        // Cửa đã được vẽ trong ảnh nền xưởng.
    }
}
