package game;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.image.BufferedImage;
import entity.workshop_items.UpgradeBench;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

final class GameMap {
    static final int WIDTH = 1024;
    static final int HEIGHT = 572;

    private static final int ROAD_EDGE = 102;

    private final BufferedImage ground;
    private final Area walkable;
    private final Rectangle exitOpening;
    private final boolean exitOnLeft;

    private GameMap(String imagePath, Area walkable, Rectangle exitOpening, boolean exitOnLeft) {
        this.ground = imagePath == null ? null : loadImage(imagePath);
        this.walkable = walkable;
        this.exitOpening = exitOpening;
        this.exitOnLeft = exitOnLeft;
    }

    static GameMap courtyard(Rectangle gateOpening) {
        // Giới hạn bên trái của sân nằm ở mép bó vỉa cạnh đường nhựa.
        Area area = new Area(new Rectangle(ROAD_EDGE, 0, WIDTH - ROAD_EDGE, HEIGHT));
        area.add(new Area(gateOpening));

        // Bốn bồn cây, gồm cả bó vỉa ở mép sân.
        area.subtract(new Area(new Polygon(
                new int[]{162, 465, 465, 272, 272, 162},
                new int[]{0, 0, 62, 62, 152, 152}, 6)));
        area.subtract(new Area(new Polygon(
                new int[]{701, WIDTH, WIDTH, 968, 968, 701},
                new int[]{0, 0, 150, 150, 62, 62}, 6)));
        area.subtract(new Area(new Polygon(
                new int[]{102, 137, 176, 224, 248, 420, 420, 512, 512, 102},
                new int[]{495, 495, 476, 496, 531, 531, 496, 496, HEIGHT, HEIGHT}, 10)));
        area.subtract(new Area(new Rectangle(749, 425, WIDTH - 749, HEIGHT - 425)));

        // Ghế đặt sát bó vỉa, một phần nằm trên đá lát.
        area.subtract(new Area(new Rectangle(298, 42, 131, 52)));
        area.subtract(new Area(new Rectangle(747, 42, 130, 52)));
        area.subtract(new Area(new Rectangle(238, 516, 162, 43)));
        return new GameMap("/maps/parabol-courtyard.png", area, gateOpening, true);
    }

    static GameMap workshop() {
        Area area = new Area(new Rectangle(120, 48, 760, 462));
        Rectangle exitOpening = new Rectangle(860, 210, WIDTH - 860, 150);
        area.add(new Area(exitOpening));
        area.subtract(new Area(BaseStations.weaponBench()));
        area.subtract(new Area(UpgradeBench.footprint()));
        area.subtract(new Area(BaseStations.foodCounter()));
        return new GameMap(null, area, exitOpening, false);
    }

    boolean contains(Rectangle hitbox) {
        return walkable.contains(hitbox);
    }

    boolean reachesExit(Rectangle hitbox, int stepX) {
        int leadingEdge = exitOnLeft ? hitbox.x : hitbox.x + hitbox.width;
        int exitEdge = exitOnLeft ? exitOpening.x : exitOpening.x + exitOpening.width;
        int gap = exitEdge - leadingEdge;
        if (exitOnLeft ? stepX >= 0 || stepX > gap : stepX <= 0 || stepX < gap) {
            return false;
        }
        Rectangle atExit = new Rectangle(hitbox);
        atExit.translate(gap, 0);
        return exitOpening.contains(atExit) && contains(atExit);
    }

    void draw(Graphics2D g2) {
        if (ground != null) {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g2.drawImage(ground, 0, 0, WIDTH, HEIGHT, null);
            return;
        }

        g2.setColor(new java.awt.Color(41, 73, 53));
        g2.fillRect(0, 0, WIDTH, HEIGHT);
        for (int i = 0; i < 72; i++) {
            int x = (i * 149 + 31) % WIDTH;
            int y = (i * 97 + 17) % HEIGHT;
            g2.setColor(i % 3 == 0 ? new java.awt.Color(69, 104, 67) : new java.awt.Color(52, 88, 60));
            g2.fillOval(x, y, 14 + i % 9, 7 + i % 5);
        }

        g2.setColor(new java.awt.Color(28, 44, 35));
        g2.fillRoundRect(96, 17, 830, 538, 30, 30);
        g2.setColor(new java.awt.Color(119, 108, 76));
        g2.fillRoundRect(104, 25, 814, 522, 25, 25);
        g2.setColor(new java.awt.Color(191, 181, 145));
        g2.fillRoundRect(112, 36, 798, 500, 20, 20);
        g2.setColor(new java.awt.Color(204, 196, 163));
        g2.fillRoundRect(120, 45, 782, 482, 15, 15);

        g2.setColor(new java.awt.Color(145, 141, 111, 95));
        for (int x = 140; x < 900; x += 64) g2.drawLine(x, 53, x, 519);
        for (int y = 80; y < 520; y += 54) g2.drawLine(130, y, 892, y);

        g2.setColor(new java.awt.Color(85, 63, 43));
        g2.fillRoundRect(112, 37, 788, 10, 8, 8);
        g2.fillRoundRect(112, 525, 788, 10, 8, 8);
        g2.fillRoundRect(112, 37, 10, 498, 8, 8);
        g2.fillRoundRect(890, 37, 10, 166, 8, 8);
        g2.fillRoundRect(890, 361, 10, 174, 8, 8);
        g2.setColor(new java.awt.Color(190, 150, 92));
        for (int x = 134; x < 890; x += 96) {
            g2.fillRoundRect(x, 32, 8, 20, 4, 4);
            g2.fillRoundRect(x, 521, 8, 20, 4, 4);
        }
        for (int y = 70; y < 520; y += 96) g2.fillRoundRect(107, y, 20, 8, 4, 4);
        for (int y : new int[]{58, 166, 382, 490}) g2.fillRoundRect(885, y, 20, 8, 4, 4);
    }

    void drawWalkableBoundary(Graphics2D g2) {
        g2.draw(walkable);
    }

    private static BufferedImage loadImage(String path) {
        try (InputStream input = GameMap.class.getResourceAsStream(path)) {
            if (input == null) throw new IOException("Không tìm thấy " + path);
            BufferedImage image = ImageIO.read(input);
            if (image == null) throw new IOException("Ảnh không hợp lệ: " + path);
            return image;
        } catch (IOException e) {
            throw new UncheckedIOException("Không thể nạp ảnh bản đồ " + path, e);
        }
    }
}
