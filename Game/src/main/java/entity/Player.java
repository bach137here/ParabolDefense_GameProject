package entity;

import game.GamePanel;
import game.KeyHandler;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;

public class Player extends Entity{

    GamePanel gp;
    KeyHandler keyH;
    int ANIMATION_RATE = 10;

    public Player(GamePanel gp, KeyHandler keyH){

        this.gp = gp;
        this.keyH = keyH;
    }
    public void setDefaultValue(){

        x=100;
        y=100;
        speed=4;
        direction="down";
        getPlayerImage();
    }
    public void getPlayerImage(){

        try{
            down1 = ImageIO.read(getClass().getResourceAsStream("/player/player_down_1.png"));
            down2 = ImageIO.read(getClass().getResourceAsStream("/player/player_down_2.png"));
            up1 = ImageIO.read(getClass().getResourceAsStream("/player/player_up_1.png"));
            up2 = ImageIO.read(getClass().getResourceAsStream("/player/player_up_2.png"));
            left1 = ImageIO.read(getClass().getResourceAsStream("/player/player_left_1.png"));
            left2 = ImageIO.read(getClass().getResourceAsStream("/player/player_left_2.png"));
            right1 = ImageIO.read(getClass().getResourceAsStream("/player/player_right_1.png"));
            right2 = ImageIO.read(getClass().getResourceAsStream("/player/player_right_2.png"));
        }catch(IOException e){
            e.printStackTrace();
        }
    }
    public void update(){

        if(keyH.downPressed || keyH.leftPressed || keyH.rightPressed || keyH.upPressed){
            if(keyH.upPressed){
                direction="up";
                y -= speed;
                //System.out.println(playerY);
            }
            if(keyH.downPressed){
                direction="down";
                y += speed;
                //System.out.println(playerY);
            }
            if(keyH.leftPressed) {
                direction="left";
                x -= speed;
            }
            if(keyH.rightPressed){
                direction="right";
                x += speed;
            }
            // animation rate
            spriteCounter ++;
            if(spriteCounter > ANIMATION_RATE){
                if(spriteNum == 1){
                    spriteNum = 2;
                }
                else if(spriteNum == 2){
                    spriteNum = 1;
                }
                spriteCounter = 0;
            }
        }
    }
    public void paintComponent(Graphics g2){

        BufferedImage image = null;
        switch (direction) {
            case "up":
                image = spriteNum == 1 ? up1 : up2;
                break;
            case "down":
                image = spriteNum == 1 ? down1 : down2;
                break;
            case "left":
                image = spriteNum == 1 ? left1 : left2;
                break;
            case "right":
                image = spriteNum == 1 ? right1 : right2;
                break;
        }
        g2.drawImage(image, x, y, gp.tileSize, gp.tileSize, null);
    }
}

