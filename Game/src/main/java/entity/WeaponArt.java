package entity;

import item.weapon.*;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;

/** Pixel art in local coordinates, with the hand at (0, 0). */
final class WeaponArt {
    private WeaponArt() {}

    private static final Color INK = new Color(0x101525);
    private static final Color SHADE = new Color(0x293450);
    private static final Color STEEL = new Color(0x637798);
    private static final Color LIGHT = new Color(0xB6D7EB);
    private static final Color WHITE = new Color(0xF0FFFF);
    private static final Color AMBER = new Color(0xD76932);
    private static final Color GOLD = new Color(0xFFBC48);
    private static final Color SUN = new Color(0xFFF19C);
    private static final Color BLUE = new Color(0x2472C9);
    private static final Color ICE = new Color(0x52E9FF);

    static void draw(Graphics2D g, Weapon weapon) {
        if (weapon instanceof Sabre) sabre(g);
        else if (weapon instanceof Hammer) hammer(g);
        else if (weapon instanceof MachineGun) machine(g);
        else if (weapon instanceof ElectricGun) electric(g);
        else pistol(g);
        hand(g);
    }

    private static void rect(Graphics2D g, Color color, int x, int y, int w, int h) {
        g.setColor(color);
        g.fillRect(x, y, w, h);
    }

    private static void shape(Graphics2D g, Color color, int... points) {
        Polygon p = new Polygon();
        for (int i = 0; i < points.length; i += 2) p.addPoint(points[i], points[i + 1]);
        g.setColor(color);
        g.fillPolygon(p);
    }

    private static void sabre(Graphics2D g) {
        shape(g, INK, 3,-5, 24,-7, 39,-13, 34,-4, 26,1, 4,5);
        shape(g, WHITE, 5,-4, 25,-6, 37,-11, 32,-4, 25,0, 5,4);
        shape(g, ICE, 5,-3, 26,-5, 36,-10, 29,-3, 23,-1, 5,3);
        shape(g, BLUE, 5,-1, 29,-4, 22,-1, 5,3);
        shape(g, WHITE, 16,-6, 17,-4, 20,-3, 17,-2, 16,1, 15,-2, 13,-3, 15,-4);
        rect(g, INK, -10,-2, 15,6);
        rect(g, GOLD, -9,-1, 3,4);
        shape(g, INK, 1,-10, 6,-9, 9,-5, 6,-4, 8,8, 4,10, 2,4);
        shape(g, GOLD, 2,-9, 5,-8, 7,-6, 5,-5, 7,7, 5,8, 3,2);
        rect(g, SUN, 3,-7, 2,4);
        rect(g, INK, 3,-2, 5,5);
        rect(g, ICE, 4,-1, 3,3);
    }

    private static void hammer(Graphics2D g) {
        rect(g, INK, -10,-3, 38,7);
        rect(g, AMBER, -9,-2, 31,5);
        rect(g, GOLD, -9,-2, 31,1);
        for (int x = 6; x < 18; x += 5) rect(g, SHADE, x,-2, 2,5);
        rect(g, GOLD, -9,-2, 3,5);
        shape(g, INK, 14,-14, 17,-17, 32,-17, 35,-14, 35,-7, 32,-5,
                32,5, 35,7, 35,14, 32,17, 17,17, 14,14, 14,7, 17,5, 17,-5, 14,-7);
        rect(g, SHADE, 18,-9, 13,18);
        for (int y : new int[]{-15, 7}) {
            rect(g, STEEL, 16,y, 17,8);
            rect(g, LIGHT, 16,y, 17,2);
            rect(g, WHITE, 18,y, 6,1);
            rect(g, SHADE, 28,y+2, 5,6);
            rect(g, GOLD, 19,y+2, 3,6);
            rect(g, AMBER, 22,y+2, 1,6);
        }
        shape(g, INK, 24,-8, 32,0, 24,8, 16,0);
        shape(g, GOLD, 24,-6, 30,0, 24,6, 18,0);
        shape(g, AMBER, 18,0, 30,0, 24,6);
        rect(g, SUN, 22,-2, 4,4);
    }

    private static void pistol(Graphics2D g) {
        shape(g, INK, -7,-6, -4,-8, 20,-8, 20,-6, 24,-6, 24,3, 15,3,
                11,7, 5,7, 4,12, -6,12, -4,3, -7,2);
        rect(g, SHADE, -4,0, 8,10);
        rect(g, AMBER, -4,8, 7,2);
        rect(g, STEEL, -5,-6, 24,6);
        rect(g, LIGHT, -4,-6, 23,2);
        rect(g, WHITE, 6,-6, 9,1);
        rect(g, SHADE, -4,-1, 20,3);
        for (int x = -3; x <= 3; x += 3) rect(g, INK, x,-5, 2,4);
        rect(g, GOLD, 7,-3, 9,2);
        rect(g, SUN, 7,-3, 4,1);
        rect(g, STEEL, 20,-5, 2,6);
        rect(g, GOLD, 16,-9, 3,2);
        rect(g, STEEL, 6,3, 5,2);
    }

    private static void machine(Graphics2D g) {
        shape(g, INK, -17,-6, -8,-6, -5,-4, -2,-8, 13,-8, 16,-5, 24,-5,
                24,-3, 29,-3, 29,3, 21,3, 19,5, 13,5, 17,13, 9,15,
                5,6, 2,6, 1,11, -6,11, -4,2, -10,2, -17,7);
        rect(g, SHADE, -16,-4, 12,5);
        rect(g, STEEL, -16,-4, 10,2);
        rect(g, AMBER, -16,-3, 2,6);
        shape(g, STEEL, 6,4, 12,4, 15,12, 10,13);
        shape(g, GOLD, 9,10, 14,9, 15,11, 10,12);
        rect(g, SHADE, -3,-5, 23,9);
        rect(g, STEEL, -1,-7, 14,6);
        rect(g, LIGHT, 0,-7, 12,2);
        rect(g, INK, 2,-11, 10,4);
        rect(g, ICE, 4,-10, 6,2);
        rect(g, AMBER, 12,-4, 11,6);
        rect(g, GOLD, 12,-4, 11,2);
        for (int x = 13; x < 22; x += 3) rect(g, INK, x,-2, 2,3);
        rect(g, STEEL, 25,-2, 2,4);
        rect(g, GOLD, 2,-3, 6,2);
    }

    private static void electric(Graphics2D g) {
        shape(g, INK, -8,-4, -3,-9, 14,-9, 17,-11, 24,-11, 24,-4,
                20,-4, 20,4, 24,4, 24,11, 17,11, 14,8, 5,8, 3,12, -5,12, -4,5, -8,3);
        rect(g, SHADE, -5,-5, 24,10);
        rect(g, BLUE, 0,-5, 19,10);
        rect(g, ICE, -3,-2, 25,4);
        rect(g, WHITE, 0,-1, 23,2);
        for (int y : new int[]{-9, 5}) {
            rect(g, STEEL, 17,y, 6,5);
            rect(g, LIGHT, 18,y, 5,2);
            rect(g, ICE, 21,y+1, 2,3);
        }
        for (int x = 2; x <= 12; x += 5) {
            rect(g, INK, x,-7, 4,14);
            rect(g, ICE, x+1,-6, 2,12);
            rect(g, WHITE, x+1,-4, 2,5);
            rect(g, BLUE, x+1,4, 2,2);
        }
        rect(g, LIGHT, -4,-7, 6,2);
        rect(g, BLUE, -3,7, 5,3);
    }

    private static void hand(Graphics2D g) {
        rect(g, INK, -7,0, 11,6);
        rect(g, INK, -5,-2, 8,10);
        rect(g, new Color(0xBA654E), -5,0, 8,6);
        rect(g, new Color(0xFFBD85), -6,1, 7,4);
        rect(g, new Color(0xFFDAA4), -4,-1, 6,3);
        rect(g, new Color(0xFFBD85), 1,3, 2,2);
    }
}
