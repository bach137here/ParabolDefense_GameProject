package ui;

import game.GamePanel;
import item.Equipment;
import item.weapon.Weapon;
import java.awt.Graphics2D;
import java.util.List;
import static ui.MenuPanel.*;

public final class ArmoryScreen {
    private ArmoryScreen() { }

    public static void draw(Graphics2D source, GamePanel gp, List<Weapon> offers,
                             int selected, String feedback) {
        Graphics2D g = MenuPanel.open(source, gp, 744, 384, "Bàn vũ khí");
        Equipment gear = gp.player.equipment;
        String coinsText = String.valueOf(gp.waveManager.getCoins());
        int coinBoxW = Math.max(88, 42 + UIFont.stringWidth(g, coinsText, java.awt.Font.BOLD, 16) + 14);
        int coinBoxX = 744 - 24 - coinBoxW;
        cutSmall(g, coinBoxX, 20, coinBoxW, 28, INK);
        cutSmall(g, coinBoxX + 1, 21, coinBoxW - 2, 26, EDGE);
        cutSmall(g, coinBoxX + 2, 22, coinBoxW - 4, 24, PANEL);
        icon(g, gp, "items/coin", coinBoxX + 8, 22, 23);
        text(g, coinsText, coinBoxX + 36, 40, 16, true, GOLD);
        int first = Math.max(0, selected - 4);
        for (int i = first; i < Math.min(first + 5, offers.size()); i++) {
            Weapon weapon = offers.get(i);
            int x = 21 + (i - first) * 142;
            slot(g, x, 77, 132, 106, i == selected);
            icon(g, gp, weapon.icon, x + 40, 82, 52);
            text(g, weapon.label, x + 10, 153, 15, true, TEXT);
            for (int n = 0; n < Equipment.MAX_WEAPON_LEVEL; n++) {
                fill(g, x + 10 + n * 28, 165, 24, 4, n < gear.level(weapon) ? GOLD : DIVIDER);
            }
        }
        Weapon weapon = offers.get(selected);
        int level = gear.level(weapon);
        boolean droppedOnFloor = level == 0 && gp.items.hasDroppedWeapon(weapon);
        boolean maxed = level >= Equipment.MAX_WEAPON_LEVEL;
        String action = droppedOnFloor ? "Đang nằm trên sàn"
                : level == 0 ? "Mua vũ khí" : maxed ? "Đã đạt cấp tối đa" : "Nâng cấp " + level + " → " + (level + 1);
        text(g, action, 22, 214, 20, true, TEXT);
        int featureLevel = maxed ? level : Math.max(1, level + 1);
        String featureLabel = level == 0 ? "Đặc tính: " : maxed ? "Đang có: " : "Mở khóa tiếp: ";
        text(g, featureLabel + weapon.featureAtLevel(featureLevel), 23, 238, 14, true, GOLD);
        if (droppedOnFloor) {
            text(g, "Nhặt lại trên sàn để sử dụng hoặc nâng cấp", 23, 265, 15, true, MUTED);
        } else if (level == 0) {
            cost(g, gp, "items/coin", gp.waveManager.getCoins(), weapon.price, 23);
        } else if (!maxed) {
            int hits = gear.mastery(weapon), need = gear.masteryRequired(weapon);
            int upgradeCost = gear.upgradeCost(weapon);
            int coins = gp.waveManager.getCoins();
            text(g, "Đòn trúng  " + hits + " / " + need, 23, 265, 15, true, hits >= need ? GOLD : MUTED);
            fill(g, 23, 272, 160, 4, DIVIDER);
            fill(g, 23, 272, Math.min(160, 160 * hits / need), 4, GOLD);
            text(g, "+", 204, 267, 18, true, MUTED);
            icon(g, gp, "items/coin", 232, 246, 26);
            text(g, String.valueOf(upgradeCost),
                    264, 265, 16, true, coins >= upgradeCost ? GOLD : SHORT);
        }
        text(g, feedback, 22, 296, 14, true, GOLD);
        String ultimate;
        if (weapon == item.weapon.Weapons.SABRE) ultimate = "Bất tử và giữ kiếm trong 20 giây";
        else if (weapon == item.weapon.Weapons.HAMMER) ultimate = "Sáu chấn động để lại lửa";
        else if (weapon == item.weapon.Weapons.MACHINE) ultimate = "Súng đặt sàn bắn năm tia trong 20 giây";
        else if (weapon == item.weapon.Weapons.ELECTRIC) ultimate = "Đạn điện rộng gấp ba và lan sang mục tiêu gần";
        else ultimate = "Ba loạt đạn vòng tròn";
        text(g, "Ulti [F]   " + ultimate, 22, 322, 14, true, MUTED);
        int x = key(g, 22, 366, "A/D", "Chọn");
        if (!maxed && !droppedOnFloor) x = key(g, x, 366, "E", level == 0 ? "Mua" : "Nâng cấp");
        if (level > 0 && !gear.selectionLocked() && !gear.isDeployed(weapon)) x = key(g, x, 366, "1–6", "Gán ô");
        key(g, x, 366, "Phím khác", "Đóng");
        g.dispose();
    }

    private static void cost(Graphics2D g, GamePanel gp, String image, int have, int need, int x) {
        icon(g, gp, image, x, 249, 26);
        text(g, String.valueOf(need), x + 32, 268, 16, true, have >= need ? GOLD : SHORT);
    }
}
