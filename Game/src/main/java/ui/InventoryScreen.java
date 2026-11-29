package ui;

import game.GamePanel;
import game.GameState;
import item.ItemType;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;

/** Màn hình hiển thị vật phẩm trong túi và kích hoạt chế độ đặt công trình phòng thủ. */
public class InventoryScreen {
    private static final int GRID_COLUMNS = item.Inventory.SLOTS;
    private static final int GRID_ROWS = 1;
    private static final int SLOT_SIZE = 48;
    private static final int PANEL_WIDTH = 368;
    private static final int PANEL_HEIGHT = 230;

    private final GamePanel gp;
    private boolean open;
    private int action; // Close, place (when available), discard one.
    private int selectedIndex = 0;

    /** Tạo màn hình túi đồ cho game panel. */
    public InventoryScreen(GamePanel gp) {
        this.gp = gp;
    }

    /** Đảo trạng thái mở/đóng túi đồ. */
    public void toggle() {
        open = !open;
        action = 0;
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
        var items = gp.player.inventory.orderedTypes();
        if (gp.keyH.navLeftPressed || gp.keyH.navRightPressed) {
            selectedIndex = Math.floorMod(selectedIndex + (gp.keyH.navLeftPressed ? -1 : 1), GRID_COLUMNS);
            action = 0;
        }
        ItemType type = selectedIndex < items.size() ? items.get(selectedIndex) : null;
        boolean place = type != null && type.isDefense() && gp.isInCourtyard();
        int choices = type == null ? 1 : place ? 3 : 2;
        action = Math.min(action, choices - 1);
        if (gp.keyH.navUpPressed || gp.keyH.navDownPressed)
            action = Math.floorMod(action + (gp.keyH.navDownPressed ? 1 : -1), choices);
        if (!gp.keyH.interactPressed) return;
        gp.keyH.interactPressed = false;
        if (action == 0) close();
        else if (place && action == 1) placeSelectedDefense();
        else {
            gp.player.inventory.remove(type, 1);
            action = 0;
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
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        int x = (gp.screenWidth - PANEL_WIDTH) / 2;
        int y = (gp.screenHeight - PANEL_HEIGHT) / 2;
        g2.setColor(new Color(0, 0, 0, 145));
        g2.fillRect(0, 0, gp.screenWidth, gp.screenHeight);
        g2.setColor(new Color(28, 28, 28));
        g2.fillRect(x - 3, y - 3, PANEL_WIDTH + 6, PANEL_HEIGHT + 6);
        bevel(g2, x, y, PANEL_WIDTH, PANEL_HEIGHT, false);
        int gx = x + 16;
        bevel(g2, gx, y + 14, 64, 64, true);
        g2.drawImage(gp.assets.getImage("player/player_down_1"), gx + 4, y + 18, 56, 56, null);
        g2.setColor(Color.DARK_GRAY);
        g2.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, 22));
        g2.drawString("Túi đồ", gx + 78, y + 43);
        g2.setFont(g2.getFont().deriveFont(15f));
        g2.drawString("HP   " + gp.player.hp + " / " + gp.player.maxHp, gx + 78, y + 65);

        List<ItemType> items = gp.player.inventory.orderedTypes();
        for (int i = 0; i < GRID_COLUMNS * GRID_ROWS; i++) {
            int sx = x + (PANEL_WIDTH - GRID_COLUMNS * SLOT_SIZE) / 2 + i % GRID_COLUMNS * SLOT_SIZE;
            int sy = y + 92 + i / GRID_COLUMNS * SLOT_SIZE;
            bevel(g2, sx, sy, SLOT_SIZE, SLOT_SIZE, true);
            if (i == selectedIndex) {
                g2.setColor(new Color(255, 255, 255, 75));
                g2.fillRect(sx + 2, sy + 2, SLOT_SIZE - 4, SLOT_SIZE - 4);
                g2.setColor(Color.WHITE);
                g2.drawRect(sx + 1, sy + 1, SLOT_SIZE - 3, SLOT_SIZE - 3);
            }
            if (i < items.size()) {
                ItemType type = items.get(i);
                g2.drawImage(gp.assets.getImage(type.iconName()), sx + 6, sy + 6, 36, 36, null);
                drawCount(g2, Integer.toString(gp.player.inventory.count(type)), sx + 44, sy + 43);
            }
        }
        ItemType selected = selectedIndex < items.size() ? items.get(selectedIndex) : null;
        g2.setColor(Color.DARK_GRAY);
        g2.setFont(g2.getFont().deriveFont(java.awt.Font.BOLD, 16f));
        g2.drawString(selected == null ? "Ô trống" : selected.getDisplayName(), gx, y + 167);
        g2.setFont(g2.getFont().deriveFont(java.awt.Font.PLAIN, 15f));
        String[] actions = selected == null ? new String[]{"Đóng"}
                : selected.isDefense() && gp.isInCourtyard() ? new String[]{"Đóng", "Đặt", "Bỏ 1 món"}
                : new String[]{"Đóng", "Bỏ 1 món"};
        int left = gx;
        for (int n = 0; n < actions.length; n++) {
            String label = (n == action ? "[E] " : "") + actions[n];
            int width = g2.getFontMetrics().stringWidth(label) + 18;
            g2.setColor(n == action ? new Color(54, 78, 70) : Color.GRAY);
            g2.fillRect(left, y + 173, width, 25);
            g2.setColor(Color.WHITE);
            g2.drawString(label, left + 9, y + 191);
            left += width + 5;
        }
        g2.setColor(Color.DARK_GRAY);
        g2.drawString("A/D  Chọn ô     W/S  Chọn thao tác", gx, y + 216);
        g2.dispose();
    }

    private void bevel(Graphics2D g, int x, int y, int w, int h, boolean inset) {
        g.setColor(inset ? new Color(82, 82, 82) : Color.WHITE);
        g.fillRect(x, y, w, h);
        int edge = inset ? 2 : 4;
        g.setColor(inset ? Color.WHITE : new Color(82, 82, 82));
        g.fillRect(x + edge, y + edge, w - edge, h - edge);
        g.setColor(inset ? new Color(139, 139, 139) : new Color(198, 198, 198));
        g.fillRect(x + edge, y + edge, w - 2 * edge, h - 2 * edge);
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
