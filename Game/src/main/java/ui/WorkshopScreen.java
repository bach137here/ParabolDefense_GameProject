package ui;

import game.GamePanel;
import game.GameState;
import item.CraftingManager;
import item.ItemType;
import item.Recipe;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

/** Giao diện giao dịch chế tạo kiểu Minecraft cho các công thức của Xưởng. */
public final class WorkshopScreen {
    private static final int PANEL_WIDTH = 760;
    private static final int PANEL_HEIGHT = 440;
    private static final int PANEL_X = 132;
    private static final int PANEL_Y = 66;
    private static final int VISIBLE_ROWS = 7;
    private static final int ROW_HEIGHT = 48;
    private static final int ROW_GAP = 4;
    private static final int LIST_X = 16;
    private static final int LIST_Y = 44;
    private static final int LIST_WIDTH = 270;
    private static final int ITEM_SLOT = 40;
    private static final int CRAFT_SLOT = 56;
    private static final int INVENTORY_COLUMNS = 9;
    private static final int INVENTORY_ROWS = 3;
    private static final int INVENTORY_SLOT = 44;
    private static final int INVENTORY_GAP = 4;
    private static final Color DIM_COLOR = new Color(0, 0, 0, 150);
    private static final Color FRAME_COLOR = new Color(0xC6, 0xC6, 0xC6);
    private static final Color DARK_COLOR = new Color(0x37, 0x37, 0x37);
    private static final Color SLOT_COLOR = new Color(0x8B, 0x8B, 0x8B);
    private static final Color GOOD_COLOR = new Color(0x55, 0xCC, 0x55);
    private static final Color MISSING_COLOR = new Color(0xFF, 0x55, 0x55);
    private static final List<ItemType> MATERIAL_TYPES = List.of(
            ItemType.PAPER, ItemType.RED_PEN, ItemType.ENERGY_CAN, ItemType.CONCRETE, ItemType.CIRCUIT);

    private final GamePanel gp;
    private final ConcurrentLinkedQueue<Click> pendingClicks = new ConcurrentLinkedQueue<>();
    private final AtomicInteger pendingWheel = new AtomicInteger();
    private volatile int mouseX = -1;
    private volatile int mouseY = -1;
    private volatile int selectedIndex;
    private volatile int scrollOffset;
    private boolean previousUp;
    private boolean previousDown;
    private boolean previousSpace;
    private volatile String statusMessage = "";
    private volatile Color statusColor = Color.WHITE;
    private volatile int statusFrames;

    /** Tạo giao diện Xưởng cho GamePanel. */
    public WorkshopScreen(GamePanel gp) {
        if (gp == null) throw new IllegalArgumentException("GamePanel không được null");
        this.gp = gp;
    }

    /** Vẽ giao diện giao dịch nếu màn Xưởng đang mở. */
    public void draw(Graphics2D graphics) {
        if (!gp.crafting.isOpen()) return;
        Graphics2D g2 = (Graphics2D) graphics.create();
        Object oldInterpolation = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        Object oldAntialias = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g2.setColor(DIM_COLOR);
        g2.fillRect(0, 0, gp.screenWidth, gp.screenHeight);
        drawFrame(g2);
        drawRecipeList(g2);
        drawRecipeDetails(g2);
        drawInventory(g2);
        drawFooter(g2);
        restoreHint(g2, RenderingHints.KEY_INTERPOLATION, oldInterpolation);
        restoreHint(g2, RenderingHints.KEY_ANTIALIASING, oldAntialias);
        g2.dispose();
    }

    /** Trả về vùng dòng đang hiển thị theo chỉ số 0 đến 6. */
    public Rectangle rowBounds(int visibleIndex) {
        if (visibleIndex < 0 || visibleIndex >= VISIBLE_ROWS) return new Rectangle();
        return new Rectangle(PANEL_X + LIST_X, PANEL_Y + LIST_Y + visibleIndex * (ROW_HEIGHT + ROW_GAP),
                LIST_WIDTH, ROW_HEIGHT);
    }

    /** Trả về vùng ô kết quả lớn có thể bấm để chế tạo. */
    public Rectangle outputSlotBounds() { return new Rectangle(PANEL_X + 550, PANEL_Y + 92, 72, 72); }

    /** Trả về vùng nút đóng ở góc phải trên. */
    public Rectangle closeButtonBounds() { return new Rectangle(PANEL_X + 720, PANEL_Y + 8, 24, 24); }

    /** Trả về vùng danh sách công thức. */
    public Rectangle listBounds() { return new Rectangle(PANEL_X + LIST_X, PANEL_Y + LIST_Y,
            LIST_WIDTH, VISIBLE_ROWS * (ROW_HEIGHT + ROW_GAP) - ROW_GAP); }

    /** Trả về chỉ số công thức đang chọn. */
    public int getSelectedIndex() { return selectedIndex; }

    /** Trả về số dòng đã cuộn khỏi đầu danh sách. */
    public int getScrollOffset() { return scrollOffset; }

    /** Tạo listener chuột chỉ đưa sự kiện vào hàng đợi thread game. */
    public MouseAdapter mouse() {
        return new MouseAdapter() {
            @Override public void mousePressed(MouseEvent event) {
                mouseX = event.getX(); mouseY = event.getY();
                if (event.getButton() == MouseEvent.BUTTON1) pendingClicks.add(new Click(event.getX(), event.getY()));
            }
            @Override public void mouseMoved(MouseEvent event) { mouseX = event.getX(); mouseY = event.getY(); }
            @Override public void mouseDragged(MouseEvent event) { mouseX = event.getX(); mouseY = event.getY(); }
            @Override public void mouseWheelMoved(MouseWheelEvent event) { pendingWheel.addAndGet(event.getWheelRotation()); }
        };
    }

    /** Cập nhật chọn công thức, cuộn, chế tạo và click trong thread game. */
    public void update() {
        if (gp.gameState != GameState.WORKSHOP) return;
        boolean up = gp.keyH.upPressed;
        boolean down = gp.keyH.downPressed;
        boolean space = gp.keyH.shootPressed;
        if (!gp.crafting.isOpen()) {
            previousUp = up; previousDown = down; previousSpace = space;
            pendingClicks.clear(); pendingWheel.set(0);
            return;
        }
        if (statusFrames > 0) statusFrames--;
        if (up && !previousUp) select(selectedIndex - 1);
        if (down && !previousDown) select(selectedIndex + 1);
        int wheel = pendingWheel.getAndSet(0);
        if (wheel != 0) scrollBy(wheel);
        Click click;
        while ((click = pendingClicks.poll()) != null) handleClick(click);
        if (gp.keyH.restartPressed) craftSelected();
        else if (space && !previousSpace) craftSelected();
        previousUp = up; previousDown = down; previousSpace = space;
    }

    private void handleClick(Click click) {
        if (!gp.crafting.isOpen()) return;
        if (closeButtonBounds().contains(click.x, click.y)) {
            gp.crafting.close();
            return;
        }
        if (outputSlotBounds().contains(click.x, click.y)) {
            craftSelected();
            return;
        }
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            if (rowBounds(row).contains(click.x, click.y)) {
                int index = scrollOffset + row;
                if (index < gp.crafting.getRecipes().size()) selectedIndex = index;
                return;
            }
        }
    }

    private void craftSelected() {
        List<Recipe> recipes = gp.crafting.getRecipes();
        if (recipes.isEmpty()) return;
        Recipe recipe = recipes.get(Math.max(0, Math.min(selectedIndex, recipes.size() - 1)));
        CraftingManager.Result result = gp.crafting.craft(recipe);
        switch (result) {
            case OK -> setStatus("Đã chế tạo: " + recipe.getResult().getDisplayName(), new Color(0x238B23));
            case MISSING_ITEMS -> setStatus("Chưa đủ nguyên liệu", new Color(0xD03030));
            case MAXED -> setStatus("Đã đạt giới hạn", new Color(0xB47A00));
            case NOT_IN_WORKSHOP -> { }
        }
    }

    private void setStatus(String message, Color color) {
        statusMessage = message;
        statusColor = color;
        statusFrames = 90;
    }

    private void select(int index) {
        selectedIndex = Math.max(0, Math.min(index, gp.crafting.getRecipes().size() - 1));
        if (selectedIndex < scrollOffset) scrollOffset = selectedIndex;
        if (selectedIndex >= scrollOffset + VISIBLE_ROWS) scrollOffset = selectedIndex - VISIBLE_ROWS + 1;
        clampScroll();
    }

    private void scrollBy(int amount) {
        scrollOffset += amount;
        clampScroll();
    }

    private void clampScroll() {
        scrollOffset = Math.max(0, Math.min(scrollOffset,
                Math.max(0, gp.crafting.getRecipes().size() - VISIBLE_ROWS)));
    }

    private record Click(int x, int y) { }

    private void drawFrame(Graphics2D g2) {
        g2.setColor(DARK_COLOR);
        g2.fillRect(PANEL_X, PANEL_Y, PANEL_WIDTH, PANEL_HEIGHT);
        g2.setColor(FRAME_COLOR);
        g2.fillRect(PANEL_X + 3, PANEL_Y + 3, PANEL_WIDTH - 6, PANEL_HEIGHT - 6);
        g2.setColor(Color.WHITE);
        g2.fillRect(PANEL_X + 3, PANEL_Y + 3, PANEL_WIDTH - 6, 2);
        g2.fillRect(PANEL_X + 3, PANEL_Y + 3, 2, PANEL_HEIGHT - 6);
        g2.setColor(new Color(0x55, 0x55, 0x55));
        g2.fillRect(PANEL_X + 3, PANEL_Y + PANEL_HEIGHT - 5, PANEL_WIDTH - 6, 2);
        g2.fillRect(PANEL_X + PANEL_WIDTH - 5, PANEL_Y + 3, 2, PANEL_HEIGHT - 6);
        drawCloseButton(g2);
    }

    private void drawCloseButton(Graphics2D g2) {
        Rectangle button = closeButtonBounds();
        g2.setColor(new Color(0xA0, 0xA0, 0xA0)); g2.fillRect(button.x, button.y, button.width, button.height);
        g2.setColor(DARK_COLOR); g2.drawRect(button.x, button.y, button.width - 1, button.height - 1);
        g2.setColor(new Color(0x40, 0x40, 0x40));
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 17));
        g2.drawString("X", button.x + 7, button.y + 18);
    }

    private void drawRecipeList(Graphics2D g2) {
        drawLabel(g2, "Công thức", PANEL_X + LIST_X, PANEL_Y + 24, 16, new Color(0x40, 0x40, 0x40));
        List<Recipe> recipes = gp.crafting.getRecipes();
        int count = Math.min(VISIBLE_ROWS, recipes.size() - scrollOffset);
        for (int row = 0; row < count; row++) {
            int recipeIndex = row + scrollOffset;
            Recipe recipe = recipes.get(recipeIndex);
            Rectangle bounds = rowBounds(row);
            Graphics2D rowG = (Graphics2D) g2.create();
            boolean maxed = recipe.isMaxed(gp.player.equipment);
            if (maxed) rowG.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f));
            boolean hovered = bounds.contains(mouseX, mouseY);
            rowG.setColor(recipeIndex == selectedIndex ? new Color(0x6B, 0x6B, 0x6B)
                    : hovered ? new Color(0x5A, 0x5A, 0x5A) : new Color(0x4A, 0x4A, 0x4A));
            rowG.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
            rowG.setColor(recipeIndex == selectedIndex ? Color.WHITE : Color.BLACK);
            rowG.drawRect(bounds.x + 1, bounds.y + 1, bounds.width - 3, bounds.height - 3);
            drawIngredientsInRow(rowG, recipe, bounds);
            if (maxed) drawLabel(rowG, "Đã đủ", bounds.x + 130, bounds.y + 31, 13, Color.WHITE);
            else if (recipe.canAfford(gp.player.inventory)) drawImage(rowG, "ui/arrow_right", bounds.x + 124, bounds.y + 8, 32, 32);
            else drawRedCross(rowG, bounds.x + 130, bounds.y + 14);
            drawItemSlot(rowG, bounds.x + 196, bounds.y + 4, ITEM_SLOT, recipe.getResult().iconName(),
                    "x1", Color.WHITE, 28);
            rowG.dispose();
        }
        if (recipes.size() > VISIBLE_ROWS) drawScrollbar(g2, recipes.size());
    }

    private void drawIngredientsInRow(Graphics2D g2, Recipe recipe, Rectangle row) {
        int slot = 0;
        for (var entry : recipe.getIngredients().entrySet()) {
            int x = row.x + 8 + slot * 48;
            Color countColor = recipe.missing(gp.player.inventory, entry.getKey()) > 0 ? MISSING_COLOR : Color.WHITE;
            drawItemSlot(g2, x, row.y + 4, ITEM_SLOT, entry.getKey().iconName(), "x" + entry.getValue(), countColor, 28);
            slot++;
        }
    }

    private void drawScrollbar(Graphics2D g2, int recipeCount) {
        int x = PANEL_X + LIST_X + LIST_WIDTH + 6;
        int y = PANEL_Y + LIST_Y;
        int height = VISIBLE_ROWS * (ROW_HEIGHT + ROW_GAP) - ROW_GAP;
        g2.setColor(DARK_COLOR); g2.fillRect(x, y, 10, height);
        int thumbHeight = Math.max(24, height * VISIBLE_ROWS / recipeCount);
        int maxOffset = Math.max(1, recipeCount - VISIBLE_ROWS);
        int thumbY = y + (height - thumbHeight) * scrollOffset / maxOffset;
        g2.setColor(new Color(0x8B, 0x8B, 0x8B)); g2.fillRect(x + 1, thumbY, 8, thumbHeight);
        g2.setColor(Color.WHITE); g2.drawRect(x + 1, thumbY, 7, thumbHeight - 1);
    }

    private void drawRecipeDetails(Graphics2D g2) {
        List<Recipe> recipes = gp.crafting.getRecipes();
        if (recipes.isEmpty()) return;
        Recipe recipe = recipes.get(Math.max(0, Math.min(selectedIndex, recipes.size() - 1)));
        int rightX = PANEL_X + 310;
        drawLabel(g2, "Xưởng - Bàn chế tạo", rightX, PANEL_Y + 30, 20, new Color(0x40, 0x40, 0x40));
        drawProgress(g2, rightX, PANEL_Y + 42, recipeProgress(), recipes.size());
        drawCraftArea(g2, recipe);
        drawDescription(g2, recipe);
    }

    private void drawFooter(Graphics2D g2) {
        drawImage(g2, "ui/key_e", PANEL_X + 674, PANEL_Y + 397, 36, 36);
        drawLabel(g2, "đóng", PANEL_X + 714, PANEL_Y + 422, 16, new Color(0x40, 0x40, 0x40));
    }

    private void drawProgress(Graphics2D g2, int x, int y, int done, int total) {
        g2.setColor(DARK_COLOR); g2.fillRect(x, y, 434, 8);
        g2.setColor(GOOD_COLOR); g2.fillRect(x, y, total == 0 ? 0 : 434 * done / total, 8);
    }

    private int recipeProgress() {
        return (int) gp.crafting.getRecipes().stream().filter(r -> gp.player.equipment.count(r.getResult()) > 0).count();
    }

    private void drawCraftArea(Graphics2D g2, Recipe recipe) {
        int firstX = PANEL_X + 330;
        int slotY = PANEL_Y + 100;
        int ingredientIndex = 0;
        for (var entry : recipe.getIngredients().entrySet()) {
            int x = firstX + ingredientIndex * 64;
            Color countColor = recipe.missing(gp.player.inventory, entry.getKey()) > 0 ? MISSING_COLOR : Color.WHITE;
            drawItemSlot(g2, x, slotY, CRAFT_SLOT, entry.getKey().iconName(), "x" + entry.getValue(), countColor, 40);
            ingredientIndex++;
        }
        if (ingredientIndex < 2) drawEmptySlot(g2, firstX + 64, slotY, CRAFT_SLOT);
        if (recipe.isMaxed(gp.player.equipment) || !recipe.canAfford(gp.player.inventory)) {
            drawRedCross(g2, PANEL_X + 484, PANEL_Y + 122);
        } else {
            drawImage(g2, "ui/arrow_right", PANEL_X + 470, PANEL_Y + 108, 48, 48);
        }
        drawItemSlot(g2, PANEL_X + 550, PANEL_Y + 92, 72, recipe.getResult().iconName(), "x1", Color.WHITE, 48);
    }

    private void drawDescription(Graphics2D g2, Recipe recipe) {
        int x = PANEL_X + 310;
        drawLabel(g2, recipe.getResult().getDisplayName(), x, PANEL_Y + 190, 18, new Color(0x30, 0x30, 0x30));
        drawLabel(g2, recipe.getResult().getDescription(), x, PANEL_Y + 214, 14, new Color(0x40, 0x40, 0x40));
        int baseline = PANEL_Y + 237;
        for (var entry : recipe.getIngredients().entrySet()) {
            int have = gp.player.inventory.count(entry.getKey());
            Color color = have < entry.getValue() ? MISSING_COLOR : new Color(0x40, 0x40, 0x40);
            drawLabel(g2, entry.getKey().getDisplayName() + ": " + Math.min(have, entry.getValue()) + "/" + entry.getValue(),
                    x, baseline, 13, color);
            baseline += 16;
        }
        if (statusFrames > 0) drawLabel(g2, statusMessage, x, PANEL_Y + 263, 13, statusColor);
    }

    private void drawInventory(Graphics2D g2) {
        int x = PANEL_X + 310;
        drawLabel(g2, "Túi đồ", x, PANEL_Y + 270, 15, new Color(0x40, 0x40, 0x40));
        for (int i = 0; i < INVENTORY_COLUMNS * INVENTORY_ROWS; i++) {
            int column = i % INVENTORY_COLUMNS;
            int row = i / INVENTORY_COLUMNS;
            int slotX = x + column * (INVENTORY_SLOT + INVENTORY_GAP);
            int slotY = PANEL_Y + 280 + row * (INVENTORY_SLOT + INVENTORY_GAP);
            drawEmptySlot(g2, slotX, slotY, INVENTORY_SLOT);
            if (i < MATERIAL_TYPES.size()) {
                ItemType type = MATERIAL_TYPES.get(i);
                int count = gp.player.inventory.count(type);
                if (count > 0) drawItemSlotContents(g2, slotX, slotY, INVENTORY_SLOT,
                        type.iconName(), "x" + count, Color.WHITE, 32);
            }
        }
    }

    private void drawItemSlot(Graphics2D g2, int x, int y, int size, String icon, String count, Color countColor, int iconSize) {
        drawEmptySlot(g2, x, y, size);
        drawItemSlotContents(g2, x, y, size, icon, count, countColor, iconSize);
    }

    private void drawItemSlotContents(Graphics2D g2, int x, int y, int size, String icon, String count, Color countColor, int iconSize) {
        int iconX = x + (size - iconSize) / 2;
        int iconY = y + (size - iconSize) / 2 - 1;
        drawImage(g2, icon, iconX, iconY, iconSize, iconSize);
        drawOutlinedCount(g2, count, x + size - 3, y + size - 3, countColor, size >= CRAFT_SLOT ? 12 : 10);
    }

    private void drawEmptySlot(Graphics2D g2, int x, int y, int size) {
        g2.setColor(SLOT_COLOR); g2.fillRect(x, y, size, size);
        g2.setColor(DARK_COLOR); g2.fillRect(x, y, size, 2); g2.fillRect(x, y, 2, size);
        g2.setColor(Color.WHITE); g2.fillRect(x, y + size - 2, size, 2); g2.fillRect(x + size - 2, y, 2, size);
    }

    private void drawRedCross(Graphics2D g2, int x, int y) {
        g2.setColor(new Color(0xD0, 0x30, 0x30));
        g2.fillRect(x + 8, y, 4, 20); g2.fillRect(x, y + 8, 20, 4);
        Graphics2D cross = (Graphics2D) g2.create();
        cross.rotate(Math.PI / 4, x + 10, y + 10);
        cross.fillRect(x + 8, y, 4, 20); cross.fillRect(x, y + 8, 20, 4);
        cross.dispose();
    }

    private void drawImage(Graphics2D g2, String key, int x, int y, int width, int height) {
        BufferedImage image = gp.assets.getImage(key);
        g2.drawImage(image, x, y, width, height, null);
    }

    private void drawOutlinedCount(Graphics2D g2, String text, int rightX, int baseline, Color color, int size) {
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, size));
        int x = rightX - g2.getFontMetrics().stringWidth(text);
        g2.setColor(Color.BLACK);
        g2.drawString(text, x - 1, baseline); g2.drawString(text, x + 1, baseline);
        g2.drawString(text, x, baseline - 1); g2.drawString(text, x, baseline + 1);
        g2.setColor(color); g2.drawString(text, x, baseline);
    }

    private void drawLabel(Graphics2D g2, String text, int x, int baseline, int size, Color color) {
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, size));
        g2.setColor(color); g2.drawString(text, x, baseline);
    }

    private static void restoreHint(Graphics2D g2, RenderingHints.Key key, Object value) {
        if (value != null) g2.setRenderingHint(key, value);
        else g2.getRenderingHints().remove(key);
    }
}
