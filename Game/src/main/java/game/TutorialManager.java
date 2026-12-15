package game;


import view.Viewport;
import entity.workshop_items.UpgradeBench;
import item.weapon.Weapons;
import ui.GameMenu;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;

/**
 * Hướng dẫn trực tiếp trong trận cho người chơi mới:
 * - Giai đoạn sân trường (Đợt 1): di chuyển + lướt né, bắn thử, đặt công trình phòng thủ, rồi đẩy lùi Đợt 1.
 * - Giai đoạn Xưởng (sau Đợt 1): đóng băng đếm ngược sang Đợt 2, hướng dẫn vào Xưởng và khóa lối ra cho đến khi
 *   mở Bàn chế tạo, Khu nâng cấp vũ khí và tương tác Quầy Bún bò.
 * - Quay về sân chính: mở đếm ngược 10 giây rồi bắt đầu Đợt 2.
 */
public final class TutorialManager {

    public static final int POST_TUTORIAL_BREAK_SECONDS = 15;
    private static final int COMPLETION_BONUS_COINS = 100;

    public enum Step {
        INACTIVE,
        MOVE_AND_DASH,
        SHOOT,
        PLACE_DEFENSE,
        CLEAR_WAVE_1,
        GO_TO_WORKSHOP,
        WORKSHOP_CRAFTING,
        WORKSHOP_ARMORY,
        WORKSHOP_FOOD,
        RETURN_TO_COURTYARD,
        DONE
    }

    private static final Color INK = new Color(0x101D20);
    private static final Color BG = new Color(0x17272A);
    private static final Color DIVIDER = new Color(0x23383B);
    private static final Color LIGHT = new Color(0xFFE7A6);
    private static final Color TEXT = new Color(247, 241, 221);
    private static final Color MUTED = new Color(183, 198, 189);
    private static final Color READY_GREEN = new Color(112, 224, 146);
    private static final Color ALERT_RED = new Color(255, 146, 128);
    private static final Color CARD_ACCENT = new Color(249, 201, 118);

    private final GamePanel gp;
    private Step step = Step.INACTIVE;
    private boolean completedOnce;

    private int startX;
    private int startY;
    private boolean movedEnough;
    private boolean dashedOnce;
    private boolean openedInventoryOnce;
    private boolean shotOnce;
    private boolean stationOpened;
    private boolean pistolUpgraded;
    private boolean starterPistolMasteryGranted;
    private int exitBlockedTicks;
    private int exitBlockedSoundCooldown;
    private int toastTicks;
    private boolean toastAlert;
    private String toastText = "";
    private int tick;

    public TutorialManager(GamePanel gp) {
        this.gp = gp;
    }

    public Step getStep() {
        return step;
    }

    public boolean isActive() {
        return step != Step.INACTIVE && step != Step.DONE;
    }

    /** Hủy toàn bộ trạng thái hướng dẫn (dùng khi reset về màn hình chính hoặc test tự động). */
    public void reset() {
        step = Step.INACTIVE;
        clearStepTrackers();
    }

    /** Bắt đầu hướng dẫn nếu người chơi chưa hoàn thành/bỏ qua trong phiên mở game này. */
    public void startIfNeeded() {
        if (completedOnce || gp.isBossTestLocked()) {
            step = Step.INACTIVE;
            return;
        }
        startForce();
    }

    /** Bắt buộc khởi chạy lại hướng dẫn từ Bước 1 (phục vụ kiểm thử hoặc chơi lại hướng dẫn). */
    public void startForce() {
        if (gp.isBossTestLocked()) {
            step = Step.INACTIVE;
            return;
        }
        step = Step.MOVE_AND_DASH;
        clearStepTrackers();
        startX = gp.player.x;
        startY = gp.player.y;
    }

    private void clearStepTrackers() {
        movedEnough = false;
        dashedOnce = false;
        openedInventoryOnce = false;
        shotOnce = false;
        stationOpened = false;
        pistolUpgraded = false;
        starterPistolMasteryGranted = false;
        exitBlockedTicks = 0;
        exitBlockedSoundCooldown = 0;
        toastTicks = 0;
        toastAlert = false;
        toastText = "";
        tick = 0;
    }

    /** Cho phép bỏ qua hướng dẫn ngay lập tức bằng phím [G] hoặc từ test tự động. */
    public void skip() {
        if (!isActive()) {
            return;
        }
        boolean wasHoldingBreak = isHoldingWaveBreak();
        step = Step.DONE;
        completedOnce = true;
        exitBlockedTicks = 0;
        if (wasHoldingBreak) {
            gp.waveManager.setNextBreakSeconds(POST_TUTORIAL_BREAK_SECONDS);
        }
        showToast("Đã bỏ qua hướng dẫn", 110);
        SoundEffect.play("ui_click");
    }

    /** Tạm giữ chưa thả quái Đợt 1 trong 3 bước thao tác cơ bản đầu tiên. */
    public boolean isBlockingWaveSpawn() {
        return step == Step.MOVE_AND_DASH
                || step == Step.SHOOT
                || step == Step.PLACE_DEFENSE;
    }

    /** Tạm đóng băng đồng hồ đếm ngược sang Đợt 2 sau khi dọn sạch Đợt 1 cho đến khi quay về sân. */
    public boolean isHoldingWaveBreak() {
        return step == Step.GO_TO_WORKSHOP
                || step == Step.WORKSHOP_CRAFTING
                || step == Step.WORKSHOP_ARMORY
                || step == Step.WORKSHOP_FOOD
                || step == Step.RETURN_TO_COURTYARD;
    }

    /** Khóa lối ra Xưởng cho đến khi hoàn thành đủ 3 trạm hướng dẫn bên trong Xưởng. */
    public boolean isWorkshopExitLocked() {
        return step == Step.WORKSHOP_CRAFTING
                || step == Step.WORKSHOP_ARMORY
                || step == Step.WORKSHOP_FOOD;
    }

    /** Dòng trạng thái thay cho đồng hồ đếm ngược trên HUD khi đang tạm dừng thời gian sau Đợt 1. */
    public String hudBreakBanner() {
        return switch (step) {
            case GO_TO_WORKSHOP -> "Đợt 1 hoàn tất  ·  Đi sang trái vào Xưởng";
            case WORKSHOP_CRAFTING, WORKSHOP_ARMORY, WORKSHOP_FOOD -> "Đang hướng dẫn Xưởng  ·  Thời gian tạm dừng";
            case RETURN_TO_COURTYARD -> "Hoàn tất hướng dẫn  ·  Về sân để bắt đầu Đợt 2";
            default -> null;
        };
    }

    /** Thông báo khi người chơi định vào Xưởng trong lúc Đợt 1 chưa kết thúc. */
    public void notifyWorkshopEntryBlocked() {
        showToast("Đẩy lùi hết Đợt 1 trước khi vào Xưởng!", 120, true);
        if (exitBlockedSoundCooldown == 0) {
            SoundEffect.play("ui_click");
            exitBlockedSoundCooldown = 35;
        }
    }

    /** Gọi ngay khi người chơi bấm phím B để mở túi đồ. */
    public void onInventoryOpened() {
        if (step == Step.MOVE_AND_DASH) {
            openedInventoryOnce = true;
        }
    }

    /**
     * Đảm bảo sau giai đoạn khởi đầu (Đợt 1), nếu người chơi chưa bắn trúng quái nào
     * thì vẫn tính là 1 đòn trúng cho Súng ngắn cấp 1 và đủ xu để nâng cấp được trong Xưởng.
     */
    public void ensureStarterPistolUpgradeReady() {
        var gear = gp.player.equipment;
        if (!starterPistolMasteryGranted) {
            starterPistolMasteryGranted = true;
            if (gear.level(Weapons.PISTOL) == 1) {
                if (gear.mastery(Weapons.PISTOL) < 1) {
                    gear.practice(Weapons.PISTOL);
                }
                gp.wallet.ensureMinimum(gear.upgradeCost(Weapons.PISTOL));
            }
        }
    }

    /** Thông báo khi người chơi định rời Xưởng lúc chưa hoàn thành hướng dẫn các trạm. */
    public void notifyExitBlocked() {
        exitBlockedTicks = 150;
        showToast("Hoàn thành hướng dẫn Xưởng trước khi ra sân!", 120, true);
        if (exitBlockedSoundCooldown == 0) {
            SoundEffect.play("ui_click");
            exitBlockedSoundCooldown = 35;
        }
    }

    /** Gọi khi người chơi tương tác Quầy Bún bò trong Xưởng. */
    public void onFoodCounterInteracted() {
        if (step == Step.WORKSHOP_FOOD) {
            exitBlockedTicks = 0;
            advanceTo(Step.RETURN_TO_COURTYARD);
            gp.wallet.add(COMPLETION_BONUS_COINS);
            showToast("Hoàn tất hướng dẫn Xưởng! +" + COMPLETION_BONUS_COINS + " xu", 160);
        }
    }

    /** Gọi ngay khi người chơi bước từ Xưởng trở lại sân chính. */
    public void onReturnedToCourtyard() {
        if (step == Step.RETURN_TO_COURTYARD) {
            step = Step.DONE;
            completedOnce = true;
            exitBlockedTicks = 0;
            gp.waveManager.setNextBreakSeconds(POST_TUTORIAL_BREAK_SECONDS);
            showToast("Hoàn tất hướng dẫn! Chuẩn bị đón Đợt 2!", 150);
            SoundEffect.play("ui_click");
        }
    }

    private void advanceTo(Step next) {
        step = next;
        stationOpened = false;
        SoundEffect.play("ui_click");
    }

    private void showToast(String message, int durationFrames) {
        showToast(message, durationFrames, false);
    }

    private void showToast(String message, int durationFrames, boolean alert) {
        toastText = message;
        toastTicks = durationFrames;
        toastAlert = alert;
    }

    public void update() {
        tick++;
        if (exitBlockedTicks > 0) exitBlockedTicks--;
        if (exitBlockedSoundCooldown > 0) exitBlockedSoundCooldown--;
        if (toastTicks > 0) toastTicks--;

        if (!isActive()) {
            return;
        }

        if (gp.keyH.tutorialSkipPressed) {
            skip();
            return;
        }

        switch (step) {
            case MOVE_AND_DASH -> {
                if (Math.hypot(gp.player.x - startX, gp.player.y - startY) >= 26) {
                    movedEnough = true;
                }
                if (gp.player.isDashing() || gp.keyH.dodgePressed) {
                    dashedOnce = true;
                }
                if (gp.items.isInventoryOpen()) {
                    openedInventoryOnce = true;
                }
                if (movedEnough && dashedOnce && openedInventoryOnce && !gp.items.isInventoryOpen()) {
                    advanceTo(Step.SHOOT);
                }
            }
            case SHOOT -> {
                if (!gp.world.projectiles().isEmpty() || gp.player.shootCooldown > 0) {
                    shotOnce = true;
                }
                if (shotOnce) {
                    advanceTo(Step.PLACE_DEFENSE);
                }
            }
            case PLACE_DEFENSE -> {
                if (!gp.world.defenses().isEmpty()) {
                    advanceTo(Step.CLEAR_WAVE_1);
                    showToast("Tốt lắm! Đợt 1 bắt đầu tràn vào sân!", 130);
                }
            }
            case CLEAR_WAVE_1 -> {
                if (gp.waveManager.getWaveNumber() == 1 && gp.waveManager.isCurrentWaveCleared()) {
                    ensureStarterPistolUpgradeReady();
                    if (gp.gameState == GameState.WORKSHOP) {
                        advanceTo(Step.WORKSHOP_CRAFTING);
                    } else {
                        advanceTo(Step.GO_TO_WORKSHOP);
                    }
                } else if (gp.waveManager.getWaveNumber() > 1) {
                    step = Step.DONE;
                    completedOnce = true;
                }
            }
            case GO_TO_WORKSHOP -> {
                if (gp.gameState == GameState.WORKSHOP) {
                    advanceTo(Step.WORKSHOP_CRAFTING);
                }
            }
            case WORKSHOP_CRAFTING -> {
                if (gp.crafting.isOpen()) {
                    stationOpened = true;
                } else if (stationOpened) {
                    ensureStarterPistolUpgradeReady();
                    advanceTo(Step.WORKSHOP_ARMORY);
                }
            }
            case WORKSHOP_ARMORY -> {
                ensureStarterPistolUpgradeReady();
                if (gp.stations.isOpen()) {
                    stationOpened = true;
                }
                if (gp.player.equipment.level(Weapons.PISTOL) >= 2) {
                    pistolUpgraded = true;
                }
                if (stationOpened && pistolUpgraded && !gp.stations.isOpen()) {
                    advanceTo(Step.WORKSHOP_FOOD);
                }
            }
            case WORKSHOP_FOOD -> {
                // Hoàn thành qua callback onFoodCounterInteracted() khi bấm [E] ở Quầy Bún bò
            }
            case RETURN_TO_COURTYARD -> {
                if (gp.isInCourtyard()) {
                    onReturnedToCourtyard();
                }
            }
            default -> { /* no-op */ }
        }
    }

    /** Vẽ các vùng sáng / mũi tên chỉ đường ngay trên bản đồ (Sân hoặc Xưởng). */
    public void drawWorldHints(Graphics2D source) {
        if (!isActive() || gp.getStoryOverlay().isActive()) {
            return;
        }
        Graphics2D g = (Graphics2D) source.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        double pulse = 0.55 + 0.45 * Math.sin(tick * 0.12);
        int bob = (int) Math.round(Math.sin(tick * 0.14) * 5);

        if (gp.isInCourtyard()) {
            if (step == Step.PLACE_DEFENSE) {
                int alpha = (int) (45 + 35 * pulse);
                drawCutSmall(g, 240, 192, 192, 144, new Color(112, 224, 146, alpha));
                drawPixelHighlightBorder(g, 240, 192, 192, 144,
                        new Color(142, 245, 175, (int) (155 + 90 * pulse)));
                drawLabelPill(g, "Đặt công trình tại đây", 336, 184, false);
            } else if (step == Step.GO_TO_WORKSHOP) {
                Rectangle gateZone = gp.gate.getInteractZone();
                int ax = gateZone.x + 14 + bob;
                int ay = gateZone.y + gateZone.height / 2;
                drawArrowLeft(g, ax, ay, CARD_ACCENT);
                drawLabelPill(g, "Vào Xưởng", ax + 74, ay + 5, false);
            }
        } else if (gp.gameState == GameState.WORKSHOP) {
            if (step == Step.WORKSHOP_CRAFTING && !gp.crafting.isOpen()) {
                highlightStation(g, UpgradeBench.footprint(), true, pulse, bob);
            } else if (step == Step.WORKSHOP_ARMORY && !gp.stations.isOpen()) {
                highlightStation(g, BaseStations.weaponBench(), true, pulse, bob);
            } else if (step == Step.WORKSHOP_FOOD) {
                highlightStation(g, BaseStations.foodCounter(), false, pulse, bob);
            } else if (step == Step.RETURN_TO_COURTYARD) {
                int ax = 890 + bob;
                int ay = 286;
                drawArrowRight(g, ax, ay, READY_GREEN);
                drawLabelPill(g, "Về sân", ax - 66, ay + 5, false);
            }
        }

        g.dispose();
    }

    /** Vẽ khung nhiệm vụ hướng dẫn góc trên-phải (tự ẩn khi đang mở popup Xưởng/Túi đồ/Hội thoại). */
    public void drawHudOverlay(Graphics2D source) {
        if (gp.getStoryOverlay().isActive() || gp.crafting.isOpen()
                || gp.stations.isOpen() || gp.items.isInventoryOpen()) {
            return;
        }
        Graphics2D g = (Graphics2D) source.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        if (isActive()) {
            int cardW = 294;
            int cardX = Viewport.WIDTH - cardW - 12;
            int cardY = 66;
            String title = stepTitle();
            String[] lines = stepLines();
            int cardH = 54 + lines.length * 18 + 20;

            drawCutSmall(g, cardX, cardY + 2, cardW, cardH, INK);
            drawCutSmall(g, cardX, cardY, cardW, cardH, INK);
            drawCutSmall(g, cardX + 1, cardY + 1, cardW - 2, cardH - 2, CARD_ACCENT);
            drawCutSmall(g, cardX + 2, cardY + 2, cardW - 4, cardH - 4, BG);

            // Header bar
            g.setColor(CARD_ACCENT);
            ui.UIFont.draw(g, "HƯỚNG DẪN · " + stepIndexLabel(), cardX + 12, cardY + 19, Font.BOLD, 12);

            String skipHint = "[G] Bỏ qua";
            int sw = ui.UIFont.stringWidth(g, skipHint, Font.BOLD, 12);
            g.setColor(MUTED);
            ui.UIFont.draw(g, skipHint, cardX + cardW - sw - 12, cardY + 19, Font.BOLD, 12);

            g.setColor(DIVIDER);
            g.fillRect(cardX + 10, cardY + 25, cardW - 20, 1);

            g.setColor(LIGHT);
            ui.UIFont.draw(g, title, cardX + 12, cardY + 44, Font.BOLD, 14);

            for (int i = 0; i < lines.length; i++) {
                String line = lines[i];
                Color c = line.startsWith("✓") ? READY_GREEN : TEXT;
                g.setColor(c);
                ui.UIFont.draw(g, line, cardX + 12, cardY + 64 + i * 18, Font.PLAIN, 12);
            }
        }

        if (toastTicks > 0 && !toastText.isEmpty()) {
            drawLabelPill(g, toastText, Viewport.WIDTH / 2, 96, toastAlert);
        }

        g.dispose();
    }

    private String stepIndexLabel() {
        return switch (step) {
            case MOVE_AND_DASH -> "1/8";
            case SHOOT -> "2/8";
            case PLACE_DEFENSE -> "3/8";
            case CLEAR_WAVE_1 -> "4/8";
            case GO_TO_WORKSHOP -> "5/8";
            case WORKSHOP_CRAFTING -> "6/8";
            case WORKSHOP_ARMORY -> "7/8";
            case WORKSHOP_FOOD -> "8/8";
            case RETURN_TO_COURTYARD -> "XONG";
            default -> "";
        };
    }

    private String stepTitle() {
        return switch (step) {
            case MOVE_AND_DASH -> "Di chuyển & Lướt né";
            case SHOOT -> "Tấn công bằng vũ khí";
            case PLACE_DEFENSE -> "Đặt công trình phòng thủ";
            case CLEAR_WAVE_1 -> "Đẩy lùi Đợt 1";
            case GO_TO_WORKSHOP -> "Đi sang Xưởng";
            case WORKSHOP_CRAFTING -> "Bàn chế tạo";
            case WORKSHOP_ARMORY -> "Khu nâng cấp vũ khí";
            case WORKSHOP_FOOD -> "Quầy Bún bò";
            case RETURN_TO_COURTYARD -> "Quay về sân chính";
            default -> "";
        };
    }

    private String[] stepLines() {
        return switch (step) {
            case MOVE_AND_DASH -> new String[]{
                    (movedEnough ? "✓ " : "• ") + "Bấm WASD / phím mũi tên để di chuyển",
                    (dashedOnce ? "✓ " : "• ") + "Bấm SHIFT để lướt né đạn",
                    (openedInventoryOnce ? "✓ " : "• ") + "Bấm B để mở túi đồ"
            };
            case SHOOT -> new String[]{
                    "• Bấm SPACE để bắn"
            };
            case PLACE_DEFENSE -> new String[]{
                    "• Bấm 2, 3 hoặc 4 chọn Bao cát / Tháp",
                    "• Bấm SPACE / E để đặt trước Cổng"
            };
            case CLEAR_WAVE_1 -> new String[]{
                    "• Hạ hết quái Đợt 1 & nhặt nguyên liệu",
                    "• [B] Mở túi đồ  ·  [F] Chiêu cuối"
            };
            case GO_TO_WORKSHOP -> new String[]{
                    "• Đi vào xưởng bên kia cánh cổng"
            };
            case WORKSHOP_CRAFTING -> new String[]{
                    (stationOpened ? "✓ " : "• ") + "Lại gần bàn chế tạo và bấm [E] để xem"
            };
            case WORKSHOP_ARMORY -> new String[]{
                    (stationOpened ? "✓ " : "• ") + "Lại gần khu nâng cấp và bấm [E] để xem",
                    (pistolUpgraded ? "✓ " : "• ") + "Nâng cấp súng ngắn"
            };
            case WORKSHOP_FOOD -> new String[]{
                    "• Lại gần quầy bún bò và bấm [E] để mua"
            };
            case RETURN_TO_COURTYARD -> new String[]{
                    "✓ Đã mở khóa lối ra Xưởng!",
                    "• Về sân: đếm " + POST_TUTORIAL_BREAK_SECONDS + " giây rồi bắt đầu Đợt 2"
            };
            default -> new String[0];
        };
    }

    private void highlightStation(Graphics2D g, Rectangle area, boolean hasTopLabel, double pulse, int bob) {
        int pad = 6;
        int hx = area.x - pad;
        int hy = area.y - pad;
        int hw = area.width + pad * 2;
        int hh = area.height + pad * 2;
        drawCutSmall(g, hx, hy, hw, hh, new Color(249, 201, 118, (int) (35 + 30 * pulse)));
        drawPixelHighlightBorder(g, hx, hy, hw, hh, new Color(255, 224, 128, (int) (165 + 85 * pulse)));

        int cx = area.x + area.width / 2;
        int arrowTipY = area.y - (hasTopLabel ? 30 : 12) + bob;
        drawArrowDown(g, cx, arrowTipY, CARD_ACCENT);
    }

    private static void drawPixelHighlightBorder(Graphics2D g, int x, int y, int w, int h, Color color) {
        g.setColor(color);
        g.fillRect(x + 2, y, w - 4, 2);
        g.fillRect(x + 2, y + h - 2, w - 4, 2);
        g.fillRect(x, y + 2, 2, h - 4);
        g.fillRect(x + w - 2, y + 2, 2, h - 4);
    }

    private static void drawCutSmall(Graphics2D g, int x, int y, int w, int h, Color color) {
        g.setColor(color);
        g.fillRect(x + 2, y, w - 4, h);
        g.fillRect(x, y + 2, w, h - 4);
    }

    private static void drawArrowDown(Graphics2D g, int cx, int tipY, Color fill) {
        Polygon p = new Polygon(
                new int[]{cx, cx - 10, cx - 4, cx - 4, cx + 4, cx + 4, cx + 10},
                new int[]{tipY, tipY - 11, tipY - 11, tipY - 21, tipY - 21, tipY - 11, tipY - 11},
                7
        );
        g.setColor(INK);
        g.setStroke(new BasicStroke(3f));
        g.drawPolygon(p);
        g.setColor(fill);
        g.fillPolygon(p);
    }

    private static void drawArrowLeft(Graphics2D g, int tipX, int cy, Color fill) {
        Polygon p = new Polygon(
                new int[]{tipX, tipX + 12, tipX + 12, tipX + 24, tipX + 24, tipX + 12, tipX + 12},
                new int[]{cy, cy - 10, cy - 4, cy - 4, cy + 4, cy + 4, cy + 10},
                7
        );
        g.setColor(INK);
        g.setStroke(new BasicStroke(3f));
        g.drawPolygon(p);
        g.setColor(fill);
        g.fillPolygon(p);
    }

    private static void drawArrowRight(Graphics2D g, int tipX, int cy, Color fill) {
        Polygon p = new Polygon(
                new int[]{tipX, tipX - 12, tipX - 12, tipX - 24, tipX - 24, tipX - 12, tipX - 12},
                new int[]{cy, cy - 10, cy - 4, cy - 4, cy + 4, cy + 4, cy + 10},
                7
        );
        g.setColor(INK);
        g.setStroke(new BasicStroke(3f));
        g.drawPolygon(p);
        g.setColor(fill);
        g.fillPolygon(p);
    }

    private void drawLabelPill(Graphics2D g, String text, int cx, int baseline, boolean alert) {
        int tw = ui.UIFont.stringWidth(g, text, Font.BOLD, 13);
        int boxW = tw + 20;
        int boxH = 24;
        int boxX = Math.clamp(cx - boxW / 2, 8, Viewport.WIDTH - boxW - 8);
        int boxY = baseline - 17;
        GameMenu.tooltipBox(g, boxX, boxY, boxW, boxH, alert);
        g.setColor(alert ? ALERT_RED : CARD_ACCENT);
        ui.UIFont.draw(g, text, boxX + 10, baseline, Font.BOLD, 13);
    }
}
