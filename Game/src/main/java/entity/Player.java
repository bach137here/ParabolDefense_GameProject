package entity;

import game.GamePanel;
import game.KeyHandler;

import javax.imageio.ImageIO;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.io.IOException;

public class Player extends Entity{

    // BAI 2: field "gp" da duoc chuyen len Entity (moi entity deu can gp de check va cham).
    //   -> o day chi con keyH. Code con lai van dung duoc gp nhu cu, vi Player ke thua tu Entity.
    KeyHandler keyH;

    public Player(GamePanel gp, KeyHandler keyH){

        super(gp);          // BAI 2: bat buoc phai goi - Entity can gp
        this.keyH = keyH;
    }
    public void setDefaultValue(){

        x=100;
        y=100;
        speed=4;
        direction="down";

        // TODO 1.5 (DA SUA): khoi tao chi so chien dau cho nhan vat
        maxHp = 10;
        hp = maxHp;        // viet hp = maxHp chu khong hp = 10 -> doi maxHp 1 cho la du
        attackPower = 1;
        alive = true;
        getPlayerImage();
    }
    public void getPlayerImage(){

        try{
            // 8 anh PNG co san trong resources/player (16x16, scale len 48 khi ve)
            up1    = ImageIO.read(getClass().getResourceAsStream("/player/player_up_1.png"));
            up2    = ImageIO.read(getClass().getResourceAsStream("/player/player_up_2.png"));
            down1  = ImageIO.read(getClass().getResourceAsStream("/player/player_down_1.png"));
            down2  = ImageIO.read(getClass().getResourceAsStream("/player/player_down_2.png"));
            left1  = ImageIO.read(getClass().getResourceAsStream("/player/player_left_1.png"));
            left2  = ImageIO.read(getClass().getResourceAsStream("/player/player_left_2.png"));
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

    @Override
    public void setAction(){
        // TODO 2.8 - DAP AN THAM KHAO
        //   (Phan tren chi la goi y; day la code chay that)

        // 1. Ban phim -> 2 so nguyen: -1 (am) / 0 / +1 (duong)
        //    Viet kieu nay thay cho 4 khoi if(direction = "...") vi no cho ra VECTOR.
        int mx = (keyH.rightPressed ? 1 : 0) - (keyH.leftPressed ? 1 : 0);
        int my = (keyH.downPressed  ? 1 : 0) - (keyH.upPressed   ? 1 : 0);

        // 2. Co dang di chuyen khong -> animate() dua vao day de khong "chay tai cho" khi dung im
        moving = (mx != 0 || my != 0);

        // 3. Vector huong di, DA CHUAN HOA (do dai = 1)
        if(mx != 0 && my != 0){
            // DI CHEO: chia can(2) ~ 0.7071. Neu khong chia thi |v| = can(1^2 + 1^2) = 1.41
            // -> di cheo nhanh hon di thang 41% (bug kinh dien).
            // CHU Y: Math.sqrt tra ve double nen phep chia la chia SO THUC.
            //        Neu viet mx / 2 (chia int) thi 1/2 = 0 -> nhan vat dung im khi di cheo!
            dx = mx / Math.sqrt(2);
            dy = my / Math.sqrt(2);
        }else{
            // DI THANG (hoac dung im): mx, my da la -1/0/1 roi, khong chia gi nua
            dx = mx;
            dy = my;
        }

        // 4. direction CHI de chon anh sprite (van chi 1 trong 4 huong nhu Bai 1)
        //    Uu tien truc NGANG: bam D+S thi nhan vat nhin sang phai (chay ve ben phai)
        if(mx != 0){
            direction = (mx > 0) ? "right" : "left";
        }else if(my != 0){
            direction = (my > 0) ? "down" : "up";
        }
        // else (dung im): GIU NGUYEN direction cu.
        // Khong duoc gan lai "down" o day, neu khong nhan vat tu quay mat xuong moi khi nha phim.

        // ---------------------------------------------------------------------------------
        // DOI CHUNG: code Bai 1 (van chay duoc nhung CHI di 1 huong, khong di cheo).
        //   Nguyen nhan: no chi co 1 bien direction va move() cu dung switch(direction).
        //   Giu lai day de ban so sanh 2 cach viet.
        //
        // if(keyH.upPressed){    direction = "up";    }
        // if(keyH.downPressed){  direction = "down";  }
        // if(keyH.leftPressed){  direction = "left";  }
        // if(keyH.rightPressed){ direction = "right"; }
        //
        // Cau hoi: bam A + D cung luc thi direction = gi? -> "right" (dong sau ghi de dong truoc).
        //          Do la ly do if/else theo mx, my o tren "sach" hon: ket qua khong phu thuoc THU TU.
        // ---------------------------------------------------------------------------------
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
        // Anh goc 16x16 -> ve phong to len gp.tileSize (48) tai vi tri (x, y)
        g2.drawImage(image, x, y, gp.tileSize, gp.tileSize, null);
    }
}

