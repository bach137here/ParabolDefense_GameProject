package tile;

import game.GamePanel;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

public class TileManager {

    GamePanel gp;
    public Tile[] tiles;

    /** map[hàng][cột] = số hiệu tile. 0 = cỏ (đi được), 1 = tường gạch (chặn). */
    public int[][] map;

    public TileManager(GamePanel gp) {
        this.gp = gp;
        tiles = new Tile[10];
        getTileImages();
        loadMap();
    }

    public void getTileImages() {
        try {
            tiles[0] = new Tile();
            tiles[0].image = ImageIO.read(getClass().getResourceAsStream("/tiles/co.png"));
            tiles[0].collision = false;

            tiles[1] = new Tile();
            tiles[1].image = ImageIO.read(getClass().getResourceAsStream("/tiles/nen_gach.png"));
            tiles[1].collision = true;
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /** Đọc /maps/world01.txt: mỗi dòng là 1 hàng, mỗi ký tự là 1 ô. */
    public void loadMap() {
        try {
            InputStream is = getClass().getResourceAsStream("/maps/world01.txt");
            if (is == null) throw new IOException("Không tìm thấy /maps/world01.txt");

            BufferedReader br = new BufferedReader(new InputStreamReader(is));
            List<String> lines = new ArrayList<>();
            String line;
            while ((line = br.readLine()) != null) {
                if (line.isBlank()) continue;
                lines.add(line);
            }
            br.close();

            int rows = lines.size();
            int cols = lines.get(0).length();
            map = new int[rows][cols];

            for (int row = 0; row < rows; row++) {
                String rowLine = lines.get(row);
                for (int col = 0; col < cols && col < rowLine.length(); col++) {
                    int tileNum = rowLine.charAt(col) - '0';
                    if (tileNum < 0 || tileNum >= tiles.length || tiles[tileNum] == null) {
                        System.out.println("Tile không hợp lệ '" + rowLine.charAt(col) + "' ở hàng " + row + ", cột " + col + " -> dùng cỏ");
                        tileNum = 0;
                    }
                    map[row][col] = tileNum;
                }
            }
        } catch (Exception e) {
            System.out.println("LỖI loadMap: " + e);
            map = new int[gp.maxScreenRow][gp.maxScreenCol];
        }
    }

    public void draw(Graphics2D g2) {
        for (int row = 0; row < gp.maxScreenRow; row++) {
            for (int col = 0; col < gp.maxScreenCol; col++) {
                int tileNum = map[row][col];
                g2.drawImage(tiles[tileNum].image, col * gp.tileSize, row * gp.tileSize, gp.tileSize, gp.tileSize, null);
            }
        }
    }
}
