package entity;

import game.GamePanel;
import java.awt.Graphics2D;
import java.awt.Rectangle;

public class ParabolGate extends Entity {

    private static final int WIDTH = 168;
    private static final int HEIGHT = 504;

    public ParabolGate(GamePanel gp) {
        super(gp);

        x = 20;
        y = 92;

        maxHp = 100;
        hp = maxHp;

        speed = 0;

        solidArea = new Rectangle(0, 0, WIDTH, HEIGHT);
    }

    @Override
    public void update() {
        // Cổng đứng yên, không cần di chuyển.
    }

    @Override
    public void draw(Graphics2D g2) {
        g2.drawImage(
            gp.assets.getImage("gate/parabol-gate-courtyard"),
            x, y, WIDTH, HEIGHT, null
        );
    }
}