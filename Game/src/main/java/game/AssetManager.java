package game;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Nơi DUY NHẤT load ảnh trong game. Mỗi ảnh chỉ đọc từ đĩa một lần, lần sau lấy từ cache.
 * Quy ước (docs/KE-HOACH.md): getImage("monster/ghost_left_1") đọc /monster/ghost_left_1.png
 */
public class AssetManager {

    private final Map<String, BufferedImage> cache = new HashMap<>();
    private final java.util.Set<String> missingImages = new java.util.HashSet<>();

    public BufferedImage getOptionalImage(String name) {
        if (missingImages.contains(name)) return null;
        if (!cache.containsKey(name) && getClass().getResource("/" + name + ".png") == null) {
            missingImages.add(name);
            return null;
        }
        return getImage(name);
    }

    /** Lấy ảnh theo tên (không có đuôi .png). Có cache. */
    public BufferedImage getImage(String name) {
        BufferedImage image = cache.get(name);
        if (image == null) {
            image = loadFromDisk(name);
            cache.put(name, image);
        }
        return image;
    }

    private BufferedImage loadFromDisk(String name) {
        if ("items/bomb".equals(name)) return createBombIcon();
        String path = "/" + name + ".png";
        try (InputStream input = getClass().getResourceAsStream(path)) {
            if (input == null) throw new IOException("Không tìm thấy " + path);
            BufferedImage image = ImageIO.read(input);
            if (image == null) throw new IOException("Ảnh không hợp lệ: " + path);
            return image;
        } catch (IOException e) {
            throw new UncheckedIOException("Không thể nạp ảnh " + name, e);
        }
    }

    private BufferedImage createBombIcon() {
        BufferedImage image = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        var g = image.createGraphics();
        g.setColor(new java.awt.Color(35, 41, 46));
        g.fillOval(5, 8, 22, 22);
        g.setColor(new java.awt.Color(91, 106, 106));
        g.fillOval(8, 10, 16, 16);
        g.setColor(new java.awt.Color(235, 174, 64));
        g.fillRect(15, 4, 5, 7);
        g.setColor(new java.awt.Color(249, 226, 136));
        g.drawLine(19, 5, 24, 2);
        g.fillOval(23, 0, 5, 5);
        g.dispose();
        return image;
    }
}
