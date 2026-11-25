package entity;

import game.GamePanel;
import game.KeyHandler;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Player extends Entity {
    private static final int DRAW_SIZE = 64;
    private static final int WALK_FRAME_COUNT = 4;
    private static final List<String> DIRECTIONS = List.of(
            "up", "up_right", "right", "down_right", "down", "down_left", "left", "up_left");

    private Map<String, BufferedImage[]> walkFrames = Map.of();

    KeyHandler keyH;

    public Player(GamePanel gp, KeyHandler keyH) {
        super(gp, WALK_FRAME_COUNT);
        this.keyH = keyH;
    }

    public void setDefaultValue() {
        x = 352;
        y = 256;
        speed = 4;
        direction = "down";
        spriteCounter = 0;
        spriteNum = 1;

        maxHp = 10;
        hp = maxHp;
        attackPower = 1;
        alive = true;
        getPlayerImage();
    }

    public void getPlayerImage() {
        Map<String, BufferedImage[]> framesByDirection = new HashMap<>();
        try {
            for (String facing : DIRECTIONS) {
                BufferedImage[] frames = new BufferedImage[WALK_FRAME_COUNT];
                for (int frame = 0; frame < frames.length; frame++) {
                    frames[frame] = loadFrame(facing, frame + 1);
                }
                framesByDirection.put(facing, frames);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Không thể nạp sprite nhân vật", e);
        }
        walkFrames = Map.copyOf(framesByDirection);
    }

    private BufferedImage loadFrame(String facing, int frame) throws IOException {
        String path = "/player/player_" + facing + "_" + frame + ".png";
        try (InputStream input = getClass().getResourceAsStream(path)) {
            if (input == null) throw new IOException("Không tìm thấy " + path);
            BufferedImage image = ImageIO.read(input);
            if (image == null) throw new IOException("Ảnh không hợp lệ: " + path);
            return image;
        }
    }

    /** Đọc bàn phím thành vector hướng đi (đi chéo được chuẩn hoá). */
    @Override
    public void setAction() {
        int mx = (keyH.rightPressed ? 1 : 0) - (keyH.leftPressed ? 1 : 0);
        int my = (keyH.downPressed ? 1 : 0) - (keyH.upPressed ? 1 : 0);

        moving = (mx != 0 || my != 0);

        if (mx != 0 && my != 0) {
            dx = mx / Math.sqrt(2);
            dy = my / Math.sqrt(2);
            String vertical = my < 0 ? "up" : "down";
            direction = vertical + (mx < 0 ? "_left" : "_right");
            return;
        }

        dx = mx;
        dy = my;
        if (mx != 0) {
            direction = (mx > 0) ? "right" : "left";
        } else if (my != 0) {
            direction = (my > 0) ? "down" : "up";
        }
    }

    @Override
    public void update() {
        if (keyH.debugDamagePressed) takeDamage(1);
        super.update();
    }

    @Override
    public void draw(Graphics2D g2) {
        BufferedImage[] frames = walkFrames.get(direction);
        if (frames == null) return;

        int drawX = x + (gp.tileSize - DRAW_SIZE) / 2;
        int drawY = y + gp.tileSize - DRAW_SIZE;
        g2.drawImage(frames[spriteNum - 1], drawX, drawY, DRAW_SIZE, DRAW_SIZE, null);
    }
}
