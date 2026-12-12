package world;

import entity.Entity;
import entity.Player;
import entity.Projectile;
import entity.Bomb;
import entity.defense.Defense;
import entity.defense.MachineGunEmplacement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Thế giới của một lượt chơi: công trình đã đặt, bom trên sân, đạn đang bay — và thứ tự vẽ chúng.
 *
 * <p>Trước đây ba danh sách này là field {@code public} của {@code GamePanel}, nên bất kỳ ai cũng
 * thêm/xoá trực tiếp và vòng cập nhật của chúng nằm rải trong {@code update()}. Nay module này giữ
 * chúng và tự lo phần việc lặp lại: tick, dọn xác, xếp thứ tự vẽ theo đường chân.
 *
 * <p>Cái nó che: luật dọn (phần tử chết bị bỏ), luật vẽ (ai chồng lên ai), và việc đếm thiệt hại
 * công trình. Cái nó phơi ra: ba danh sách để nơi khác duyệt — vì hàng trăm chỗ chỉ cần đọc.
 */
public final class World {

    private final List<Defense> defenses = new ArrayList<>();
    private final List<Bomb> bombs = new ArrayList<>();
    private final List<Projectile> projectiles = new ArrayList<>();

    /** Công trình đã đặt trên sân (danh sách sống, dùng để duyệt và thêm/xoá). */
    public List<Defense> defenses() {
        return defenses;
    }

    /** Bom/mìn đang trên sân. */
    public List<Bomb> bombs() {
        return bombs;
    }

    /** Đạn đang bay. */
    public List<Projectile> projectiles() {
        return projectiles;
    }

    /**
     * Cập nhật mọi công trình rồi dọn những cái đã chết.
     *
     * @return true nếu vừa mất một khẩu súng máy đã đặt (nơi gọi phải thu hồi vũ khí của người chơi)
     */
    public boolean tickDefenses() {
        for (int i = 0; i < defenses.size(); i++) {
            defenses.get(i).update();
        }
        boolean lostMachineGun = false;
        for (int i = 0; i < defenses.size(); i++) {
            Defense defense = defenses.get(i);
            if (!defense.alive && defense instanceof MachineGunEmplacement) {
                lostMachineGun = true;
            }
        }
        defenses.removeIf(defense -> !defense.alive);
        return lostMachineGun;
    }

    /** Cập nhật và dọn bom. */
    public void tickBombs() {
        for (int i = 0; i < bombs.size(); i++) {
            bombs.get(i).update();
        }
        bombs.removeIf(bomb -> !bomb.alive);
    }

    /** Cập nhật và dọn đạn. */
    public void tickProjectiles() {
        for (int i = 0; i < projectiles.size(); i++) {
            projectiles.get(i).update();
        }
        projectiles.removeIf(projectile -> !projectile.alive);
    }

    /** Xoá đạn và bom (giữ công trình) — dùng khi đổi phòng hoặc vào màn mới. */
    public void clearTransient() {
        projectiles.clear();
        bombs.clear();
    }

    /** Xoá công trình đã đặt. */
    public void clearDefenses() {
        defenses.clear();
    }

    /** Xoá toàn bộ nội dung thế giới. */
    public void clear() {
        defenses.clear();
        bombs.clear();
        projectiles.clear();
    }

    /**
     * Xếp thứ tự vẽ theo đường chân (y-sort) để thực thể đứng dưới che thực thể đứng trên.
     * Người chơi đang ngồi súng máy được vẽ ngay trên khẩu súng của mình.
     */
    public static void sortForDrawing(List<Entity> entities, Player player) {
        entities.sort(Comparator.comparingInt(entity ->
                entity == player && player.mannedMachineGun() != null
                        ? player.mannedMachineGun().getRenderBaselineY() - 1
                        : entity.getRenderBaselineY()));
    }
}