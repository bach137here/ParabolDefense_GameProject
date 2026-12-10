package ui;

import game.GamePanel;
import game.SoundEffect;
import item.CraftingManager;
import item.ItemType;
import item.Recipe;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Comparator;
import java.util.List;
import static ui.MenuPanel.*;

public final class WorkshopScreen {
    private static final Color READY = new Color(112, 220, 142);
    private static final int VISIBLE_ROWS = 4;
    private static final int ROW_TOP = 74;
    private static final int ROW_H = 54;
    private static final int ROW_PITCH = 62;
    private final GamePanel gp;
    private int selectedIndex;
    private int scrollTop;
    private String statusMessage = "";
    private Color statusColor = TEXT;
    private int statusFrames;

    public WorkshopScreen(GamePanel gp) { this.gp = gp; }

    public void draw(Graphics2D graphics) {
        if (!gp.crafting.isOpen()) return;
        Graphics2D g = MenuPanel.open(graphics, gp, 818, 380, "Bàn chế tạo");
        List<Recipe> recipes = orderedRecipes();
        int visibleCount = Math.min(VISIBLE_ROWS, recipes.size());
        int maxFirst = Math.max(0, recipes.size() - visibleCount);
        if (selectedIndex < scrollTop) scrollTop = selectedIndex;
        else if (selectedIndex >= scrollTop + visibleCount) scrollTop = selectedIndex - visibleCount + 1;
        scrollTop = Math.clamp(scrollTop, 0, maxFirst);
        int first = scrollTop;
        for (int i = first; i < Math.min(first + visibleCount, recipes.size()); i++) {
            Recipe recipe = recipes.get(i);
            int y = ROW_TOP + (i - first) * ROW_PITCH;
            slot(g, 20, y, 276, ROW_H, i == selectedIndex);
            if (canCraftNow(recipe)) drawReadyRing(g, 29, y + 7, 40);
            icon(g, gp, recipe.iconName(), 29, y + 7, 40);
            text(g, recipe.getDisplayName(), 77, y + 21, 14, true, TEXT);
            drawRecipeIngredients(g, recipe, 77, y + 32);
        }
        if (recipes.size() > visibleCount) drawScrollbar(g, first, maxFirst, visibleCount, recipes.size());
        Recipe recipe = recipes.get(selectedIndex);
        fill(g, 314, ROW_TOP, 1, (VISIBLE_ROWS - 1) * ROW_PITCH + ROW_H + 2, DIVIDER);
        icon(g, gp, recipe.iconName(), 332, 76, 58);
        text(g, recipe.getDisplayName(), 403, 106, 22, true, TEXT);
        text(g, "Đã có " + recipe.ownedCount(gp.player.equipment), 404, 131, 14, false, MUTED);
        String desc = recipe.getDescription();
        int descSize = 16;
        while (descSize > 12 && UIFont.stringWidth(g, desc, java.awt.Font.PLAIN, descSize) > 456) {
            descSize--;
        }
        text(g, desc, 337, 164, descSize, false, TEXT);
        text(g, "Nguyên liệu", 337, 202, 14, true, MUTED);
        int row = 0;
        for (var entry : recipe.getIngredients().entrySet()) {
            ItemType item = entry.getKey();
            int have = gp.player.inventory.count(item);
            int y = 213 + row++ * 36;
            icon(g, gp, item.iconName(), 337, y, 28);
            Color ingredientColor = (gp.demoShowMode || have >= entry.getValue()) ? READY : SHORT;
            text(g, item.getDisplayName(), 379, y + 21, 16, false, ingredientColor);
            text(g, gp.demoShowMode ? "MIỄN PHÍ" : (have + " / " + entry.getValue()), 700, y + 21, 16, true, ingredientColor);
        }
        boolean affordable = gp.demoShowMode || recipe.canAfford(gp.player.inventory);
        String state = recipe.isMaxed(gp.player.equipment) ? "Đã đạt giới hạn"
                : canCraftNow(recipe) ? (gp.demoShowMode ? "Miễn phí (Show Demo)" : "Sẵn sàng chế tạo")
                : !affordable ? "Thiếu nguyên liệu" : "Thanh vũ khí đầy";
        text(g, statusFrames > 0 ? statusMessage : state, 337, 310, 15, true,
                statusFrames > 0 ? statusColor : canCraftNow(recipe) ? GOLD : SHORT);
        int x = key(g, 22, 362, "W/S", "Chọn công thức");
        x = key(g, x, 362, "E", "Chế tạo");
        key(g, x, 362, "Phím khác", "Đóng");
        g.dispose();
    }

    private void drawRecipeIngredients(Graphics2D g, Recipe recipe, int x, int y) {
        for (var entry : recipe.getIngredients().entrySet()) {
            ItemType item = entry.getKey();
            boolean enough = gp.player.inventory.count(item) >= entry.getValue();
            if (enough) drawReadyRing(g, x, y, 14);
            icon(g, gp, item.iconName(), x, y, 14);
            text(g, gp.player.inventory.count(item) + "/" + entry.getValue(),
                    x + 16, y + 12, 10, true, enough ? READY : MUTED);
            x += 58;
        }
    }

    private void drawReadyRing(Graphics2D g, int x, int y, int size) {
        Graphics2D ring = (Graphics2D) g.create();
        ring.setColor(new Color(89, 255, 145, 55));
        ring.setStroke(new BasicStroke(5f));
        ring.drawOval(x - 2, y - 2, size + 4, size + 4);
        ring.setColor(new Color(104, 255, 153, 235));
        ring.setStroke(new BasicStroke(1.5f));
        ring.drawOval(x - 1, y - 1, size + 2, size + 2);
        ring.dispose();
    }

    public void update() {
        if (!gp.crafting.isOpen()) return;
        if (statusFrames > 0) statusFrames--;

        if (gp.keyH.navUpPressed) select(selectedIndex - 1);
        if (gp.keyH.navDownPressed) select(selectedIndex + 1);
        if (gp.keyH.interactPressed) {
            gp.keyH.interactPressed = false;
            craftSelected();
        }
    }

    private void craftSelected() {
        List<Recipe> recipes = orderedRecipes();
        if (recipes.isEmpty()) return;
        Recipe recipe = recipes.get(Math.max(0, Math.min(selectedIndex, recipes.size() - 1)));
        CraftingManager.Result result = gp.crafting.craft(recipe);
        if (result != CraftingManager.Result.OK && result != CraftingManager.Result.NOT_IN_WORKSHOP) {
            SoundEffect.play("ui_error");
        }
        selectedIndex = orderedRecipes().indexOf(recipe);
        switch (result) {
            case OK -> setStatus("Đã chế tạo: " + recipe.getDisplayName(), MUTED);
            case MISSING_ITEMS -> setStatus("Chưa đủ nguyên liệu", SHORT);
            case MAXED -> setStatus("Đã đạt giới hạn", GOLD);
            case HOTBAR_FULL -> setStatus("Thanh vũ khí đầy", SHORT);
            case NOT_IN_WORKSHOP -> { /* no-op */ }
        }
    }

    private void setStatus(String message, Color color) {
        statusMessage = message;
        statusColor = color;
        statusFrames = 90;
    }

    private void select(int index) {
        int next = Math.max(0, Math.min(index, orderedRecipes().size() - 1));
        if (next != selectedIndex) SoundEffect.play("ui_click");
        selectedIndex = next;
        statusFrames = 0;
    }

    private List<Recipe> orderedRecipes() {
        return gp.crafting.getRecipes().stream()
                .sorted(Comparator.comparing(this::canCraftNow).reversed())
                .toList();
    }

    private boolean canCraftNow(Recipe recipe) {
        if (recipe.isMaxed(gp.player.equipment)) return false;
        if (!gp.demoShowMode && !recipe.canAfford(gp.player.inventory)) return false;
        return gp.player.equipment.canAddQuickItem(recipe.outputType());
    }

    private void drawScrollbar(Graphics2D g, int first, int maxFirst, int visibleCount, int total) {
        int trackY = ROW_TOP;
        int trackHeight = (VISIBLE_ROWS - 1) * ROW_PITCH + ROW_H;
        int thumbHeight = Math.max(28, trackHeight * visibleCount / total);
        int thumbY = trackY + (maxFirst == 0 ? 0 : (trackHeight - thumbHeight) * first / maxFirst);
        fill(g, 303, trackY, 4, trackHeight, DIVIDER);
        cutSmall(g, 300, thumbY, 10, thumbHeight, INK);
        fill(g, 301, thumbY + 1, 8, Math.max(1, thumbHeight - 2), GOLD);
        fill(g, 302, thumbY + 2, 6, Math.max(1, thumbHeight - 4), LIGHT);
    }

}
