package item;

/** Các trang bị có thể chế tạo trong Xưởng. */
public enum EquipmentType {
    AUTO_CARD("Thẻ nâng cấp súng máy", "auto_card", "Súng máy và tháp pháo: +1 sát thương mỗi thẻ", 3),
    MEDICAL_KIT("Bộ hồi sức", "med_kit", "Bún bò hồi thêm 1 HP mỗi bộ hồi sức", 2),
    GATE_UPGRADE("Nâng cấp cổng", "gate_upgrade", "Máu tối đa cổng +50", 3),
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

}
