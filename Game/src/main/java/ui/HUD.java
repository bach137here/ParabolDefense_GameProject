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

    private void drawWaveInfo(Graphics2D g2) {

    g2.setColor(new Color(0, 0, 0, 180));
    g2.fillRoundRect(360, 12, 300, 35, 10, 10);

    g2.setColor(Color.WHITE);
    g2.setFont(g2.getFont().deriveFont(18f));

    String text =
        "WAVE " + gp.waveManager.getWaveNumber()
        + " | SCORE: " + gp.waveManager.getScore();

    g2.drawString(text, 380, 35);
}

    private void drawGateHP(Graphics2D g2) {

    int x = 16;
    int y = 45;
    int width = 200;
    int height = 18;

    double ratio = (double) gp.gate.hp / gp.gate.maxHp;

    // Nền thanh máu
    g2.setColor(Color.DARK_GRAY);
    g2.fillRect(x, y, width, height);

    // Lượng máu còn lại
    g2.setColor(new Color(220, 60, 60));
    g2.fillRect(x, y, (int) (width * ratio), height);

    // Viền
    g2.setColor(Color.BLACK);
    g2.drawRect(x, y, width, height);

    // Hiển thị chỉ số HP
    g2.setColor(Color.WHITE);
    g2.drawString(
        "PARABOL HP: " + gp.gate.hp + "/" + gp.gate.maxHp,
        x + 6, y + 14
    );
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

        drawGateHP(g2);
        drawWaveInfo(g2);
    }
}
