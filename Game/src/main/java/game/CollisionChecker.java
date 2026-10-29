package game;

import entity.Entity;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;

// =====================================================================================
// BAI 2 - CollisionChecker
//   Cau hoi duy nhat cua lop nay: "o tile tai toa do (x, y) co dac khong?"
//   Moi thu khac chi la bien doi toa do sao cho tra loi duoc cau hoi do.
//
//   Vi sao tach rieng thanh 1 lop?
//     - Entity/Monster/Projectile (Bai 4, 7) deu can hoi cung 1 cau hoi nay
//     - Sau nay muon doi thuat toan (vi du: dung QuadTree cho map lon) thi chi sua 1 noi
// =====================================================================================
public class CollisionChecker {

    GamePanel gp;

    public CollisionChecker(GamePanel gp){
        this.gp = gp;
    }

    // =================================================================================
    // TODO 2.4 - isSolidAt(int worldX, int worldY)
    //   Tra ve: true neu o tile chua diem (worldX, worldY) la vat can.
    //   Yeu cau:
    //     - worldX -> COT, worldY -> HANG (cau hoi: chia cho cai gi?)
    //     - Ngoai pham vi map -> coi nhu tuong (true), neu khong se ArrayIndexOutOfBounds
    //     - Dung du lieu that: gp.tileM.map[row][col] -> gp.tileM.tiles[tileNum].collision
    //   Bay nho (se gap khi ban viet map to hon):
    //     phep "/" trong Java cat ve 0 voi so am: -32 / 48 = 0 (KHONG phai -1)
    //     -> dung Math.floorDiv(worldX, gp.tileSize) neu muon dung ca toa do am
    // =================================================================================
    public boolean isSolidAt(int worldX, int worldY){
        int col = Math.floorDiv(worldX, gp.tileSize);
        int row = Math.floorDiv(worldY, gp.tileSize);

        if(gp.tileM.map == null) return false;                              // map chua load xong
        if(row < 0 || row >= gp.tileM.map.length ||
           col < 0 || col >= gp.tileM.map[row].length){
            return true;                                                    // ngoai map = tuong vo hinh
        }
        int tileNum = gp.tileM.map[row][col];
        return gp.tileM.tiles[tileNum].collision;
    }

    // =================================================================================
    // TODO 2.5 - willCollide(Entity e, double moveX, double moveY)
    //   Y nghia: "neu entity e dich chuyen them (moveX, moveY) pixel thi hitbox cua no
    //             co cham vao o dac nao khong?"
    //
    //   Yeu cau (lam dung thu tu nay):
    //     1. Tinh hinh chu nhat hitbox SAU khi dich: mep trai = e.x + e.solidArea.x + moveX,
    //        mep phai = ... + solidArea.width, mep tren/duoi tuong tu voi moveY.
    //     2. Doi 4 mep do thanh 4 chi so o: leftCol, rightCol, topRow, bottomRow (dung / gp.tileSize)
    //     3. Duyet het cac o trong khoang [topRow..bottomRow] x [leftCol..rightCol]:
    //          - Neu isSolidAt(tam o) == true -> return true
    //     4. Khong cham o nao -> return false
    //
    //   Luu y quan trong (day la loi kinh dien cua moi nguoi khi viet ham nay):
    //     Vi hitbox rong 32 con tile rong 48, hitbox co the nam trong 2 o.
    //     Neu ban chi kiem tra 1 diem (vi du goc tren trai) thi nhan vat se
    //     "xuyen qua goc tuong" o mot so vi tri -> phai duyet du CA 4 goc / ca vung giao nhau.
    //   Luu y 2: dung lay worldX cua o (leftCol * tileSize) de hoi isSolidAt, tam o la du nhat.
    // =================================================================================
    // =================================================================================
    // HAM DUNG CHUNG (nguyen tac DRY) - REVIEW: logic cua ban giu nguyen 100%,
    //   chi TACH 4 dong tinh 4 mep hitbox ra 1 cho, vi ca 2.5 va 2.6 deu can 4 so nay.
    //   Loi ich: sau nay doi cong thuc hitbox (vi du them offset) thi chi sua 1 noi.
    //   Tra ve mang 4 phan tu theo thu tu: {left, top, right, bottom} (don vi: pixel)
    // =================================================================================
    private int[] hitboxAfterMove(Entity e, double moveX, double moveY){
        int left   = (int) Math.floor(e.x + e.solidArea.x + moveX);
        int right  = (int) Math.floor(e.x + e.solidArea.x + e.solidArea.width  - 1 + moveX);
        int top    = (int) Math.floor(e.y + e.solidArea.y + moveY);
        int bottom = (int) Math.floor(e.y + e.solidArea.y + e.solidArea.height - 1 + moveY);
        return new int[]{ left, top, right, bottom };
    }

    public boolean willCollide(Entity e, double moveX, double moveY){
        // 1. Hitbox SAU khi dich chuyen (don vi: pixel)
        int[] box = hitboxAfterMove(e, moveX, moveY);
        int left   = box[0];
        int top    = box[1];
        int right  = box[2];
        int bottom = box[3];

        // 2. Doi pixel -> chi so o. Dung floorDiv de dung ca khi toa do am.
        int leftCol   = Math.floorDiv(left,   gp.tileSize);
        int rightCol  = Math.floorDiv(right,  gp.tileSize);
        int topRow    = Math.floorDiv(top,    gp.tileSize);
        int bottomRow = Math.floorDiv(bottom, gp.tileSize);

        // 3. Duyet HET cac o hitbox phu (32 > 48 nen toi da 2x2 o)
        for(int row = topRow; row <= bottomRow; row++){
            for(int col = leftCol; col <= rightCol; col++){
                // hoi TAM o, khong hoi goc: goc (col*48) co the roi vao o khac
                int centerX = col * gp.tileSize + gp.tileSize / 2;
                int centerY = row * gp.tileSize + gp.tileSize / 2;
                if(isSolidAt(centerX, centerY)) return true;   // cham 1 o dac la du
            }
        }

        // 4. Khong cham o dac nao
        return false;
    }

    // =================================================================================
    // BONUS 2.6 (khong bat buoc) - collidedTiles(...)
    //   Tra ve danh sach tam cac o ma hitbox se cham vao (rong ra ngoai map thi bo qua).
    //   Dung de ve debug: to do cac o dang chan nguoi choi -> rat truc quan khi thuyet trinh.
    //   Goi y: code phan "tinh 4 mep + duyet o" giong TODO 2.5 -> tach thanh 1 ham rieng
    //   de khong bi lap code (nguyen tac DRY).
    // =================================================================================
    public List<Point> collidedTiles(Entity e, double moveX, double moveY){
        // BONUS 2.6 - DAP AN THAM KHAO
        // Giong het willCollide (2.5), chi khac 1 dong: GOM lai thay vi return ngay.
        //   -> Khong dung lai 4 dong tinh hitbox nua (da co hitboxAfterMove).
        List<Point> result = new ArrayList<>();

        int[] box = hitboxAfterMove(e, moveX, moveY);
        int leftCol   = Math.floorDiv(box[0], gp.tileSize);
        int rightCol  = Math.floorDiv(box[2], gp.tileSize);
        int topRow    = Math.floorDiv(box[1], gp.tileSize);
        int bottomRow = Math.floorDiv(box[3], gp.tileSize);

        for(int row = topRow; row <= bottomRow; row++){
            for(int col = leftCol; col <= rightCol; col++){
                int centerX = col * gp.tileSize + gp.tileSize / 2;   // tam o
                int centerY = row * gp.tileSize + gp.tileSize / 2;
                if(isSolidAt(centerX, centerY)){
                    result.add(new Point(centerX, centerY));          // <-- CHI KHAC 2.5 O DONG NAY
                }
            }
        }
        return result;
    }
}
