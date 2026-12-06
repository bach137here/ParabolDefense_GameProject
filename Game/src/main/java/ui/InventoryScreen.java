package ui;

import game.GamePanel;
import game.GameState;
import item.EquipmentType;
import item.ItemType;

import static ui.MenuPanel.*;
import java.awt.Graphics2D;
import java.util.List;

/** Màn hình hiển thị vật phẩm trong túi và kích hoạt chế độ đặt công trình phòng thủ. */
public class InventoryScreen {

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

    /** Cập nhật điều hướng ô túi đồ và kích hoạt chế độ đặt công trình. */
    public void update() {
        if (!isOpen()) return;
        var items = gp.player.inventory.orderedTypes();
        if (gp.keyH.navLeftPressed || gp.keyH.navRightPressed) {
            selectedIndex = Math.floorMod(selectedIndex + (gp.keyH.navLeftPressed ? -1 : 1), gp.player.inventory.capacity());
        }
        if (gp.keyH.arrowUpPressed || gp.keyH.arrowDownPressed) {
            int step = gp.keyH.arrowUpPressed ? -5 : 5;
            selectedIndex = Math.clamp(selectedIndex + step, 0, gp.player.inventory.capacity()-1);
        }
        ItemType type = selectedIndex < items.size() ? items.get(selectedIndex) : null;
        boolean place = type != null && type.isDefense() && gp.isInCourtyard();
        if (type == null) return;
        if (gp.keyH.dropPressed) gp.items.dropOne(type);
        else if (gp.keyH.interactPressed && type == ItemType.BOMB && gp.isInCourtyard()) {
            if (gp.placeMine()) close();
        } else if (gp.keyH.interactPressed && place) placeSelectedDefense();
        else if (gp.keyH.interactPressed && type.equipmentType() != null) useEquipment(type);
    }

    private void useEquipment(ItemType item) {
        EquipmentType type = item.equipmentType();
        if (type == null || gp.player.equipment.isMaxed(type) || !gp.player.inventory.remove(item, 1)) return;
        gp.player.equipment.add(type);
        if (type == EquipmentType.BACKPACK) {
            gp.player.inventory.setBonusSlots(gp.player.equipment.count(type) * 2);
        } else if (type == EquipmentType.GATE_UPGRADE) {
            gp.gate.maxHp += 50;
            gp.gate.hp = Math.min(gp.gate.maxHp, gp.gate.hp + 50);
        }
        close();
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
        int capacity = gp.player.inventory.capacity();
        int columns = Math.min(5, capacity);
        int extraHeight = ((capacity - 1) / columns) * 96;
        int width = 48 + columns * 114;
        Graphics2D g = MenuPanel.open(graphics, gp, width, 289 + extraHeight, "Túi đồ");
        List<ItemType> items = gp.player.inventory.orderedTypes();
        text(g, items.size() + " / " + capacity + " ô", width - 118, 39, 15, true, MUTED);
        for (int i = 0; i < capacity; i++) {
            int x = 22 + i % columns * 114;
            int y = i / columns * 96;
            slot(g, x, 77+y, 105, 88, i == selectedIndex);
            if (i >= items.size()) continue;
            ItemType item = items.get(i);
            icon(g, gp, item.iconName(), x + 24, 83+y, 57);
            text(g, "×" + gp.player.inventory.count(item), x + 9, 155+y, 14, true, TEXT);
        }

        g.translate(0, extraHeight);
        ItemType selected = selectedIndex < items.size() ? items.get(selectedIndex) : null;
        text(g, selected == null ? "Ô trống" : selected.getDisplayName(), 22, 199, 21, true, TEXT);
        if (selected != null) {
            String description = selected.description() != null ? selected.description()
                    : selected == ItemType.BOMB ? "Nổ khi quái giẫm lên"
                    : selected.isDefense() ? "Công trình phòng thủ" : "Nguyên liệu chế tạo";
            text(g, description, 22, 222, 14, false, MUTED);
            if (selected.isDefense() && gp.isInCourtyard()) key(g, 320, 204, "E", "Đặt công trình");
            else if (selected == ItemType.BOMB && gp.isInCourtyard()) key(g, 320, 204, "E", "Đặt mìn");
            else if (selected.equipmentType() != null) key(g, 320, 204, "E", "Dùng");
        }
        int controlsX = key(g, 22, 271, "A/D + ↑/↓", "Chọn ô");
        controlsX = key(g, controlsX, 271, "Q", "Thả món");
        controlsX = key(g, controlsX, 271, "Phím khác", "Đóng túi");
        key(g, controlsX, 271, "Esc", "Tạm dừng");
        g.dispose();
    }
}
