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

    public Player(GamePanel gp, KeyHandler keyH){

        this.gp = gp;
        this.keyH = keyH;
    }
    public void setDefaultValue(){

        x=100;
        y=100;
        speed=4;
        direction="down";
        // TODO 1.5 - khoi tao chi so chien dau cho nhan vat
        //   - maxHp = 10;  hp = maxHp;      (hp phai bang maxHp, dung viet hp = 10 cung luc)
        //   - attackPower = 1;
        //   - alive = true;
        //   - Cau hoi: vi sao nen viet hp = maxHp thay vi hp = 10?

        maxStaticImage = 2;//Chinh so luong anh tinh tao animation cho nhan vat
        maxHp = 10;
        hp = maxHp;
        attackPower = 1;
        alive = true;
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
    // =================================================================================
    // BAI 1: Player khong con tu code phan "dich chuyen + animation" nua.
    //   - setAction(): Player CHI doc ban phim va quyet dinh huong di
    //   - update() cua Entity lo phan dich chuyen (move) va doi hinh (animate)
    // => Cung mot khung Entity.update() nay se dung lai duoc cho Monster o Bai 4,
    //    Monster chi can viet setAction() khac di (duoi theo nguoi choi thay vi doc ban phim).
    // =================================================================================

    // TODO 1.6 - setAction(): doc ban phim, gan direction + moving
    //   - Chuyen nguyen logic if/if/if/if trong update() cu vao day
    //     (if(keyH.upPressed){ direction = "up"; } ...)
    //   - NHO XOA cac dong dich chuyen: y -= speed; y += speed; x -= speed; x += speed;
    //     (de lop cha Entity.move() lam, khong dich chuyen o day nua)
    //   - Gan co bao dang di chuyen de animation chay:
    //     moving = keyH.upPressed || keyH.downPressed || keyH.leftPressed || keyH.rightPressed;
    @Override
    public void setAction(){
        // TODO 1.6
        moving = keyH.upPressed || keyH.downPressed || keyH.leftPressed || keyH.rightPressed;

        if(keyH.upPressed){
            direction = "up";
        }
        if(keyH.downPressed){
            direction = "down";
        }
        if(keyH.leftPressed){
            direction = "left";
        }
        if(keyH.rightPressed){
            direction = "right";
        }
    }

    // TODO 1.7 - update(): nhan them phim H de test HP
    //   - if(keyH.debugDamagePressed){ takeDamage(1); }   // nhan H tru 1 HP
    //   - super.update();                                 // dich chuyen + animation cua Entity
    //   - CHU Y: KHONG goi setAction() o day nua!
    //     Vi Entity.update() da goi setAction() roi, va vi setAction() la @Override
    //     nen Java se tu goi ban Player.setAction() (da hinh - polymorphism).
    //     Neu goi them lan nua thi setAction() chay 2 lan/frame: dir chi doi huong 1 lan nen khong
    //     thay gi, nhung o Bai 4 voi AI ngau nhien cua quai thi se bi "random 2 lan" -> van de!
    public void update(){

        if(keyH.debugDamagePressed) takeDamage(1);
        super.update();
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

