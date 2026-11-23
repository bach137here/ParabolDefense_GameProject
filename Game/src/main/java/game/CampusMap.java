package game;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

final class CampusMap {
    static final int WIDTH = 1024;
    static final int HEIGHT = 572;

    private final BufferedImage ground = loadImage("/maps/parabol-courtyard.png");
    private final Area pavement = createPavement();

    private static Area createPavement() {
        // Giới hạn bên trái của sân nằm ở mép bó vỉa cạnh đường nhựa.
        Area area = new Area(new Rectangle(102, 0, WIDTH - 102, HEIGHT));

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
        return area;
    }

    boolean contains(Rectangle hitbox) {
        return pavement.contains(hitbox);
    }

    void draw(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.drawImage(ground, 0, 0, WIDTH, HEIGHT, null);
    }

    void drawPavementBoundary(Graphics2D g2) {
        g2.draw(pavement);
    }

    private static BufferedImage loadImage(String path) {
        try (InputStream input = CampusMap.class.getResourceAsStream(path)) {
            if (input == null) throw new IOException("Không tìm thấy " + path);
            BufferedImage image = ImageIO.read(input);
            if (image == null) throw new IOException("Ảnh không hợp lệ: " + path);
            return image;
        } catch (IOException e) {
            throw new UncheckedIOException("Không thể nạp ảnh sân trường", e);
        }
    }
}
