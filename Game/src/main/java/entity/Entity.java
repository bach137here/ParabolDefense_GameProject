package entity;

import animation.Animation;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

// =====================================================================================
// BAI 1 - Entity: lop cha cua MOI thu di chuyen duoc trong game
//   Player  extends Entity
//   Monster extends Entity   (Bai 4)
//   Projectile extends Entity (Bai 7 - vien dan)
// => Viet 1 lan o day, cac lop con dung lai, khong phai copy-paste nua.
// =====================================================================================
public class Entity {

    public int x,y;
    public int speed;

    public BufferedImage up1, up2, down1, down2, left1, left2, right1, right2;
    public Animation walkDown, walkLeft, walkUp, walkRight;
    public Animation currentAnimation;

    // Mac dinh la "down" de neu lop con quen set thi van khong bi null
    public String direction = "down";

    public int spriteCounter = 0; //use this to create animation
    public int spriteNum = 1;

    // Nhip animation: cu ANIMATION_RATE frame thi doi hinh 1 lan -> so cang to animation cang cham.
    // De la field (khong phai hang so static) de sau nay moi quai co the co nhip rieng (Bai 4).
    public int animationRate = 10;
    public int maxStaticImage = 2; //so anh tao ra chuyen dong moi nhom chuyen dong

    // ===== THONG TIN CHUNG (Bai 1) =====
    public int maxHp = 10;          // mau toi da
    public int hp = 10;             // mau hien tai
    public int attackPower = 1;     // sat thuong gay ra cho dich (Bai 6 dung)
    public boolean alive = true;    // false = da chet -> GamePanel se xoa khoi danh sach
    public int invincibleCounter = 0; // so frame bat tu sau khi bi danh (Bai 4 dung)

    // Co dang di chuyen khong: dung de animation dung yen khi dung im
    public boolean moving = false;

    // ===== VUNG VA CHAM (HITBOX) =====
    // solidArea la hinh chu nhat TINH BANG PIXEL, toa do TUONG DOI so voi (x, y) cua entity.
    // Vi sao khong lay ca 48x48? -> nhan vat ve cao 48px nhung "chan" chi chiem phan duoi,
    //    nen cho 8,16,32,32 de va cham trong tu nhien hon (dau/cao nguoi khong bi ket vao tuong).
    public Rectangle solidArea = new Rectangle(8, 8, 32, 40);

    // Luu lai toa do goc cua solidArea: khi check va cham ta se dich solidArea di theo entity,
    // check xong phai tra no ve goc cu -> 2 field nay dung de reset (Bai 2).
    public int solidAreaDefaultX = 8;
    public int solidAreaDefaultY = 16;

    // Do CollisionChecker bat len true khi gap tuong/vat can (Bai 2).
    // O Bai 1 chua co ai bat no, nen entity cu di chuyen binh thuong.
    public boolean collisionOn = false;

    // ---------------------------------------------------------------------------------
    // HOOK METHOD (Template Method pattern)
    // Lop cha dinh nghia "khi nao goi", lop con dinh nghia "lam gi".
    // Entity khong biet gi ve ban phim hay AI, nhung van ep moi lop con
    // phai co cho de cam hanh dong cua minh vao.
    // ---------------------------------------------------------------------------------
    public void setAction(){
        // Lop con se override: Player thi doc ban phim, Monster thi duoi theo nguoi choi (Bai 4)
    }

    // TODO 1.1 - move(): dich chuyen entity theo direction + speed
    //   - Copy y nguyen phan dich chuyen dang nam trong Player.update() (xem
    //     "git show HEAD:Game/src/main/java/entity/Player.java" neu can xem lai code cu)
    //   - Goi y: switch(direction){ case "up": y -= speed; break; ... }
    //   - LUU Y: o Bai 1 chua co va cham, nhung cu viet theo huong "di chuyen duoc thi di"
    //     de Bai 2 chi can them 1 dong if(collisionOn == false) la xong.
    public void move(){
        // TODO 1.1
        if(!moving) return;
        switch(direction){
            case "up":
                y -= speed;
                break;
            case "down":
                y += speed;
                break;
            case "left":
                x -= speed;
                break;
            case "right":
                x += speed;
                break;
        }
    }

    // TODO 1.2 - animate(): doi hinh de tao cam giac di chuyen
    //   - spriteCounter++; if(spriteCounter > animationRate){ ... doi spriteNum 1 <-> 2 ...; spriteCounter = 0; }
    //   - Cau hoi tu duy: neu dung im ma van animate thi nhan vat se "chay tai cho" -> ban xu ly the nao?
    //     (goi y: chi animate khi moving == true, hoac de lop con tu quyet dinh)
    public void animate(){
        // TODO 1.2
        if (walkDown != null) {
            switch (direction) {
                case "up":
                    currentAnimation = walkUp;
                    break;
                case "down":
                    currentAnimation = walkDown;
                    break;
                case "left":
                    currentAnimation = walkLeft;
                    break;
                case "right":
                    currentAnimation = walkRight;
                    break;
            }
            if (currentAnimation != null) {
                if (moving) {
                    currentAnimation.update();
                } else {
                    currentAnimation.reset();
                }
            }
            return;
        }

        if (!moving) {
            spriteNum = 1;
            spriteCounter = 0;
            return;
        }
        spriteCounter++;
        if(spriteCounter > animationRate){
            if(spriteNum < maxStaticImage) spriteNum++;
            else spriteNum = 1;
            spriteCounter = 0;
        }
    }

    // ---------------------------------------------------------------------------------
    // KHUNG XUONG LAP TRINH MOI FRAME: lop cha quyet dinh thu tu, lop con quyet dinh noi dung
    // ---------------------------------------------------------------------------------
    public void update(){
        setAction();        // 1. quyet dinh huong di / hanh dong
        if(collisionOn == false){ // 2. chi di chuyen neu khong bi vat can chan (Bai 2)
            move();
        }
        animate();          // 3. doi hinh de tao animation
    }

    // TODO 1.3 - takeDamage(): nhan sat thuong
    //   - if(invincibleCounter > 0 || alive == false) return;   // dang bat tu / da chet thi bo qua
    //   - hp -= amount;
    //   - if(hp <= 0){ hp = 0; alive = false; }
    //   - In ra console cho de test: System.out.println(getClass().getSimpleName() + " HP: " + hp);
    //     (getClass().getSimpleName() tra ve ten lop con, vi du "Player" -> rat tien khi co nhieu loai quai)
    public void takeDamage(int amount){
        // TODO 1.3
        if( !(invincibleCounter > 0 || alive) ) return;
        hp -= amount;
        if(hp <= 0){

            hp = 0;
            alive = false;
        }
        System.out.println(getClass().getSimpleName() + " HP: " + hp);

    }

    // TODO 1.4 - drawDebugHitbox(): ve hitbox mau do de NHIN THAY vung va cham
    //   - g2.setColor(new Color(255, 0, 0, 128));   // do, do trong suot mot chut
    //   - g2.fillRect(x + solidArea.x, y + solidArea.y, solidArea.width, solidArea.height);
    //   - Cau hoi: vi sao phai cong x + solidArea.x ma khong dung solidArea.x mot minh?
    //   - Meo: doi 128 thanh 255 se thay ro hitbox hon; ham nay se bi go khi nop bai
    public void drawDebugHitbox(Graphics2D g2){
        // TODO 1.4
        g2.setColor(new Color(255, 0, 0, 128));
        g2.fillRect(x + solidArea.x, y + solidArea.y, solidArea.width, solidArea.height);

    }
}
