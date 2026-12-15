package game;


import view.Viewport;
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
import java.util.Arrays;

final class GameMap {
    static final int WIDTH = Viewport.WIDTH;
    static final int HEIGHT = Viewport.HEIGHT;

    private static final int ROAD_EDGE = 102;
    private static final int PREFIX_STRIDE = WIDTH + 1;

    private final BufferedImage ground;
    private final Area walkable;
    /** Tổng tiền tố 2D số ô bị chặn để kiểm tra contains(rx, ry, rw, rh) trong O(1). */
    private final int[] blockedPrefix;
    private final Rectangle exitOpening;
    private final boolean exitOnLeft;

    private GameMap(String imagePath, Area walkable, Rectangle exitOpening, boolean exitOnLeft) {
        this.ground = loadImage(imagePath);
        this.walkable = walkable;
        this.blockedPrefix = buildBlockedPrefix(walkable);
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
        return new GameMap("/maps/Yard.png", area, gateOpening, true);
    }

    static GameMap workshop() {
        // Contour of the paved plaza in logical map coordinates.
        Area area = new Area(new Polygon(
                new int[]{274, 652, 652, 725, 725, 884, 884, 915, 915, 856, 856, 744, 744, 274},
                new int[]{159, 159, 143, 143, 224, 224,   0,   0, 404, 404, 424, 424, 477, 477}, 14));
        Rectangle exitOpening = new Rectangle(870, 224, 61, 180);
        area.add(new Area(exitOpening));
        area.subtract(new Area(BaseStations.weaponBench()));
        area.subtract(new Area(UpgradeBench.footprint()));
        area.subtract(new Area(BaseStations.foodCounter()));
        // Crates, pots and shrubs around the plaza.
        area.subtract(new Area(new Rectangle(274, 159, 68, 122)));
        area.subtract(new Area(new Rectangle(652, 153, 72, 43)));
        area.subtract(new Area(new Rectangle(274, 375, 64, 55)));
        area.subtract(new Area(new Rectangle(274, 435, 65, 42)));
        area.subtract(new Area(new Rectangle(687, 459, 57, 18)));
        return new GameMap("/maps/workshop.png", area, exitOpening, false);
    }

    boolean contains(int rx, int ry, int rw, int rh) {
        if (rw <= 0 || rh <= 0 || rx < 0 || ry < 0 || rx + rw > WIDTH || ry + rh > HEIGHT) {
            return false;
        }
        int x2 = rx + rw;
        int y2 = ry + rh;
        int blockedCells = blockedPrefix[y2 * PREFIX_STRIDE + x2]
                - blockedPrefix[ry * PREFIX_STRIDE + x2]
                - blockedPrefix[y2 * PREFIX_STRIDE + rx]
                + blockedPrefix[ry * PREFIX_STRIDE + rx];
        return blockedCells == 0;
    }

    boolean contains(Rectangle hitbox) {
        return contains(hitbox.x, hitbox.y, hitbox.width, hitbox.height);
    }

    /** Dùng trong test hồi quy để đối chiếu độ khớp tuyệt đối giữa bảng tiền tố và hình học Area. */
    boolean containsByArea(Rectangle hitbox) {
        return walkable.contains(hitbox);
    }

    boolean reachesExit(Rectangle hitbox, int stepX) {
        int leadingEdge = exitOnLeft ? hitbox.x : hitbox.x + hitbox.width;
        int exitEdge = exitOnLeft ? exitOpening.x : exitOpening.x + exitOpening.width;
        int gap = exitEdge - leadingEdge;
        if (exitOnLeft ? stepX >= 0 || stepX > gap : stepX <= 0 || stepX < gap) {
            return false;
        }
        int atX = hitbox.x + gap;
        int atY = hitbox.y;
        return exitOpening.contains(atX, atY, hitbox.width, hitbox.height)
                && contains(atX, atY, hitbox.width, hitbox.height);
    }

    void draw(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.drawImage(ground, 0, 0, WIDTH, HEIGHT, null);
    }

    void drawWalkableBoundary(Graphics2D g2) {
        g2.draw(walkable);
    }

    private static int[] buildBlockedPrefix(Area walkable) {
        boolean[] blocked = new boolean[WIDTH * HEIGHT];
        fillBlockedMask(walkable, blocked, 0, 0, WIDTH, HEIGHT);
        int[] prefix = new int[PREFIX_STRIDE * (HEIGHT + 1)];
        for (int y = 0; y < HEIGHT; y++) {
            int rowSum = 0;
            int rowOffset = (y + 1) * PREFIX_STRIDE;
            int prevOffset = y * PREFIX_STRIDE;
            int maskRow = y * WIDTH;
            for (int x = 0; x < WIDTH; x++) {
                if (blocked[maskRow + x]) {
                    rowSum++;
                }
                prefix[rowOffset + x + 1] = prefix[prevOffset + x + 1] + rowSum;
            }
        }
        return prefix;
    }

    private static void fillBlockedMask(Area walkable, boolean[] blocked, int x, int y, int w, int h) {
        if (w <= 0 || h <= 0) {
            return;
        }
        if (walkable.contains(x, y, w, h)) {
            return;
        }
        if (!walkable.intersects(x, y, w, h)) {
            for (int row = y; row < y + h; row++) {
                Arrays.fill(blocked, row * WIDTH + x, row * WIDTH + x + w, true);
            }
            return;
        }
        if (w == 1 && h == 1) {
            blocked[y * WIDTH + x] = true;
            return;
        }
        if (w >= h) {
            int left = w / 2;
            fillBlockedMask(walkable, blocked, x, y, left, h);
            fillBlockedMask(walkable, blocked, x + left, y, w - left, h);
        } else {
            int top = h / 2;
            fillBlockedMask(walkable, blocked, x, y, w, top);
            fillBlockedMask(walkable, blocked, x, y + top, w, h - top);
        }
    }

    private static BufferedImage loadImage(String path) {
        try (InputStream input = GameMap.class.getResourceAsStream(path)) {
            if (input == null) throw new IOException("Không tìm thấy " + path);
            BufferedImage image = ImageIO.read(input);
            if (image == null) throw new IOException("Ảnh không hợp lệ: " + path);
            return AssetManager.toCompatibleImage(image);
        } catch (IOException e) {
            throw new UncheckedIOException("Không thể nạp ảnh bản đồ " + path, e);
        }
    }
}
