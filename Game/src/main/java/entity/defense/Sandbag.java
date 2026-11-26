package entity.defense;
import game.GamePanel;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.Rectangle;

public class Sandbag extends Defense {

    public static final int MAX_HP = 25;
    public static final int COST = 10;

    public Sandbag(GamePanel gp, int x, int y) {
        super(gp, x, y, MAX_HP, COST, new Rectangle(4, 14, 40, 30));
    }

    @Override
    public void draw(Graphics2D g2) {
        String imageKey = ((double) hp / maxHp > 0.5) ? "defense/sandbag_1" : "defense/sandbag_2";
        BufferedImage image = gp.assets.getImage(imageKey);

        // Vẽ từ góc trên-trái (x, y) để hình trùng khít với solidArea
        g2.drawImage(image, x, y, gp.tileSize, gp.tileSize, null);
        drawHpBar(g2);
    }
    
}
