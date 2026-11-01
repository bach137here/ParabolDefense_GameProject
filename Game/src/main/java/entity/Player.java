package entity;

import game.GamePanel;
import game.KeyHandler;

import javax.imageio.ImageIO;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.io.IOException;

public class Player extends Entity {

    KeyHandler keyH;

    public Player(GamePanel gp, KeyHandler keyH) {
        super(gp);
        this.keyH = keyH;
    }

    public void setDefaultValue() {
        x = 100;
        y = 100;
        speed = 4;
        direction = "down";

        maxHp = 10;
        hp = maxHp;
        attackPower = 1;
        alive = true;
        getPlayerImage();
    }

    public void getPlayerImage() {
        try {
            up1    = ImageIO.read(getClass().getResourceAsStream("/player/player_up_1.png"));
            up2    = ImageIO.read(getClass().getResourceAsStream("/player/player_up_2.png"));
            down1  = ImageIO.read(getClass().getResourceAsStream("/player/player_down_1.png"));
            down2  = ImageIO.read(getClass().getResourceAsStream("/player/player_down_2.png"));
            left1  = ImageIO.read(getClass().getResourceAsStream("/player/player_left_1.png"));
            left2  = ImageIO.read(getClass().getResourceAsStream("/player/player_left_2.png"));
            right1 = ImageIO.read(getClass().getResourceAsStream("/player/player_right_1.png"));
            right2 = ImageIO.read(getClass().getResourceAsStream("/player/player_right_2.png"));
        } catch (IOException e) {
            e.printStackTrace();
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
        } else {
            dx = mx;
            dy = my;
        }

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

    public void paintComponent(Graphics g2) {
        BufferedImage image = null;
        switch (direction) {
            case "up":    image = spriteNum == 1 ? up1 : up2; break;
            case "down":  image = spriteNum == 1 ? down1 : down2; break;
            case "left":  image = spriteNum == 1 ? left1 : left2; break;
            case "right": image = spriteNum == 1 ? right1 : right2; break;
        }
        g2.drawImage(image, x, y, gp.tileSize, gp.tileSize, null);
    }
}
