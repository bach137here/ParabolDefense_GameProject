package ui;

import game.GamePanel;
import game.GameState;
import item.ItemType;

import static ui.MenuPanel.*;
import java.awt.Graphics2D;
import java.util.List;

/** Màn hình hiển thị vật phẩm trong túi và kích hoạt chế độ đặt công trình phòng thủ. */
public class InventoryScreen {
    private static final int GRID_COLUMNS = item.Inventory.SLOTS;
    private final GamePanel gp;
    private boolean open;
    private int selectedIndex = 0;

    /** Tạo màn hình túi đồ cho game panel. */
    public InventoryScreen(GamePanel gp) {
        this.gp = gp;
    }

    /** Đảo trạng thái mở/đóng túi đồ. */
    public void toggle() {
        open = !open;
    }

    /** Đóng túi đồ. */
    public void close() {
        open = false;
    }

    /** Cho biết túi đồ đang mở hay không. */
    public boolean isOpen() {
        return open && gp.gameState != GameState.GAME_OVER;
    }

    /** Cập nhật điều hướng ô túi đồ và kích hoạt chế độ đặt công trình khi nhấn S. */
    public void update() {
        if (!isOpen()) return;
        var items = gp.player.inventory.orderedTypes();
        if (gp.keyH.navLeftPressed || gp.keyH.navRightPressed) {
            selectedIndex = Math.floorMod(selectedIndex + (gp.keyH.navLeftPressed ? -1 : 1), GRID_COLUMNS);
        }
        ItemType type = selectedIndex < items.size() ? items.get(selectedIndex) : null;
        boolean place = type != null && type.isDefense() && gp.isInCourtyard();
        if (type == null) return;
        if (gp.keyH.dropPressed) gp.items.dropOne(type);
        else if (gp.keyH.interactPressed && place) placeSelectedDefense();
    }

    /** Chuyển sang chế độ preview đặt công trình nếu ô đang chọn là công trình phòng thủ. */
    public void placeSelectedDefense() {
        List<ItemType> itemOrder = gp.player.inventory.orderedTypes();
        if(!gp.isInCourtyard()) return; // Chỉ cho đặt công trình trong sân
        if (selectedIndex >= itemOrder.size()) return;
        ItemType selectedType = itemOrder.get(selectedIndex);
        if (!selectedType.isDefense() || gp.player.inventory.count(selectedType) <= 0) return;

        gp.startDefensePlacement(selectedType);
        close();
    }

    /** Vẽ túi đồ nếu đang mở. */
    public void draw(Graphics2D graphics) {
        if (!isOpen()) return;
        Graphics2D g = MenuPanel.open(graphics, gp, 492, 289, "Túi đồ");
        List<ItemType> items = gp.player.inventory.orderedTypes();
        text(g, items.size() + " / " + GRID_COLUMNS + " ô", 408, 39, 15, true, MUTED);
        for (int i = 0; i < GRID_COLUMNS; i++) {
            int x = 22 + i * 114;
            slot(g, x, 77, 105, 88, i == selectedIndex);
            if (i >= items.size()) continue;
            ItemType item = items.get(i);
            icon(g, gp, item.iconName(), x + 24, 83, 57);
            text(g, "×" + gp.player.inventory.count(item), x + 9, 155, 14, true, TEXT);
        }

        ItemType selected = selectedIndex < items.size() ? items.get(selectedIndex) : null;
        text(g, selected == null ? "Ô trống" : selected.getDisplayName(), 22, 199, 21, true, TEXT);
        if (selected != null) {
            text(g, selected.isDefense() ? "Công trình phòng thủ" : "Nguyên liệu chế tạo", 22, 222, 14, false, MUTED);
            if (selected.isDefense() && gp.isInCourtyard()) key(g, 320, 204, "E", "Đặt công trình");
        }
        int x = key(g, 22, 271, "← → / A D", "Chọn ô");
        if (selected != null) x = key(g, x, 271, "Q", "Thả 1 món");
        key(g, x, 271, "Esc", "Đóng");
        g.dispose();
    }
}
