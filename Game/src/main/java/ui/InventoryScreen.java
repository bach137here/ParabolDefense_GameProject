package ui;

import game.GamePanel;
import game.SoundEffect;
import game.GameState;
import item.EquipmentType;
import item.ItemType;
import item.weapon.Weapons;

import static ui.MenuPanel.*;
import java.awt.Graphics2D;
import java.util.List;

/** Màn hình hiển thị vật phẩm trong túi và kích hoạt chế độ đặt công trình phòng thủ. */
public class InventoryScreen {

    private static final int COLUMNS = 4;
    private static final int CELL = 120;
    private static final int GAP = 12;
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
        if (open) selectedIndex = Math.min(selectedIndex, gp.player.inventory.capacity() - 1);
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
        int previousIndex = selectedIndex;
        if (gp.keyH.navLeftPressed || gp.keyH.navRightPressed) {
            selectedIndex = Math.floorMod(selectedIndex + (gp.keyH.navLeftPressed ? -1 : 1), gp.player.inventory.capacity());
        }
        if (gp.keyH.navUpPressed || gp.keyH.navDownPressed) {
            int next = selectedIndex + (gp.keyH.navUpPressed ? -COLUMNS : COLUMNS);
            if (next >= 0 && next < gp.player.inventory.capacity()) selectedIndex = next;
        }
        if (selectedIndex != previousIndex) SoundEffect.play("ui_click");
        ItemType type = selectedIndex < items.size() ? items.get(selectedIndex) : null;
        boolean confirm = gp.keyH.interactPressed || gp.keyH.restartPressed;
        boolean place = type != null && type.isDefense() && gp.isInCourtyard();
        if (type == null) return;
        if (gp.keyH.dropPressed) gp.items.dropAll(type);
        else if (confirm && type == ItemType.BOMB && gp.isInCourtyard()) {
            if (gp.placeMine()) close();
        } else if (confirm && type == ItemType.MEDICAL_KIT) {
            if (gp.useMedicalKit()) close();
        } else if (confirm && type == ItemType.BUN_BO) {
            useBunBoFromInventory();
        } else if (confirm && place) placeSelectedDefense();
        else if (confirm && !type.isDefense() && type.equipmentType() != null) useEquipment(type);
    }

    private void useBunBoFromInventory() {
        if (gp.player.equipment.canAddQuickItem(ItemType.BUN_BO) && gp.player.inventory.remove(ItemType.BUN_BO, 1)) {
            gp.player.equipment.addQuickItem(ItemType.BUN_BO, 1);
            SoundEffect.play("equip");
            close();
        } else if (gp.player.hp < gp.player.maxHp && gp.player.inventory.remove(ItemType.BUN_BO, 1)) {
            gp.player.hp = Math.min(gp.player.maxHp, gp.player.hp + gp.stations.bunBoHealAmount());
            SoundEffect.play("heal");
            close();
        }
    }

    private void useEquipment(ItemType item) {
        if (item.isDefense()) return;
        EquipmentType type = item.equipmentType();
        if (type == null || gp.player.equipment.isMaxed(type) || !gp.player.inventory.remove(item, 1)) return;
        gp.player.equipment.add(type);
        SoundEffect.play("equip");
        if (type == EquipmentType.BACKPACK) {
            gp.player.inventory.setBonusSlots(gp.player.equipment.count(type) * 2);
        } else if (type == EquipmentType.GATE_UPGRADE) {
            gp.gate.maxHp += 50;
            gp.gate.hp = Math.min(gp.gate.maxHp, gp.gate.hp + 50);
        } else if (type == EquipmentType.HUST_ARMOR) {
            gp.player.applyArmorUpgrade();
        } else if (type == EquipmentType.AUTO_CARD) {
            int machineLevel = gp.player.equipment.level(Weapons.MACHINE);
            if (machineLevel > 0) gp.syncDeployedMachineGunLevel(machineLevel);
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
        var inventory = gp.player.inventory;
        int capacity = inventory.capacity();
        int width = 48 + COLUMNS * CELL + (COLUMNS - 1) * GAP;
        Graphics2D g = MenuPanel.open(graphics, gp, width, 368, "Túi đồ", false);
        List<ItemType> items = inventory.orderedTypes();
        for (int i = 0; i < capacity; i++) {
            int x = 24 + i % COLUMNS * (CELL + GAP);
            int y = 78 + i / COLUMNS * 100;
            boolean active = i == selectedIndex;
            slot(g, x, y, CELL, 88, active);
            if (i >= items.size()) {
                fill(g, x + 53, y + 43, 14, 2, DIVIDER);
                fill(g, x + 59, y + 37, 2, 14, DIVIDER);
                continue;
            }
            ItemType item = items.get(i);
            icon(g, gp, item.iconName(), x + 28, y + 10, 64);
            String count = "×" + inventory.count(item);
            int badge = UIFont.stringWidth(g, count, java.awt.Font.BOLD, 14) + 12;
            cutSmall(g, x + CELL - badge - 7, y + 58, badge, 21, INK);
            text(g, count, x + CELL - badge - 1, y + 74, 14, true, active ? GOLD : TEXT);
        }
        if (capacity == 6) {
            icon(g, gp, EquipmentType.BACKPACK.iconName(), 300, 198, 48);
            text(g, "Ba lô xịn", 360, 218, 16, true, GOLD);
            text(g, "Mở thêm 2 ô", 360, 240, 14, false, MUTED);
        }

        fill(g, 24, 285, width - 48, 1, DIVIDER);
        ItemType selected = selectedIndex < items.size() ? items.get(selectedIndex) : null;
        text(g, selected == null ? "Ô trống" : selected.getDisplayName(), 24, 317, 20, true, GOLD);
        if (selected != null) {
            String description = selected.description() != null ? selected.description()
                    : selected == ItemType.BOMB ? "Nổ khi quái giẫm lên"
                    : selected.isDefense() ? "Công trình phòng thủ" : "Nguyên liệu chế tạo";
            text(g, description, 24, 345, 14, false, MUTED);
            int kx = 326;
            if (selected.isDefense() && gp.isInCourtyard()) kx = key(g, kx, 316, "E", "Đặt công trình");
            else if (selected == ItemType.BOMB && gp.isInCourtyard()) kx = key(g, kx, 316, "E", "Đặt mìn");
            else if (selected == ItemType.BUN_BO) kx = key(g, kx, 316, "E", gp.player.equipment.canAddQuickItem(ItemType.BUN_BO) ? "Đưa lên thanh" : "Ăn");
            else if (selected == ItemType.MEDICAL_KIT || (!selected.isDefense() && selected.equipmentType() != null)) kx = key(g, kx, 316, "E", "Dùng");
            key(g, kx, 316, "Q", "Vứt tất cả");
        }
        g.dispose();
    }
}
