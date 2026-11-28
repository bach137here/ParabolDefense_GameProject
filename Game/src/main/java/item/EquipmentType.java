package item;

/** Các trang bị có thể chế tạo trong Xưởng. */
public enum EquipmentType {
    MAGIC_NOTEBOOK("Sổ tay ma thuật", "magic_notebook", "Sát thương +1", 1, Kind.WEAPON),
    ELECTRIC_GUN("Súng điện tử", "electric_gun", "Sát thương +3, đạn nhanh hơn", 1, Kind.WEAPON),
    REINFORCED_BACKPACK("Balo gia cố", "reinforced_backpack", "Máu tối đa +4", 1, Kind.MAX_HP),
    ENERGY_DRINK("Nước tăng lực", "energy_drink", "Tốc độ bắn tăng", 3, Kind.FIRE_RATE),
    GATE_UPGRADE("Nâng cấp cổng", "gate_upgrade", "Máu tối đa cổng +50", 3, Kind.GATE_HP);

    /** Nhóm hiệu ứng của trang bị. */
    public enum Kind { WEAPON, MAX_HP, FIRE_RATE, GATE_HP }

    private final String displayName;
    private final String icon;
    private final String description;
    private final int maxCount;
    private final Kind kind;

    EquipmentType(String displayName, String icon, String description, int maxCount, Kind kind) {
        this.displayName = displayName;
        this.icon = "items/" + icon;
        this.description = description;
        this.maxCount = maxCount;
        this.kind = kind;
    }

    /** Trả về tên hiển thị tiếng Việt. */
    public String getDisplayName() { return displayName; }

    /** Trả về mô tả ngắn về hiệu ứng. */
    public String getDescription() { return description; }

    /** Trả về khóa icon theo quy ước AssetManager. */
    public String iconName() { return icon; }

    /** Trả về số lần chế tối đa. */
    public int getMaxCount() { return maxCount; }

    /** Trả về nhóm hiệu ứng. */
    public Kind getKind() { return kind; }
}
