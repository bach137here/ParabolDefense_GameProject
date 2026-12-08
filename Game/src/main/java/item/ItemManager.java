package item;

import game.GamePanel;
import game.GameState;
import game.SoundEffect;
import ui.InventoryScreen;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Quản lý vật phẩm rơi, túi đồ và việc sử dụng trang bị. */
public class ItemManager {
    private static final int SCATTER_RADIUS = 14;

    private final GamePanel gp;
    private final CopyOnWriteArrayList<DroppedItem> droppedItems = new CopyOnWriteArrayList<>();
    private final InventoryScreen inventoryScreen;

    /** Tạo bộ quản lý vật phẩm cho màn chơi. */
    public ItemManager(GamePanel gp) {
        if (gp == null) throw new IllegalArgumentException("GamePanel không được null");
        this.gp = gp;
        inventoryScreen = new InventoryScreen(gp);
    }

    /** Tạo một vật phẩm tại tọa độ thế giới. */
    public void spawn(ItemType type, int x, int y) {
        droppedItems.add(new DroppedItem(gp, type, x, y));
    }

    public void dropOne(ItemType type) {
        if (gp.player.inventory.remove(type, 1)) {
            int x = Math.clamp(gp.player.x + (int)Math.round(22 * gp.player.facingX), 0, gp.screenWidth - gp.tileSize);
            int y = Math.clamp(gp.player.y + (int)Math.round(22 * gp.player.facingY), 0, gp.screenHeight - gp.tileSize);
            droppedItems.add(new DroppedItem(gp, type, x, y, true));
            SoundEffect.play("place");
        }
    }

    public boolean equipFromInventory(ItemType item) {
        return equip(item, false);
    }

    public boolean equipFromQuickbar(ItemType item) {
        return equip(item, true);
    }

    private boolean equip(ItemType item, boolean fromQuickbar) {
        EquipmentType type = item.equipmentType();
        Equipment equipment = gp.player.equipment;
        if (type == null || equipment.isMaxed(type)) {
            return false;
        }

        boolean consumed = fromQuickbar
                ? equipment.removeQuickItem(item, 1)
                : gp.player.inventory.remove(item, 1);
        if (!consumed) {
            return false;
        }

        equipment.add(type);
        if (!fromQuickbar) {
            SoundEffect.play("equip");
        }
        switch (type) {
            case BACKPACK -> gp.player.inventory.setBonusSlots(equipment.count(type) * 2);
            case GATE_UPGRADE -> gp.gate.applyHealthUpgrade();
            case HUST_ARMOR -> gp.player.applyArmorUpgrade();
            default -> {
                // Các trang bị còn lại có hiệu ứng khi được sử dụng trong trận.
            }
        }
        return true;
    }

    /** Rải vật phẩm theo vị trí cố định quanh điểm rơi. */
    public void spawnAll(List<ItemType> types, int x, int y) {
        if (types == null) throw new IllegalArgumentException("Danh sách vật phẩm không được null");
        if (types.isEmpty()) return;
        spawn(types.get(0), x, y);
        int outerCount = types.size() - 1;
        for (int i = 0; i < outerCount; i++) {
            double angle = 2.0 * Math.PI * i / outerCount;
            int itemX = x + (int) Math.round(SCATTER_RADIUS * Math.cos(angle));
            int itemY = y + (int) Math.round(SCATTER_RADIUS * Math.sin(angle));
            spawn(types.get(i + 1), itemX, itemY);
        }
    }

    /** Cập nhật tuổi vật phẩm và tự nhặt món chạm vùng người chơi. */
    public void update() {
        if (gp.gameState == GameState.GAME_OVER) inventoryScreen.close();
        inventoryScreen.update();
        Rectangle playerHitbox = new Rectangle(
                gp.player.x + gp.player.solidArea.x,
                gp.player.y + gp.player.solidArea.y,
                gp.player.solidArea.width,
                gp.player.solidArea.height);
        for (DroppedItem item : droppedItems) {
            item.update();
            boolean touching = item.courtyard == gp.isInCourtyard() && playerHitbox.intersects(item.pickupArea());
            if (item.alive && item.canPickUp(touching) && gp.player.inventory.add(item.getType(), 1)) {
                item.alive = false;
                SoundEffect.play("pickup");
            }
        }
        droppedItems.removeIf(item -> !item.alive);
    }

    /** Vẽ các vật phẩm đang nằm trên bản đồ. */
    public void drawDrops(Graphics2D g2) {
        for (DroppedItem item : droppedItems) {
            if (item.courtyard == gp.isInCourtyard()) item.draw(g2);
        }
    }

    /** Vẽ lớp phủ túi đồ nếu túi đang mở. */
    public void drawOverlay(Graphics2D g2) {
        inventoryScreen.draw(g2);
    }

    /** Trả về trạng thái mở của túi đồ. */
    public boolean isInventoryOpen() {
        return inventoryScreen.isOpen();
    }

    /** Mở hoặc đóng túi đồ. */
    public void toggleInventory() {
        inventoryScreen.toggle();
    }

    public void closeInventory() { inventoryScreen.close(); }

    /** Trả về ảnh chụp danh sách vật phẩm đang rơi. */
    public List<DroppedItem> getDroppedItems() {
        return List.copyOf(droppedItems);
    }
}
