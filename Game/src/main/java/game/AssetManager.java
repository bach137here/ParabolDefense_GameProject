package game;

import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsEnvironment;
import java.awt.Transparency;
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

    /** Chuyển ảnh sang định dạng tương thích màn hình để tăng tốc blit Java2D. */
    public static BufferedImage toCompatibleImage(BufferedImage src) {
        if (src == null || GraphicsEnvironment.isHeadless()) {
            return src;
        }
        GraphicsConfiguration gc = GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .getDefaultScreenDevice()
                .getDefaultConfiguration();
        if (src.getColorModel().equals(gc.getColorModel())) {
            return src;
        }
        int transparency = src.getColorModel().hasAlpha()
                ? Transparency.TRANSLUCENT
                : Transparency.OPAQUE;
        BufferedImage copy = gc.createCompatibleImage(src.getWidth(), src.getHeight(), transparency);
        Graphics2D g = copy.createGraphics();
        g.setComposite(AlphaComposite.Src);
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return copy;
    }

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
        String path = "/" + name + ".png";
        try (InputStream input = getClass().getResourceAsStream(path)) {
            if (input == null) throw new IOException("Không tìm thấy " + path);
            BufferedImage image = ImageIO.read(input);
            if (image == null) throw new IOException("Ảnh không hợp lệ: " + path);
            return toCompatibleImage(image);
        } catch (IOException e) {
            throw new UncheckedIOException("Không thể nạp ảnh " + name, e);
        }
    }

}
