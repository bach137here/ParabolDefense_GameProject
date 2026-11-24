package ui;

import entity.ParabolGate;
import entity.Player;
import game.GamePanel;

import java.awt.Color;
import java.awt.Graphics2D;

/** Vẽ giao diện: thanh HP người chơi và thanh HP Cổng Parabol. */
public class HUD {
    private static final int BAR_X = 16;
    private static final int BAR_Y = 16;
    private static final int GATE_BAR_Y = 42;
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

    public void draw(Graphics2D g2) {
        Player player = gp.player;
        double playerRatio = Math.max(0.0, (double) player.hp / player.maxHp);
        Color playerColor = playerRatio > 0.3 ? new Color(60, 200, 90) : new Color(220, 60, 60);
        drawBar(g2, BAR_X, BAR_Y, playerRatio, playerColor, "HP " + player.hp + "/" + player.maxHp);

        ParabolGate gate = gp.gate;
        double gateRatio = Math.max(0.0, (double) gate.hp / gate.maxHp);
        Color gateColor;
        if (gateRatio > 0.5) {
            gateColor = new Color(60, 200, 90);
        } else if (gateRatio > 0.25) {
            gateColor = new Color(235, 155, 45);
        } else {
            gateColor = new Color(220, 60, 60);
        }
        drawBar(g2, BAR_X, GATE_BAR_Y, gateRatio, gateColor, "Gate " + gate.hp + "/" + gate.maxHp);
        drawWaveInfo(g2);
    }

    private void drawBar(Graphics2D g2, int x, int y, double ratio, Color fillColor, String label) {
        g2.setColor(new Color(0, 0, 0, 160));
        g2.fillRect(x - 2, y - 2, BAR_WIDTH + 4, BAR_HEIGHT + 4);
        g2.setColor(fillColor);
        g2.fillRect(x, y, (int) (BAR_WIDTH * ratio), BAR_HEIGHT);

        g2.setColor(Color.white);
        g2.setFont(g2.getFont().deriveFont(14f));
        g2.drawString(label, x + 6, y + 14);
    }
}
