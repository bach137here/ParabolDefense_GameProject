package game;

import item.Equipment;
import item.ItemType;
import item.weapon.Weapon;
import item.weapon.Weapons;
import ui.GameMenu;
import java.util.List;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

/** Physical stations on the workshop floor. The wave clock keeps running while shopping. */
public final class BaseStations {
    static final int BUN_BO_PRICE = 300;
    private static final Rectangle FOOD_COUNTER = new Rectangle(385, 370, 239, 107);
    private static final Rectangle BENCH = new Rectangle(550, 148, 102, 75);
    private static final List<Weapon> OFFERS = Weapons.CATALOG;
    private final GamePanel gp;
    private boolean open;
    private int selected;
    private int eatingTicks;
    private int eatingSlot = -1;
    private int mealMessageTicks;
    private boolean mealAlert;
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
        eatingTicks = mealMessageTicks = 0;
        eatingSlot = -1;
        mealAlert = false;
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
        int activeSlot = gp.player.equipment.activeSlot();
        boolean holdingBunBo = gp.player.equipment.quickItem(activeSlot) == ItemType.BUN_BO;
        boolean canEatNow = gp.player.alive
                && !isOpen() && !gp.crafting.isOpen() && !gp.items.isInventoryOpen()
                && !gp.isPlacingDefense()
                && gp.player.pilotedMecha() == null && gp.player.mannedMachineGun() == null
                && !gp.player.isStunned() && !gp.player.isAirborne()
                && holdingBunBo;

        if (!canEatNow || !gp.keyH.shootPressed || gp.player.hp >= gp.player.maxHp) {
            eating = false;
            eatingTicks = 0;
            eatingSlot = -1;
            return;
        }

        if (!eating || eatingSlot != activeSlot) {
            eating = true;
            eatingSlot = activeSlot;
            eatingTicks = 0;
        }

        if (++eatingTicks >= gp.FPS) {
            int totalHealing = bunBoHealAmount();
            if (gp.player.equipment.removeQuickItemAt(eatingSlot, 1)) {
                gp.player.hp = Math.min(gp.player.maxHp, gp.player.hp + totalHealing);
                SoundEffect.play("heal");
            }
            eating = false;
            eatingTicks = 0;
            eatingSlot = -1;
        }
    }

    /** Bún bò luôn hồi 50% máu tối đa hiện tại của người chơi. */
    public int bunBoHealAmount() {
        return Math.max(1, (int) Math.round(gp.player.maxHp * 0.5));
    }

    public boolean isEating() { return eating; }

    public double eatingProgress() {
        return eating ? Math.clamp((double) eatingTicks / gp.FPS, 0.0, 1.0) : 0.0;
    }

    public boolean isFoodInputActive() {
        return eating || (gp.player.alive
                && gp.player.equipment.quickItem(gp.player.equipment.activeSlot()) == ItemType.BUN_BO
                && gp.keyH.shootPressed);
    }

    public int mealsAvailable() {
        return gp.player.equipment.quickCount(ItemType.BUN_BO);
    }

    private boolean nearFoodStall() {
        Rectangle reach = foodCounter();
        reach.grow(20, 24);
        return reach.intersects(gp.player.getHitbox());
    }

    private void buyMeal() {
        if (!gp.player.equipment.canAddQuickItem(ItemType.BUN_BO)) {
            mealMessage = "Thanh đồ đã đầy";
            mealAlert = true;
            mealMessageTicks = 120;
            SoundEffect.play("ui_error");
            if (gp.tutorial != null) gp.tutorial.onFoodCounterInteracted();
            return;
        }
        if (gp.waveManager.spendAtArmory(BUN_BO_PRICE, false)) {
            gp.player.equipment.addQuickItem(ItemType.BUN_BO, 1);
            mealMessage = "Đã mua bún bò!";
            mealAlert = false;
            SoundEffect.play("buy");
        } else {
            mealMessage = gp.waveManager.getCoins() < BUN_BO_PRICE
                    ? "Cần " + BUN_BO_PRICE + " xu" : "Giữ xu mua kiếm để phá khiên";
            mealAlert = true;
            SoundEffect.play("ui_error");
        }
        mealMessageTicks = 120;
        if (gp.tutorial != null) gp.tutorial.onFoodCounterInteracted();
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
            Weapon chosen = offers.get(selected);
            if (gp.player.equipment.isDeployed(chosen)) {
                feedback = "Súng máy đang đặt trên sân";
            } else {
                feedback = gp.player.equipment.assign(chosen, keys.slotPressed)
                        ? "Đã gán ô " + (keys.slotPressed + 1) : "Ô này đang chứa vật phẩm";
            }
        }
        if (keys.interactPressed) {
            keys.interactPressed = false;
            transact(offers.get(selected));
        }
    }

    private void transact(Weapon weapon) {
        var gear = gp.player.equipment;
        if (gear.level(weapon) == 0) {
            if (gp.items.hasDroppedWeapon(weapon)) {
                feedback = "Vũ khí đang nằm trên sàn";
                return;
            }
            if (weapon == Weapons.MACHINE && gp.hasDeployedMachineGun()) {
                feedback = "Chỉ được sở hữu 1 súng máy";
                return;
            }
            if (!gear.canAcquire(weapon)) {
                feedback = "Thanh vũ khí đã đầy";
                return;
            }
            if (!gp.waveManager.spendAtArmory(weapon.price, weapon.melee())) {
                feedback = gp.waveManager.getCoins() < weapon.price ? "Thiếu xu" : "Giữ xu mua kiếm để phá khiên";
                return;
            }
            gear.acquire(weapon);
            SoundEffect.play("buy");
            feedback = gear.selectionLocked() ? "Đã mua · Gán ô sau khi Ulti kết thúc" : "Đã mua · Ô " + (gear.activeSlot() + 1);
        } else if (gear.level(weapon) == Equipment.MAX_WEAPON_LEVEL) {
            feedback = "Đã đạt cấp tối đa";
        } else {
            int hits = gear.mastery(weapon);
            int need = gear.masteryRequired(weapon);
            int cost = gear.upgradeCost(weapon);
            if (hits < need) {
                feedback = "Chưa đủ đòn trúng (" + hits + "/" + need + ")";
            } else if (gp.waveManager.getCoins() < cost) {
                feedback = "Thiếu xu (cần " + cost + " xu)";
            } else if (gear.upgrade(weapon, gp)) {
                feedback = "Đã nâng cấp lên cấp " + gear.level(weapon);
                SoundEffect.play("craft");
            } else {
                feedback = "Giữ xu mua kiếm để phá khiên";
            }
        }
    }

    void drawLabels(Graphics2D g) {
        label(g, nearBench() ? "[E] Khu nâng cấp" : "Khu nâng cấp", BENCH.x + BENCH.width / 2, BENCH.y - 8, false);
        int foodCenter = FOOD_COUNTER.x + FOOD_COUNTER.width / 2;
        String foodText = mealMessageTicks > 0 ? mealMessage
                : nearFoodStall() ? "[E] Mua bún bò · " + BUN_BO_PRICE + " xu" : "Bún bò - Hồi 50% máu";
        label(g, foodText, foodCenter, FOOD_COUNTER.y + FOOD_COUNTER.height - 16, mealMessageTicks > 0 && mealAlert);
    }

    private void label(Graphics2D source, String text, int cx, int baseline, boolean alert) {
        Graphics2D g = (Graphics2D) source.create();
        ui.UIFont.enableTextAntialiasing(g);
        int width = ui.UIFont.stringWidth(g, text, Font.BOLD, 13);
        int boxW = width + 20;
        int boxH = 24;
        int boxX = cx - boxW / 2;
        int boxY = baseline - 17;
        GameMenu.tooltipBox(g, boxX, boxY, boxW, boxH, alert);
        g.setColor(alert ? new Color(255, 158, 139) : new Color(249, 201, 118));
        ui.UIFont.draw(g, text, cx - width / 2, baseline, Font.BOLD, 13);
        g.dispose();
    }

    void drawShop(Graphics2D g) {
        if (!isOpen()) return;
        ui.ArmoryScreen.draw(g, gp, OFFERS, selected, feedback);
    }
}
