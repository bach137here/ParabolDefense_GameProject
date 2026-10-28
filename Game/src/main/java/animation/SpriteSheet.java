package animation;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

public class SpriteSheet {

    private BufferedImage sheet;

    public SpriteSheet(String path) {
        try (InputStream is = getClass().getResourceAsStream(path)) {
            if (is == null) {
                throw new IllegalArgumentException("Không tìm thấy file ảnh: " + path);
            }
            this.sheet = ImageIO.read(is);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Cắt toàn bộ một hàng trong SpriteSheet thành mảng các frame.
     *
     * @param row        Chỉ số hàng (bắt đầu từ 0)
     * @param frameCount Số lượng frame cần lấy trên hàng đó
     * @param tileWidth  Chiều rộng mỗi frame (pixel)
     * @param tileHeight Chiều cao mỗi frame (pixel)
     */
    public BufferedImage[] getRow(int row, int frameCount, int tileWidth, int tileHeight) {
        BufferedImage[] frames = new BufferedImage[frameCount];
        for (int col = 0; col < frameCount; col++) {
            frames[col] = sheet.getSubimage(col * tileWidth, row * tileHeight, tileWidth, tileHeight);
        }
        return frames;
    }

    /**
     * Lấy một frame lẻ tại vị trí (row, col).
     */
    public BufferedImage getSprite(int row, int col, int tileWidth, int tileHeight) {
        return sheet.getSubimage(col * tileWidth, row * tileHeight, tileWidth, tileHeight);
    }
}
