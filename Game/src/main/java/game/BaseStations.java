package game;

import item.EquipmentType;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/** Physical stations on the workshop floor. The wave clock keeps running while shopping. */
public final class BaseStations {
    private static final Rectangle HEAL = new Rectangle(740, 305, 64, 64);
    private static final Rectangle BENCH = new Rectangle(484, 170, 102, 46);
    private static final EquipmentType[] OFFERS = {
            EquipmentType.ELECTRIC_GUN, EquipmentType.MACHINE_GUN, EquipmentType.WEAPON_TUNING
    };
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
        if (keys.pausePressed) {
            open = false;
            keys.pausePressed = false;
            return;
        }
        if (keys.navUpPressed || keys.navDownPressed) {
            selected = Math.floorMod(selected + (keys.navUpPressed ? -1 : 1), OFFERS.length);
            feedback = "";
        }
        if (keys.interactPressed) {
            keys.interactPressed = false;
            transact();
        }
    }

    private int price(EquipmentType type) {
        return switch (type) {
            case ELECTRIC_GUN -> 120;
            case MACHINE_GUN -> 240;
            case WEAPON_TUNING -> 80 * (1 + gp.player.equipment.count(type));
            default -> throw new IllegalArgumentException();
        };
    }

    private void transact() {
        var type = OFFERS[selected];
        var gear = gp.player.equipment;
        boolean weapon = type != EquipmentType.WEAPON_TUNING;
        if (gear.isMaxed(type)) {
            if (weapon) gear.equip(type);
            feedback = weapon ? "Đã trang bị: " + type.getDisplayName() : "Đã đạt cấp tối đa";
            return;
        }
        if (!gp.waveManager.spendScore(price(type))) {
            feedback = "Chưa đủ điểm";
            return;
        }
        gear.add(type);
        if (weapon) gear.equip(type);
        feedback = weapon ? "Đã mua và trang bị" : "Đã nâng sát thương";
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
        int x = (gp.screenWidth - 480) / 2, y = (gp.screenHeight - 306) / 2;
        g.setColor(new Color(0, 0, 0, 155));
        g.fillRect(0, 0, gp.screenWidth, gp.screenHeight);
        g.setColor(new Color(48, 43, 40));
        g.fillRect(x - 4, y - 4, 488, 314);
        g.setColor(new Color(219, 210, 190));
        g.fillRect(x, y, 480, 306);
        g.setColor(new Color(45, 43, 38));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 23));
        g.drawString("Bàn vũ khí", x + 18, y + 34);
        g.setFont(g.getFont().deriveFont(15f));
        g.drawString("Điểm: " + gp.waveManager.getScore(), x + 337, y + 32);
        for (int i = 0; i < OFFERS.length; i++) {
            var type = OFFERS[i];
            int row = y + 47 + i * 57;
            g.setColor(i == selected ? new Color(63, 91, 84) : new Color(76, 71, 65));
            g.fillRect(x + 14, row, 452, 52);
            g.drawImage(gp.assets.getImage(type.iconName()), x + 20, row + 6, 40, 40, null);
            g.setColor(Color.WHITE);
            g.drawString(type.getDisplayName(), x + 70, row + 21);
            g.setColor(new Color(230, 224, 201));
            g.drawString(type.getDescription(), x + 70, row + 42);
            String cost = gp.player.equipment.isMaxed(type)
                    ? (type == EquipmentType.WEAPON_TUNING ? "Tối đa" : "Trang bị") : price(type) + " điểm";
            g.drawString(cost, x + 376, row + 22);
        }
        g.setColor(new Color(39, 57, 50));
        g.drawString(feedback, x + 18, y + 244);
        g.drawString("↑ ↓  Chọn      E  Mua / trang bị      Esc  Đóng", x + 18, y + 281);
    }
}
