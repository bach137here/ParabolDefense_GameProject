package item;

import entity.defense.Autoturret;
import entity.defense.BattleMecha;
import entity.defense.Defense;
import entity.defense.MachineGunEmplacement;
import entity.defense.Sandbag;
import entity.defense.SlowTower;
import entity.defense.SniperTower;
import entity.defense.SpikeBarricade;
import entity.defense.TeslaTower;
import game.GamePanel;

/** Các loại vật phẩm có thể rơi và được cất trong túi đồ. */
public enum ItemType {
    CORE("Lõi boss", "boss_core"),
    PAPER("Giấy nháp"),
    RED_PEN("Bút đỏ"),
    ENERGY_CAN("Lon nước tăng lực"),
    CONCRETE("Mảnh bê tông"),
    CIRCUIT("Linh kiện điện tử"),
    SANDBAG("Bao cát", "sandbag_icon"),
    AUTOTURRET("Súng máy tự động", "turret_icon"),
    SPIKE_BARRICADE("Hàng rào gai", "barricade_icon"),
    MACHINE_GUN("Súng máy đặt sàn", "machine"),
    BOMB("Bom", "bomb"),
    SLOW_TOWER("Tháp làm chậm", "slow_tower_icon"),
    TESLA_TOWER("Tháp Tesla", "tesla_tower_icon"),
    SNIPER_TOWER("Tháp bắn tỉa", "sniper_tower_icon"),
    BATTLE_MECHA("Chiến Giáp Mecha", "mecha_icon");

    private final String displayName;
    private final String iconFile;

    ItemType(String displayName) {
        this(displayName, null);
    }

    ItemType(String displayName, String iconFile) {
        this.displayName = displayName;
        this.iconFile = iconFile;
    }

    /** Trả về tên tiếng Việt hiển thị cho người chơi. */
    public String getDisplayName() {
        return displayName;
    }

    /** Trả về tên ảnh biểu tượng theo quy ước của AssetManager.*/
    public String iconName() {
        String file = (iconFile != null) ? iconFile : name().toLowerCase();
        return "items/" + file;
    }

    public boolean isDefense() {
        return this == SANDBAG || this == AUTOTURRET || this == SPIKE_BARRICADE
                || this == MACHINE_GUN || this == SLOW_TOWER || this == TESLA_TOWER
                || this == SNIPER_TOWER || this == BATTLE_MECHA;
    }

    /** Tạo đối tượng Defense tương ứng tại tọa độ (x, y). */
    public Defense createDefense(GamePanel gamePanel, int x, int y) {
        return switch (this) {
            case SANDBAG -> new Sandbag(gamePanel, x, y);
            case AUTOTURRET -> new Autoturret(gamePanel, x, y);
            case SPIKE_BARRICADE -> new SpikeBarricade(gamePanel, x, y);
            case MACHINE_GUN -> new MachineGunEmplacement(gamePanel, x, y);
            case SLOW_TOWER -> new SlowTower(gamePanel, x, y);
            case TESLA_TOWER -> new TeslaTower(gamePanel, x, y);
            case SNIPER_TOWER -> new SniperTower(gamePanel, x, y);
            case BATTLE_MECHA -> new BattleMecha(gamePanel, x, y);
            default -> null;
        };
    }

}
