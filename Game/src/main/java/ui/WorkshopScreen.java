package ui;

import game.GamePanel;
import item.CraftingManager;
import item.ItemType;
import item.Recipe;
import java.awt.Color;
import java.awt.Graphics2D;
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
        List<Recipe> recipes = gp.crafting.getRecipes();
        int first = Math.max(0, selectedIndex - 2);
        for (int i = first; i < Math.min(first + 3, recipes.size()); i++) {
            Recipe recipe = recipes.get(i);
            int y = 78 + (i - first) * 63;
            slot(g, 20, y, 276, 55, i == selectedIndex);
            icon(g, gp, recipe.getResult().iconName(), 29, y + 7, 40);
            text(g, recipe.getResult().getDisplayName(), 77, y + 32, 15, true, TEXT);
        }
        fill(g, 314, 77, 1, 232, LINE);
        Recipe recipe = recipes.get(selectedIndex);
        var result = recipe.getResult();
        icon(g, gp, result.iconName(), 332, 76, 58);
        text(g, result.getDisplayName(), 403, 106, 22, true, TEXT);
        text(g, "Đã chế " + gp.player.equipment.count(result) + " / " + result.getMaxCount(), 404, 131, 14, false, MUTED);
        text(g, result.getDescription(), 337, 164, 16, false, TEXT);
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
                : recipe.canAfford(gp.player.inventory) ? "Sẵn sàng chế tạo" : "Thiếu nguyên liệu";
        text(g, statusFrames > 0 ? statusMessage : state, 337, 310, 15, true,
                statusFrames > 0 ? statusColor : recipe.canAfford(gp.player.inventory) ? GOLD : SHORT);
        int x = key(g, 22, 362, "W/S", "Chọn công thức");
        x = key(g, x, 362, "E", "Chế tạo");
        key(g, x, 362, "Esc", "Đóng");
        g.dispose();
    }

    public void update() {
        if (!gp.crafting.isOpen()) return;
        if (statusFrames > 0) statusFrames--;
        if (gp.keyH.navLeftPressed) { gp.crafting.close(); return; }
        if (gp.keyH.navUpPressed) select(selectedIndex - 1);
        if (gp.keyH.navDownPressed) select(selectedIndex + 1);
        if (gp.keyH.interactPressed) {
            gp.keyH.interactPressed = false;
            craftSelected();
        }
    }

    private void craftSelected() {
        List<Recipe> recipes = gp.crafting.getRecipes();
        if (recipes.isEmpty()) return;
        Recipe recipe = recipes.get(Math.max(0, Math.min(selectedIndex, recipes.size() - 1)));
        CraftingManager.Result result = gp.crafting.craft(recipe);
        switch (result) {
            case OK -> setStatus("Đã chế tạo: " + recipe.getResult().getDisplayName(), MUTED);
            case MISSING_ITEMS -> setStatus("Chưa đủ nguyên liệu", SHORT);
            case MAXED -> setStatus("Đã đạt giới hạn", GOLD);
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
        statusFrames = 0;
    }

}
