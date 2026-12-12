package world;

import entity.Entity;
import entity.Projectile;
import entity.Bomb;
import entity.defense.Defense;
import entity.defense.MachineGunEmplacement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Nội dung sống của một lượt chơi: công trình đã đặt, bom trên sân, đạn đang bay.
 *
 * <p>Module giữ luật dọn (phần tử chết bị bỏ sau mỗi tick) và luật vẽ (thứ tự theo đường chân).
 * Ba danh sách vẫn lộ ra để nơi khác duyệt và thêm/xoá; đó là giới hạn hiện tại, không phải điều
 * được bảo đảm.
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

    /** Xếp thứ tự vẽ theo đường chân: thực thể đứng thấp hơn trên màn hình được vẽ sau. */
    public static void sortForDrawing(List<Entity> entities) {
        entities.sort(Comparator.comparingInt(Entity::getRenderBaselineY));
    }
}