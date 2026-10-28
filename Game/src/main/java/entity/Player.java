package entity;

import animation.Animation;
import animation.SpriteSheet;
import game.GamePanel;
import game.KeyHandler;

import java.awt.*;
import java.awt.image.BufferedImage;

public class Player extends Entity {

    GamePanel gp;
    KeyHandler keyH;
    int ANIMATION_RATE = 10;

    public Player(GamePanel gp, KeyHandler keyH) {
        this.gp = gp;
        this.keyH = keyH;
    }

    public void setDefaultValue() {
        x = 100;
        y = 100;
        speed = 4;
        direction = "down";
        loadPlayerAnimations();
        currentAnimation = walkDown;
    }

    public void loadPlayerAnimations() {
        SpriteSheet sheet = new SpriteSheet("/player/player_walk.png");
        int frameSize = 48; // Kich thuoc moi o trong player_walk.png (192 / 4 = 48)
        int frameCount = 4;

        walkDown  = new Animation(sheet.getRow(0, frameCount, frameSize, frameSize), ANIMATION_RATE);
        walkLeft  = new Animation(sheet.getRow(1, frameCount, frameSize, frameSize), ANIMATION_RATE);
        walkUp    = new Animation(sheet.getRow(2, frameCount, frameSize, frameSize), ANIMATION_RATE);
        walkRight = new Animation(sheet.getRow(3, frameCount, frameSize, frameSize), ANIMATION_RATE);
    }

    public void update() {
        boolean isMoving = keyH.downPressed || keyH.leftPressed || keyH.rightPressed || keyH.upPressed;

        if (isMoving) {
            if (keyH.upPressed) {
                direction = "up";
                currentAnimation = walkUp;
                y -= speed;
            }
            if (keyH.downPressed) {
                direction = "down";
                currentAnimation = walkDown;
                y += speed;
            }
            if (keyH.leftPressed) {
                direction = "left";
                currentAnimation = walkLeft;
                x -= speed;
            }
            if (keyH.rightPressed) {
                direction = "right";
                currentAnimation = walkRight;
                x += speed;
            }
            currentAnimation.update();
        } else if (currentAnimation != null) {
            // Khi dung yen, dua ve frame 0 (tu the dung thang 2 chan)
            currentAnimation.reset();
        }
    }

    public void paintComponent(Graphics g2) {
        if (currentAnimation != null) {
            BufferedImage image = currentAnimation.getCurrentFrame();
            g2.drawImage(image, x, y, gp.tileSize, gp.tileSize, null);
        }
    }
}
