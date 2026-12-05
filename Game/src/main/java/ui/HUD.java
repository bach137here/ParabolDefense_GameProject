package ui;

import entity.defense.BattleMecha;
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
        g.fillRect(left - 3, 9, width + 6, 35);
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
        boolean bossTestLocked = gp.isBossTestLocked();
        boolean storyMode = gp.waveManager.isStoryMode();
        var chapter = gp.waveManager.getStoryChapter();
        var stage = gp.waveManager.getCurrentStage();
        int countdown = bossTestLocked ? 0 : gp.waveManager.getNextWaveCountdownSeconds();
        if (countdown > 0) {
            String timer = storyMode && chapter != null
                    ? "Wave " + (gp.waveManager.getWaveNumber() + 1) + "/" + gp.waveManager.getTotalWaves()
                            + " bắt đầu sau: " + countdown + " giây"
                    : "Thời gian đến wave tiếp theo: " + countdown + " giây";
            int timerWidth = g.getFontMetrics().stringWidth(timer);
            int timerX = (gp.screenWidth - timerWidth) / 2;
            g.setColor(new Color(18, 24, 33, 225));
            g.fillRoundRect(timerX - 8, 47, timerWidth + 16, 23, 6, 6);
            g.setColor(Color.WHITE);
            g.drawString(timer, timerX, 64);
        }
        String score = bossTestLocked
                ? "PHÒNG TEST BOSS   •   BẤT TỬ"
                : storyMode && chapter != null
                ? "CỐT TRUYỆN · Wave " + gp.waveManager.getWaveNumber()
                        + "/" + gp.waveManager.getTotalWaves() + "   •   Điểm " + gp.waveManager.getScore()
                : "Đợt " + gp.waveManager.getWaveNumber() + "   •   Điểm " + gp.waveManager.getScore();
        int sw = g.getFontMetrics().stringWidth(score);
        g.setColor(new Color(18, 24, 33, 215));
        g.fillRect(12, 12, sw + 20, 29);
        g.setColor(Color.WHITE);
        g.drawString(score, 22, 32);
        if (storyMode && stage != null) {
            g.setFont(g.getFont().deriveFont(Font.BOLD, 12f));
            String stageTitle = stage.title();
            int stw = g.getFontMetrics().stringWidth(stageTitle);
            g.setColor(new Color(22, 28, 36, 210));
            g.fillRect(12, 44, stw + 18, 22);
            g.setColor(new Color(249, 201, 118));
            g.drawString(stageTitle, 21, 59);
            g.setFont(g.getFont().deriveFont(14f));
        }

        if (!gp.items.isInventoryOpen() && !gp.crafting.isOpen() && !gp.isPlacingDefense()
                && !gp.stations.isOpen() && !gp.getStoryOverlay().isActive()) {
            BattleMecha mecha = gp.controlledMecha();
            MachineGunEmplacement mountedGun = gp.controlledMachineGun();
            int x;
            int rightX;
            if (mecha != null) {
                x = key(g, 12, "WASD", "Né");
                x = key(g, x, "Shift", "Focus");
                x = key(g, x, "C", "Dash");
                x = key(g, x, "V", "Khiên");
                x = key(g, x, "R", "Tên lửa");
                x = key(g, x, "Q", "EMP");
                x = key(g, x, "Chuột T", mecha.isAutoFireEnabled() ? "Tự bắn: BẬT" : "Tự bắn: TẮT");
                x = key(g, x, "Space", "Bắn");
                x = key(g, x, "Chuột P/F", "Pháo nặng");
                key(g, x, "E", "Rời");
                drawMechaSkillBar(g, mecha);
                return;
            } else if (mountedGun != null) {
                x = key(g, 12, "W/S", "Ngắm súng");
                rightX = Math.max(gp.screenWidth / 2 + 100, x + 8);
                rightX = key(g, rightX, "Space", "Bắn liên tục");
                key(g, rightX, "E", "Rời súng");
            } else {
                x = key(g, 12, "E", "Tương tác");
                x = key(g, x, "WASD", "Di chuyển");
                key(g, x, "C", "Lướt né");
                rightX = Math.max(gp.screenWidth / 2 + 100, x + 8);
                rightX = key(g, rightX, "Space", "Bắn / Chém");
                if (gp.player.equipment.weapon() == item.weapon.Weapons.MACHINE) {
                    key(g, rightX, "G", "Đặt súng máy");
                }
            }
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

    private void drawMechaSkillBar(Graphics2D g, BattleMecha mecha) {
        int slotW = 78;
        int slotH = 44;
        int gap = 8;
        int count = 5;
        int totalW = count * slotW + (count - 1) * gap;
        int startX = (gp.screenWidth - totalW) / 2;
        int y = gp.screenHeight - 90;

        String[] keys = {"F", "V", "R", "C", "Q"};
        String[] labels = {"Pháo", "Khiên", "Tên Lửa", "Dash", "EMP"};
        double[] readyRatios = {
                1.0 - Math.clamp((double) mecha.getCannonCooldown() / Math.max(1, mecha.getCannonMaxCooldown()), 0.0, 1.0),
                1.0 - Math.clamp((double) mecha.getShieldCooldown() / Math.max(1, mecha.getShieldMaxCooldown()), 0.0, 1.0),
                1.0 - Math.clamp((double) mecha.getMissileCooldown() / Math.max(1, mecha.getMissileMaxCooldown()), 0.0, 1.0),
                1.0 - Math.clamp((double) mecha.getDashCooldown() / Math.max(1, mecha.getDashMaxCooldown()), 0.0, 1.0),
                Math.clamp(mecha.getEnergy() / 50.0, 0.0, 1.0)
        };
        Color[] accents = {
                new Color(255, 212, 82),
                new Color(92, 245, 225),
                new Color(255, 138, 72),
                new Color(92, 242, 255),
                new Color(185, 115, 255)
        };
        boolean[] activeFlags = {
                false,
                mecha.isShieldActive(),
                false,
                mecha.isDodgeActive(),
                mecha.canCastEmpBomb()
        };

        g.setFont(g.getFont().deriveFont(Font.BOLD, 11f));
        for (int i = 0; i < count; i++) {
            int sx = startX + i * (slotW + gap);
            boolean ready = readyRatios[i] >= 0.999;
            g.setColor(new Color(18, 22, 34, 215));
            g.fillRoundRect(sx, y, slotW, slotH, 8, 8);
            g.setColor(activeFlags[i] || ready ? accents[i] : new Color(75, 88, 110));
            g.drawRoundRect(sx, y, slotW, slotH, 8, 8);

            g.setColor(accents[i]);
            g.drawString("[" + keys[i] + "]", sx + 6, y + 15);
            g.setColor(ready ? Color.WHITE : new Color(165, 175, 195));
            g.drawString(labels[i], sx + 6, y + 30);

            int barW = slotW - 12;
            g.setColor(new Color(40, 48, 66));
            g.fillRect(sx + 6, y + 35, barW, 4);
            g.setColor(accents[i]);
            g.fillRect(sx + 6, y + 35, (int) Math.round(barW * readyRatios[i]), 4);
        }
    }
}
