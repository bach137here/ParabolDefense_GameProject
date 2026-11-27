package ui;

import game.GamePanel;
import game.GameState;
import item.ItemType;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;

/** Màn hình hiển thị vật phẩm trong túi và kích hoạt chế độ đặt công trình phòng thủ. */
public class InventoryScreen {
    private static final int PANEL_WIDTH = 340;
    private static final int PANEL_HEIGHT = 288;
    private static final int SLOT_SIZE = 72;
    private static final int ICON_SIZE = 48;
    private static final int GRID_COLUMNS = 4;
    private static final int GRID_ROWS = 2;
    private static final int TITLE_BASELINE = 48;
    private static final int GRID_TOP = 64;
    private static final int FOOTER_TOP = 224;
    private static final int COUNT_RIGHT_INSET = 6;
    private static final int COUNT_BOTTOM_INSET = 6;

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

    /** Cập nhật điều hướng ô túi đồ và kích hoạt chế độ đặt công trình khi nhấn E / ENTER. */
    public void update() {
        if (!isOpen()) return;
        int totalSlots = GRID_COLUMNS * GRID_ROWS;
        if (gp.keyH.navLeftPressed) {
            selectedIndex = (selectedIndex - 1 + totalSlots) % totalSlots;
        } else if (gp.keyH.navRightPressed) {
            selectedIndex = (selectedIndex + 1) % totalSlots;
        } else if (gp.keyH.navUpPressed) {
            selectedIndex = (selectedIndex - GRID_COLUMNS + totalSlots) % totalSlots;
        } else if (gp.keyH.navDownPressed) {
            selectedIndex = (selectedIndex + GRID_COLUMNS) % totalSlots;
        }
        if (gp.keyH.interactPressed) {
            placeSelectedDefense();
        }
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
        gp.keyH.interactPressed = false; // Ngăn nhấn E liên tục
    }

    /** Vẽ túi đồ nếu đang mở. */
    public void draw(Graphics2D graphics) {
        if (!isOpen()) return;
        Graphics2D g2 = (Graphics2D) graphics.create();
        Object oldInterpolation = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        int panelX = (gp.screenWidth - PANEL_WIDTH) / 2;
        int panelY = (gp.screenHeight - PANEL_HEIGHT) / 2;
        BufferedImage panel = gp.assets.getImage("ui/panel_bg");
        g2.drawImage(panel, panelX, panelY, PANEL_WIDTH, PANEL_HEIGHT, null);

        g2.setColor(Color.WHITE);
        g2.setFont(g2.getFont().deriveFont(22f));
        String title = "TÚI ĐỒ";
        int titleWidth = g2.getFontMetrics().stringWidth(title);
        g2.drawString(title, panelX + (PANEL_WIDTH - titleWidth) / 2,
                panelY + TITLE_BASELINE);

        int gridWidth = GRID_COLUMNS * SLOT_SIZE;
        int gridX = panelX + (PANEL_WIDTH - gridWidth) / 2;
        int gridY = panelY + GRID_TOP;
        List<ItemType> itemOrder = gp.player.inventory.orderedTypes();
        for (int index = 0; index < GRID_COLUMNS * GRID_ROWS; index++) {
            int column = index % GRID_COLUMNS;
            int row = index / GRID_COLUMNS;
            int slotX = gridX + column * SLOT_SIZE;
            int slotY = gridY + row * SLOT_SIZE;
            String slotAsset = (index == selectedIndex) ? "ui/slot_selected" : "ui/slot";
            g2.drawImage(gp.assets.getImage(slotAsset), slotX, slotY, SLOT_SIZE, SLOT_SIZE, null);

            if (index >= itemOrder.size()) continue;
            ItemType type = itemOrder.get(index);
            int count = gp.player.inventory.count(type);
            if (count == 0) continue;

            int iconX = slotX + (SLOT_SIZE - ICON_SIZE) / 2;
            int iconY = slotY + (SLOT_SIZE - ICON_SIZE) / 2;
            g2.drawImage(gp.assets.getImage(type.iconName()), iconX, iconY, ICON_SIZE, ICON_SIZE, null);
            drawCount(g2, "x" + count, slotX + SLOT_SIZE - COUNT_RIGHT_INSET,
                    slotY + SLOT_SIZE - COUNT_BOTTOM_INSET);
        }

        // Hiển thị tên vật phẩm đang chọn + hướng dẫn đặt nếu là công trình phòng thủ
        int footerY = panelY + FOOTER_TOP;
        ItemType selectedType = (selectedIndex < itemOrder.size()) ? itemOrder.get(selectedIndex) : null;
        if (selectedType != null && gp.player.inventory.count(selectedType) > 0) {
            g2.setFont(g2.getFont().deriveFont(13f));
            String hint;

            // Chỉ cho công trình được đặt trên sân
            if(gp.isInCourtyard()) {
                hint = selectedType.isDefense()
                        ? selectedType.getDisplayName() + " — [E] Đặt công trình | [TAB] Đóng"
                        : selectedType.getDisplayName() + " | [TAB] Đóng";
            }
            else {
                hint = selectedType.getDisplayName() + " | [TAB] Đóng";
            }

            int hintW = g2.getFontMetrics().stringWidth(hint);
            g2.setColor(selectedType.isDefense() ? new Color(150, 245, 165) : Color.WHITE);
            g2.drawString(hint, panelX + (PANEL_WIDTH - hintW) / 2, footerY + 26);
        } else {
            int keyX = panelX + (PANEL_WIDTH - 48 - 54) / 2;
            g2.drawImage(gp.assets.getImage("ui/key_tab"), keyX, footerY, 48, 48, null);
            g2.setColor(Color.WHITE);
            g2.setFont(g2.getFont().deriveFont(16f));
            g2.drawString("đóng", keyX + 54, footerY + 30);
        }

        if (oldInterpolation != null) {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldInterpolation);
        }
        g2.dispose();
    }

    private void drawCount(Graphics2D g2, String text, int rightX, int baseline) {
        g2.setFont(g2.getFont().deriveFont(13f));
        int width = g2.getFontMetrics().stringWidth(text);
        int x = rightX - width;
        g2.setColor(Color.BLACK);
        g2.drawString(text, x - 1, baseline);
        g2.drawString(text, x + 1, baseline);
        g2.drawString(text, x, baseline - 1);
        g2.drawString(text, x, baseline + 1);
        g2.setColor(Color.WHITE);
        g2.drawString(text, x, baseline);
    }
}
