package game;

import entity.Entity;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;

/** Kiểm tra va chạm giữa entity và các ô tile đặc. */
public class CollisionChecker {

    GamePanel gp;

    public CollisionChecker(GamePanel gp) {
        this.gp = gp;
    }

    /** Ô chứa điểm (worldX, worldY) có phải vật cản không. Ngoài map coi như tường. */
    public boolean isSolidAt(int worldX, int worldY) {
        int col = Math.floorDiv(worldX, gp.tileSize);
        int row = Math.floorDiv(worldY, gp.tileSize);

        if (gp.tileM.map == null) return false;
        if (row < 0 || row >= gp.tileM.map.length ||
            col < 0 || col >= gp.tileM.map[row].length) {
            return true;
        }
        int tileNum = gp.tileM.map[row][col];
        return gp.tileM.tiles[tileNum].collision;
    }

    /** Trả về {left, top, right, bottom} (pixel) của hitbox sau khi dịch (moveX, moveY). */
    private int[] hitboxAfterMove(Entity e, double moveX, double moveY) {
        int left   = (int) Math.floor(e.x + e.solidArea.x + moveX);
        int right  = (int) Math.floor(e.x + e.solidArea.x + e.solidArea.width - 1 + moveX);
        int top    = (int) Math.floor(e.y + e.solidArea.y + moveY);
        int bottom = (int) Math.floor(e.y + e.solidArea.y + e.solidArea.height - 1 + moveY);
        return new int[]{left, top, right, bottom};
    }

    /** Nếu entity dịch thêm (moveX, moveY) thì hitbox có chạm ô đặc nào không. */
    public boolean willCollide(Entity e, double moveX, double moveY) {
        return !collidedTiles(e, moveX, moveY).isEmpty();
    }

    /** Danh sách tâm các ô đặc mà hitbox sẽ chạm. */
    public List<Point> collidedTiles(Entity e, double moveX, double moveY) {
        List<Point> result = new ArrayList<>();

        int[] box = hitboxAfterMove(e, moveX, moveY);
        int leftCol   = Math.floorDiv(box[0], gp.tileSize);
        int rightCol  = Math.floorDiv(box[2], gp.tileSize);
        int topRow    = Math.floorDiv(box[1], gp.tileSize);
        int bottomRow = Math.floorDiv(box[3], gp.tileSize);

        for (int row = topRow; row <= bottomRow; row++) {
            for (int col = leftCol; col <= rightCol; col++) {
                int centerX = col * gp.tileSize + gp.tileSize / 2;
                int centerY = row * gp.tileSize + gp.tileSize / 2;
                if (isSolidAt(centerX, centerY)) {
                    result.add(new Point(centerX, centerY));
                }
            }
        }
        return result;
    }
}
