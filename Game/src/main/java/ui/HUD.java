package ui;

import entity.Player;
import game.GamePanel;

import java.awt.Color;
import java.awt.Graphics2D;

/** Vẽ giao diện: thanh HP người chơi. HP cổng, điểm, wave sẽ thêm khi có dữ liệu. */
public class HUD {
    private static final int BAR_X = 16;
    private static final int BAR_Y = 16;
    private static final int BAR_WIDTH = 200;
    private static final int BAR_HEIGHT = 18;

    private final GamePanel gp;

    public HUD(GamePanel gp) {
        this.gp = gp;
    }

    public void draw(Graphics2D g2) {
        Player player = gp.player;
        double ratio = (double) player.hp / player.maxHp;

        g2.setColor(new Color(0, 0, 0, 160));
        g2.fillRect(BAR_X - 2, BAR_Y - 2, BAR_WIDTH + 4, BAR_HEIGHT + 4);
        g2.setColor(ratio > 0.3 ? new Color(60, 200, 90) : new Color(220, 60, 60));
        g2.fillRect(BAR_X, BAR_Y, (int) (BAR_WIDTH * ratio), BAR_HEIGHT);

        g2.setColor(Color.white);
        g2.setFont(g2.getFont().deriveFont(14f));
        g2.drawString("HP " + player.hp + "/" + player.maxHp, BAR_X + 6, BAR_Y + 14);
    }
}
