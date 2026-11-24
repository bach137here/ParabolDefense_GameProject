package entity.defense;

import entity.Entity;
import game.GamePanel;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

public abstract class Defense extends Entity {

    private final int cost;

    protected Defense(GamePanel gp, int x, int y, int maxHp, int cost) {
        this(gp, x, y, maxHp, cost, new Rectangle(4, 8, 40, 36));
    }

    protected Defense(GamePanel gp, int x, int y, int maxHp, int cost, Rectangle solidArea) {
        super(gp);
        this.x = x;
        this.y = y;
        this.maxHp = maxHp;
        this.hp = maxHp;
        this.cost = cost;
        this.solidArea = solidArea;
    }

    public int getCost() {
        return cost;
    }

    //Vẽ thanh máu cho công trình phòng thủ
    protected void drawHpBar(Graphics2D g2) {
        if(hp >= maxHp) return;
        int barWidth = 40;
        int barHeight = 4;
        int barX = x - barWidth / 2 + solidArea.width / 2;
        int barY = y - solidArea.height / 2 - barHeight - 2;

        g2.setColor(Color.RED);
        g2.fillRect(barX, barY, barWidth, barHeight);

        g2.setColor(Color.GREEN);
        int hpWidth = (int) ((double) hp / maxHp * barWidth);
        g2.fillRect(barX, barY, hpWidth, barHeight);
    }
}
