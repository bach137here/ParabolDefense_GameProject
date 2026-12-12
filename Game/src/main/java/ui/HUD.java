package ui;


import view.Viewport;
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
    private final GamePanel gp;
    public HUD(GamePanel gp) { this.gp = gp; }

    public void draw(Graphics2D g) {
        UIFont.enableTextAntialiasing(g);
        int width = Viewport.WIDTH * 2 / 5;
        int left = (Viewport.WIDTH - width) / 2;
        double hp = Math.clamp((double) gp.gate.hp / gp.gate.maxHp, 0, 1);
        drawHudFrame(g, left - 4, 9, width + 8, 35, MenuPanel.EDGE);
        int barX = left + 2;
        int barY = 14;
        int barW = width - 4;
        int barH = 24;
        MenuPanel.fill(g, barX - 1, barY - 1, barW + 2, barH + 2, MenuPanel.INK);
        MenuPanel.fill(g, barX, barY, barW, barH, new Color(58, 38, 42));
        int fillW = (int) Math.round(barW * hp);
        Color barColor = hp > .5 ? new Color(42, 146, 94) :
                hp > .25 ? new Color(186, 120, 42) : new Color(182, 58, 64);
        Color barHighlight = hp > .5 ? new Color(84, 194, 132) :
                hp > .25 ? new Color(235, 168, 76) : new Color(232, 102, 102);
        if (fillW > 0) {
            MenuPanel.fill(g, barX, barY, fillW, barH, barColor);
            MenuPanel.fill(g, barX, barY, fillW, 3, barHighlight);
            MenuPanel.fill(g, barX, barY + barH - 3, fillW, 3, new Color(16, 24, 28, 95));
        }
        String gate = "CỔNG PARABOL   " + gp.gate.hp + " / " + gp.gate.maxHp;
        int labelX = (Viewport.WIDTH - UIFont.stringWidth(g, gate, Font.BOLD, 17)) / 2;
        g.setColor(MenuPanel.INK);
        UIFont.draw(g, gate, labelX + 1, 33, Font.BOLD, 17);
        g.setColor(MenuPanel.TEXT);
        UIFont.draw(g, gate, labelX, 32, Font.BOLD, 17);
        boolean bossTestLocked = gp.isBossTestLocked();
        boolean storyMode = gp.waveManager.isStoryMode();
        var chapter = gp.waveManager.getStoryChapter();
        int countdown = bossTestLocked ? 0 : gp.waveManager.getNextWaveCountdownSeconds();
        int remainingBreakFrames = bossTestLocked ? 0 : gp.waveManager.getNextWaveRemainingFrames();
        String breakBanner = bossTestLocked || gp.tutorial == null ? null : gp.tutorial.hudBreakBanner();
        if (countdown > 0) {
            String timer = storyMode && chapter != null
                    ? "Wave " + (gp.waveManager.getWaveNumber() + 1) + "/" + gp.waveManager.getTotalWaves()
                            + " bắt đầu sau: " + countdown + " giây"
                    : "Đợt kế tiếp trong " + countdown + " giây";
            int timerWidth = UIFont.stringWidth(g, timer, Font.BOLD, 14);
            int timerX = (Viewport.WIDTH - timerWidth) / 2;
            MenuPanel.smallFrame(g, timerX - 10, 48, timerWidth + 20, 23, MenuPanel.EDGE, MenuPanel.BG);
            g.setColor(MenuPanel.TEXT);
            UIFont.draw(g, timer, timerX, 64, Font.BOLD, 14);
            drawWaveWarningPopup(g, countdown, remainingBreakFrames);
        } else if (breakBanner != null) {
            int bannerW = UIFont.stringWidth(g, breakBanner, Font.BOLD, 14);
            int bannerX = (Viewport.WIDTH - bannerW) / 2;
            MenuPanel.smallFrame(g, bannerX - 12, 48, bannerW + 24, 23, MenuPanel.GOLD, MenuPanel.BG);
            g.setColor(MenuPanel.GOLD);
            UIFont.draw(g, breakBanner, bannerX, 64, Font.BOLD, 14);
        }
        drawTopLeftStatus(g, left - 4);

        if (gp.isInCourtyard() && gp.controlledMecha() == null) drawUltimate(g);
        if (!gp.items.isInventoryOpen() && !gp.crafting.isOpen() && !gp.isPlacingDefense()
                && !gp.stations.isOpen() && !gp.getStoryOverlay().isActive()) {
            BattleMecha mecha = gp.controlledMecha();
            MachineGunEmplacement mountedGun = gp.controlledMachineGun();
            if (mecha != null) {
                drawMechaSkillBar(g, mecha);
                return;
            }
            var equipment = gp.player.equipment;
            Object selected = equipment.entry(equipment.activeSlot());
            String label = mountedGun != null ? "Súng máy đặt sàn"
                    : selected instanceof item.ItemType item
                    ? (item.isStackableOnHotbar()
                        ? item.getDisplayName() + " ×" + equipment.quickCount(item) + "  ·  [Q] Thả"
                        : item.getDisplayName() + "  ·  Giữ SPACE ăn  ·  [Q] Thả")
                    : selected instanceof Weapon active
                    ? active.label + "  ·  Cấp " + equipment.level(active)
                            + (equipment.selectionLocked() || gp.ultimate.active(active) ? "" : "  ·  [Q] Thả")
                    : "Tay không";
            int labelWidth = UIFont.stringWidth(g, label, Font.BOLD, 14);
            int weaponLabelX = (Viewport.WIDTH - labelWidth) / 2;
            MenuPanel.smallFrame(g, weaponLabelX - 10, Viewport.HEIGHT - 84, labelWidth + 20, 22,
                    MenuPanel.EDGE, MenuPanel.BG);
            g.setColor(MenuPanel.LIGHT);
            UIFont.draw(g, label, weaponLabelX, Viewport.HEIGHT - 68, Font.BOLD, 14);
            int slotWidth = 49, gap = 5, totalWidth = Equipment.HOTBAR_SLOTS * slotWidth + (Equipment.HOTBAR_SLOTS - 1) * gap;
            int startX = (Viewport.WIDTH - totalWidth) / 2, sy = Viewport.HEIGHT - 57;
            for (int i = 0; i < Equipment.HOTBAR_SLOTS; i++) {
                int sx = startX + i * (slotWidth + gap);
                boolean activeSlot = i == equipment.activeSlot();
                MenuPanel.slot(g, sx, sy, slotWidth, slotWidth, activeSlot);
                Object entry = equipment.entry(i);
                if (entry instanceof item.weapon.Weapon weapon) {
                    g.drawImage(gp.assets.getImage(weapon.icon), sx + 8, sy + 7, 33, 33, null);
                } else if (entry instanceof item.ItemType item) {
                    g.drawImage(gp.assets.getImage(item.iconName()), sx + 8, sy + 7, 33, 33, null);
                    int count = equipment.quickItemCount(i);
                    if (count > 1) {
                        String countStr = String.valueOf(count);
                        int cw = UIFont.stringWidth(g, countStr, Font.BOLD, 12);
                        g.setColor(MenuPanel.INK);
                        UIFont.draw(g, countStr, sx + slotWidth - cw - 5, sy + slotWidth - 6, Font.BOLD, 12);
                        g.setColor(MenuPanel.GOLD);
                        UIFont.draw(g, countStr, sx + slotWidth - cw - 6, sy + slotWidth - 7, Font.BOLD, 12);
                    }
                }
                String keyNum = String.valueOf(i + 1);
                g.setColor(MenuPanel.INK);
                UIFont.draw(g, keyNum, sx + 6, sy + 15, Font.BOLD, 11);
                g.setColor(activeSlot ? MenuPanel.GOLD : MenuPanel.TEXT);
                UIFont.draw(g, keyNum, sx + 5, sy + 14, Font.BOLD, 11);
            }
        }
    }

    /**
     * Vẽ khung trạng thái góc trên-trái (đợt hiện tại, số Xu và tên hồi cốt truyện)
     * theo phong cách pixel-art vát góc đồng bộ với MenuPanel và ArmoryScreen.
     */
    private void drawTopLeftStatus(Graphics2D source, int gateFrameLeft) {
        Graphics2D g = (Graphics2D) source.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        int x = 12;
        int y = 9;
        int topRowH = 35;
        int maxW = Math.max(200, gateFrameLeft - x - 12);

        if (gp.isBossTestLocked()) {
            String mode = "TEST BOSS";
            String tag = "BẤT TỬ";
            Font modeFont = UIFont.bold(13);
            Font tagFont = UIFont.bold(12);
            int modeW = g.getFontMetrics(modeFont).stringWidth(mode);
            int tagW = g.getFontMetrics(tagFont).stringWidth(tag);
            int pillW = tagW + 16;
            int boxW = Math.min(maxW, 12 + 3 + 8 + modeW + 12 + pillW + 8);
            drawHudFrame(g, x, y, boxW, topRowH, MenuPanel.GOLD);

            MenuPanel.fill(g, x + 9, y + 9, 3, 17, MenuPanel.GOLD);
            g.setFont(modeFont);
            g.setColor(MenuPanel.INK);
            g.drawString(mode, x + 19, y + 23);
            g.setColor(MenuPanel.TEXT);
            g.drawString(mode, x + 18, y + 22);

            int pillX = x + boxW - pillW - 7;
            int pillY = y + 6;
            MenuPanel.cutSmall(g, pillX, pillY, pillW, 23, MenuPanel.INK);
            MenuPanel.cutSmall(g, pillX + 1, pillY + 1, pillW - 2, 21, MenuPanel.GOLD);
            MenuPanel.cutSmall(g, pillX + 2, pillY + 2, pillW - 4, 19, MenuPanel.PANEL);
            g.setFont(tagFont);
            g.setColor(MenuPanel.LIGHT);
            g.drawString(tag, pillX + (pillW - tagW) / 2, pillY + 16);
            g.dispose();
            return;
        }

        boolean storyMode = gp.waveManager.isStoryMode();
        boolean endlessMode = gp.waveManager.isEndlessMode();
        var stage = gp.waveManager.getCurrentStage();
        boolean showStageRow = storyMode && stage != null;

        String waveLabel = storyMode
                ? "WAVE " + gp.waveManager.getWaveNumber() + "/" + gp.waveManager.getTotalWaves()
                : endlessMode
                ? "VÔ TẬN · ĐỢT " + gp.waveManager.getWaveNumber()
                : "ĐỢT " + gp.waveManager.getWaveNumber();
        String coinsText = String.valueOf(gp.wallet.coins());

        Font waveFont = UIFont.bold(endlessMode ? 13 : 14);
        Font coinFont = UIFont.bold(14);
        int waveW = g.getFontMetrics(waveFont).stringWidth(waveLabel);
        int coinTextW = g.getFontMetrics(coinFont).stringWidth(coinsText);

        int coinIconSize = 18;
        int coinBoxH = 23;
        int coinBoxW = Math.max(66, 6 + coinIconSize + 5 + coinTextW + 10);

        int row1MinW = 10 + 3 + 8 + waveW + 14 + coinBoxW + 8;
        int stageRowW = 0;
        Font stageFont = UIFont.bold(12);
        String stageTitle = showStageRow ? stage.title() : null;
        if (stageTitle != null) {
            int size = 12;
            while (size > 10 && UIFont.stringWidth(g, stageTitle, Font.BOLD, size) > maxW - 22) {
                size--;
            }
            stageFont = UIFont.bold(size);
            stageRowW = UIFont.stringWidth(g, stageTitle, Font.BOLD, size) + 22;
        }

        int boxW = Math.min(maxW, Math.max(showStageRow ? 228 : 196, Math.max(row1MinW, stageRowW)));
        int boxH = showStageRow ? 61 : topRowH;
        Color accent = storyMode ? MenuPanel.GOLD : endlessMode ? new Color(99, 225, 200) : MenuPanel.EDGE;

        drawHudFrame(g, x, y, boxW, boxH, MenuPanel.EDGE);

        // Thanh nhấn pixel bên trái thể hiện chế độ chơi
        MenuPanel.fill(g, x + 9, y + 9, 3, 17, accent);

        // Nhãn wave / đợt
        g.setFont(waveFont);
        int waveBaseline = y + 22;
        g.setColor(MenuPanel.INK);
        g.drawString(waveLabel, x + 19, waveBaseline + 1);
        g.setColor(MenuPanel.TEXT);
        g.drawString(waveLabel, x + 18, waveBaseline);

        // Hộp Xu chìm kèm icon đồng xu đồng bộ với Bàn vũ khí
        int coinBoxX = x + boxW - coinBoxW - 7;
        int coinBoxY = y + 6;
        MenuPanel.cutSmall(g, coinBoxX, coinBoxY, coinBoxW, coinBoxH, MenuPanel.INK);
        MenuPanel.cutSmall(g, coinBoxX + 1, coinBoxY + 1, coinBoxW - 2, coinBoxH - 2, MenuPanel.EDGE);
        MenuPanel.cutSmall(g, coinBoxX + 2, coinBoxY + 2, coinBoxW - 4, coinBoxH - 4, MenuPanel.PANEL);
        MenuPanel.icon(g, gp, "items/coin", coinBoxX + 6, coinBoxY + 2, coinIconSize);
        g.setFont(coinFont);
        int coinTextX = coinBoxX + 6 + coinIconSize + 5;
        int coinBaseline = coinBoxY + 17;
        g.setColor(MenuPanel.INK);
        g.drawString(coinsText, coinTextX + 1, coinBaseline + 1);
        g.setColor(MenuPanel.GOLD);
        g.drawString(coinsText, coinTextX, coinBaseline);

        // Dòng tên hồi cốt truyện tích hợp gọn trong cùng khung
        if (stageTitle != null) {
            MenuPanel.fill(g, x + 8, y + 35, boxW - 16, 1, MenuPanel.DIVIDER);
            g.setFont(stageFont);
            int stageBaseline = y + 51;
            g.setColor(MenuPanel.INK);
            g.drawString(stageTitle, x + 11, stageBaseline + 1);
            g.setColor(MenuPanel.GOLD);
            g.drawString(stageTitle, x + 10, stageBaseline);
        }

        g.dispose();
    }

    private static void drawHudFrame(Graphics2D g, int x, int y, int w, int h, Color border) {
        MenuPanel.cutSmall(g, x, y + 2, w, h, MenuPanel.INK);
        MenuPanel.cutSmall(g, x, y, w, h, MenuPanel.INK);
        MenuPanel.cutSmall(g, x + 1, y + 1, w - 2, h - 2, border);
        MenuPanel.cutSmall(g, x + 2, y + 2, w - 4, h - 4, MenuPanel.BG);
        MenuPanel.fill(g, x + 5, y + h - 4, w - 10, 2, MenuPanel.INK);
    }

    /**
     * Hiện popup cảnh báo lớn giữa màn hình, nhấp nháy trong đúng 3 giây (10/9/8 giây) mà không chặn di chuyển.
     */
    private void drawWaveWarningPopup(Graphics2D source, int countdown, int remainingFrames) {
        int upperFrames = 10 * gp.FPS;
        int lowerFrames = 7 * gp.FPS;
        if (remainingFrames <= lowerFrames || remainingFrames > upperFrames) {
            return;
        }
        int elapsed = upperFrames - remainingFrames;
        int totalWindow = upperFrames - lowerFrames;
        float edgeFade = 1.0f;
        if (elapsed < 10) {
            edgeFade = Math.clamp(elapsed / 10.0f, 0.1f, 1.0f);
        } else if (elapsed > totalWindow - 12) {
            edgeFade = Math.clamp((totalWindow - elapsed) / 12.0f, 0.1f, 1.0f);
        }
        // Nhấp nháy rõ nhịp mỗi ~0.35 giây
        double pulse = 0.5 + 0.5 * Math.sin(elapsed * 0.28);
        float alpha = (float) Math.clamp(edgeFade * (0.58 + 0.40 * pulse), 0.12, 0.98);
        boolean brightBeat = pulse > 0.45;

        Graphics2D g = (Graphics2D) source.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setComposite(AlphaComposite.SrcOver.derive(alpha));

        String header = "⚠   CẢNH BÁO · ĐỢT " + (gp.waveManager.getWaveNumber() + 1) + "   ⚠";
        String body = "Quái vật xuất hiện trong " + countdown + " giây";

        int headerW = UIFont.stringWidth(g, header, Font.BOLD, 16);
        int bodyW = UIFont.stringWidth(g, body, Font.BOLD, 27);
        int boxW = Math.max(540, Math.max(headerW, bodyW) + 84);
        int boxH = 112;
        int boxX = (Viewport.WIDTH - boxW) / 2;
        int boxY = (Viewport.HEIGHT - boxH) / 2 - 14;

        Color borderColor = brightBeat ? new Color(255, 118, 96) : new Color(249, 201, 118);
        MenuPanel.cut(g, boxX, boxY + 4, boxW, boxH, 0, MenuPanel.INK);
        MenuPanel.cut(g, boxX, boxY, boxW, boxH, 0, MenuPanel.INK);
        MenuPanel.cut(g, boxX, boxY, boxW, boxH, 3, borderColor);
        MenuPanel.cut(g, boxX, boxY, boxW, boxH, 6, new Color(23, 39, 42, 232));
        MenuPanel.fill(g, boxX + 26, boxY + 44, boxW - 52, 2,
                brightBeat ? new Color(255, 132, 108, 175) : new Color(120, 147, 136, 140));

        g.setColor(brightBeat ? new Color(255, 142, 118) : MenuPanel.GOLD);
        UIFont.draw(g, header, boxX + (boxW - headerW) / 2, boxY + 32, Font.BOLD, 16);

        int bodyX = boxX + (boxW - bodyW) / 2;
        g.setColor(MenuPanel.INK);
        UIFont.draw(g, body, bodyX + 2, boxY + 86, Font.BOLD, 27);
        g.setColor(brightBeat ? new Color(255, 240, 186) : MenuPanel.TEXT);
        UIFont.draw(g, body, bodyX, boxY + 84, Font.BOLD, 27);
        g.dispose();
    }

    private void drawUltimate(Graphics2D source) {
        Weapon weapon = gp.ultimate.currentWeapon();
        if (weapon == null) return;
        int charge = gp.ultimate.charge(weapon);
        boolean ready = charge >= game.Ultimate.REQUIRED;
        int size = 46, x = Viewport.WIDTH - size - 12, y = 10;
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
            g.setFont(UIFont.bold(19));
            String prompt = "F";
            g.setColor(Color.WHITE);
            g.drawString(prompt, x + (size - g.getFontMetrics().stringWidth(prompt)) / 2,
                    y + (size - g.getFontMetrics().getHeight()) / 2 + g.getFontMetrics().getAscent());
        } else if (charge > 0) {
            double progress = (double) charge / game.Ultimate.REQUIRED;
            g.setColor(new Color(99, 225, 200));
            g.draw(new Arc2D.Double(x + 4, y + 4, size - 8, size - 8, 90, -360 * progress, Arc2D.OPEN));
        }
        g.setFont(UIFont.bold(13));
        g.setColor(new Color(246, 206, 119));
        String label = gp.ultimate.active(weapon) ? gp.ultimate.seconds() + "s" : "ULTI";
        g.drawString(label, x - g.getFontMetrics().stringWidth(label) - 9, y + 27);
        g.dispose();
    }

    /**
     * Vẽ duy nhất 1 hàng hướng dẫn + thanh hồi chiêu dành riêng cho các nút chỉ có khi lái Mecha
     * (Chuột phải: Pháo nặng, V: Khiên, R: Tên lửa, F: EMP, E: Rời Mecha) theo phong cách pixel-art.
     */
    private void drawMechaSkillBar(Graphics2D source, BattleMecha mecha) {
        Graphics2D g = (Graphics2D) source.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int slotW = 96;
        int slotH = 48;
        int gap = 8;
        int count = 5;
        int totalW = count * slotW + (count - 1) * gap;
        int startX = (Viewport.WIDTH - totalW) / 2;
        int y = Viewport.HEIGHT - 58;

        String[] keys = {"Chuột P", "V", "R", "F", "E"};
        String[] labels = {"Pháo nặng", "Khiên", "Tên lửa", "EMP", "Rời Mecha"};
        double empEnergyRatio = Math.clamp(mecha.getEnergy() / 50.0, 0.0, 1.0);
        double empCooldownRatio = 1.0 - Math.clamp((double) mecha.getEmpCooldown() / Math.max(1, mecha.getEmpMaxCooldown()), 0.0, 1.0);
        double[] readyRatios = {
                1.0 - Math.clamp((double) mecha.getCannonCooldown() / Math.max(1, mecha.getCannonMaxCooldown()), 0.0, 1.0),
                1.0 - Math.clamp((double) mecha.getShieldCooldown() / Math.max(1, mecha.getShieldMaxCooldown()), 0.0, 1.0),
                1.0 - Math.clamp((double) mecha.getMissileCooldown() / Math.max(1, mecha.getMissileMaxCooldown()), 0.0, 1.0),
                Math.min(empEnergyRatio, empCooldownRatio),
                -1.0 // Hành động rời Mecha không có thanh hồi chiêu
        };
        Color[] accents = {
                MenuPanel.GOLD,
                new Color(92, 245, 225),
                new Color(255, 148, 82),
                new Color(190, 125, 255),
                MenuPanel.LIGHT
        };
        boolean[] activeFlags = {
                false,
                mecha.isShieldActive(),
                false,
                mecha.canCastEmpBomb(),
                false
        };

        Font keyFont = UIFont.bold(11);
        Font labelFont = UIFont.bold(12);

        for (int i = 0; i < count; i++) {
            int sx = startX + i * (slotW + gap);
            boolean hasMeter = readyRatios[i] >= 0.0;
            boolean ready = i == 3 ? mecha.canCastEmpBomb() : (!hasMeter || readyRatios[i] >= 0.999);
            Color border = (activeFlags[i] || (hasMeter && ready)) ? accents[i] : MenuPanel.EDGE;

            // Khung pixel-art vát góc đồng bộ với MenuPanel
            MenuPanel.cutSmall(g, sx, y + 2, slotW, slotH, MenuPanel.INK);
            MenuPanel.cutSmall(g, sx, y, slotW, slotH, MenuPanel.INK);
            MenuPanel.cutSmall(g, sx + 1, y + 1, slotW - 2, slotH - 2, border);
            MenuPanel.cutSmall(g, sx + 2, y + 2, slotW - 4, slotH - 4, MenuPanel.BG);

            // Phím bấm vát góc nhỏ phía trên
            g.setFont(keyFont);
            int keyTextW = g.getFontMetrics().stringWidth(keys[i]);
            int capW = Math.max(24, keyTextW + 12);
            int capH = 16;
            int capX = sx + (slotW - capW) / 2;
            int capY = hasMeter ? y + 5 : y + 7;
            MenuPanel.cutSmall(g, capX, capY, capW, capH, MenuPanel.INK);
            MenuPanel.cutSmall(g, capX + 1, capY + 1, capW - 2, capH - 2, MenuPanel.PANEL);
            g.setColor(ready ? accents[i] : MenuPanel.MUTED);
            g.drawString(keys[i], capX + (capW - keyTextW) / 2, capY + 12);

            // Tên kỹ năng / hành động
            g.setFont(labelFont);
            int labelW = g.getFontMetrics().stringWidth(labels[i]);
            int labelBaseline = hasMeter ? y + 35 : y + 39;
            g.setColor(MenuPanel.INK);
            g.drawString(labels[i], sx + (slotW - labelW) / 2 + 1, labelBaseline + 1);
            g.setColor(ready ? MenuPanel.TEXT : MenuPanel.MUTED);
            g.drawString(labels[i], sx + (slotW - labelW) / 2, labelBaseline);

            // Thanh hồi chiêu / năng lượng
            if (hasMeter) {
                int barW = slotW - 14;
                int barX = sx + 7;
                int barY = y + slotH - 8;
                MenuPanel.fill(g, barX, barY, barW, 4, MenuPanel.DIVIDER);
                MenuPanel.fill(g, barX, barY, (int) Math.round(barW * readyRatios[i]), 4, accents[i]);
            }
        }
        g.dispose();
    }
}
