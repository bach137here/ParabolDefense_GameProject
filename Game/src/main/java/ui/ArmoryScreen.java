package ui;

import game.GamePanel;
import item.Equipment;
import item.ItemType;
import item.weapon.Weapon;
import java.awt.Graphics2D;
import java.util.List;
import static ui.MenuPanel.*;

public final class ArmoryScreen {
    private ArmoryScreen() { }

    public static void draw(Graphics2D source, GamePanel gp, List<Weapon> offers, int selected, String feedback) {
        Graphics2D g = MenuPanel.open(source, gp, 744, 344, "Bàn vũ khí");
        Equipment gear = gp.player.equipment;
        icon(g, gp, "items/coin", 606, 19, 25);
        text(g, String.valueOf(gp.waveManager.getScore()), 638, 39, 16, true, GOLD);
        int first = Math.max(0, selected - 4);
        for (int i = first; i < Math.min(first + 5, offers.size()); i++) {
            Weapon weapon = offers.get(i);
            int x = 21 + (i - first) * 142;
            slot(g, x, 77, 132, 106, i == selected);
            icon(g, gp, weapon.icon, x + 40, 82, 52);
            text(g, weapon.label, x + 10, 153, 15, true, TEXT);
            for (int n = 0; n < Equipment.MAX_WEAPON_LEVEL; n++) {
                fill(g, x + 10 + n * 28, 165, 24, 4, n < gear.level(weapon) ? GOLD : LINE);
            }
        }
        Weapon weapon = offers.get(selected);
        int level = gear.level(weapon);
        boolean maxed = level >= Equipment.MAX_WEAPON_LEVEL;
        String action = level == 0 ? "Mua vũ khí" : maxed ? "Đã đạt cấp tối đa" : "Nâng cấp " + level + " → " + (level + 1);
        text(g, action, 22, 218, 20, true, TEXT);
        if (!maxed) {
            int price = level == 0 ? weapon.price : gear.upgradePrice(weapon);
            cost(g, gp, "items/coin", gp.waveManager.getScore(), price, 23);
            if (level > 0) cost(g, gp, ItemType.CIRCUIT.iconName(), gp.player.inventory.count(ItemType.CIRCUIT), gear.chipsRequired(weapon), 178);
            if (level > 1) cost(g, gp, ItemType.CORE.iconName(), gp.player.inventory.count(ItemType.CORE), gear.coresRequired(weapon), 315);
        }
        text(g, feedback, 22, 282, 14, true, GOLD);
        int x = key(g, 22, 326, "A/D", "Chọn");
        if (!maxed) x = key(g, x, 326, "E", level == 0 ? "Mua" : "Nâng cấp");
        if (level > 0) x = key(g, x, 326, "1–3", "Gán ô");
        key(g, x, 326, "Esc", "Đóng");
        g.dispose();
    }

    private static void cost(Graphics2D g, GamePanel gp, String image, int have, int need, int x) {
        icon(g, gp, image, x, 230, 29);
        text(g, have + " / " + need, x + 36, 251, 15, true, have >= need ? MUTED : SHORT);
    }
}
