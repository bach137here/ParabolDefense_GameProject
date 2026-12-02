package entity;

import item.weapon.*;
import java.awt.*;

/** Local coordinates put the grip at the origin and the barrel along +X. */
final class WeaponArt {
    private WeaponArt() {}

    static void draw(Graphics2D g, Weapon weapon) {
        Color steel = new Color(153, 182, 199);
        Color dark = new Color(34, 46, 62);
        Color gold = new Color(255, 196, 97);
        g.setColor(dark);
        if (weapon instanceof Sabre) {
            int[] xs = {1, 23, 38, 29, 3};
            int[] ys = {-3,-6,-11, 0, 4};
            g.setColor(new Color(173, 235, 248));
            g.fillPolygon(xs, ys, 5);
            g.setColor(Color.WHITE);
            g.drawLine(5,-3,35,-9);
            g.setColor(gold);
            g.fillRoundRect(0,-8,4,16,3,3);
        } else if (weapon instanceof Hammer) {
            g.setColor(new Color(135,83,62));
            g.fillRoundRect(-8,-3,39,6,4,4);
            g.setColor(dark);
            g.fillRoundRect(18,-14,16,28,5,5);
            g.setColor(steel);
            g.fillRect(19,-11,13,6);
            g.setColor(gold);
            g.fillRect(23,-4,4,16);
        } else {
            boolean electric = weapon instanceof ElectricGun;
            int rear = weapon instanceof MachineGun ? -16 : -7;
            g.fillRoundRect(rear,-6,23-rear,12,5,5);
            g.fillRoundRect(-4,1,8,11,3,3);
            g.setColor(steel);
            g.fillRect(rear+2,-5,19-rear,3);
            g.setColor(electric ? Color.CYAN : gold);
            for (int x=6;x<19;x+=5) g.fillRect(x,-2,2,5);
            if (electric) {
                g.setColor(new Color(70, 134, 160));
                g.fillRoundRect(4,-8,13,16,5,5);
                g.setColor(new Color(117, 247, 255));
                for (int x=6; x<17; x+=4) g.fillRect(x,-6,2,12);
                g.setColor(steel);
                g.fillRect(18,-7,6,3);
                g.fillRect(18,4,6,3);
            } else if (weapon instanceof MachineGun) {
                g.setColor(new Color(97, 112, 96));
                g.fillRoundRect(-1,4,14,9,3,3);
                g.setColor(dark);
                g.drawLine(16,4,23,13);
                g.fillRect(18,-3,10,6);
            } else {
                g.setColor(dark);
                g.fillRect(20,-4,4,8);
                g.fillRect(14,-8,3,3);
            }
        }
        g.setColor(new Color(248,189,146));
        g.fillRoundRect(-6,-1,9,7,4,4);
    }
}
