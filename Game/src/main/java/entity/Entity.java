package entity;

import game.GamePanel;   // BAI 2: Entity giu tham chieu toi GamePanel (de dung cChecker, tileSize)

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

    // BAI 2: entity nao cung giu gp de hoi cChecker/tileSize (duoc gan trong constructor ben duoi)
    public GamePanel gp;

    public int x,y;
    public double dx,dy;      // BAI 2: huong di da chuan hoa (vector) - ban da tu them
    public int speed;

    public BufferedImage up1, up2, down1, down2, left1, left2, right1, right2;

    // Mac dinh la "down" de neu lop con quen set thi van khong bi null
    public String direction = "down";

    public int spriteCounter = 0; //use this to create animation
    public int spriteNum = 1;

    // Nhip animation: cu ANIMATION_RATE frame thi doi hinh 1 lan -> so cang to animation cang cham.
    // De la field (khong phai hang so static) de sau nay moi quai co the co nhip rieng (Bai 4).
    public int animationRate = 10;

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
    // REVIEW BAI 1 (DA SUA): truoc la new Rectangle(8, 8, 32, 40) nhung solidAreaDefaultY = 16
    //   -> 2 con so noi ve cung 1 thu ma LECH NHAU 8px.
    //   Nay la (8, 16, 32, 32): hinh VUONG 32x32 o PHAN CHAN, day hitbox cham day sprite
    //   (solidArea.y + height = 16 + 32 = 48 = chieu cao sprite).
    public Rectangle solidArea = new Rectangle(8, 16, 32, 32);

    // Luu lai toa do goc cua solidArea: khi check va cham ta se dich solidArea di theo entity,
    // check xong phai tra no ve goc cu -> 2 field nay dung de reset (Bai 2).
    public int solidAreaDefaultX = 8;
    public int solidAreaDefaultY = 16;

    // Do CollisionChecker bat len true khi gap tuong/vat can (Bai 2).
    // O Bai 1 chua co ai bat no, nen entity cu di chuyen binh thuong.
    public boolean collisionOn = false;

    // ===== BAI 2: HUONG DI CHUYEN BANG VECTOR (khai bao dx, dy o dau file - xem dong 20) =====
    // Bai 1: chi co 1 bien direction (String) -> chi di 1 trong 4 huong, khong cheo duoc.
    // Bai 2 tach lam 2 viec:
    //   - direction : de CHON ANH (up/down/left/right) - van chi 1 trong 4
    //   - dx, dy    : de DI CHUYEN - co the lech nhau -> di cheo
    // dx, dy la huong DA CHUAN HOA (do dai <= 1) - xem Player.setAction()

    // ---------------------------------------------------------------------------------
    // KHOI TAO: lop con bat buoc truyen gp len (super(gp))
    // ---------------------------------------------------------------------------------
    public Entity(GamePanel gp){
        this.gp = gp;
    }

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
    // =================================================================================
    // BAI 2 - move(): di chuyen theo VECTOR (dx, dy) va TU KIEM TRA VA CHAM TUNG TRUC
    //   Bai 1: switch(direction)                -> chi di 1 huong
    //   Bai 2: dich theo (dx*speed, dy*speed)   -> di cheo duoc (8 huong)
    // =================================================================================
    public void move(){
        collisionOn = false;            // reset TRUOC moi thu: co nay phai duoc tinh lai tu dau frame

        if(dx == 0 && dy == 0) return;  // dung im thi khong lam gi

        // TRUC X: kiem tra RIENG truoc, roi moi cong vao x
        double stepX = dx * speed;
        if(gp.cChecker.willCollide(this, stepX, 0)){
            collisionOn = true;                     // bi chan -> KHONG cong x
        }else{
            x += (int) Math.round(stepX);           // Math.round: 2.828 -> 3 (ep (int) se cat thanh 2)
        }

        // TRUC Y: dung vi tri x MOI -> nho vay khong bi cat vao goc tuong
        double stepY = dy * speed;
        if(gp.cChecker.willCollide(this, 0, stepY)){
            collisionOn = true;
        }else{
            y += (int) Math.round(stepY);
        }

        // 1 truc bi chan thi truc con lai van chay -> "TRUOT DOC TUONG".
        // Day la ly do phai kiem tra rieng 2 truc, KHONG gop thanh willCollide(this, stepX, stepY).
    }

    // TODO 1.2 - animate(): doi hinh de tao cam giac di chuyen
    //   - spriteCounter++; if(spriteCounter > animationRate){ ... doi spriteNum 1 <-> 2 ...; spriteCounter = 0; }
    //   - Cau hoi tu duy: neu dung im ma van animate thi nhan vat se "chay tai cho" -> ban xu ly the nao?
    //     (goi y: chi animate khi moving == true, hoac de lop con tu quyet dinh)
    // BAI 1 (giu nguyen): khi dung im -> spriteNum = 1, spriteCounter = 0; khi di -> doi 1 <-> 2
    public void animate(){
        if(!moving){
            spriteNum = 1;
            spriteCounter = 0;
            return;
        }
        spriteCounter++;
        if(spriteCounter > animationRate){
            if(spriteNum == 1) spriteNum = 2;
            else spriteNum = 1;
            spriteCounter = 0;
        }
    }

    // ---------------------------------------------------------------------------------
    // KHUNG XUONG LAP TRINH MOI FRAME: lop cha quyet dinh thu tu, lop con quyet dinh noi dung
    // ---------------------------------------------------------------------------------
    // BAI 2: BO dong `if(collisionOn == false) move();` cua Bai 1.
    //   Ly do: neu frame truoc bi chan o truc Y thi collisionOn = true
    //          -> frame sau ban bam sang phai cung khong di duoc (bi "ket" vao tuong).
    //   Bai 2 kiem tra va cham BEN TRONG move() cho tung truc -> bo cong if nay di.
    public void update(){
        setAction();        // 1. cap nhat hanh dong -> lop con set dx, dy
        move();             // 2. di chuyen (tu goi gp.cChecker, tung truc mot)
        animate();          // 3. doi hinh de tao animation
    }

    // TODO 1.3 - takeDamage(): nhan sat thuong
    //   - if(invincibleCounter > 0 || alive == false) return;   // dang bat tu / da chet thi bo qua
    //   - hp -= amount;
    //   - if(hp <= 0){ hp = 0; alive = false; }
    //   - In ra console cho de test: System.out.println(getClass().getSimpleName() + " HP: " + hp);
    //     (getClass().getSimpleName() tra ve ten lop con, vi du "Player" -> rat tien khi co nhieu loai quai)
    public void takeDamage(int amount){
        // REVIEW BAI 1 (BUG LOGIC) - DA SUA:
        //   Ban da sua thanh:  if( !(invincibleCounter > 0 && alive) ) return;   -> VAN SAI (bi nghich dao!)
        //   Voi dong do: khi KHONG bat tu (counter = 0) thi ham return luon -> bam H khong mat HP bao gio.
        //   Luat: !(A && B) = !A || !B. Muon "bo qua khi dang bat tu HOAC da chet" thi viet thang y dinh:
        //     if(dang bat tu || da chet) return;
        if(invincibleCounter > 0 || alive == false) return;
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
