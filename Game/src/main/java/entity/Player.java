package entity;

import animation.Animation;
import animation.SpriteSheet;
import game.GamePanel;
import game.KeyHandler;

import java.awt.*;
import java.awt.image.BufferedImage;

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

        maxStaticImage = 4;//Chinh so luong anh tinh tao animation cho nhan vat
        maxHp = 10;
        hp = maxHp;
        attackPower = 1;
        alive = true;
        getPlayerImage();
    }
    public void getPlayerImage(){
        SpriteSheet sheet = new SpriteSheet("/player/player_walk.png");
        int frameSize = 48;

        walkDown  = new Animation(sheet.getRow(0, maxStaticImage, frameSize, frameSize), animationRate);
        walkLeft  = new Animation(sheet.getRow(1, maxStaticImage, frameSize, frameSize), animationRate);
        walkUp    = new Animation(sheet.getRow(2, maxStaticImage, frameSize, frameSize), animationRate);
        walkRight = new Animation(sheet.getRow(3, maxStaticImage, frameSize, frameSize), animationRate);
        currentAnimation = walkDown;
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
        if (currentAnimation != null) {
            g2.drawImage(currentAnimation.getCurrentFrame(), x, y, gp.tileSize, gp.tileSize, null);
            return;
        }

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

