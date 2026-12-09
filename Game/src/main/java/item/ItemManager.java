package item;

import game.GamePanel;
import game.GameState;
import game.SoundEffect;
import ui.InventoryScreen;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

/** Quản lý vật phẩm trên bản đồ và việc người chơi nhặt chúng. */
public class ItemManager {
    private static final int SCATTER_RADIUS = 14;

    private final GamePanel gp;
    private final List<DroppedItem> droppedItems = new ArrayList<>();
    private final InventoryScreen inventoryScreen;
    private int inventoryFullWarningFrames;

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

    public void dropAll(ItemType type) {
        int count = gp.player.inventory.count(type);
        if (count == 0 || !gp.player.inventory.remove(type, count)) return;
        int x = Math.clamp(gp.player.x + (int)Math.round(22 * gp.player.facingX), 0, gp.screenWidth - gp.tileSize);
        int y = Math.clamp(gp.player.y + (int)Math.round(22 * gp.player.facingY), 0, gp.screenHeight - gp.tileSize);
        for (int i = 0; i < count; i++) droppedItems.add(new DroppedItem(gp, type, x, y, true));
        SoundEffect.play("place");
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
        if (inventoryFullWarningFrames > 0) inventoryFullWarningFrames--;
        inventoryScreen.update();
        Rectangle playerHitbox = new Rectangle(
                gp.player.x + gp.player.solidArea.x,
                gp.player.y + gp.player.solidArea.y,
                gp.player.solidArea.width,
                gp.player.solidArea.height);
        for (DroppedItem item : droppedItems) {
            item.update();
            boolean touching = item.courtyard == gp.isInCourtyard() && playerHitbox.intersects(item.pickupArea());
            if (item.alive && item.canPickUp(touching)) {
                if (gp.player.inventory.add(item.getType(), 1)) {
                    item.alive = false;
                    SoundEffect.play("pickup");
                } else {
                    inventoryFullWarningFrames = 180;
                }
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

    /** Vẽ lớp phủ túi đồ và cảnh báo khi không còn ô trống. */
    public void drawOverlay(Graphics2D g2) {
        inventoryScreen.draw(g2);
        if (inventoryFullWarningFrames > 0) {
            String warning = "Túi đồ đầy! Mở túi và nhấn Q để vứt tất cả món đang chọn.";
            g2.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, 18));
            int width = g2.getFontMetrics().stringWidth(warning);
            int x = (gp.screenWidth - width) / 2;
            int y = gp.screenHeight - 110;
            g2.setColor(new java.awt.Color(18, 24, 33, 230));
            g2.fillRoundRect(x - 14, y - 23, width + 28, 34, 10, 10);
            g2.setColor(new java.awt.Color(255, 210, 120));
            g2.drawString(warning, x, y);
        }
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
