package ui;

import entity.defense.MachineGunEmplacement;
import game.GamePanel;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

/** Screen-space status and keyboard hints. */
public class HUD {
    private final GamePanel gp;
    public HUD(GamePanel gp) { this.gp = gp; }

    public void draw(Graphics2D g) {
        int width = gp.screenWidth * 2 / 5;
        int left = (gp.screenWidth - width) / 2;
        double hp = Math.clamp((double) gp.gate.hp / gp.gate.maxHp, 0, 1);
        g.setColor(new Color(18, 24, 33, 235));
        g.fillRoundRect(left - 3, 9, width + 6, 35, 10, 10);
        g.setColor(new Color(65, 46, 48));
        g.fillRect(left, 12, width, 29);
        g.setColor(hp > .5 ? new Color(36, 132, 86) :
                hp > .25 ? new Color(176, 110, 36) : new Color(170, 52, 58));
        g.fillRect(left, 12, (int) (width * hp), 29);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 17));
        String gate = "CỔNG PARABOL   " + gp.gate.hp + " / " + gp.gate.maxHp;
        int labelX = (gp.screenWidth - g.getFontMetrics().stringWidth(gate)) / 2;
        g.setColor(Color.BLACK);
        g.drawString(gate, labelX + 1, 34);
        g.setColor(Color.WHITE);
        g.drawString(gate, labelX, 33);
        g.setFont(g.getFont().deriveFont(14f));
        int countdown = gp.waveManager.getNextWaveCountdownSeconds();
        if (countdown > 0) {
            String timer = "Đợt kế tiếp trong " + countdown + " giây";
            int timerWidth = g.getFontMetrics().stringWidth(timer);
            int timerX = (gp.screenWidth - timerWidth) / 2;
            g.setColor(new Color(18, 24, 33, 225));
            g.fillRoundRect(timerX - 8, 47, timerWidth + 16, 23, 6, 6);
            g.setColor(Color.WHITE);
            g.drawString(timer, timerX, 64);
        }
        String score = "Đợt " + gp.waveManager.getWaveNumber() + "   •   Điểm " + gp.waveManager.getScore();
        int sw = g.getFontMetrics().stringWidth(score);
        g.setColor(new Color(18, 24, 33, 215));
        g.fillRoundRect(12, 10, sw + 20, 33, 9, 9);
        g.setColor(Color.WHITE);
        g.drawString(score, 22, 32);

        if (gp.isInCourtyard()) {
            int ux = gp.screenWidth - 192;
            int charge = gp.ultimate.charge();
            int required = game.Ultimate.REQUIRED;
            int seconds = gp.ultimate.seconds();
            String state = seconds > 0 ? "Đang dùng · " + seconds + "s" :
                    charge == required ? "[F]  Kích hoạt" : charge + " / " + required;
            g.setColor(new Color(18,24,33,232)); g.fillRoundRect(ux,10,180,37,9,9);
            g.setColor(new Color(246,206,119)); g.drawString("ULTI",ux+10,29);
            g.setColor(Color.WHITE); g.drawString(state,ux+58,29);
            g.setColor(new Color(63,72,84)); g.fillRect(ux+9,36,162,4);
            g.setColor(new Color(99,225,200)); g.fillRect(ux+9,36,seconds > 0 ? 162 : 162*charge/required,4);
        }
        if (!gp.items.isInventoryOpen() && !gp.crafting.isOpen() && !gp.isPlacingDefense() && !gp.stations.isOpen()) {
            MachineGunEmplacement mountedGun = gp.controlledMachineGun();
            int x;
            int rightX;
            if (mountedGun != null) {
                x = key(g, 12, "W/S", "Ngắm súng");
                rightX = Math.max(gp.screenWidth / 2 + 100, x + 8);
                rightX = key(g, rightX, "Space", "Bắn liên tục");
                key(g, rightX, "E", "Rời súng");
            } else {
                x = key(g, 12, "E", "Tương tác / túi đồ");
                key(g, x, "WASD", "Di chuyển");
                rightX = Math.max(gp.screenWidth / 2 + 100, x + 8);
                rightX = key(g, rightX, "Space", "Bắn / Chém");
                if (gp.player.equipment.weapon() == item.weapon.Weapons.MACHINE) {
                    key(g, rightX, "G", "Đặt súng máy");
                }
            }
            var active = gp.player.equipment.weapon();
            String label = mountedGun == null ? active.label + "  ·  Cấp " + gp.player.equipment.level(active) : "Súng máy đặt sàn";
            int labelWidth = g.getFontMetrics().stringWidth(label);
            int weaponLabelX = (gp.screenWidth - labelWidth)/2;
            g.setColor(new Color(20,25,33,220));
            g.fillRoundRect(weaponLabelX-8,gp.screenHeight-82,labelWidth+16,22,7,7);
            g.setColor(new Color(249,225,164));
            g.drawString(label,weaponLabelX,gp.screenHeight-66);
            for (int i = 0; i < 3; i++) {
                int sx = gp.screenWidth / 2 - 79 + 54 * i, sy = gp.screenHeight - 56;
                g.setColor(i == gp.player.equipment.activeSlot() ? new Color(255, 209, 109) : new Color(126, 139, 143));
                g.fillRect(sx, sy, 49, 49);
                g.setColor(new Color(30, 38, 46));
                g.fillRect(sx + 2, sy + 2, 45, 45);
                var weapon = gp.player.equipment.slot(i);
                if (weapon != null) g.drawImage(gp.assets.getImage(weapon.icon), sx+9, sy+7, 34, 34, null);
                g.setColor(Color.WHITE);
                g.drawString(String.valueOf(i+1), sx+4, sy+14);
            }
        }
    }

    private int key(Graphics2D g, int x, String key, String action) {
        int y = gp.screenHeight - 38;
        int cap = g.getFontMetrics().stringWidth(key) + 14;
        int width = cap + g.getFontMetrics().stringWidth(action) + 16;
        g.setColor(new Color(20, 25, 33, 225));
        g.fillRoundRect(x, y, width, 29, 6, 6);
        g.setColor(new Color(230, 232, 219));
        g.fillRect(x + 3, y + 3, cap, 22);
        g.setColor(new Color(27, 33, 40));
        g.drawString(key, x + 10, y + 19);
        g.setColor(Color.WHITE);
        g.drawString(action, x + cap + 9, y + 19);
        return x + width + 6;
    }
}
