package ui;

import game.GamePanel;
import item.CraftingManager;
import item.ItemType;
import item.Recipe;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Comparator;
import java.util.List;
import static ui.MenuPanel.*;

public final class WorkshopScreen {
    private final GamePanel gp;
    private int selectedIndex;
    private String statusMessage = "";
    private Color statusColor = TEXT;
    private int statusFrames;

    public WorkshopScreen(GamePanel gp) { this.gp = gp; }

    public void draw(Graphics2D graphics) {
        if (!gp.crafting.isOpen()) return;
        Graphics2D g = MenuPanel.open(graphics, gp, 818, 380, "Bàn chế tạo");
        List<Recipe> recipes = orderedRecipes();
        int visibleCount = Math.min(3, recipes.size());
        int maxFirst = Math.max(0, recipes.size() - visibleCount);
        int first = Math.clamp(selectedIndex - 2, 0, maxFirst);
        for (int i = first; i < Math.min(first + visibleCount, recipes.size()); i++) {
            Recipe recipe = recipes.get(i);
            int y = 78 + (i - first) * 63;
            if (canCraftNow(recipe)) glow(g, 20, y, 276, 55);
            slot(g, 20, y, 276, 55, i == selectedIndex);
            icon(g, gp, recipe.iconName(), 29, y + 7, 40);
            text(g, recipe.getDisplayName(), 77, y + 32, 15, true, TEXT);
        }
        if (recipes.size() > visibleCount) drawScrollbar(g, first, maxFirst, visibleCount, recipes.size());
        fill(g, 314, 77, 1, 232, LINE);
        Recipe recipe = recipes.get(selectedIndex);
        icon(g, gp, recipe.iconName(), 332, 76, 58);
        text(g, recipe.getDisplayName(), 403, 106, 22, true, TEXT);
        text(g, "Đã có " + recipe.ownedCount(gp.player.equipment, gp.player.inventory), 404, 131, 14, false, MUTED);
        text(g, recipe.getDescription(), 337, 164, 16, false, TEXT);
        text(g, "Nguyên liệu", 337, 202, 14, true, MUTED);
        int row = 0;
        for (var entry : recipe.getIngredients().entrySet()) {
            ItemType item = entry.getKey();
            int have = gp.player.inventory.count(item);
            int y = 213 + row++ * 36;
            icon(g, gp, item.iconName(), 337, y, 28);
            text(g, item.getDisplayName(), 379, y + 21, 16, false, TEXT);
            text(g, have + " / " + entry.getValue(), 700, y + 21, 16, true, have < entry.getValue() ? SHORT : GOLD);
        }
        String state = recipe.isMaxed(gp.player.equipment) ? "Đã đạt giới hạn"
                : canCraftNow(recipe) ? "Sẵn sàng chế tạo"
                : !recipe.canAfford(gp.player.inventory) ? "Thiếu nguyên liệu" : "Ba lô đầy";
        text(g, statusFrames > 0 ? statusMessage : state, 337, 310, 15, true,
                statusFrames > 0 ? statusColor : recipe.canAfford(gp.player.inventory) ? GOLD : SHORT);
        int x = key(g, 22, 362, "W/S", "Chọn công thức");
        x = key(g, x, 362, "E", "Chế tạo");
        key(g, x, 362, "Phím khác", "Đóng");
        g.dispose();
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
        selectedIndex = orderedRecipes().indexOf(recipe);
        switch (result) {
            case OK -> setStatus("Đã chế tạo: " + recipe.getDisplayName(), MUTED);
            case MISSING_ITEMS -> setStatus("Chưa đủ nguyên liệu", SHORT);
            case MAXED -> setStatus("Đã đạt giới hạn", GOLD);
            case BAG_FULL -> setStatus("Ba lô đầy", SHORT);
            case NOT_IN_WORKSHOP -> { }
        }
    }

    private void setStatus(String message, Color color) {
        statusMessage = message;
        statusColor = color;
        statusFrames = 90;
    }

    private void select(int index) {
        selectedIndex = Math.max(0, Math.min(index, orderedRecipes().size() - 1));
        statusFrames = 0;
    }

    private List<Recipe> orderedRecipes() {
        return gp.crafting.getRecipes().stream()
                .sorted(Comparator.comparing(this::canCraftNow).reversed())
                .toList();
    }

    private boolean canCraftNow(Recipe recipe) {
        if (recipe.isMaxed(gp.player.equipment) || !recipe.canAfford(gp.player.inventory)) return false;
        ItemType item = recipe.getItemResult();
        return item == null || gp.player.inventory.canAdd(item);
    }

    private void drawScrollbar(Graphics2D g, int first, int maxFirst, int visibleCount, int total) {
        int trackY = 78;
        int trackHeight = 181;
        int thumbHeight = Math.max(28, trackHeight * visibleCount / total);
        int thumbY = trackY + (maxFirst == 0 ? 0 : (trackHeight - thumbHeight) * first / maxFirst);
        fill(g, 303, trackY, 4, trackHeight, new Color(77, 93, 90, 150));
        fill(g, 300, thumbY, 10, thumbHeight, GOLD);
        fill(g, 302, thumbY + 2, 6, Math.max(1, thumbHeight - 4), new Color(255, 230, 156));
    }

}
