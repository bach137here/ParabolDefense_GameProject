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

final class GameMap {
    static final int WIDTH = 1024;
    static final int HEIGHT = 572;

    private static final int ROAD_EDGE = 102;
    private static final int WORKSHOP_EXIT_EDGE = 985;

    private final BufferedImage ground;
    private final Area walkable;
    private final Rectangle exitOpening;
    private final boolean exitOnLeft;

    private GameMap(String imagePath, Area walkable, Rectangle exitOpening, boolean exitOnLeft) {
        this.ground = loadImage(imagePath);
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
        // Sàn trong xưởng và lối sáng mở ra từ tường bên phải.
        Area area = new Area(new Rectangle(61, 144, 893, 394));
        Rectangle exitOpening = new Rectangle(940, 247, WORKSHOP_EXIT_EDGE - 940, 139);
        area.add(new Area(exitOpening));
        area.subtract(new Area(new Rectangle(642, 144, 28, 8)));
        area.subtract(new Area(new Rectangle(392, 530, 27, 8)));
        area.subtract(new Area(new Rectangle(641, 529, 29, 9)));

        // Chậu cây trên trái, bàn nâng cấp, ghế và tủ dụng cụ.
        area.subtract(new Area(new Rectangle(66, 144, 63, 20)));
        area.subtract(new Area(new Rectangle(131, 144, 239, 47)));
        area.subtract(new Area(new Rectangle(211, 171, 39, 32)));
        area.subtract(new Area(new Rectangle(375, 144, 65, 34)));

        // Tủ đồ, thùng gỗ, kệ bên trái và hai chậu cây cuối phòng.
        area.subtract(new Area(new Rectangle(682, 144, 132, 33)));
        area.subtract(new Area(new Rectangle(817, 144, 111, 32)));
        area.subtract(new Area(new Rectangle(61, 236, 46, 173)));
        area.subtract(new Area(new Rectangle(61, 463, 57, 75)));
        area.subtract(new Area(new Rectangle(903, 463, 51, 75)));
        return new GameMap("/maps/workshop.png", area, exitOpening, false);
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

        // Cả hitbox phải lọt qua lối ra ở đúng tọa độ va chạm.
        Rectangle atExit = new Rectangle(hitbox);
        atExit.translate(gap, 0);
        return exitOpening.contains(atExit) && contains(atExit);
    }

    void draw(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.drawImage(ground, 0, 0, WIDTH, HEIGHT, null);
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
