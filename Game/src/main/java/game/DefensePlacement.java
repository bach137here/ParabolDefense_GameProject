package game;

import entity.defense.Defense;
import entity.defense.MachineGunEmplacement;
import item.Equipment;
import item.ItemType;
import item.weapon.Weapons;
import ui.GameMenu;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;

/** Quản lý chọn ô, xác nhận và vẽ xem trước khi đặt công trình. */
final class DefensePlacement {
    private final GamePanel game;
    private ItemType pendingDefenseType;

    DefensePlacement(GamePanel game) {
        this.game = game;
    }

    private boolean hasDefenseToPlace(ItemType type) {
        if (type == null || !type.isDefense()) {
            return false;
        }
        if (type == ItemType.MACHINE_GUN && hasSelectedMachineGun()) {
            return true;
        }
        return game.player.equipment.quickCount(type) > 0 || game.player.inventory.count(type) > 0;
    }

    private boolean hasSelectedMachineGun() {
        Equipment equipment = game.player.equipment;
        return equipment.level(Weapons.MACHINE) > 0 && equipment.selectedWeapon() == Weapons.MACHINE;
    }

    /** Bắt đầu chế độ preview đặt công trình từ thanh nhanh, túi đồ hoặc súng máy đang cầm. */
    void start(ItemType type) {
        if (game.isBossTestLocked()) return;
        if (game.isInCourtyard() && hasDefenseToPlace(type)) {
            pendingDefenseType = type;
        }
    }

    /** Hủy chế độ preview đặt công trình. */
    void cancel() {
        pendingDefenseType = null;
    }

    boolean isActive() {
        return pendingDefenseType != null && game.isInCourtyard();
    }

    /** Tính tọa độ ô lưới (48x48) ngay phía trước hướng nhìn của Player. */
    Point tileAheadOfPlayer() {
        double targetCenterX = game.player.getCenterX() + game.player.facingX * game.tileSize;
        double targetCenterY = game.player.getCenterY() + game.player.facingY * game.tileSize;
        int gridX = (int) Math.floor(targetCenterX / game.tileSize) * game.tileSize;
        int gridY = (int) Math.floor(targetCenterY / game.tileSize) * game.tileSize;
        return new Point(gridX, gridY);
    }

    void handleInput() {
        if (!isActive()) {
            return;
        }
        if (!hasDefenseToPlace(pendingDefenseType)) {
            cancel();
            return;
        }
        if (!game.keyH.interactPressed && !game.keyH.attackTapped) {
            return;
        }

        Point tile = tileAheadOfPlayer();
        Defense defense = pendingDefenseType.createDefense(game, tile.x, tile.y);
        if (defense == null || !game.placeDefense(defense)) {
            return;
        }

        Equipment equipment = game.player.equipment;
        if (defense instanceof MachineGunEmplacement gun && hasSelectedMachineGun()) {
            equipment.consume(Weapons.MACHINE);
            game.player.mountMachineGun(gun);
            cancel();
            return;
        }

        if (!equipment.removeQuickItem(pendingDefenseType, 1)) {
            game.player.inventory.remove(pendingDefenseType, 1);
        }
        if (!hasDefenseToPlace(pendingDefenseType)) {
            cancel();
        }
    }

    /** Vẽ bóng mờ preview theo lưới 48x48 khi người chơi đang chọn vị trí đặt công trình. */
    void drawPreview(Graphics2D g2) {
        if (!isActive()) {
            return;
        }
        Point tile = tileAheadOfPlayer();
        Defense preview = pendingDefenseType.createDefense(game, tile.x, tile.y);
        if (preview == null) {
            return;
        }
        boolean valid = game.canPlaceDefense(preview);

        Graphics2D pG = (Graphics2D) g2.create();
        // Vẽ tầm bắn nếu công trình là tháp bắn
        if (preview.getRange() > 0) {
            preview.drawRange(
                    pG,
                    valid ? new Color(70, 210, 120, 35) : new Color(230, 70, 70, 35),
                    valid ? new Color(70, 210, 120, 140) : new Color(230, 70, 70, 140)
            );
        }

        // Khung ô lưới xanh/đỏ
        pG.setColor(valid ? new Color(60, 220, 110, 80) : new Color(235, 65, 65, 85));
        pG.fillRect(tile.x, tile.y, game.tileSize, game.tileSize);
        pG.setColor(valid ? new Color(80, 245, 130) : new Color(255, 85, 85));
        pG.setStroke(new BasicStroke(2f));
        pG.drawRect(tile.x, tile.y, game.tileSize, game.tileSize);

        // Vẽ hình công trình bán trong suốt tại ô preview
        pG.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.7f));
        preview.draw(pG);
        pG.dispose();

        // Thanh hướng dẫn đặt công trình
        Graphics2D hintG = (Graphics2D) g2.create();
        hintG.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING,
                java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        hintG.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        String msg = "Đang đặt: " + preview.getDisplayName()
                + "  ·  [Space / E] Xác nhận   [X] Hủy"
                + (valid ? "" : "  (Vị trí không hợp lệ)");
        int msgW = hintG.getFontMetrics().stringWidth(msg);
        int bx = (game.screenWidth - msgW) / 2 - 14;
        int by = game.screenHeight - 38;
        GameMenu.tooltipBox(hintG, bx, by, msgW + 28, 28, !valid);
        hintG.setColor(valid ? new Color(249, 201, 118) : new Color(255, 158, 139));
        hintG.drawString(msg, bx + 14, by + 19);
        hintG.dispose();
    }
}
