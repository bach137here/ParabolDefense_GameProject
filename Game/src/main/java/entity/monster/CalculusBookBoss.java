package entity.monster;

import game.GamePanel;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

/** The final-wave boss wears the cover of the team's calculus textbook. */
public final class CalculusBookBoss extends BulletHellBoss {
    public CalculusBookBoss(GamePanel gp, int x, int y) {
        super(gp, x, y);
        maxHp = hp = 230;
        drawSize = 160;
        solidArea = new Rectangle(23, 6, 115, 148);
    }

    @Override
    protected void drawBody(Graphics2D graphics, int drawX, int drawY) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            int bob = spriteNum == 2 ? -2 : 0;
            g.translate(drawX, drawY + bob);
            g.setColor(new Color(12, 19, 37, 95));
            g.fillOval(17, 146 - bob, 128, 13);
            g.setColor(new Color(12, 34, 60));
            g.fillRoundRect(23, 6, 115, 148, 6, 6);
            g.setColor(new Color(254, 236, 192));
            g.fillRoundRect(28, 10, 106, 141, 4, 4);
            g.setColor(new Color(170, 146, 116));
            for (int offset = 0; offset < 8; offset += 3) {
                g.drawLine(129 + offset / 2, 12 + offset, 129 + offset / 2, 144 + offset);
                g.drawLine(30, 144 + offset, 129 + offset / 2, 144 + offset);
            }
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(gp.assets.getImage("monster/calculus_cover"), 24, 6, 104, 138, null);
            g.setColor(new Color(7, 36, 67, 145));
            g.fillRect(24, 6, 5, 138);
            g.setColor(new Color(8, 28, 54));
            g.fillPolygon(new int[]{42, 69, 65, 48}, new int[]{91, 100, 110, 105}, 4);
            g.fillPolygon(new int[]{82, 109, 103, 86}, new int[]{100, 91, 105, 110}, 4);
            g.setColor(isPhaseTwo() ? new Color(255, 102, 65) : new Color(141, 255, 253));
            g.fillPolygon(new int[]{46, 66, 62}, new int[]{96, 102, 106}, 3);
            g.fillPolygon(new int[]{85, 105, 89}, new int[]{102, 96, 106}, 3);
        } finally {
            g.dispose();
        }
    }
}
