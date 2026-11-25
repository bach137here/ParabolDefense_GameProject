package entity.workshop_items;

import game.GamePanel;

import java.awt.Graphics2D;

public class Door extends Items {
    public Door(GamePanel gp) {
        super(gp, 965, 247, 20, 139);
    }

    @Override
    public void draw(Graphics2D g2) {
        // Cửa đã được vẽ trong ảnh nền xưởng.
    }
}
