package item;

/** Các loại vật phẩm có thể rơi và được cất trong túi đồ. */
public enum ItemType {
    PAPER("Giấy nháp"),
    RED_PEN("Bút đỏ"),
    ENERGY_CAN("Lon nước tăng lực"),
    CONCRETE("Mảnh bê tông"),
    CIRCUIT("Linh kiện điện tử");

    private final String displayName;

    ItemType(String displayName) {
        this.displayName = displayName;
    }

    /** Trả về tên tiếng Việt hiển thị cho người chơi. */
    public String getDisplayName() {
        return displayName;
    }

    /** Trả về tên ảnh biểu tượng theo quy ước của AssetManager. */
    public String iconName() {
        return "items/" + name().toLowerCase();
    }
}
