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

    // ===== BAI 2: Entity can biet GamePanel =====
    // Ly do: kiem tra va cham can biet tileSize va TileManager, ma ca 2 thu do nam trong GamePanel.
    // Thay vi truyen 3-4 tham so vao tung ham, ta truyen 1 lan trong constructor:
    //   Player / Monster chi can goi super(gp) la xong.
    public GamePanel gp;

    public int x,y;
    public int speed;

    public BufferedImage up1, up2, down1, down2, left1, left2, right1, right2;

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
    // >>> REVIEW BAI 1 (DA SUA): truoc la new Rectangle(8, 8, 32, 40) nhung solidAreaDefaultY = 16
    //     -> 2 con so noi ve cung 1 thu ma LECH NHAU 8px.
    //     Nay la (8, 16, 32, 32): hinh VUONG 32x32 dat o PHAN CHAN, day hitbox cham day sprite
    //     (solidArea.y + height = 16 + 32 = 48 = chieu cao sprite).
    //     Vi sao quan trong: neu sau nay ban dich solidArea roi tra ve goc (kieu check va cham co dien)
    //     thi moi frame lech 1 chut -> hitbox "troi" dan khoi nhan vat.
    public Rectangle solidArea = new Rectangle(8, 16, 32, 32);

    // Luu lai toa do goc cua solidArea: khi check va cham ta se dich solidArea di theo entity,
    // check xong phai tra no ve goc cu -> 2 field nay dung de reset (Bai 2).
    public int solidAreaDefaultX = 8;
    public int solidAreaDefaultY = 16;

    // Do CollisionChecker bat len true khi gap tuong/vat can (Bai 2).
    // O Bai 1 chua co ai bat no, nen entity cu di chuyen binh thuong.
    public boolean collisionOn = false;

    // ===== BAI 2: HUONG DI CHUYEN BANG VECTOR =====
    // Bai 1: chi co 1 bien direction (String) -> chi di 1 trong 4 huong, khong cheo duoc.
    // Bai 2: tach lam 2 viec khac nhau, dung nham lan nhau la "2 thu de lam 2 viec khac nhau":
    //   - direction : de CHON ANH (up/down/left/right) - van chi 1 trong 4
    //   - dx, dy    : de DI CHUYEN - co the lech nhau -> di cheo
    // dx, dy la huong DA CHUAN HOA (do dai <= 1) - xem TODO 2.8.
    // Dung double chu khong phai int vi 1/can(2) ~ 0.7071 la so le; dung int se mat do chinh xac
    // -> di cheo bi giat (2 pixel / 3 pixel xen ke).
    public double dx = 0, dy = 0;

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

    // =================================================================================
    // BAI 2 - move(): di chuyen theo VECTOR (dx, dy) va TU KIEM TRA VA CHAM TUNG TRUC
    //   Bai 1: switch(direction)                -> chi di 1 huong
    //   Bai 2: dich theo (dx*speed, dy*speed)   -> di cheo duoc
    //
    // TODO 2.7 - viet lai move():
    //   1. Neu dx == 0 && dy == 0 -> return (dung im thi khong lam gi)
    //   2. collisionOn = false  (reset truoc khi kiem tra lai tu dau)
    //   3. TRUC X: doLech = dx * speed
    //        - neu gp.cChecker.willCollide(this, doLech, 0) -> collisionOn = true
    //        - nguoc lai -> x += (int) Math.round(doLech)
    //   4. TRUC Y: y het voi (0, dy * speed) va bien y
    //
    //   Cau hoi 1: vi sao phai kiem tra RIENG tung truc ma khong gop thanh 1 lan?
    //     (thu gop lai roi tuong tuong: ban ap sat tuong ben phai va bam xuong)
    //   Cau hoi 2: dx = 0.7071, speed = 4 -> thuc te di bao nhieu pixel moi frame?
    //     Math.round() lam tron -> co con "chuan" tuyet doi khong? Chap nhan duoc khong?
    //   Cau hoi 3: neu ban quen Math.round() thi sao? ((int) 2.8 = ?)
    // =================================================================================
    public void move(){
        // TODO 2.7 - DAP AN THAM KHAO (xem muc 10 cua docs/BAI-02-...md)

        // 0. Reset co: "frame NAY co bi vat can chan khong?"
        //    Phai reset TRUOC khi kiem tra, neu khong co se bi "di truyen" tu frame truoc
        //    -> bong hitbox (2.9) cu hien mau vang mai du da di ra cho trong.
        collisionOn = false;

        // 1. Dung im thi khong lam gi (dung goi cChecker cho ton cong vo ich)
        if(dx == 0 && dy == 0) return;

        // 2. TRUC X: kiem tra RIENG truoc, roi moi cong vao x
        double stepX = dx * speed;
        if(gp.cChecker.willCollide(this, stepX, 0)){
            collisionOn = true;                     // bi chan -> KHONG cong x
        }else{
            x += (int) Math.round(stepX);           // Math.round: 2.828 -> 3 (int se cat thanh 2 -> di cheo bi giat)
        }

        // 3. TRUC Y: dung vi tri x MOI (co chu y! -> hitbox biet minh da di ngang truoc do,
        //    nho vay khong bi cat vao goc tuong)
        double stepY = dy * speed;
        if(gp.cChecker.willCollide(this, 0, stepY)){
            collisionOn = true;
        }else{
            y += (int) Math.round(stepY);
        }

        // Ket qua: 1 truc bi chan thi truc con lai van chay -> "TRUOT DOC TUONG".
        // Day la ly do phai kiem tra rieng 2 truc, KHONG gop thanh willCollide(this, stepX, stepY).
    }

    // TODO 1.2 - animate(): doi hinh de tao cam giac di chuyen
    //   - spriteCounter++; if(spriteCounter > animationRate){ ... doi spriteNum 1 <-> 2 ...; spriteCounter = 0; }
    //   - Cau hoi tu duy: neu dung im ma van animate thi nhan vat se "chay tai cho" -> ban xu ly the nao?
    //     (goi y: chi animate khi moving == true, hoac de lop con tu quyet dinh)
    public void animate(){
        // TODO 1.2
        if(!moving) return;
        spriteCounter++;
        if(spriteCounter>animationRate){

            if(spriteNum < maxStaticImage) spriteNum ++;
            else spriteNum --;
            spriteCounter -= animationRate;
        }
    }

    // ---------------------------------------------------------------------------------
    // KHUNG XUONG LAP TRINH MOI FRAME: lop cha quyet dinh thu tu, lop con quyet dinh noi dung
    // ---------------------------------------------------------------------------------
    // =================================================================================
    // BAI 2 - update() DUOC SUA LAI (co ly do, khong phai thich doi):
    //   Bai 1: if(collisionOn == false){ move(); }
    //   Van de: neu frame truoc bi chan o truc Y thi collisionOn = true
    //           -> frame sau ban bam sang phai cung khong di duoc (bi "ket" vao tuong).
    //   Bai 2: va cham duoc kiem tra BEN TRONG move() cho tung truc -> bo cong if nay di.
    //   => Bai hoc: yeu cau thay doi thi duoc phep sua thiet ke cu, nhung phai hieu vi sao.
    // =================================================================================
    public void update(){
        setAction();        // 1. cap nhat hanh dong -> lop con set dx, dy (Bai 2)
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
        // >>> REVIEW BAI 1 (BUG LOGIC - luat De Morgan) - DA SUA:
        //     Ban da sua thanh:  if( !(invincibleCounter > 0 && alive) ) return;   -> VAN SAI (nghich dao!)
        //     Voi dong do: dang KHONG bat tu (counter = 0) thi ham return luon -> bam H khong mat HP bao gio.
        //     Luat: !(A && B) = !A || !B. Muon "bo qua khi dang bat tu HOAC da chet" thi viet thang y dinh:
        //       if(dang bat tu || da chet) return;
        //     Cach viet ro rang nay tot hon la dung De Morgan, vi doc la hieu ngay (khong phai "suy nguoc").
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
