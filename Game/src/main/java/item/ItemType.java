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
import item.weapon.Weapons;

/** Các loại vật phẩm rơi vào túi hoặc được cất trên thanh nhanh. */
public enum ItemType {
    PAPER("Giấy nháp"),
    ENERGY_CAN("Lon nước tăng lực"),
    CONCRETE("Mảnh bê tông"),
    CIRCUIT("Linh kiện điện tử"),
    SANDBAG("Bao cát", "sandbag_icon"),
    AUTOTURRET("Súng máy tự động", "turret_icon"),
    SPIKE_BARRICADE("Hàng rào gai", "barricade_icon"),
    MACHINE_GUN("Súng máy đặt sàn", "machine"),
    CALCULUS_HEART("Trái tim giải tích"),
    GRADE_A("Điểm A giải tích"),
    RED_PEN("Bút đỏ"),
    BOSS_CORE("Lõi Boss"),
    BOMB("Mìn bẫy", "bomb"),
    SLOW_TOWER("Tháp làm chậm", "slow_tower_icon"),
    TESLA_TOWER("Tháp Tesla", "tesla_tower_icon"),
    SNIPER_TOWER("Tháp bắn tỉa", "sniper_tower_icon"),
    BATTLE_MECHA("Chiến Giáp Mecha", "mecha_icon"),
    BUN_BO("Bún bò", "bun_bo"),
    MEDICAL_KIT("Bộ hồi sức", "med_kit"),
    HUST_HEART(EquipmentType.HUST_HEART),
    SPELLBOOK(EquipmentType.SPELLBOOK),
    COMPANION(EquipmentType.COMPANION),
    ARTILLERY(EquipmentType.ARTILLERY),
    AUTO_CARD(EquipmentType.AUTO_CARD),
    GATE_UPGRADE(EquipmentType.GATE_UPGRADE),
    HUST_ARMOR(EquipmentType.HUST_ARMOR),
    BACKPACK(EquipmentType.BACKPACK);

    private final String displayName;
    private final String iconFile;
    private final EquipmentType equipmentType;

    ItemType(String displayName) {
        this(displayName, null, null);
    }

    ItemType(String displayName, String iconFile) {
        this(displayName, iconFile, null);
    }

    ItemType(EquipmentType equipmentType) {
        this(null, null, equipmentType);
    }

    private ItemType(String displayName, String iconFile, EquipmentType equipmentType) {
        this.displayName = displayName;
        this.iconFile = iconFile;
        this.equipmentType = equipmentType;
    }

    /** Trả về tên tiếng Việt hiển thị cho người chơi. */
    public String getDisplayName() {
        return equipmentType == null ? displayName : equipmentType.getDisplayName();
    }

    public EquipmentType equipmentType() { return equipmentType; }

    public String description() {
        if (this == BUN_BO) return "Giữ SPACE để ăn · hồi 50% máu tối đa";
        if (this == MEDICAL_KIT) return "Dùng lập tức · hồi đầy 100% máu";
        if (this == BOSS_CORE) return "Nguyên liệu hiếm chỉ rơi khi hạ Boss";
        return equipmentType == null ? null : equipmentType.getDescription();
    }

    public boolean isStackableOnHotbar() {
        return this != BUN_BO;
    }

    /** Trả về tên ảnh biểu tượng theo quy ước của AssetManager.*/
    public String iconName() {
        if (equipmentType != null) return equipmentType.iconName();
        String file = (iconFile != null) ? iconFile : name().toLowerCase();
        return "items/" + file;
    }

    public boolean isDefense() {
        return this == SANDBAG || this == AUTOTURRET || this == SPIKE_BARRICADE || this == ARTILLERY
                || this == MACHINE_GUN || this == SLOW_TOWER || this == TESLA_TOWER
                || this == SNIPER_TOWER || this == BATTLE_MECHA;
    }

    /** Trả về true nếu vật phẩm thuộc loại dùng/đặt nhanh trên thanh 6 ô phía dưới màn hình. */
    public boolean isQuickbarItem() {
        return isDefense() || this == BUN_BO || this == BOMB || this == MEDICAL_KIT || equipmentType != null;
    }

    /** Trả về true nếu là nguyên liệu thô (có thời gian tồn tại trên mặt đất trước khi biến mất). */
    public boolean isMaterial() {
        return !isQuickbarItem();
    }

    /** Tạo đối tượng Defense tương ứng tại tọa độ (x, y). */
    public Defense createDefense(GamePanel gamePanel, int x, int y) {
        return switch (this) {
            case SANDBAG -> new Sandbag(gamePanel, x, y);
            case AUTOTURRET -> new Autoturret(gamePanel, x, y);
            case SPIKE_BARRICADE -> new SpikeBarricade(gamePanel, x, y);
            case MACHINE_GUN -> {
                int level = Math.max(1, gamePanel.player.equipment.level(Weapons.MACHINE));
                yield new MachineGunEmplacement(gamePanel, x, y,
                        Weapons.MACHINE.damageAtLevel(level, gamePanel.player.equipment), level);
            }
            case SLOW_TOWER -> new SlowTower(gamePanel, x, y);
            case TESLA_TOWER -> new TeslaTower(gamePanel, x, y);
            case SNIPER_TOWER -> new SniperTower(gamePanel, x, y);
            case BATTLE_MECHA -> new BattleMecha(gamePanel, x, y);
            case ARTILLERY -> new entity.defense.ArtilleryTower(gamePanel, x, y);
            default -> null;
        };
    }

}
