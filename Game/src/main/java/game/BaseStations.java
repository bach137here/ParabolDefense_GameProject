package game;

import item.Equipment;
import item.weapon.Weapon;
import item.weapon.Weapons;
import java.util.List;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/** Physical stations on the workshop floor. The wave clock keeps running while shopping. */
public final class BaseStations {
    static final int BUN_BO_PRICE = 300;
    private static final Rectangle FOOD_COUNTER = new Rectangle(385, 370, 239, 107);
    private static final Rectangle BENCH = new Rectangle(550, 148, 102, 75);
    private static final List<Weapon> OFFERS = Weapons.CATALOG;
    private final GamePanel gp;
    private boolean open;
    private int selected;
    private int mealCount;
    private int eatingTicks;
    private int eatingHealed;
    private int mealMessageTicks;
    private boolean eating;
    private String mealMessage = "";
    private String feedback = "";

    BaseStations(GamePanel gp) { this.gp = gp; }
    static Rectangle weaponBench() { return new Rectangle(BENCH); }
    static Rectangle foodCounter() { return new Rectangle(FOOD_COUNTER); }
    public boolean isOpen() { return open && gp.gameState == GameState.WORKSHOP; }
    void close() { open = false; }

    void reset() {
        open = false;
        selected = 0;
        mealCount = eatingTicks = eatingHealed = mealMessageTicks = 0;
        eating = false;
        mealMessage = feedback = "";
    }

    private boolean nearBench() {
        Rectangle reach = weaponBench();
        reach.grow(14, 24);
        return reach.intersects(gp.player.getHitbox());
    }

    void updateFood() {
        if (mealMessageTicks > 0) mealMessageTicks--;
        if (gp.gameState != GameState.WORKSHOP || !gp.player.alive || !nearFoodStall()
                || !gp.keyH.shootPressed) return;

        if (!eating) {
            if (mealCount == 0 || gp.player.hp >= gp.player.maxHp) return;
            mealCount--;
            eating = true;
            eatingTicks = eatingHealed = 0;
        }

        int totalHealing = 6 + gp.player.equipment.count(item.EquipmentType.MEDICAL_KIT);
        int healingTarget = ++eatingTicks * totalHealing / gp.FPS;
        while (eatingHealed < healingTarget && gp.player.hp < gp.player.maxHp) {
            gp.player.hp++;
            eatingHealed++;
        }
        if (eatingTicks >= gp.FPS || gp.player.hp >= gp.player.maxHp) {
            eating = false;
            eatingTicks = eatingHealed = 0;
        }
    }

    public boolean isFoodInputActive() {
        return gp.gameState == GameState.WORKSHOP && nearFoodStall() && gp.keyH.shootPressed
                && (eating || mealCount > 0);
    }

    public int mealsAvailable() { return mealCount; }

    private boolean nearFoodStall() {
        Rectangle reach = foodCounter();
        reach.grow(20, 24);
        return reach.intersects(gp.player.getHitbox());
    }

    private void buyMeal() {
        if (gp.waveManager.spendScore(BUN_BO_PRICE)) {
            mealCount++;
            mealMessage = "Đã mua bún bò - giữ SPACE để ăn";
        } else {
            mealMessage = "Cần 300 điểm để mua bún bò";
        }
        mealMessageTicks = 120;
    }

    void handleInput() {
        if (gp.crafting.isOpen() || gp.items.isInventoryOpen()) return;
        var keys = gp.keyH;
        List<Weapon> offers = OFFERS;
        if (!open) {
            if (keys.interactPressed && nearBench()) {
                open = true;
                feedback = "";
                keys.interactPressed = false;
            } else if (keys.interactPressed && nearFoodStall()) {
                keys.interactPressed = false;
                buyMeal();
            }
            return;
        }

        if (keys.navUpPressed || keys.navDownPressed) {
            open = false;
            return;
        }
        if (keys.navLeftPressed || keys.navRightPressed) {
            selected = Math.floorMod(selected + (keys.navLeftPressed ? -1 : 1), offers.size());
            feedback = "";
        }
        if (!gp.player.equipment.selectionLocked() && keys.slotPressed >= 0 && gp.player.equipment.level(offers.get(selected)) > 0) {
            feedback = gp.player.equipment.assign(offers.get(selected), keys.slotPressed)
                    ? "Đã gán ô " + (keys.slotPressed + 1) : "Ô này đang chứa vật phẩm";
        }
        if (keys.interactPressed) {
            keys.interactPressed = false;
            transact(offers.get(selected));
        }
    }

    private void transact(Weapon weapon) {
        var gear = gp.player.equipment;
        if (gear.level(weapon) == 0) {
            if (!gear.canAcquire(weapon)) {
                feedback = "Thanh vũ khí đã đầy";
                return;
            }
            if (!gp.waveManager.spendAtArmory(weapon.price, weapon.melee())) {
                feedback = gp.waveManager.getScore()<weapon.price ? "Thiếu điểm" : "Giữ điểm mua kiếm để phá khiên";
                return;
            }
            gear.acquire(weapon);
            feedback = gear.selectionLocked() ? "Đã mua · Gán ô sau khi Ulti kết thúc" : "Đã mua · Ô " + (gear.activeSlot() + 1);
        } else if (gear.level(weapon) == Equipment.MAX_WEAPON_LEVEL) {
            feedback = "Đã đạt cấp tối đa";
        } else {
            feedback = gear.upgrade(weapon, gp) ? "Đã nâng cấp" : "Cần thêm đòn trúng hoặc nguyên liệu";
        }
    }

    void drawLabels(Graphics2D g) {
        label(g, nearBench() ? "[E] Khu nâng cấp" : "Khu nâng cấp", BENCH.x + BENCH.width / 2, BENCH.y - 7);
        int foodCenter = FOOD_COUNTER.x + FOOD_COUNTER.width / 2;
        foodLabel(g, nearFoodStall() ? "[E] Mua bún bò · 300 điểm" : "Bún bò · hồi máu",
                foodCenter, FOOD_COUNTER.y - 5);
        if (nearFoodStall() || mealCount > 0 || mealMessageTicks > 0) {
            String status = mealMessageTicks > 0 ? mealMessage
                    : eating ? "Đang ăn · giữ SPACE" : "Phần: " + mealCount + " · giữ SPACE để ăn";
            label(g, status, foodCenter, FOOD_COUNTER.y + FOOD_COUNTER.height + 19);
        }

        label(g, "Về sân →", 890, 242);
    }

    private void foodLabel(Graphics2D g, String text, int centerX, int baseline) {
        Font font = new Font(Font.SANS_SERIF, Font.BOLD, 14);
        int textWidth = g.getFontMetrics(font).stringWidth(text);
        int boxWidth = textWidth + 12;
        Rectangle player = gp.player.getHitbox();
        player.grow(8, 8);
        Rectangle labelBounds = new Rectangle(centerX - boxWidth / 2, baseline - 16, boxWidth, 21);

        if (labelBounds.intersects(player)) {
            int rightCenter = player.x + player.width + boxWidth / 2 + 8;
            int leftCenter = player.x - boxWidth / 2 - 8;
            boolean rightFits = rightCenter + boxWidth / 2 <= gp.screenWidth - 4;
            boolean leftFits = leftCenter - boxWidth / 2 >= 4;
            if (rightFits && (!leftFits || Math.abs(rightCenter - centerX) <= Math.abs(leftCenter - centerX))) {
                centerX = rightCenter;
            } else if (leftFits) {
                centerX = leftCenter;
            } else {
                baseline = player.y - 8;
            }
        }
        label(g, text, centerX, baseline);
    }

    private void label(Graphics2D g, String text, int cx, int baseline) {
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        int width = g.getFontMetrics().stringWidth(text);
        g.setColor(new Color(24, 28, 34, 220));
        g.fillRect(cx - width / 2 - 6, baseline - 16, width + 12, 21);
        g.setColor(Color.WHITE);
        g.drawString(text, cx - width / 2, baseline);
    }

    void drawShop(Graphics2D g) {
        if (!isOpen()) return;
        ui.ArmoryScreen.draw(g, gp, OFFERS, selected, feedback);
    }
}
