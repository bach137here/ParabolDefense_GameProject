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
    private static final Rectangle FOOD_STALL = new Rectangle(130, 390, 150, 112);
    private static final Rectangle FOOD_COUNTER = new Rectangle(130, 390, 150, 43);
    private static final Rectangle BENCH = new Rectangle(130, 72, 176, 86);
    private static final Rectangle PARABOL_GATE = new Rectangle(790, 132, 94, 314);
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
        reach.grow(30, 32);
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
        return FOOD_STALL.contains(gp.player.getCenterX(), gp.player.getCenterY());
    }

    private void buyMeal() {
        if (gp.waveManager.spendScore(50)) {
            mealCount++;
            mealMessage = "Đã mua bún bò - giữ SPACE để ăn";
        } else {
            mealMessage = "Cần 50 điểm để mua bún bò";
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
        if (keys.slotPressed >= 0 && gp.player.equipment.level(offers.get(selected)) > 0) {
            gp.player.equipment.assign(offers.get(selected), keys.slotPressed);
            feedback = "Đã gán ô " + (keys.slotPressed + 1);
        }
        if (keys.interactPressed) {
            keys.interactPressed = false;
            transact(offers.get(selected));
        }
    }

    private void transact(Weapon weapon) {
        var gear = gp.player.equipment;
        if (gear.level(weapon) == 0) {
            if (!gp.waveManager.spendAtArmory(weapon.price, weapon.melee())) {
                feedback = gp.waveManager.getScore()<weapon.price ? "Thiếu điểm" : "Giữ điểm mua kiếm để phá khiên";
                return;
            }
            gear.acquire(weapon);
            feedback = "Đã mua · Ô " + (gear.activeSlot() + 1);
        } else if (gear.level(weapon) == Equipment.MAX_WEAPON_LEVEL) {
            feedback = "Đã đạt cấp tối đa";
        } else {
            feedback = gear.upgrade(weapon, gp) ? "Đã nâng cấp" : "Thiếu điểm hoặc vật liệu";
        }
    }

    void drawFloor(Graphics2D g) {
        g.setColor(new Color(43, 37, 29));
        g.fillRoundRect(BENCH.x + 8, BENCH.y + 13, BENCH.width, BENCH.height - 12, 12, 12);
        g.setColor(new Color(83, 56, 38));
        g.fillRoundRect(BENCH.x + 10, BENCH.y + 47, BENCH.width - 20, 28, 8, 8);
        g.fillRoundRect(BENCH.x + 18, BENCH.y + 70, 12, 20, 4, 4);
        g.fillRoundRect(BENCH.x + BENCH.width - 30, BENCH.y + 70, 12, 20, 4, 4);
        g.setColor(new Color(169, 119, 71));
        g.fillRoundRect(BENCH.x, BENCH.y + 5, BENCH.width, 42, 10, 10);
        g.setColor(new Color(218, 167, 104));
        g.fillRoundRect(BENCH.x + 5, BENCH.y + 9, BENCH.width - 10, 8, 5, 5);
        g.drawImage(gp.assets.getImage("items/electric_gun"), BENCH.x + 40, BENCH.y + 14, 34, 34, null);
        g.drawImage(gp.assets.getImage("items/red_pen"), BENCH.x + 103, BENCH.y + 18, 24, 24, null);
        label(g, nearBench() ? "[E] Khu nâng cấp" : "Khu nâng cấp", BENCH.x + BENCH.width / 2, BENCH.y - 5);

        g.setColor(new Color(48, 37, 29));
        g.fillRoundRect(FOOD_STALL.x + 5, FOOD_STALL.y + 13, FOOD_STALL.width - 10, 40, 8, 8);
        g.setColor(new Color(123, 74, 45));
        g.fillRoundRect(FOOD_STALL.x, FOOD_STALL.y + 5, FOOD_STALL.width, 43, 10, 10);
        g.setColor(new Color(218, 174, 112));
        g.fillRoundRect(FOOD_STALL.x + 5, FOOD_STALL.y + 8, FOOD_STALL.width - 10, 8, 5, 5);
        g.setColor(new Color(229, 196, 145));
        g.fillOval(FOOD_STALL.x + 48, FOOD_STALL.y + 19, 55, 34);
        g.setColor(new Color(143, 55, 38));
        g.fillOval(FOOD_STALL.x + 54, FOOD_STALL.y + 22, 43, 25);
        g.setColor(new Color(245, 204, 105));
        for (int i = 0; i < 4; i++) g.drawArc(FOOD_STALL.x + 59 + i * 7, FOOD_STALL.y + 27, 15, 12, 0, 180);
        label(g, nearFoodStall() ? "[E] Mua bún bò · 50 điểm" : "Bún bò · hồi máu",
                FOOD_STALL.x + FOOD_STALL.width / 2, FOOD_STALL.y + 78);
        if (nearFoodStall() || mealCount > 0 || mealMessageTicks > 0) {
            String status = mealMessageTicks > 0 ? mealMessage
                    : eating ? "Đang ăn · giữ SPACE" : "Phần: " + mealCount + " · giữ SPACE để ăn";
            label(g, status, FOOD_STALL.x + FOOD_STALL.width / 2, FOOD_STALL.y + 101);
        }

        g.setColor(new Color(28, 36, 34, 95));
        g.fillRoundRect(PARABOL_GATE.x - 8, PARABOL_GATE.y + 12, PARABOL_GATE.width + 16,
                PARABOL_GATE.height, 24, 24);
        g.drawImage(gp.assets.getImage("gate/Gate_1"), PARABOL_GATE.x, PARABOL_GATE.y,
                PARABOL_GATE.width, PARABOL_GATE.height, null);
        label(g, "Cổng Parabol →", PARABOL_GATE.x + PARABOL_GATE.width / 2, PARABOL_GATE.y + PARABOL_GATE.height + 25);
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
