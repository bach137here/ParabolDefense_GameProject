package ui;

import game.GamePanel;
import game.GameState;
import item.ItemType;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/** Màn hình hiển thị số lượng vật phẩm trong túi. */
public class InventoryScreen {
    private static final int PANEL_WIDTH = 288;
    private static final int PANEL_HEIGHT = 288;
    private static final int SLOT_SIZE = 72;
    private static final int ICON_SIZE = 48;
    private static final int GRID_COLUMNS = 3;
    private static final int GRID_ROWS = 2;
    private static final int TITLE_BASELINE = 48;
    private static final int GRID_TOP = 64;
    private static final int FOOTER_TOP = 224;
    private static final int COUNT_RIGHT_INSET = 6;
    private static final int COUNT_BOTTOM_INSET = 6;

    private final GamePanel gp;
    private boolean open;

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
        for (int index = 0; index < GRID_COLUMNS * GRID_ROWS; index++) {
            int column = index % GRID_COLUMNS;
            int row = index / GRID_COLUMNS;
            int slotX = gridX + column * SLOT_SIZE;
            int slotY = gridY + row * SLOT_SIZE;
            String slotAsset = index % 2 == 0 ? "ui/slot" : "ui/slot_selected";
            g2.drawImage(gp.assets.getImage(slotAsset), slotX, slotY, SLOT_SIZE, SLOT_SIZE, null);

            if (index >= ItemType.values().length) continue;
            ItemType type = ItemType.values()[index];
            int count = gp.player.inventory.count(type);
            int iconX = slotX + (SLOT_SIZE - ICON_SIZE) / 2;
            int iconY = slotY + (SLOT_SIZE - ICON_SIZE) / 2;
            if (count == 0) g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
            g2.drawImage(gp.assets.getImage(type.iconName()), iconX, iconY, ICON_SIZE, ICON_SIZE, null);
            g2.setComposite(AlphaComposite.SrcOver);
            drawCount(g2, "x" + count, slotX + SLOT_SIZE - COUNT_RIGHT_INSET,
                    slotY + SLOT_SIZE - COUNT_BOTTOM_INSET);
        }

        int footerY = panelY + FOOTER_TOP;
        int keyX = panelX + (PANEL_WIDTH - 48 - 54) / 2;
        g2.drawImage(gp.assets.getImage("ui/key_tab"), keyX, footerY, 48, 48, null);
        g2.setColor(Color.WHITE);
        g2.setFont(g2.getFont().deriveFont(16f));
        g2.drawString("đóng", keyX + 54, footerY + 30);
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
