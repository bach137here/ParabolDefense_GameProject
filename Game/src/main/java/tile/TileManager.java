package tile;

import game.Game;
import game.GamePanel;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;

public class TileManager {

    GamePanel gp;
    public Tile[] tiles;

    // =================================================================================
    // BAI 2 - DU LIEU BAN DO
    //   map[row][col] = so hieu tile tai o do  (row = hang = truc y, col = cot = truc x)
    //
    //   Vi sao dung int[][] chu khong phai char[][]? -> de if/switch gon hon, va mo rong
    //   len 10+ loai tile (nuoc, da, cat...) de dang.
    //
    //   Vi sao khong ve tay tung o trong draw()? -> tach DU LIEU (map) khoi CACH HIEN THI (draw).
    //   Bai 3 (map lon + camera) va Bai 4 (quai di theo ban do) deu se doc tu map[][] nay.
    // =================================================================================
    public int[][] map;

    public TileManager(GamePanel gp){

        this.gp = gp;
        tiles = new Tile[10]; // so loai tile
        getTileImages();
        loadMap();
    }
    public void getTileImages(){

        try{

            // BAI 2 - danh so lai tile cho de nho (Bai 1 dang nguoc lai: 0 = gach, 1 = co):
            //   0 = NEN co (di duoc)      1 = TUONG gach (khong di duoc)
            tiles[0] = new Tile();
            tiles[0].image = ImageIO.read(getClass().getResourceAsStream("/tiles/co.png"));
            tiles[0].collision = false;

            tiles[1] = new Tile();
            tiles[1].image = ImageIO.read(getClass().getResourceAsStream("/tiles/nen_gach.png"));
            tiles[1].collision = true; // tam dung anh nen gach lam tuong, sau nay thay bang tuong that

        }catch(IOException e){
            e.printStackTrace();
        }
    }

    // =================================================================================
    // TODO 2.2 - loadMap(): doc file /maps/world01.txt thanh mang map[][]
    //   Dinh dang file: moi DONG la 1 hang, moi KY TU la 1 o
    //       '0' = co (di duoc)        '1' = tuong (khong di duoc)
    //   Cac buoc:
    //     1. Mo file: getClass().getResourceAsStream("/maps/world01.txt")
    //     2. Doc het cac dong -> so dong = so hang, do dai dong dau = so cot
    //     3. map = new int[rows][cols]
    //     4. map[row][col] = line.charAt(col) - '0'
    //        (cau hoi: vi sao phai tru '0'? thu in ra (int)'1' se ro)
    //     5. Bat IOException -> in loi + fallback map rong toan co de game khong crash
    //   Cau hoi: file co 1 dong 5 ky tu, 1 dong 7 ky tu thi chuyen gi xay ra?
    // =================================================================================
    public void loadMap(){
        // TODO 2.2 - DAP AN THAM KHAO
        // >>> REVIEW: code cu cua ban bi loi (map khong load duoc, game chay nhung KHONG CO TUONG):
        //     1. `line.split("\\s+")` + `Integer.parseInt(...)` -> file world01.txt ghi LIEN nhau
        //        ("1111111111111111") chu khong phai "1 1 1 ...", nen numbers chi co 1 phan tu
        //        -> numbers[1] -> ArrayIndexOutOfBounds; va parseInt("1111111111111111") con vuot
        //        gioi han int (2.1 ty) -> NumberFormatException. Ca 2 deu bi catch(Exception) an di
        //        (chi in stack trace) -> ban tuong "chay duoc" nhung that ra map toan so 0.
        //     2. `col` khong duoc reset ve 0 sau moi hang -> hang thu 2 tro di vong lap trong khong chay.
        //     => Doc file theo TUNG KY TU (charAt) chu khong tach theo khoang trang.
        try{
            InputStream is = getClass().getResourceAsStream("/maps/world01.txt");
            if(is == null) throw new IOException("Khong tim thay /maps/world01.txt trong resources");

            BufferedReader br = new BufferedReader(new InputStreamReader(is));

            // 1. Doc het file vao 1 danh sach dong truoc (de biet so hang, so cot)
            java.util.List<String> lines = new java.util.ArrayList<>();
            String line;
            while((line = br.readLine()) != null){
                if(line.isBlank()) continue;          // bo qua dong trong (an toan khi file co dong cuoi)
                lines.add(line);
            }
            br.close();

            // 2. Kich thuoc map lay TU FILE (khong hard-code) -> Bai 3 map 50x50 cung chay duoc
            int rows = lines.size();
            int cols = lines.get(0).length();
            map = new int[rows][cols];

            // 3. Tung ky tu -> 1 o. Nho tru '0': '1' la ma ASCII 49, khong phai so 1!
            for(int row = 0; row < rows; row++){
                String rowLine = lines.get(row);
                for(int col = 0; col < cols && col < rowLine.length(); col++){
                    map[row][col] = rowLine.charAt(col) - '0';
                }
            }

        }catch(Exception e){
            // 4. Fallback: map rong toan co -> game van chay duoc de ban debug, khong crash.
            System.out.println("LOI loadMap: " + e);
            map = new int[gp.maxScreenRow][gp.maxScreenCol];
        }
    }

    // =================================================================================
    // TODO 2.3 - draw(): ve tile theo DU LIEU map (thay vi ve 1 loai tile cho ca man hinh)
    //   - Duyet row 0..gp.maxScreenRow-1, col 0..gp.maxScreenCol-1
    //   - int tileNum = map[row][col];
    //   - g2.drawImage(tiles[tileNum].image, col*gp.tileSize, row*gp.tileSize, gp.tileSize, gp.tileSize, null)
    //   Cau hoi: khi co camera o Bai 3, dong drawImage se phai sua o tham so nao?
    // =================================================================================
    public void draw(Graphics2D g2){

        for(int row = 0; row < gp.maxScreenRow; row++){
            for(int col = 0; col < gp.maxScreenCol; col++){
                int tileNum = map[row][col];
                g2.drawImage(tiles[tileNum].image, col*gp.tileSize, row*gp.tileSize, gp.tileSize, gp.tileSize, null);
            }
        }
    }
}
