package game;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;

/** Quản lý trạng thái bàn phím: giữ phím (WASD, SPACE) và phím nhấn 1 lần mỗi frame. */
public class KeyHandler implements KeyListener {

    public volatile boolean upPressed, downPressed, leftPressed, rightPressed;
    private volatile int verticalPriority = KeyEvent.VK_W;
    private volatile int horizontalPriority = KeyEvent.VK_D;
    public boolean shootPressed;         // SPACE: giữ phím là bắn liên tục (true khi đang giữ)

    // Phím "nhấn 1 lần": GamePanel reset về false ở cuối mỗi frame
    public boolean debugDamagePressed;   // H: trừ 1 HP để thử
    public boolean debugTogglePressed;   // F1: bật/tắt debug
    public boolean anyKeyPressed;
    public boolean machineDeployPressed;
    private boolean machineDeployHeld;
    private boolean dropHeld;
    public boolean dropPressed;
    public boolean attackTapped;
    public boolean ultimatePressed;
    private boolean ultimateHeld;
    public int slotPressed = -1;
    public boolean restartPressed;
    public boolean escapePressed;
    private boolean escapeHeld;
    private boolean enterHeld;
    public boolean interactPressed;      // E hoặc ENTER: đặt công trình / tương tác
    private boolean interactHeld;

    public boolean navLeftPressed;
    public boolean navRightPressed;
    public boolean navUpPressed;
    public boolean navDownPressed;
    public boolean arrowUpPressed;
    public boolean arrowDownPressed;

    // Phím quản lý công trình phòng thủ khi đứng cạnh công trình
    public boolean repairPressed;        // R: sửa công trình (tốn Giấy nháp)
    public boolean upgradePressed;       // U: nâng cấp công trình (tốn Mảnh bê tông)
    public boolean dismantlePressed;     // X: tháo dỡ công trình
    public boolean cycleTargetPressed;   // T: đổi chế độ ưu tiên ngắm của tháp pháo

    // Phím điều khiển Chiến Giáp Mecha
    public boolean focusPressed;         // SHIFT: giữ để bật Focus Mode né đạn Touhou
    public boolean dashPressed;          // C: lướt nhanh Thruster Dash (có i-frame)
    private boolean dashHeld;
    public boolean cannonPressed;        // F: bắn Pháo Năng Lượng (hoặc chuột phải)
    private boolean cannonHeld;
    public boolean empBombPressed;       // Q: kích hoạt xung EMP xóa đạn khi đang lái Mecha
    public boolean shieldPressed;        // V: kích hoạt Khiên Phản Đạn Aegis khi đang lái Mecha
    private boolean shieldHeld;
    public boolean missilePressed;       // R: phóng loạt Tên Lửa Tự Dẫn khi đang lái Mecha
    private boolean missileHeld;

    // Phím tắt triệu hồi nhanh để kiểm thử / demo trực tiếp
    public boolean demoMechaPressed;     // F6: nhận 1 Chiến Giáp Mecha vào túi đồ
    private boolean demoMechaHeld;
    public boolean demoTouhouPressed;    // F7: triệu hồi Boss Touhou (4 Phase)
    private boolean demoTouhouHeld;
    public boolean demoChronosPressed;   // F8: triệu hồi Siêu Boss Chúa Tể 23:59
    private boolean demoChronosHeld;

    @Override
    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();
        if (code == KeyEvent.VK_F && !ultimateHeld) { ultimateHeld = true; ultimatePressed = true; }
        if (code == KeyEvent.VK_F11) return;
        anyKeyPressed = true;
        if (code >= KeyEvent.VK_1 && code <= KeyEvent.VK_6) slotPressed = code - KeyEvent.VK_1;
        if (code == KeyEvent.VK_W && !upPressed) { verticalPriority = code; upPressed = true; navUpPressed = true; }
        if (code == KeyEvent.VK_A && !leftPressed) { horizontalPriority = code; leftPressed = true; navLeftPressed = true; }
        if (code == KeyEvent.VK_S && !downPressed) { verticalPriority = code; downPressed = true; navDownPressed = true; }
        if (code == KeyEvent.VK_D && !rightPressed) { horizontalPriority = code; rightPressed = true; navRightPressed = true; }
        if (code == KeyEvent.VK_UP) { navUpPressed = true; arrowUpPressed = true; }
        if (code == KeyEvent.VK_DOWN) { navDownPressed = true; arrowDownPressed = true; }
        if (code == KeyEvent.VK_LEFT) navLeftPressed = true;
        if (code == KeyEvent.VK_RIGHT) navRightPressed = true;
        if (code == KeyEvent.VK_Q && !dropHeld) { dropPressed = true; empBombPressed = true; dropHeld = true; }
        if (code == KeyEvent.VK_SPACE && !shootPressed) { shootPressed = true; attackTapped = true; }
        if (code == KeyEvent.VK_H) debugDamagePressed = true;
        if (code == KeyEvent.VK_F1) debugTogglePressed = true;
        if (code == KeyEvent.VK_ESCAPE && !escapeHeld) { escapePressed = true; escapeHeld = true; }
        if (code == KeyEvent.VK_G && !machineDeployHeld) { machineDeployPressed = true; machineDeployHeld = true; }
        if (code == KeyEvent.VK_E && !interactHeld) {
            interactPressed = true;
            interactHeld = true;
        }

        if (code == KeyEvent.VK_R) {
            repairPressed = true;
            if (!missileHeld) {
                missilePressed = true;
                missileHeld = true;
            }
        }
        if (code == KeyEvent.VK_V && !shieldHeld) { shieldPressed = true; shieldHeld = true; }
        if (code == KeyEvent.VK_U) upgradePressed = true;
        if (code == KeyEvent.VK_X) dismantlePressed = true;
        if (code == KeyEvent.VK_T) cycleTargetPressed = true;
        if (code == KeyEvent.VK_SHIFT) focusPressed = true;
        if (code == KeyEvent.VK_C && !dashHeld) { dashPressed = true; dashHeld = true; }
        if (code == KeyEvent.VK_F && !cannonHeld) { cannonPressed = true; cannonHeld = true; }
        if (code == KeyEvent.VK_F6 && !demoMechaHeld) { demoMechaPressed = true; demoMechaHeld = true; }
        if (code == KeyEvent.VK_F7 && !demoTouhouHeld) { demoTouhouPressed = true; demoTouhouHeld = true; }
        if (code == KeyEvent.VK_F8 && !demoChronosHeld) { demoChronosPressed = true; demoChronosHeld = true; }
        if (code == KeyEvent.VK_ENTER && !enterHeld) {
            restartPressed = true;
            enterHeld = true;
        }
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
        if (code == KeyEvent.VK_W) upPressed = false;
        if (code == KeyEvent.VK_A) leftPressed = false;
        if (code == KeyEvent.VK_S) downPressed = false;
        if (code == KeyEvent.VK_D) rightPressed = false;
        if (code == KeyEvent.VK_Q) dropHeld = false;
        if (code == KeyEvent.VK_G) machineDeployHeld = false;
        if (code == KeyEvent.VK_SPACE) shootPressed = false;
        if (code == KeyEvent.VK_E) interactHeld = false;
        if (code == KeyEvent.VK_ENTER) enterHeld = false;
        if (code == KeyEvent.VK_ESCAPE) escapeHeld = false;
        if (code == KeyEvent.VK_SHIFT) focusPressed = false;
        if (code == KeyEvent.VK_C) dashHeld = false;
        if (code == KeyEvent.VK_R) missileHeld = false;
        if (code == KeyEvent.VK_V) shieldHeld = false;
        if (code == KeyEvent.VK_F) cannonHeld = false;
        if (code == KeyEvent.VK_F6) demoMechaHeld = false;
        if (code == KeyEvent.VK_F7) demoTouhouHeld = false;
        if (code == KeyEvent.VK_F8) demoChronosHeld = false;
    }

    public void resetOneShotKeys() {
        debugDamagePressed = false;
        debugTogglePressed = false;
        anyKeyPressed = false;
        machineDeployPressed = false;
        slotPressed = -1;
        attackTapped = false;
        ultimatePressed = false;
        dropPressed = false;
        navLeftPressed = false;
        navRightPressed = false;
        navUpPressed = false;
        navDownPressed = false;
        arrowUpPressed = false;
        arrowDownPressed = false;
        restartPressed = false;
        escapePressed = false;
        interactPressed = false;
        repairPressed = false;
        upgradePressed = false;
        dismantlePressed = false;
        cycleTargetPressed = false;
        dashPressed = false;
        cannonPressed = false;
        empBombPressed = false;
        shieldPressed = false;
        missilePressed = false;
        demoMechaPressed = false;
        demoTouhouPressed = false;
        demoChronosPressed = false;
    }

    @Override
    public void keyTyped(KeyEvent e) {
    }
}
