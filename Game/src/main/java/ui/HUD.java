package ui;

import entity.defense.BattleMecha;
import entity.defense.MachineGunEmplacement;
import game.GamePanel;
import item.Equipment;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import item.weapon.Weapon;

/** Screen-space status and keyboard hints. */
public class HUD {
    private static final double HINT_HOLD_SECONDS = 7.0;
    private static final double HINT_BLINK_SECONDS = 3.0;
    private static final float HINT_BLINK_LOW_FACTOR = 0.1f;
    private final GamePanel gp;
    private long hintsShownAt = -1;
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
        boolean bossTestLocked = gp.isBossTestLocked();
        boolean storyMode = gp.waveManager.isStoryMode();
        var chapter = gp.waveManager.getStoryChapter();
        var stage = gp.waveManager.getCurrentStage();
        int countdown = bossTestLocked ? 0 : gp.waveManager.getNextWaveCountdownSeconds();
        if (countdown > 0) {
            String timer = storyMode && chapter != null
                    ? "Wave " + (gp.waveManager.getWaveNumber() + 1) + "/" + gp.waveManager.getTotalWaves()
                            + " bắt đầu sau: " + countdown + " giây"
                    : "Đợt kế tiếp trong " + countdown + " giây";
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
                : gp.waveManager.isEndlessMode()
                ? "VÔ TẬN · Đợt " + gp.waveManager.getWaveNumber() + "   •   Điểm " + gp.waveManager.getScore()
                : "Đợt " + gp.waveManager.getWaveNumber() + "   •   Điểm " + gp.waveManager.getScore();
        int sw = g.getFontMetrics().stringWidth(score);
        g.setColor(new Color(18, 24, 33, 215));
        g.fillRoundRect(12, 10, sw + 20, 33, 9, 9);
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

        if (gp.isInCourtyard()) drawUltimate(g);
        if (!gp.items.isInventoryOpen() && !gp.crafting.isOpen() && !gp.isPlacingDefense()
                && !gp.stations.isOpen() && !gp.getStoryOverlay().isActive()) {
            BattleMecha mecha = gp.controlledMecha();
            MachineGunEmplacement mountedGun = gp.controlledMachineGun();
            if (mecha != null) {
                int x = key(g, 12, "WASD", "Né");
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
            }
            float hintOpacity = controlHintOpacity();
            if (hintOpacity > 0) {
                Graphics2D hints = (Graphics2D) g.create();
                hints.setComposite(AlphaComposite.SrcOver.derive(hintOpacity));
                int x;
                int rightX;
                if (mountedGun != null) {
                    x = key(hints, 12, "W/S", "Ngắm súng");
                    rightX = Math.max(gp.screenWidth / 2 + 100, x + 8);
                    rightX = key(hints, rightX, "Space", "Bắn liên tục");
                    key(hints, rightX, "E", "Rời súng");
                } else {
                    x = key(hints, 12, "B", "Túi đồ");
                    x = key(hints, x, "WASD / ↑↓←→", "Di chuyển");
                    key(hints, x, "Shift", "Lướt né");
                    rightX = Math.max(gp.screenWidth / 2 + 100, x + 8);
                    if (gp.player.equipment.quickItem(gp.player.equipment.activeSlot()) == item.ItemType.BUN_BO) {
                        key(hints, rightX, "Space", "Giữ để ăn");
                    } else if (gp.player.equipment.quickItem(gp.player.equipment.activeSlot()) == item.ItemType.MEDICAL_KIT) {
                        key(hints, rightX, "Space / E", "Hồi 100% máu");
                    } else if (gp.player.equipment.selectedWeapon() == item.weapon.Weapons.MACHINE) {
                        key(hints, rightX, "Space", "Đặt súng máy");
                    } else {
                        key(hints, rightX, "Space", "Bắn / Chém");
                    }
                }
                hints.dispose();
            }
            var equipment = gp.player.equipment;
            var active = equipment.weapon();
            Object selected = equipment.entry(equipment.activeSlot());
            String label = mountedGun != null ? "Súng máy đặt sàn"
                    : selected instanceof item.ItemType item
                    ? (item.isStackableOnHotbar()
                        ? item.getDisplayName() + " ×" + equipment.quickCount(item)
                        : item.getDisplayName() + "  ·  Giữ SPACE để ăn")
                    : active.label + "  ·  Cấp " + equipment.level(active);
            int labelWidth = g.getFontMetrics().stringWidth(label);
            int weaponLabelX = (gp.screenWidth - labelWidth)/2;
            g.setColor(new Color(20,25,33,220));
            g.fillRoundRect(weaponLabelX-8,gp.screenHeight-82,labelWidth+16,22,7,7);
            g.setColor(new Color(249,225,164));
            g.drawString(label,weaponLabelX,gp.screenHeight-66);
            int slotWidth = 49, gap = 5, totalWidth = Equipment.HOTBAR_SLOTS * slotWidth + (Equipment.HOTBAR_SLOTS - 1) * gap;
            int startX = (gp.screenWidth - totalWidth) / 2, sy = gp.screenHeight - 56;
            for (int i = 0; i < Equipment.HOTBAR_SLOTS; i++) {
                int sx = startX + i * (slotWidth + gap);
                g.setColor(i == equipment.activeSlot() ? new Color(255, 209, 109) : new Color(126, 139, 143));
                g.fillRect(sx, sy, slotWidth, slotWidth);
                g.setColor(new Color(30, 38, 46));
                g.fillRect(sx + 2, sy + 2, slotWidth - 4, slotWidth - 4);
                Object entry = equipment.entry(i);
                if (entry instanceof item.weapon.Weapon weapon) {
                    g.drawImage(gp.assets.getImage(weapon.icon), sx + 8, sy + 7, 33, 33, null);
                } else if (entry instanceof item.ItemType item) {
                    g.drawImage(gp.assets.getImage(item.iconName()), sx + 8, sy + 7, 33, 33, null);
                    int count = equipment.quickItemCount(i);
                    if (count > 1) {
                        g.setFont(g.getFont().deriveFont(Font.BOLD, 12f));
                        g.setColor(Color.WHITE);
                        g.drawString(String.valueOf(count), sx + slotWidth - 15, sy + slotWidth - 5);
                    }
                }
                g.setFont(g.getFont().deriveFont(Font.BOLD, 12f));
                g.setColor(Color.WHITE);
                g.drawString(String.valueOf(i + 1), sx + 4, sy + 14);
            }
        }
    }

    private void drawUltimate(Graphics2D source) {
        Weapon weapon = gp.ultimate.currentWeapon();
        int charge = gp.ultimate.charge(weapon);
        boolean ready = charge >= game.Ultimate.REQUIRED;
        int size = 46, x = gp.screenWidth - size - 12, y = 10;
        Graphics2D g = (Graphics2D) source.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Ellipse2D ring = new Ellipse2D.Double(x + 4, y + 4, size - 8, size - 8);
        g.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(62, 75, 85, 220));
        g.draw(ring);
        if (ready) {
            g.setStroke(new BasicStroke(10, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(106, 235, 195, 100));
            g.draw(ring);
            g.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(139, 255, 215));
            g.draw(ring);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 19));
            String prompt = "F";
            g.setColor(Color.WHITE);
            g.drawString(prompt, x + (size - g.getFontMetrics().stringWidth(prompt)) / 2,
                    y + (size - g.getFontMetrics().getHeight()) / 2 + g.getFontMetrics().getAscent());
        } else if (charge > 0) {
            double progress = (double) charge / game.Ultimate.REQUIRED;
            g.setColor(new Color(99, 225, 200));
            g.draw(new Arc2D.Double(x + 4, y + 4, size - 8, size - 8, 90, -360 * progress, Arc2D.OPEN));
        }
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        g.setColor(new Color(246, 206, 119));
        String label = gp.ultimate.active(weapon) ? gp.ultimate.seconds() + "s" : "ULTI";
        g.drawString(label, x - g.getFontMetrics().stringWidth(label) - 9, y + 27);
        g.dispose();
    }

    private float controlHintOpacity() {
        long now = System.nanoTime();
        if (hintsShownAt < 0) hintsShownAt = now;
        double elapsed = (now - hintsShownAt) / 1_000_000_000.0;
        if (elapsed < HINT_HOLD_SECONDS) return 1f;
        if (elapsed < HINT_HOLD_SECONDS + HINT_BLINK_SECONDS) {
            double blinkElapsed = elapsed - HINT_HOLD_SECONDS;
            double maxOpacity = Math.max(0.0, 1.0 - blinkElapsed / HINT_BLINK_SECONDS);
            boolean high = ((int) (blinkElapsed * 4) % 2 == 0);
            return (float) (maxOpacity * (high ? 1.0 : HINT_BLINK_LOW_FACTOR));
        }
        return 0f;
    }

    private int key(Graphics2D g, int x, String key, String action) {
        int y = gp.screenHeight - 116;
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
