package game;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;

/** Quản lý trạng thái bàn phím: giữ phím (WASD, SPACE) và phím nhấn 1 lần mỗi frame. */
public class KeyHandler implements KeyListener {

    public volatile boolean upPressed, downPressed, leftPressed, rightPressed;
    private volatile int verticalPriority = KeyEvent.VK_W;
    private volatile int horizontalPriority = KeyEvent.VK_D;
    public volatile boolean shootPressed; // SPACE: giữ phím là bắn liên tục (true khi đang giữ)

    // Phím "nhấn 1 lần": GamePanel reset về false ở cuối mỗi frame
    public boolean tutorialSkipPressed;  // G: bỏ qua hướng dẫn trực tiếp
    private boolean tutorialSkipHeld;
    public boolean anyKeyPressed;
    private boolean dropHeld;
    public boolean dropPressed;
    public boolean attackTapped;
    public boolean ultimatePressed;
    private boolean ultimateHeld;
    public int slotPressed = -1;
    public boolean restartPressed;
    public boolean escapePressed;
    public boolean optionsPressed;
    private boolean optionsHeld;
    private boolean escapeHeld;
    private boolean enterHeld;
    public boolean interactPressed;      // E hoặc ENTER: đặt công trình / tương tác
    private boolean interactHeld;
    public boolean inventoryPressed;
    private boolean inventoryHeld;

    public boolean navLeftPressed;
    public boolean navRightPressed;
    public boolean navUpPressed;
    public boolean navDownPressed;

    // Phím quản lý công trình phòng thủ khi đứng cạnh công trình
    public boolean dismantlePressed;     // X: hủy đặt công trình

    // Phím điều khiển lướt né & Chiến Giáp Mecha
    public boolean dodgePressed;         // SHIFT: lướt né khi đi bộ
    public boolean dashPressed;          // SHIFT: lướt nhanh Thruster Dash khi lái Mecha (có i-frame)
    private boolean shiftHeld;
    public boolean empBombPressed;       // F: kích hoạt xung EMP xóa đạn khi đang lái Mecha
    public boolean shieldPressed;        // V: kích hoạt Khiên Phản Đạn Aegis khi đang lái Mecha
    private boolean shieldHeld;
    public boolean missilePressed;       // R: phóng loạt Tên Lửa Tự Dẫn khi đang lái Mecha
    private boolean missileHeld;

    // Phím triệu hồi nhanh Chiến Giáp Mecha và Boss
    public boolean debugPressed;         // F1: bật/tắt chế độ Debug
    private boolean debugHeld;
    public boolean spawnWindowPressed;   // F2: bật/tắt cửa sổ spawn quái tùy chỉnh
    private boolean spawnWindowHeld;
    public boolean demoShowPressed;      // F3: bật/tắt chế độ Show Demo
    private boolean demoShowHeld;
    public boolean demoSpawnPausePressed; // P: dừng/tiếp tục spawn trong Show Demo
    private boolean demoSpawnPauseHeld;
    public boolean demoMechaPressed;     // F7: triệu hồi Chiến Giáp Mecha
    private boolean demoMechaHeld;
    public boolean demoTouhouPressed;    // F8: triệu hồi Boss màu tím (TouhouBoss)
    private boolean demoTouhouHeld;
    public boolean demoChronosPressed;   // F9: triệu hồi Boss màu vàng (ChronosOverlordBoss)
    private boolean demoChronosHeld;

    @Override
    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();
        if (code == KeyEvent.VK_F && !ultimateHeld) { ultimateHeld = true; ultimatePressed = true; empBombPressed = true; }
        if (code == KeyEvent.VK_F11) return;
        if (code == KeyEvent.VK_B && !inventoryHeld) {
            inventoryPressed = true;
            inventoryHeld = true;
        }
        boolean repeatedDir;
        synchronized (directions) {
            repeatedDir = isDirectionKey(code) && directions.get(code);
        }
        boolean repeatedInteract = code == KeyEvent.VK_E && interactHeld;
        if (!repeatedDir && !repeatedInteract) {
            anyKeyPressed = true;
        }
        if (code >= KeyEvent.VK_1 && code <= KeyEvent.VK_6) slotPressed = code - KeyEvent.VK_1;
        directionChanged(code, true);
        if (code == KeyEvent.VK_Q && !dropHeld) { dropPressed = true; dropHeld = true; }
        if (code == KeyEvent.VK_SPACE && !shootPressed) { shootPressed = true; attackTapped = true; }
        if (code == KeyEvent.VK_G && !tutorialSkipHeld) { tutorialSkipPressed = true; tutorialSkipHeld = true; }
        if (code == KeyEvent.VK_ESCAPE && !escapeHeld) { escapePressed = true; escapeHeld = true; }
        if (code == KeyEvent.VK_O && !optionsHeld) { optionsPressed = true; optionsHeld = true; }
        if (code == KeyEvent.VK_E && !interactHeld) {
            interactPressed = true;
            interactHeld = true;
        }

        if (code == KeyEvent.VK_R) {
            if (!missileHeld) {
                missilePressed = true;
                missileHeld = true;
            }
        }
        if (code == KeyEvent.VK_V && !shieldHeld) { shieldPressed = true; shieldHeld = true; }
        if (code == KeyEvent.VK_X) dismantlePressed = true;
        if (code == KeyEvent.VK_SHIFT && !shiftHeld) { shiftHeld = true; dodgePressed = true; dashPressed = true; }
        if (code == KeyEvent.VK_F1 && !debugHeld) { debugPressed = true; debugHeld = true; }
        if (code == KeyEvent.VK_F2 && !spawnWindowHeld) { spawnWindowPressed = true; spawnWindowHeld = true; }
        if (code == KeyEvent.VK_F3 && !demoShowHeld) { demoShowPressed = true; demoShowHeld = true; }
        if (code == KeyEvent.VK_P && !demoSpawnPauseHeld) {
            demoSpawnPausePressed = true;
            demoSpawnPauseHeld = true;
        }
        if (code == KeyEvent.VK_F7 && !demoMechaHeld) { demoMechaPressed = true; demoMechaHeld = true; }
        if (code == KeyEvent.VK_F8 && !demoTouhouHeld) { demoTouhouPressed = true; demoTouhouHeld = true; }
        if (code == KeyEvent.VK_F9 && !demoChronosHeld) { demoChronosPressed = true; demoChronosHeld = true; }
        if (code == KeyEvent.VK_ENTER && !enterHeld) {
            restartPressed = true;
            enterHeld = true;
        }
    }

    private final java.util.BitSet directions = new java.util.BitSet();

    private static boolean isDirectionKey(int code) {
        return code == KeyEvent.VK_W || code == KeyEvent.VK_UP
                || code == KeyEvent.VK_S || code == KeyEvent.VK_DOWN
                || code == KeyEvent.VK_A || code == KeyEvent.VK_LEFT
                || code == KeyEvent.VK_D || code == KeyEvent.VK_RIGHT;
    }

    private void directionChanged(int code, boolean pressed) {
        int direction = switch (code) {
            case KeyEvent.VK_W, KeyEvent.VK_UP -> KeyEvent.VK_W;
            case KeyEvent.VK_S, KeyEvent.VK_DOWN -> KeyEvent.VK_S;
            case KeyEvent.VK_A, KeyEvent.VK_LEFT -> KeyEvent.VK_A;
            case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> KeyEvent.VK_D;
            default -> 0;
        };
        synchronized (directions) {
            if (direction == 0 || directions.get(code) == pressed) return;
            directions.set(code, pressed);
            boolean horizontal = direction == KeyEvent.VK_A || direction == KeyEvent.VK_D;
            if (pressed && horizontal) horizontalPriority = direction;
            if (pressed && !horizontal) verticalPriority = direction;
            switch (direction) {
                case KeyEvent.VK_W -> {
                    navUpPressed |= pressed;
                    upPressed = directions.get(KeyEvent.VK_W) || directions.get(KeyEvent.VK_UP);
                }
                case KeyEvent.VK_S -> {
                    navDownPressed |= pressed;
                    downPressed = directions.get(KeyEvent.VK_S) || directions.get(KeyEvent.VK_DOWN);
                }
                case KeyEvent.VK_A -> {
                    navLeftPressed |= pressed;
                    leftPressed = directions.get(KeyEvent.VK_A) || directions.get(KeyEvent.VK_LEFT);
                }
                case KeyEvent.VK_D -> {
                    navRightPressed |= pressed;
                    rightPressed = directions.get(KeyEvent.VK_D) || directions.get(KeyEvent.VK_RIGHT);
                }
            }
        }
    }

    public void clearDirections() {
        synchronized (directions) {
            directions.clear();
            upPressed = downPressed = leftPressed = rightPressed = false;
        }
    }

    /** Nhả sạch toàn bộ phím giữ, cờ chống lặp và phím 1 nhịp khi mất focus hoặc đổi chế độ cửa sổ. */
    public void releaseAll() {
        clearDirections();
        shootPressed = false;
        tutorialSkipHeld = false;
        dropHeld = false;
        ultimateHeld = false;
        escapeHeld = false;
        enterHeld = false;
        interactHeld = false;
        inventoryHeld = false;
        optionsHeld = false;
        shiftHeld = false;
        shieldHeld = false;
        missileHeld = false;
        demoMechaHeld = false;
        demoTouhouHeld = false;
        demoChronosHeld = false;
        resetOneShotKeys();
    }

    public int movementX() {
        if (leftPressed && rightPressed) return horizontalPriority == KeyEvent.VK_A ? -1 : 1;
        return rightPressed ? 1 : leftPressed ? -1 : 0;
    }

    public int movementY() {
        if (upPressed && downPressed) return verticalPriority == KeyEvent.VK_W ? -1 : 1;
        return downPressed ? 1 : upPressed ? -1 : 0;
    }

    @Override
    public void keyReleased(KeyEvent e) {
        int code = e.getKeyCode();
        if (code == KeyEvent.VK_F) ultimateHeld = false;
        if (code == KeyEvent.VK_G) tutorialSkipHeld = false;
        directionChanged(code, false);
        if (code == KeyEvent.VK_Q) dropHeld = false;
        if (code == KeyEvent.VK_SPACE) shootPressed = false;
        if (code == KeyEvent.VK_B) inventoryHeld = false;
        if (code == KeyEvent.VK_E) interactHeld = false;
        if (code == KeyEvent.VK_ENTER) enterHeld = false;
        if (code == KeyEvent.VK_ESCAPE) escapeHeld = false;
        if (code == KeyEvent.VK_O) optionsHeld = false;
        if (code == KeyEvent.VK_SHIFT) shiftHeld = false;
        if (code == KeyEvent.VK_R) missileHeld = false;
        if (code == KeyEvent.VK_V) shieldHeld = false;
        if (code == KeyEvent.VK_F1) debugHeld = false;
        if (code == KeyEvent.VK_F2) spawnWindowHeld = false;
        if (code == KeyEvent.VK_F3) demoShowHeld = false;
        if (code == KeyEvent.VK_P) demoSpawnPauseHeld = false;
        if (code == KeyEvent.VK_F7) demoMechaHeld = false;
        if (code == KeyEvent.VK_F8) demoTouhouHeld = false;
        if (code == KeyEvent.VK_F9) demoChronosHeld = false;
    }

    public void resetOneShotKeys() {
        tutorialSkipPressed = false;
        inventoryPressed = false;
        anyKeyPressed = false;
        slotPressed = -1;
        attackTapped = false;
        ultimatePressed = false;
        dropPressed = false;
        navLeftPressed = false;
        navRightPressed = false;
        navUpPressed = false;
        navDownPressed = false;
        restartPressed = false;
        escapePressed = false;
        optionsPressed = false;
        interactPressed = false;
        dismantlePressed = false;
        dodgePressed = false;
        dashPressed = false;
        empBombPressed = false;
        shieldPressed = false;
        missilePressed = false;
        debugPressed = false;
        spawnWindowPressed = false;
        demoShowPressed = false;
        demoSpawnPausePressed = false;
        demoMechaPressed = false;
        demoTouhouPressed = false;
        demoChronosPressed = false;
    }

    @Override
    public void keyTyped(KeyEvent e) {
        /* unused */
    }
}
