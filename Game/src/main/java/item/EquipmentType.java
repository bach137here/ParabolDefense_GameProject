package item;

/** Các trang bị có thể chế tạo trong Xưởng. */
public enum EquipmentType {
    HUST_HEART("Trái tim Bách khoa", "hust_heart", "Triệu hồi ba linh thú hỗ trợ tấn công", 1),
    SPELLBOOK("Sách phép thuật", "spellbook", "Vòng độc làm chậm và rút máu quái", 1),
    COMPANION("Bạn trai Bách Khoa", "companion", "Bạn đồng hành đi cạnh, hỗ trợ chiến đấu và dùng khiên bảo vệ bạn", 1),
    ARTILLERY("Pháo bắn", "artillery", "Tháp pháo đặt xuống sân, bắn diện rộng nhưng ít máu", 1),
    AUTO_CARD("Thẻ nâng cấp súng máy", "auto_card", "Súng máy và tháp pháo: +1 sát thương mỗi thẻ", 3),
    GATE_UPGRADE("Nâng cấp cổng", "gate_upgrade", "Máu tối đa cổng +50", 3),
    HUST_ARMOR("Áo giáp Bách Khoa", "hust_armor", "Máu tối đa nhân vật +6 và hồi ngay 6 HP", 3),
    BACKPACK("Ba lô xịn", "reinforced_backpack", "+2 ô ba lô", 1);


    private final String displayName;
    private final String icon;
    private final String description;
    private final int maxCount;

    EquipmentType(String displayName, String icon, String description, int maxCount) {
        this.displayName = displayName;
        this.icon = "items/" + icon;
        this.description = description;
        this.maxCount = maxCount;
    }

    /** Trả về tên hiển thị tiếng Việt. */
    public String getDisplayName() { return displayName; }

    /** Trả về mô tả ngắn về hiệu ứng. */
    public String getDescription() { return description; }

    /** Trả về khóa icon theo quy ước AssetManager. */
    public String iconName() { return icon; }

    /** Trả về số lần chế tối đa. */
    public int getMaxCount() { return maxCount; }

    public ItemType inventoryType() {
        return switch (this) {
            case HUST_HEART -> ItemType.HUST_HEART;
            case SPELLBOOK -> ItemType.SPELLBOOK;
            case COMPANION -> ItemType.COMPANION;
            case ARTILLERY -> ItemType.ARTILLERY;
            case AUTO_CARD -> ItemType.AUTO_CARD;
            case GATE_UPGRADE -> ItemType.GATE_UPGRADE;
            case HUST_ARMOR -> ItemType.HUST_ARMOR;
            case BACKPACK -> ItemType.BACKPACK;
        };
    }

}
