import entity.Player;
import game.GamePanel;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.List;

// =====================================================================================
// Level2Smoke - harness TU KIEM TRA BAI 2 (chay tay, KHONG nam trong build Maven)
//
//   Day la "hop dong API" cua Bai 2: harness chi dung cac ten da ghi trong docs:
//     gp.cChecker.isSolidAt(int,int) / willCollide(Entity,double,double)
//     gp.tileM.map / gp.tileM.tiles
//     Entity.dx / dy / collisionOn / solidArea / solidAreaDefaultX / Y / update() / animate()
//     Player.setAction()
//   -> Neu ban doi ten cac thanh phan nay thi harness khong bien dich duoc.
//      Doi ten thi duoc (tuy ban), nhung nho sua ca harness - dung doi HANH VI.
//
//   Cach chay (trong thu muc Game/):
//     & 'C:\Program Files\apache-maven-3.9.16\bin\mvn.cmd' -q clean compile
//     javac -d tools/out -cp target/classes tools/Level2Smoke.java
//     java -cp "target/classes;tools/out" Level2Smoke
//
//   Ket qua mong doi: 0 [FAIL] khi ban lam xong het TODO 2.2 -> 2.9.
//     Phan cuoi (muc 8) kiem tra them BONUS 2.6 (collidedTiles) va 2.10 (phim F1),
//     va "smoke test" cho BONUS 2.9: ve that su vao 1 BufferedImage xem co nem exception khong
//     (khong the kiem tra MAU SAC tu dong -> ban van phai nhin bang mat).
// =====================================================================================
public class Level2Smoke {

    static int pass = 0, fail = 0;

    static void check(String ten, boolean ok, String chiTiet){
        System.out.println((ok ? "[PASS] " : "[FAIL] ") + ten + "\n        -> " + chiTiet);
        if(ok) pass++; else fail++;
    }

    static String f(double v){
        return String.format("%.4f", v);
    }

    static void clearKeys(GamePanel gp){
        gp.keyH.upPressed = false;
        gp.keyH.downPressed = false;
        gp.keyH.leftPressed = false;
        gp.keyH.rightPressed = false;
    }

    public static void main(String[] args){
        System.setProperty("java.awt.headless", "true");

        GamePanel gp;
        try{
            gp = new GamePanel();
            gp.player.setDefaultValue();
        }catch(Throwable t){
            System.out.println("[CHET] Khong tao duoc GamePanel -> " + t);
            t.printStackTrace();
            System.exit(2);
            return;
        }
        Player p = gp.player;

        System.out.println("=== KIEM TRA BAI 2: di cheo (vector) + va cham (map tu file) ===");
        System.out.println("    tileSize = " + gp.tileSize + ", speed = " + p.speed + ", solidArea = " + p.solidArea);
        System.out.println();

        // ================= 1. DU LIEU MAP =================
        int[][] map = gp.tileM.map;
        boolean shape = map != null && map.length == 12 && map[0] != null && map[0].length == 16;
        check("2.2 loadMap: map co 12 hang x 16 cot", shape,
              shape ? "map[12][16] OK" : "map = " + (map == null ? "null" : map.length + " hang"));

        if(shape){
            boolean border = true;
            for(int c = 0; c < 16; c++){ if(map[0][c] == 0 || map[11][c] == 0) border = false; }
            for(int r = 0; r < 12; r++){ if(map[r][0] == 0 || map[r][15] == 0) border = false; }
            check("2.2 loadMap: vien map la tuong", border,
                  border ? "4 vien deu = 1" : "co o vien = 0 -> doc file chua dung?");
            check("2.2 loadMap: doc dung gia tri tung o", map[1][1] == 0 && map[2][7] == 1,
                  "map[1][1] = " + map[1][1] + " (mong doi 0), map[2][7] = " + map[2][7] + " (mong doi 1)");
        }
        check("2.1 tiles: 0 = co (di duoc), 1 = tuong (dac)",
              !gp.tileM.tiles[0].collision && gp.tileM.tiles[1].collision,
              "tiles[0].collision = " + gp.tileM.tiles[0].collision + ", tiles[1].collision = " + gp.tileM.tiles[1].collision);

        // ================= 2. isSolidAt =================
        if(shape){
            boolean wall  = gp.cChecker.isSolidAt(24, 24);
            boolean grass = gp.cChecker.isSolidAt(72, 72);
            boolean out   = gp.cChecker.isSolidAt(-100, -100);
            check("2.4 isSolidAt: tam o tuong (24,24) -> true", wall, "tra ve " + wall);
            check("2.4 isSolidAt: tam o co (72,72) -> false", !grass, "tra ve " + grass);
            check("2.4 isSolidAt: ngoai map (-100,-100) -> true", out, "tra ve " + out);
        }

        // ================= 3. willCollide =================
        int wallLeftX = 7 * gp.tileSize;   // cot 7 la tuong (xem world01.txt, hang 2)
        int wallTopY  = 2 * gp.tileSize;
        int hitW = p.solidArea.width, hitH = p.solidArea.height;

        if(shape){
            p.x = wallLeftX - 1 - (p.solidArea.x + hitW);   // hitbox ket thuc cach tuong 1 pixel
            p.y = wallTopY;
            boolean x1 = gp.cChecker.willCollide(p, 1, 0);
            boolean x4 = gp.cChecker.willCollide(p, 4, 0);
            check("2.5 willCollide: cach tuong 1px, di tiep 1px -> false", !x1,
                  "willCollide(+1,0) = " + x1 + " (mep phai hitbox = " + (p.x + p.solidArea.x + hitW) + " < tuong " + wallLeftX + ")");
            check("2.5 willCollide: cach tuong 1px, di tiep 4px -> true", x4,
                  "willCollide(+4,0) = " + x4 + " (mep phai hitbox se thanh " + (p.x + p.solidArea.x + hitW + 4) + ")");
        }

        // ================= 4. setAction: vector =================
        clearKeys(gp);
        p.x = 100; p.y = 100; p.dx = 0; p.dy = 0; p.collisionOn = false;

        gp.keyH.rightPressed = true;
        p.setAction();
        check("2.8 di 1 truc: bam D -> dx = 1, dy = 0",
              Math.abs(p.dx - 1) < 1e-9 && Math.abs(p.dy) < 1e-9, "dx = " + f(p.dx) + ", dy = " + f(p.dy));

        gp.keyH.downPressed = true;
        p.setAction();
        double len = Math.sqrt(p.dx * p.dx + p.dy * p.dy);
        check("2.8 di cheo: vector duoc CHUAN HOA (|v| = 1)", Math.abs(len - 1) < 0.01,
              "dx = " + f(p.dx) + ", dy = " + f(p.dy) + ", |v| = " + f(len) + " (mong doi ~1.0000)");
        check("2.8 di cheo: huong dung (phai + xuong)", p.dx > 0 && p.dy > 0, "dx > 0 va dy > 0");

        clearKeys(gp);
        String dirCu = p.direction;
        p.setAction();
        check("2.8 dung im: dx = dy = 0, moving = false, direction KHONG doi",
              p.dx == 0 && p.dy == 0 && !p.moving && dirCu.equals(p.direction),
              "direction: " + dirCu + " -> " + p.direction + ", dx = " + f(p.dx) + ", dy = " + f(p.dy));

        // ================= 5. di chuyen that (move) =================
        clearKeys(gp);
        p.x = 100; p.y = 100; p.collisionOn = false;
        gp.keyH.rightPressed = true;
        p.update();
        check("2.7 di thang: dung bang speed moi frame", (p.x - 100) == p.speed,
              "di thang " + (p.x - 100) + " px (speed = " + p.speed + ")");

        clearKeys(gp);
        p.x = 100; p.y = 100; p.collisionOn = false;
        gp.keyH.rightPressed = true; gp.keyH.downPressed = true;
        p.update();
        int mvX = p.x - 100, mvY = p.y - 100;
        check("2.7 di cheo: CA 2 truc deu dich chuyen", mvX > 0 && mvY > 0, "x +" + mvX + ", y +" + mvY);
        check("2.7 di cheo: moi truc < speed (khong di nhanh hon 1.41 lan)",
              mvX == mvY && mvX < p.speed,
              "moi truc " + mvX + " px < speed " + p.speed + " (mong doi " + Math.round(p.speed * 0.7071) + ")");

        // ================= 6. tuong chan + truot doc tuong =================
        clearKeys(gp);
        p.x = wallLeftX - 1 - (p.solidArea.x + hitW);
        p.y = wallTopY;
        int xb = p.x;
        p.collisionOn = false;
        gp.keyH.rightPressed = true;
        p.update();
        check("2.5+2.7 tuong chan: x dung yen + collisionOn = true",
              p.x == xb && p.collisionOn, "x: " + xb + " -> " + p.x + ", collisionOn = " + p.collisionOn);

        clearKeys(gp);
        p.x = xb; p.y = wallTopY; p.collisionOn = false;
        int yb = p.y;
        gp.keyH.rightPressed = true; gp.keyH.downPressed = true;
        p.update();
        check("2.7 TRUOT DOC TUONG: X dung yen, Y van di duoc",
              p.x == xb && p.y > yb, "x: " + xb + " -> " + p.x + ", y: " + yb + " -> " + p.y);

        clearKeys(gp);
        p.x = 300; p.y = 300; p.collisionOn = false;
        gp.keyH.leftPressed = true; gp.keyH.upPressed = true;
        for(int i = 0; i < 400; i++){ p.update(); }
        int xMin = gp.tileSize - p.solidArea.x;
        int yMin = gp.tileSize - p.solidArea.y;
        check("2.5 khong xuyen tuong vien (trai/tren)", p.x >= xMin && p.y >= yMin,
              "x = " + p.x + " (min " + xMin + "), y = " + p.y + " (min " + yMin + ")");
        check("2.5 khong ra khoi man hinh", p.x >= 0 && p.y >= 0 && p.x < gp.screenWidth && p.y < gp.screenHeight,
              "x = " + p.x + ", y = " + p.y + " (man hinh " + gp.screenWidth + "x" + gp.screenHeight + ")");

        // ================= 7. 3 loi review Bai 1 =================
        check("FIX solidArea khop solidAreaDefaultX/Y",
              p.solidArea.x == p.solidAreaDefaultX && p.solidArea.y == p.solidAreaDefaultY,
              "solidArea = (" + p.solidArea.x + "," + p.solidArea.y + ") vs default = (" + p.solidAreaDefaultX + "," + p.solidAreaDefaultY + ")");

        p.maxHp = 10; p.hp = 10; p.alive = true; p.invincibleCounter = 30;
        p.takeDamage(1);
        int hpKhiBatTu = p.hp;
        p.invincibleCounter = 0;
        p.takeDamage(1);
        check("FIX takeDamage ton trong invincibleCounter", hpKhiBatTu == 10 && p.hp == 9,
              "hp khi con bat tu (30): " + hpKhiBatTu + " (mong doi 10) ; sau khi het bat tu: " + p.hp + " (mong doi 9)");

        p.moving = false; p.spriteNum = 1; p.spriteCounter = 0;
        for(int i = 0; i < 60; i++){ p.animate(); }
        check("FIX dung im thi animation dung (khong 'chay tai cho')", p.spriteNum == 1,
              "spriteNum sau 60 frame dung im = " + p.spriteNum);

        // ================= 8. BONUS 2.6 + BONUS 2.9 + BONUS 2.10 =================
        if(shape){
            // (a) Dung canh tuong cot 7 nhung CHUA cham -> danh sach phai RONG
            p.x = wallLeftX - 1 - (p.solidArea.x + hitW);
            p.y = wallTopY;
            List<Point> rong = gp.cChecker.collidedTiles(p, 1, 0);
            check("BONUS 2.6 collidedTiles: chua cham tuong -> danh sach RONG",
                  rong.isEmpty(), "size = " + rong.size() + " " + rong);

            // (b) Bat bien: danh sach rong  <=>  willCollide == false
            boolean khop1 = rong.isEmpty() == !gp.cChecker.willCollide(p, 1, 0);
            boolean khop2 = !gp.cChecker.collidedTiles(p, 4, 0).isEmpty() == gp.cChecker.willCollide(p, 4, 0);
            check("BONUS 2.6 danh sach RONG <=> willCollide == false (ca 2 chieu)", khop1 && khop2,
                  "chua cham: khop = " + khop1 + " ; da cham: khop = " + khop2);

            // (c) Dat hitbox sao cho no phu 2 COT x 2 HANG deu la tuong
            //     (san 7-8 x hang 2-3 cua world01.txt): phai liet ke DU 4 o
            //     -> chung minh ham duyet CA VUNG giao nhau, khong chi kiem tra 1 diem.
            p.x = 360;   // hitbox left = 360+8 = 368 -> cot 7 ; right = 399 -> cot 8
            p.y = 112;   // hitbox top  = 112+16 = 128 -> hang 2 ; bottom = 159 -> hang 3
            List<Point> bon = gp.cChecker.collidedTiles(p, 0, 0);
            check("BONUS 2.6 collidedTiles: hitbox trong khoi tuong 2x2 -> liet ke 4 o",
                  bon.size() == 4, "size = " + bon.size() + " " + bon);
        }

        // (d) BONUS 2.9: ve that su vao 1 BufferedImage (headless) -> khong duoc nem exception
        BufferedImage canvas = new BufferedImage(gp.screenWidth, gp.screenHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gc = canvas.createGraphics();
        p.x = 100; p.y = 100; p.dx = 0; p.dy = 0;
        p.collisionOn = false;
        gp.paintComponent(gc);                       // nhanh BINH THUONG (hitbox bong mau cyan)
        p.collisionOn = true;
        gp.paintComponent(gc);                       // nhanh BI CHAN (mau vang) + to do cac o 2.6
        gc.dispose();
        check("BONUS 2.9 paintComponent: ve hitbox bong + to do o chan (khong exception)", true,
              "debugMode = " + gp.debugMode + ", solidArea = " + p.solidArea);

        // (e) BONUS 2.10: F1 bat/tat debug
        boolean dbgTruoc = gp.debugMode;
        gp.keyH.debugTogglePressed = true;
        gp.update();
        boolean lat1 = gp.debugMode != dbgTruoc;
        gp.keyH.debugTogglePressed = true;
        gp.update();
        check("BONUS 2.10 F1: lat trang thai debug (va reset sau moi frame)",
              lat1 && gp.debugMode == dbgTruoc, dbgTruoc + " -> " + (!lat1 ? dbgTruoc : gp.debugMode) + " -> " + gp.debugMode);

        // ================= TONG KET =================
        System.out.println();
        System.out.println("===== TONG KET: " + pass + " PASS / " + fail + " FAIL =====");
        if(fail > 0){
            System.out.println("Con " + fail + " muc chua dat -> doc lai dong [FAIL] o tren, doi chieu muc 9 cua docs.");
        }else{
            System.out.println("HOAN THANH BAI 2. Chay game that de cam nhan 'do mo' khi di cheo + va cham.");
        }
        System.exit(fail == 0 ? 0 : 1);
    }
}
