package game;

import item.Equipment;
import item.EquipmentType;
import item.weapon.Weapon;
import item.weapon.Weapons;
import java.util.List;
import item.ItemType;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/** Physical stations on the workshop floor. The wave clock keeps running while shopping. */
public final class BaseStations {
    private static final Rectangle HEAL = new Rectangle(740, 305, 64, 64);
    private static final Rectangle BENCH = new Rectangle(484, 170, 102, 46);
    private static final List<Weapon> OFFERS = Weapons.CATALOG;
    private final GamePanel gp;
    private boolean open;
    private int selected;
    private int healTicks;
    private String feedback = "";

    BaseStations(GamePanel gp) { this.gp = gp; }
    static Rectangle weaponBench() { return new Rectangle(BENCH); }
    public boolean isOpen() { return open && gp.gameState == GameState.WORKSHOP; }

    void reset() {
        open = false;
        selected = 0;
        healTicks = 0;
        feedback = "";
    }

    private boolean nearBench() {
        Rectangle reach = weaponBench();
        reach.grow(30, 32);
        return reach.intersects(gp.player.getHitbox());
    }

    void updateHealing() {
        if (gp.gameState != GameState.WORKSHOP || !gp.player.alive || gp.player.hp >= gp.player.maxHp
                || !HEAL.contains(gp.player.getCenterX(), gp.player.getCenterY())) {
            healTicks = 0;
            return;
        }
        if (++healTicks >= gp.FPS) {
            int heal = 2 + gp.player.equipment.count(EquipmentType.MEDICAL_KIT);
            gp.player.hp = Math.min(gp.player.maxHp, gp.player.hp + heal);
            healTicks = 0;
        }
    }

    void handleInput() {
        if (gp.crafting.isOpen() || gp.items.isInventoryOpen()) return;
        var keys = gp.keyH;
        if (!open) {
            if (keys.interactPressed && nearBench()) {
                open = true;
                feedback = "";
                keys.interactPressed = false;
            }
            return;
        }
        if (keys.navDownPressed || keys.pausePressed) {
            open = false;
            keys.pausePressed = false;
            return;
        }
        if (keys.navLeftPressed || keys.navRightPressed || keys.navUpPressed || keys.navDownPressed) {
            selected = Math.floorMod(selected + (keys.navUpPressed || keys.navLeftPressed ? -1 : 1), OFFERS.size());
            feedback = "";
        }
        if (keys.slotPressed >= 0 && gp.player.equipment.level(OFFERS.get(selected)) > 0) {
            gp.player.equipment.assign(OFFERS.get(selected), keys.slotPressed);
            feedback = "Đã gán ô " + (keys.slotPressed + 1);
        }
        if (keys.interactPressed) {
            keys.interactPressed = false;
            transact();
        }
    }

    private void transact() {
        Weapon weapon = OFFERS.get(selected);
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
        g.setColor(new Color(32, 67, 60));
        g.fillRect(HEAL.x, HEAL.y, 64, 64);
        g.setColor(new Color(89, 167, 137));
        g.fillRect(HEAL.x + 4, HEAL.y + 4, 56, 56);
        g.setColor(new Color(218, 253, 223));
        g.fillRect(HEAL.x + 26, HEAL.y + 15, 12, 34);
        g.fillRect(HEAL.x + 15, HEAL.y + 26, 34, 12);
        g.setColor(new Color(52, 36, 31));
        g.fillRect(BENCH.x + 5, BENCH.y + 23, 9, 23);
        g.fillRect(BENCH.x + 88, BENCH.y + 23, 9, 23);
        g.fillRect(BENCH.x, BENCH.y, BENCH.width, 31);
        g.setColor(new Color(174, 125, 77));
        g.fillRect(BENCH.x + 3, BENCH.y + 3, BENCH.width - 6, 20);
        g.drawImage(gp.assets.getImage("items/electric_gun"), BENCH.x + 35, BENCH.y - 15, 38, 38, null);
        label(g, "Ô hồi máu", HEAL.x + 32, HEAL.y + 82);
        label(g, nearBench() ? "[E]  Bàn vũ khí" : "Bàn vũ khí", BENCH.x + 51, BENCH.y - 20);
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
