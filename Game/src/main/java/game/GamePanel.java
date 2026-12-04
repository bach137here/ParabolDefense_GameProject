package game;

import entity.Bomb;
import entity.Entity;
import entity.ParabolGate;
import entity.Player;
import entity.Projectile;
import entity.defense.Autoturret;
import entity.defense.Defense;
import entity.defense.MachineGunEmplacement;
import entity.workshop_items.UpgradeBench;
import entity.monster.Monster;
import item.EquipmentType;
import item.ItemManager;
import item.ItemType;
import ui.HUD;
import wave.WaveManager;
import item.CraftingManager;
import item.weapon.Weapons;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Comparator;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Bảng điều phối vòng lặp chính của game (60 FPS):
 * cập nhật trạng thái, điều phối đặt/sửa/nâng cấp/tháo dỡ công trình và vẽ toàn cảnh theo chiều sâu Y-sorting.
 */
public class GamePanel extends JPanel implements Runnable {

    public final int originalTileSize = 16;
    public final int scale = 3;
    public final int tileSize = originalTileSize * scale;

    public final int screenWidth = GameMap.WIDTH;
    public final int screenHeight = GameMap.HEIGHT;

    public KeyHandler keyH = new KeyHandler();
    public Thread gameThread;

    public int FPS = 60;
    public boolean debugMode;

    public GameState gameState = GameState.PLAYING;

    // Khởi tạo các thành phần của game
    public AssetManager assets = new AssetManager();
    public final ParabolGate gate = new ParabolGate(this);
    private final GameMap courtyard = GameMap.courtyard(gate.getInteractZone());
    private final GameMap workshop = GameMap.workshop();
    private final UpgradeBench bench = new UpgradeBench(this);
    private GameState stateBeforePause = GameState.PLAYING;
    private JFrame windowedFrame;
    private boolean displayModeSelected;

    public GameMap activeMap() {
        return gameState == GameState.WORKSHOP
                || (gameState == GameState.PAUSED && stateBeforePause == GameState.WORKSHOP)
                ? workshop : courtyard;
    }

    public boolean isInCourtyard() {
        return activeMap() == courtyard;
    }

    GameMap workshopMap() {
        return workshop;
    }

    GameMap courtyardMap() {
        return courtyard;
    }
    public CollisionChecker cChecker = new CollisionChecker(this);

    public Player player = new Player(this, keyH);

    public final BattleSupport support = new BattleSupport(this);
    public final Ultimate ultimate = new Ultimate(this);
    public WaveManager waveManager = new WaveManager(this);
    public ItemManager items = new ItemManager(this);
    public CraftingManager crafting = new CraftingManager(this);

    public final List<Defense> defenses = new CopyOnWriteArrayList<>();
    public final List<Bomb> bombs = new CopyOnWriteArrayList<>();

    public List<Projectile> projectiles =
            new CopyOnWriteArrayList<>();

    public final BaseStations stations = new BaseStations(this);
    private final HUD hud = new HUD(this);

    /** Công trình đang được chọn để đặt theo chế độ preview trên sân (null nếu không ở chế độ đặt). */
    private ItemType pendingDefenseType = null;

    private static final int INTERACT_RADIUS = 50;
    private static final int REPAIR_HEAL_AMOUNT = 12;

    public GamePanel() {
        this.setPreferredSize(
            new Dimension(screenWidth, screenHeight)
        );

        this.setBackground(Color.BLACK);
        this.setDoubleBuffered(true);
        this.addKeyListener(keyH);
        this.setFocusable(true);
        setFocusTraversalKeysEnabled(false);
        registerKeyboardAction(e -> toggleDisplayMode(),
                javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_F11, 0, true),
                WHEN_IN_FOCUSED_WINDOW);
    }

    // Khởi động game
    public void startGameThread() {
        player.setDefaultValue();

        gameThread = new Thread(this);
        gameThread.start();
    }

    // Kiểm tra thế giới game có đang hoạt động không
    private boolean isWorldRunning() {
        return gameState == GameState.PLAYING
                || gameState == GameState.WORKSHOP;
    }

    // Vòng lặp chính của game
    @Override
    public void run() {

        double paintInterval = 1000000000.0 / FPS;
        double delta = 0;

        long lastTime = System.nanoTime();
        long currentTime;

        while (gameThread != null) {

            currentTime = System.nanoTime();

            delta += (currentTime - lastTime) / paintInterval;
            lastTime = currentTime;

            if (delta >= 1) {
                update();
                repaint();
                delta--;
            }

            try {
                Thread.sleep(1000 / FPS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    private void restartGame() {
        player.inventory.clear();
        crafting.reset();
        stations.reset();
        player.setDefaultValue();
        player.dx = 0;
        player.dy = 0;
        player.moving = false;
        player.invincibleCounter = 0;
        gate.hp = gate.maxHp;
        gate.alive = true;
        projectiles.clear();
        bombs.clear();
        support.reset();
        ultimate.reset();
        defenses.clear();
        cancelDefensePlacement();
        waveManager = new WaveManager(this);
        items = new ItemManager(this);
        keyH.upPressed = false;
        keyH.downPressed = false;
        keyH.leftPressed = false;
        keyH.rightPressed = false;
        keyH.shootPressed = false;
        keyH.resetOneShotKeys();
        stateBeforePause = GameState.PLAYING;
        gameState = GameState.PLAYING;
    }

    private void enterWorkshop() {
        player.cancelAttackCharge();
        cancelDefensePlacement();
        gameState = GameState.WORKSHOP;
        player.x = 858 - player.solidArea.x;
        player.y = 303 - player.solidArea.height / 2 - player.solidArea.y;
    }

    private void leaveWorkshop() {
        player.cancelAttackCharge();
        gameState = GameState.PLAYING;
        Rectangle opening = gate.getInteractZone();
        player.x = opening.x + player.solidArea.width - player.solidArea.x;
        player.y = opening.y + (opening.height - player.solidArea.height) / 2 - player.solidArea.y;
    }

    private void toggleDisplayMode() {
        if (!(SwingUtilities.getWindowAncestor(this) instanceof JFrame frame)) return;
        if (windowedFrame == null) {
            var display = frame.getGraphicsConfiguration();
            JFrame fullscreen = new JFrame(frame.getTitle(), display);
            fullscreen.setDefaultCloseOperation(frame.getDefaultCloseOperation());
            fullscreen.setUndecorated(true);
            fullscreen.setBounds(display.getBounds());
            windowedFrame = frame;
            fullscreen.add(this);
            fullscreen.setVisible(true);
            frame.setVisible(false);
        } else {
            windowedFrame.add(this);
            windowedFrame.setVisible(true);
            windowedFrame.validate();
            frame.dispose();
            windowedFrame = null;
        }
        requestFocusInWindow();
    }

    // Cập nhật trạng thái game
    public synchronized void update() {
        if (keyH.escapePressed) {
            if (gameState == GameState.PAUSED) {
                gameState = stateBeforePause;
            } else if (isWorldRunning()) {
                displayModeSelected = false;
                stateBeforePause = gameState;
                stations.close();
                crafting.close();
                items.closeInventory();
                cancelDefensePlacement();
                player.cancelAttackCharge();
                keyH.upPressed = keyH.downPressed = keyH.leftPressed = keyH.rightPressed = false;
                keyH.shootPressed = false;
                gameState = GameState.PAUSED;
            }
            keyH.resetOneShotKeys();
            return;
        }
        if (gameState == GameState.PAUSED) {
            if (keyH.navUpPressed || keyH.navDownPressed) displayModeSelected = !displayModeSelected;
            if (keyH.restartPressed) {
                if (displayModeSelected) javax.swing.SwingUtilities.invokeLater(this::toggleDisplayMode);
                else gameState = stateBeforePause;
            }
            keyH.resetOneShotKeys();
            return;
        }
        if (player.mannedMachineGun() != null && keyH.interactPressed) {
            player.leaveMachineGun();
            keyH.interactPressed = false;
        }
        boolean menuWasOpen = stations.isOpen() || crafting.isOpen() || items.isInventoryOpen();
        boolean dismissedMenu = menuWasOpen && keyH.anyKeyPressed && !menuConsumesKey();
        if (dismissedMenu) {
            if (stations.isOpen()) stations.close();
            else if (crafting.isOpen()) crafting.close();
            else items.closeInventory();
        }
        if (!dismissedMenu && gameState == GameState.WORKSHOP) stations.handleInput();
        if (isWorldRunning() && keyH.attackTapped && !menuWasOpen && !isPlacingDefense()
                && player.equipment.quickItem(player.equipment.activeSlot()) != null) {
            useSelectedQuickbarItem();
            keyH.attackTapped = false;
        }
        if (isWorldRunning() && keyH.interactPressed && !menuWasOpen && !isPlacingDefense()) {
            MachineGunEmplacement nearbyGun = isInCourtyard() ? findNearbyMachineGun() : null;
            if (nearbyGun != null && !ultimate.active(Weapons.SABRE) && player.mannedMachineGun() == null) {
                player.mountMachineGun(nearbyGun);
            } else if (gameState == GameState.WORKSHOP && bench.nearPlayer()) {
                crafting.open();
            } else if (!useSelectedQuickbarItem()) {
                items.toggleInventory();
            }
            keyH.interactPressed = false;
        }
        if (keyH.restartPressed && gameState == GameState.GAME_OVER) {
            restartGame();
        }
        if (keyH.dismantlePressed && isPlacingDefense()) cancelDefensePlacement();
        if (isWorldRunning() && !menuWasOpen && keyH.machineDeployPressed) deployMachineGun();

        if (isWorldRunning()) {

            // Cập nhật người chơi và kiểm tra chuyển khu vực (Sân <-> Xưởng)
            GameMap map = activeMap();
            Rectangle startingHitbox = new Rectangle(player.solidArea);
            startingHitbox.translate(player.x, player.y);
            boolean inMenu = menuWasOpen || stations.isOpen() || crafting.isOpen() || items.isInventoryOpen();
            ultimate.update(!inMenu && isInCourtyard() && !isPlacingDefense());
            player.update(inMenu);
            int horizontalStep = (int) Math.round(player.dx * player.speed);
            if (!inMenu && map.reachesExit(startingHitbox, horizontalStep)) {
                if (map == courtyard) {
                    enterWorkshop();
                } else {
                    leaveWorkshop();
                }
                player.collisionOn = false;
            }

            // Cập nhật cổng
            gate.update();
            stations.updateFood();

            // Cập nhật hệ thống quái, vật phẩm và túi đồ
            boolean inventoryWasOpen = items.isInventoryOpen();
            waveManager.update();
            items.update();
            if (gameState == GameState.WORKSHOP) crafting.update();

            // Cập nhật các công trình phòng thủ và xử lý đặt/sửa/nâng cấp
            updateDefenses();
            updateBombs();
            support.update();
            if (isInCourtyard() && !items.isInventoryOpen() && !inventoryWasOpen && !crafting.isOpen()) {
                handlePlacementInput();
                handleDefenseInteraction();
            }

            // Cập nhật đạn và kiểm tra va chạm
            updateProjectiles();
            ultimate.finishFrame();

            // Kiểm tra điều kiện kết thúc
            if (!gate.alive || !player.alive || waveManager.isCompleted()) {
                cancelDefensePlacement();
                gameState = GameState.GAME_OVER;
            }
        }
        // Bật hoặc tắt chế độ Debug
        if (keyH.debugTogglePressed) {
            debugMode = !debugMode;
        }

        keyH.resetOneShotKeys();
    }

    // Quản lý đạn và va chạm với quái/công trình/cổng
    private void updateProjectiles() {
        for (Projectile p : projectiles) {
            p.update();
        }
        projectiles.removeIf(p -> !p.alive);
    }

    private void updateBombs() {
        for (Bomb bomb : bombs) bomb.update();
        bombs.removeIf(bomb -> !bomb.alive);
    }

    private boolean menuConsumesKey() {
        if (stations.isOpen()) {
            return keyH.interactPressed || keyH.slotPressed >= 0 || keyH.navLeftPressed
                    || keyH.navRightPressed;
        }
        if (crafting.isOpen()) return keyH.interactPressed || keyH.navUpPressed || keyH.navDownPressed;
        if (items.isInventoryOpen()) {
            return keyH.interactPressed || keyH.dropPressed || keyH.navLeftPressed || keyH.navRightPressed
                    || keyH.arrowUpPressed || keyH.arrowDownPressed;
        }
        return false;
    }

    private MachineGunEmplacement findNearbyMachineGun() {
        MachineGunEmplacement nearest = null;
        double nearestDistance = 82;
        for (Defense defense : defenses) {
            if (!(defense instanceof MachineGunEmplacement gun) || !gun.alive) continue;
            double distance = Math.hypot(gun.getCenterX() - player.getCenterX(),
                    gun.getCenterY() - player.getCenterY());
            if (distance <= nearestDistance) {
                nearest = gun;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    public MachineGunEmplacement controlledMachineGun() {
        if (!isInCourtyard() || player == null || !player.alive) return null;
        MachineGunEmplacement gun = player.mannedMachineGun();
        if (gun == null) return null;
        if (!gun.alive || !defenses.contains(gun)) {
            player.leaveMachineGun();
            return null;
        }
        return gun;
    }

    private void deployMachineGun() {
        if (gameState != GameState.PLAYING || !isInCourtyard()
                || player.equipment.selectedWeapon() != Weapons.MACHINE || player.moving
                || keyH.upPressed || keyH.downPressed || keyH.leftPressed || keyH.rightPressed) return;
        int[] position = computePreviewTileOrigin();
        MachineGunEmplacement gun = new MachineGunEmplacement(this, position[0], position[1],
                player.equipment.damage(), player.equipment.level(Weapons.MACHINE));
        if (placeDefense(gun)) {
            player.equipment.consume(Weapons.MACHINE);
            player.mountMachineGun(gun);
        }
    }

    public boolean placeMine() {
        if (!isInCourtyard()) return false;
        Bomb mine = new Bomb(this, player.x, player.y);
        if (!courtyard.contains(mine.getHitbox())) return false;
        boolean consumed = player.equipment.removeQuickItem(ItemType.BOMB, 1)
                || player.inventory.remove(ItemType.BOMB, 1);
        if (!consumed) return false;
        bombs.add(mine);
        return true;
    }

    private boolean useSelectedQuickbarItem() {
        ItemType item = player.equipment.quickItem(player.equipment.activeSlot());
        if (item == null) return false;
        if (item.isDefense()) {
            startDefensePlacement(item);
            return isPlacingDefense();
        }
        if (item == ItemType.BOMB) return placeMine();
        EquipmentType type = item.equipmentType();
        if (type == null || player.equipment.isMaxed(type)
                || !player.equipment.removeQuickItem(item, 1)) return false;
        player.equipment.add(type);
        if (type == EquipmentType.BACKPACK) {
            player.inventory.setBonusSlots(player.equipment.count(type) * 2);
        } else if (type == EquipmentType.GATE_UPGRADE) {
            gate.maxHp += 50;
            gate.hp = Math.min(gate.maxHp, gate.hp + 50);
        }
        return true;
    }

    /** Bắt đầu chế độ preview đặt công trình từ thanh nhanh hoặc túi đồ. */
    public void startDefensePlacement(ItemType type) {
        if (type != null && type.isDefense() && isInCourtyard()
                && (player.equipment.quickCount(type) > 0 || player.inventory.count(type) > 0)) {
            this.pendingDefenseType = type;
        }
    }

    /** Hủy chế độ preview đặt công trình. */
    public void cancelDefensePlacement() {
        this.pendingDefenseType = null;
    }

    public boolean isPlacingDefense() {
        return pendingDefenseType != null && isInCourtyard();
    }

    /** Tính tọa độ ô lưới (48x48) ngay phía trước hướng nhìn của Player. */
    private int[] computePreviewTileOrigin() {
        double targetCenterX = player.getCenterX() + player.facingX * tileSize;
        double targetCenterY = player.getCenterY() + player.facingY * tileSize;
        int gridX = (int) Math.floor(targetCenterX / tileSize) * tileSize;
        int gridY = (int) Math.floor(targetCenterY / tileSize) * tileSize;
        return new int[]{gridX, gridY};
    }

    private void handlePlacementInput() {
        if (!isPlacingDefense()) {
            return;
        }
        if (player.equipment.quickCount(pendingDefenseType) <= 0
                && player.inventory.count(pendingDefenseType) <= 0) {
            cancelDefensePlacement();
            return;
        }
        if (keyH.interactPressed || keyH.attackTapped) {
            int[] pos = computePreviewTileOrigin();
            Defense defense = pendingDefenseType.createDefense(this, pos[0], pos[1]);
            if (defense != null && placeDefense(defense)) {
                if (!player.equipment.removeQuickItem(pendingDefenseType, 1)) {
                    player.inventory.remove(pendingDefenseType, 1);
                }
                if (player.equipment.quickCount(pendingDefenseType) <= 0
                        && player.inventory.count(pendingDefenseType) <= 0) {
                    cancelDefensePlacement();
                }
            }
        }
    }

    /** Kiểm tra công trình có đặt hợp lệ trên sân mà không đè cấu trúc cổng, công trình khác hay quái sống. */
    public boolean canPlaceDefense(Defense defense) {
        if (defense == null) {
            return false;
        }
        Rectangle hitbox = defense.getHitbox();

        if (!isInCourtyard() || !courtyard.contains(hitbox)) {
            return false;
        }
        if (gate.collidesWithStructure(hitbox)) {
            return false;
        }
        for (Defense existing : defenses) {
            if (cChecker.isColliding(defense, existing)) {
                return false;
            }
        }
        for (Monster monster : waveManager.getMonsters()) {
            if (monster.isAlive() && monster.getHitbox().intersects(hitbox)) {
                return false;
            }
        }
        return true;
    }

    public boolean placeDefense(Defense defense) {
        if (!canPlaceDefense(defense)) {
            return false;
        }
        defenses.add(defense);
        return true;
    }

    private void updateDefenses() {
        for (Defense defense : defenses) {
            defense.update();
        }
        defenses.removeIf(d -> !d.alive);
    }

    /** Tìm công trình phòng thủ gần người chơi nhất trong bán kính tương tác. */
    private boolean allowsRepairAndDismantle(Defense target) {
        return target.getItemType() != ItemType.SANDBAG && target.getItemType() != ItemType.AUTOTURRET
                && target.getItemType() != ItemType.MACHINE_GUN;
    }

    private Defense findNearestInteractableDefense() {
        Defense nearest = null;
        double nearestDist = INTERACT_RADIUS;
        double px = player.getCenterX();
        double py = player.getCenterY();

        for (Defense defense : defenses) {
            if (!defense.isAlive()) {
                continue;
            }
            double dist = Math.hypot(defense.getCenterX() - px, defense.getCenterY() - py);
            if (dist <= nearestDist) {
                nearestDist = dist;
                nearest = defense;
            }
        }
        return nearest;
    }

    /** Xử lý sửa chữa [R], nâng cấp [U], đổi chế độ ngắm [T] và tháo dỡ [X] khi đứng cạnh công trình. */
    private void handleDefenseInteraction() {
        if (isPlacingDefense()) {
            return;
        }
        Defense target = findNearestInteractableDefense();
        if (target == null) {
            return;
        }

        // [R] Sửa chữa: tốn 1 Giấy nháp (PAPER) để hồi tối đa 12 HP
        if (allowsRepairAndDismantle(target) && keyH.repairPressed && target.hp < target.maxHp && player.inventory.has(ItemType.PAPER, 1)) {
            if (target.repair(REPAIR_HEAL_AMOUNT) > 0) {
                player.inventory.remove(ItemType.PAPER, 1);
            }
        }

        // [U] Nâng cấp: Lv1->2 tốn 2 Mảnh bê tông; Lv2->3 tốn 2 Mảnh bê tông + 1 Bút đỏ
        if (keyH.upgradePressed && target.canUpgrade()) {
            int concreteCost = 2;
            int penCost = (target.getLevel() >= 2) ? 1 : 0;
            if (player.inventory.has(ItemType.CONCRETE, concreteCost)
                    && (penCost == 0 || player.inventory.has(ItemType.RED_PEN, penCost))) {
                if (target.upgrade()) {
                    player.inventory.remove(ItemType.CONCRETE, concreteCost);
                    if (penCost > 0) {
                        player.inventory.remove(ItemType.RED_PEN, penCost);
                    }
                }
            }
        }

        // [T] Đổi chế độ ưu tiên mục tiêu của Autoturret
        if (keyH.cycleTargetPressed && target instanceof Autoturret turret) {
            turret.cycleTargetPriority();
        }

        // [X] Tháo dỡ công trình: hoàn lại đồ nếu còn > 50% HP, ngược lại hoàn 1 Mảnh bê tông
        if (allowsRepairAndDismantle(target) && keyH.dismantlePressed) {
            ItemType refundItem = (target.hp * 2 >= target.maxHp)
                    ? target.getItemType()
                    : ItemType.CONCRETE;
            if (refundItem != null) {
                boolean stored = refundItem.isDefense()
                        ? player.equipment.addQuickItem(refundItem, 1)
                        : player.inventory.add(refundItem, 1);
                if (!stored) items.spawn(refundItem, target.x, target.y);
            }
            target.alive = false;
            defenses.remove(target);
        }
    }

    // Hiển thị màn hình Pause
    private void drawPauseScreen(Graphics2D g2) {
        g2.setColor(new Color(0, 0, 0, 165));
        g2.fillRect(0, 0, screenWidth, screenHeight);

        int panelX = (screenWidth - 500) / 2;
        int panelY = (screenHeight - 260) / 2;
        g2.setColor(new Color(24, 31, 39, 245));
        g2.fillRoundRect(panelX, panelY, 500, 260, 18, 18);
        g2.setColor(new Color(110, 170, 207));
        g2.drawRoundRect(panelX, panelY, 500, 260, 18, 18);

        g2.setColor(Color.WHITE);
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, 38f));
        String title = "TẠM DỪNG";
        int titleWidth = g2.getFontMetrics().stringWidth(title);
        g2.drawString(title, (screenWidth - titleWidth) / 2, panelY + 58);

        int rowX = panelX + 48;
        int rowY = panelY + 108;
        String[] options = {"Tiếp tục", windowedFrame == null ? "Toàn màn hình" : "Chế độ cửa sổ"};
        for (int i = 0; i < options.length; i++) {
            int top = rowY + i * 48;
            boolean selected = (i == 1) == displayModeSelected;
            g2.setColor(selected ? new Color(59, 103, 123) : new Color(39, 50, 62));
            g2.fillRoundRect(rowX, top, 404, 40, 8, 8);
            g2.setColor(selected ? new Color(255,224,155) : Color.WHITE);
            g2.setFont(g2.getFont().deriveFont(Font.BOLD, 19f));
            g2.drawString(options[i], rowX + (404-g2.getFontMetrics().stringWidth(options[i]))/2, top+27);
        }

        g2.setColor(new Color(204, 211, 218));
        g2.setFont(g2.getFont().deriveFont(Font.PLAIN, 14f));
        String controls = "↑ ↓  Chọn     Enter  Xác nhận     Esc  Tiếp tục     F11  Màn hình";
        int controlsWidth = g2.getFontMetrics().stringWidth(controls);
        g2.drawString(controls, (screenWidth - controlsWidth) / 2, panelY + 235);
    }

    // Hiển thị màn hình kết thúc
    private void drawGameOverScreen(Graphics2D g2) {
        g2.setColor(new Color(0, 0, 0, 180));
        g2.fillRect(0, 0, screenWidth, screenHeight);

        String text;
        if (waveManager.isCompleted() && gate.alive && player.alive) {
            text = "VICTORY!";
            g2.setColor(Color.GREEN);
        } else {
            text = "GAME OVER";
            g2.setColor(Color.RED);
        }

        g2.setFont(g2.getFont().deriveFont(48f));
        int width = g2.getFontMetrics().stringWidth(text);

        g2.drawString(
            text,
            (screenWidth - width) / 2,
            screenHeight / 2
        );

        g2.setColor(Color.WHITE);
        g2.setFont(g2.getFont().deriveFont(20f));

        String scoreText = "FINAL SCORE: " + waveManager.getScore();
        int scoreWidth = g2.getFontMetrics().stringWidth(scoreText);

        g2.drawString(
            scoreText,
            (screenWidth - scoreWidth) / 2,
            screenHeight / 2 + 40
        );

        String restartText = "Press ENTER to play again";
        int restartWidth = g2.getFontMetrics().stringWidth(restartText);
        g2.drawString(restartText, (screenWidth - restartWidth) / 2,
                screenHeight / 2 + 75);
    }

    // Hiển thị các vùng va chạm để kiểm tra lỗi
    private void drawDebug(Graphics2D g2) {
        player.drawDebugHitbox(g2);

        if (isInCourtyard()) {
            gate.drawDebugHitbox(g2);

            for (Monster monster : waveManager.getMonsters()) {
                if (monster.alive) {
                    monster.drawDebugHitbox(g2);
                }
            }

            for (Defense defense : defenses) {
                if (defense.alive) {
                    defense.drawDebugHitbox(g2);
                }
            }
        }

        g2.setColor(Color.WHITE);
        g2.setFont(g2.getFont().deriveFont(20f));
        g2.drawString("HP: " + player.hp + "/" + player.maxHp, 10, 25);

        int stepX = (int) Math.round(player.dx * player.speed);
        int stepY = (int) Math.round(player.dy * player.speed);

        g2.setColor(player.collisionOn ? Color.YELLOW : Color.CYAN);
        g2.drawRect(
            player.x + stepX + player.solidArea.x,
            player.y + stepY + player.solidArea.y,
            player.solidArea.width,
            player.solidArea.height
        );

        g2.setColor(Color.CYAN);
        activeMap().drawWalkableBoundary(g2);
    }

    /** Vẽ bóng mờ preview theo lưới 48x48 khi người chơi đang chọn vị trí đặt công trình. */
    private void drawPlacementPreview(Graphics2D g2) {
        if (!isPlacingDefense()) {
            return;
        }
        int[] pos = computePreviewTileOrigin();
        Defense preview = pendingDefenseType.createDefense(this, pos[0], pos[1]);
        if (preview == null) {
            return;
        }
        boolean valid = canPlaceDefense(preview);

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
        pG.fillRect(pos[0], pos[1], tileSize, tileSize);
        pG.setColor(valid ? new Color(80, 245, 130) : new Color(255, 85, 85));
        pG.setStroke(new BasicStroke(2f));
        pG.drawRect(pos[0], pos[1], tileSize, tileSize);

        // Vẽ hình công trình bán trong suốt tại ô preview
        pG.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.7f));
        preview.draw(pG);
        pG.dispose();

        // Thanh hướng dẫn đặt công trình
        Graphics2D hintG = (Graphics2D) g2.create();
        hintG.setFont(new Font("SansSerif", Font.BOLD, 13));
        String msg = "Đang đặt: " + preview.getDisplayName()
                + " | [E] Xác nhận  [X] Hủy"
                + (valid ? "" : " (Vị trí không hợp lệ)");
        int msgW = hintG.getFontMetrics().stringWidth(msg);
        int bx = (screenWidth - msgW) / 2 - 10;
        int by = screenHeight - 36;
        hintG.setColor(new Color(15, 18, 28, 200));
        hintG.fillRoundRect(bx, by, msgW + 20, 24, 8, 8);
        hintG.setColor(valid ? new Color(145, 245, 165) : new Color(255, 130, 130));
        hintG.drawString(msg, bx + 10, by + 17);
        hintG.dispose();
    }

    /** Vẽ bảng gợi ý tương tác khi đứng cạnh một công trình phòng thủ. */
    private void drawNearbyDefensePrompt(Graphics2D g2) {
        if (!isInCourtyard() || isPlacingDefense() || items.isInventoryOpen()) {
            return;
        }
        Defense target = findNearestInteractableDefense();
        if (target == null) {
            return;
        }

        StringBuilder actions = new StringBuilder();
        if (allowsRepairAndDismantle(target) && target.hp < target.maxHp) {
            actions.append("[R] Sửa(1 Giấy)  ");
        }
        if (target.canUpgrade()) {
            String cost = (target.getLevel() >= 2) ? "2 Bê tông+1 Bút đỏ" : "2 Bê tông";
            actions.append("[U] Nâng(").append(cost).append(")  ");
        }
        if (target instanceof Autoturret) {
            actions.append("[T] Đổi ngắm  ");
        }
        if (target instanceof MachineGunEmplacement) {
            actions.append(player.mannedMachineGun() == target
                    ? "[W/S] Ngắm  [Space] Bắn  [E] Rời" : "[E] Ngồi vào súng");
        }
        if (allowsRepairAndDismantle(target)) actions.append("[X] Tháo");

        String line1 = target.getStatusText();
        String line2 = actions.toString().trim();

        Graphics2D uiG = (Graphics2D) g2.create();
        uiG.setFont(new Font("SansSerif", Font.BOLD, 12));
        int w1 = uiG.getFontMetrics().stringWidth(line1);
        int w2 = uiG.getFontMetrics().stringWidth(line2);
        int boxW = Math.max(w1, w2) + 16;
        int boxH = 38;
        int boxX = Math.max(8, Math.min(screenWidth - boxW - 8, (int) target.getCenterX() - boxW / 2));
        int boxY = Math.max(66, target.y - boxH - 14);

        uiG.setColor(new Color(14, 18, 28, 205));
        uiG.fillRoundRect(boxX, boxY, boxW, boxH, 8, 8);
        uiG.setColor(new Color(120, 190, 255, 180));
        uiG.drawRoundRect(boxX, boxY, boxW, boxH, 8, 8);

        uiG.setColor(new Color(255, 225, 120));
        uiG.drawString(line1, boxX + 8, boxY + 15);
        uiG.setColor(Color.WHITE);
        uiG.drawString(line2, boxX + 8, boxY + 31);
        uiG.dispose();
    }

    // Vẽ toàn bộ màn hình game
    @Override
    public synchronized void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();
        double scale = Math.min(getWidth() / (double) screenWidth, getHeight() / (double) screenHeight);
        double offsetX = (getWidth() - screenWidth * scale) / 2;
        double offsetY = (getHeight() - screenHeight * scale) / 2;
        g2.translate(offsetX, offsetY);
        g2.scale(scale, scale);
        g2.clipRect(0, 0, screenWidth, screenHeight);

        // Vẽ bản đồ hiện tại (Sân hoặc Xưởng)
        var camera = g2.getTransform();
        if (isInCourtyard()) g2.translate(support.shakeOffset(), 0);
        activeMap().draw(g2);

        boolean inWorkshop = !isInCourtyard();
        items.drawDrops(g2);
        if (!inWorkshop) {
            // Vẽ vật phẩm rơi trên mặt đất trước


            // Vẽ vòng tầm bắn nếu đang preview hoặc đứng cạnh tháp
            support.draw(g2);
            drawPlacementPreview(g2);

            // Y-sorting 2.5D cho toàn bộ thực thể đứng trên sân: Cổng, Công trình, Người chơi, Quái
            List<Entity> renderables = new ArrayList<>();
            if (gate != null && gate.alive) {
                renderables.add(gate);
            }
            for (Defense defense : defenses) {
                if (defense.alive) {
                    renderables.add(defense);
                }
            }
            renderables.addAll(bombs);
            renderables.addAll(support.allies());
            if (player != null && player.alive) {
                renderables.add(player);
            }
            for (Monster monster : waveManager.getMonsters()) {
                if (monster.alive) {
                    renderables.add(monster);
                }
            }
            renderables.sort(Comparator.comparingInt(entity -> entity == player && player.mannedMachineGun() != null
                    ? player.mannedMachineGun().getRenderBaselineY() - 1 : entity.getRenderBaselineY()));
            for (Entity entity : renderables) {
                entity.draw(g2);
            }

            // Vẽ đạn bay phía trên các thực thể
            for (Projectile p : projectiles) {
                if (p.alive && !p.inWorkshop) {
                    p.draw(g2);
                }
            }

            for (Monster monster : waveManager.getMonsters()) {
                monster.drawDialogue(g2);
            }
            support.drawArcs(g2);
            waveManager.drawAttacks(g2);
            drawNearbyDefensePrompt(g2);
        } else {
            // Trong xưởng chỉ vẽ người chơi và đạn trong xưởng trên nền xưởng
            stations.drawLabels(g2);
            bench.draw(g2);
            player.draw(g2);
            for (Projectile p : projectiles) {
                if (p.alive && p.inWorkshop) {
                    p.draw(g2);
                }
            }
        }

        // Vẽ giao diện HUD và lớp phủ túi đồ
        g2.setTransform(camera);
        hud.draw(g2);
        items.drawOverlay(g2);
        crafting.drawOverlay(g2);

        if (gameState == GameState.WORKSHOP) stations.drawShop(g2);
        if (debugMode) {
            drawDebug(g2);
        }

        if (gameState == GameState.PAUSED) {
            drawPauseScreen(g2);
        } else if (gameState == GameState.GAME_OVER) {
            drawGameOverScreen(g2);
        }

        g2.dispose();
    }

}
