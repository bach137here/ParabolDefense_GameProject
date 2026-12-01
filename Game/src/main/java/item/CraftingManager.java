package item;

import game.GamePanel;
import game.GameState;
import ui.WorkshopScreen;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

/** Quản lý mở Xưởng và chế tạo trang bị bằng nguyên liệu trong túi. */
public final class CraftingManager {
    /** Kết quả của một lần thử chế tạo. */
    public enum Result { OK, MISSING_ITEMS, MAXED, BAG_FULL, NOT_IN_WORKSHOP }

    private final GamePanel gp;
    private final List<Recipe> recipes = RecipeBook.defaults();
    private final int baseGateMaxHp;
    private final WorkshopScreen screen;
    private volatile boolean open;

    /** Tạo quản lý Xưởng và ghi nhớ HP tối đa ban đầu của cổng. */
    public CraftingManager(GamePanel gp) {
        if (gp == null) throw new IllegalArgumentException("GamePanel không được null");
        this.gp = gp;
        this.baseGateMaxHp = gp.gate.maxHp;
        this.screen = new WorkshopScreen(gp);
    }

    /** Chế tạo công thức nếu người chơi đang ở Xưởng và đủ nguyên liệu. */
    public synchronized Result craft(Recipe recipe) {
        if (gp.gameState != GameState.WORKSHOP) return Result.NOT_IN_WORKSHOP;
        if (recipe == null || !recipes.contains(recipe)) throw new IllegalArgumentException("Công thức không hợp lệ");
        if (recipe.isMaxed(gp.player.equipment)) return Result.MAXED;
        if (!recipe.canAfford(gp.player.inventory)) return Result.MISSING_ITEMS;
        ItemType itemResult = recipe.getItemResult();
        if (itemResult != null && !gp.player.inventory.canAdd(itemResult)) return Result.BAG_FULL;
        for (var ingredient : recipe.getIngredients().entrySet()) {
            if (!gp.player.inventory.remove(ingredient.getKey(), ingredient.getValue())) {
                throw new IllegalStateException("Túi đồ thay đổi trong lúc chế tạo");
            }
        }
        EquipmentType result = recipe.getResult();
        if (result == null) {
            gp.player.inventory.add(itemResult, 1);
        } else {
            gp.player.equipment.add(result);
            if (result == EquipmentType.BACKPACK) {
                gp.player.inventory.setBonusSlots(gp.player.equipment.count(EquipmentType.BACKPACK) * 2);
            }
        }
        if (result == EquipmentType.GATE_UPGRADE) {
            gp.gate.maxHp += 50;
            gp.gate.hp = Math.min(gp.gate.maxHp, gp.gate.hp + 50);
        }
        return Result.OK;
    }

    /** Đóng Xưởng, xóa trang bị và khôi phục HP tối đa ban đầu của cổng. */
    public synchronized void reset() {
        close();
        gp.player.equipment.clear();
        gp.player.inventory.setBonusSlots(0);
        gp.gate.maxHp = baseGateMaxHp;
    }

    /** Trả về danh sách công thức bất biến. */
    public List<Recipe> getRecipes() { return recipes; }

    /** Trả về giao diện Xưởng gắn với quản lý chế tạo này. */
    public WorkshopScreen screen() { return screen; }

    /** Chuyển cập nhật điều khiển giao diện cho thread game. */
    public void update() { screen.update(); }

    /** Vẽ giao diện đang mở hoặc gợi ý tương tác khi người chơi ở gần bàn. */
    public void drawOverlay(Graphics2D g2, boolean nearBench) {
        if (isOpen()) {
            screen.draw(g2);
        } else if (gp.gameState == GameState.WORKSHOP && nearBench && !gp.items.isInventoryOpen()) {
            int x = gp.screenWidth - 216;
            int y = gp.screenHeight - 97;
            g2.setColor(new Color(18, 24, 33, 230));
            g2.fillRoundRect(x, y, 202, 46, 8, 8);
            g2.setColor(new Color(230, 232, 219));
            g2.fillRoundRect(x + 5, y + 4, 38, 38, 5, 5);
            g2.setFont(g2.getFont().deriveFont(java.awt.Font.BOLD, 25f));
            g2.setColor(new Color(27, 33, 40));
            g2.drawString("E", x + 15, y + 32);
            g2.setColor(Color.WHITE);
            g2.setFont(g2.getFont().deriveFont(java.awt.Font.BOLD, 18f));
            g2.drawString("Bàn chế tạo", x + 52, y + 30);
        }
    }

    /** Cho biết màn Xưởng đang mở hay không. */
    public boolean isOpen() { return open && gp.gameState != GameState.GAME_OVER; }

    /** Mở màn Xưởng khi đang ở trạng thái WORKSHOP. */
    public void open() { if (gp.gameState == GameState.WORKSHOP) open = true; }

    /** Đóng màn Xưởng. */
    public void close() { open = false; }

    /** Đảo trạng thái màn; GAME_OVER luôn buộc màn phải đóng. */
    public void toggle() {
        if (gp.gameState == GameState.GAME_OVER) { close(); return; }
        if (gp.gameState != GameState.WORKSHOP) return;
        open = !open;
    }
}
