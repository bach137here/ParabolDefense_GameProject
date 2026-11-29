package game;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;

/** Quản lý trạng thái bàn phím: giữ phím (WASD, SPACE) và phím nhấn 1 lần mỗi frame. */
public class KeyHandler implements KeyListener {

    public boolean upPressed, downPressed, leftPressed, rightPressed;
    public boolean shootPressed;         // SPACE: giữ phím là bắn liên tục (true khi đang giữ)

    // Phím "nhấn 1 lần": GamePanel reset về false ở cuối mỗi frame
    public boolean debugDamagePressed;   // H: trừ 1 HP để thử
    public boolean debugTogglePressed;   // F1: bật/tắt debug
    public boolean pausePressed;         // ESC: pause / hủy chế độ đặt công trình
    public boolean inventoryPressed;     // TAB: mở/đóng túi đồ một lần
    private boolean tabDown;
    private boolean discardHeld;
    public boolean discardPressed;
    public int slotPressed = -1;
    public boolean restartPressed;
    private boolean enterHeld;
    public boolean interactPressed;      // E hoặc ENTER: đặt công trình / tương tác
    private boolean interactHeld;

    public boolean navLeftPressed;
    public boolean navRightPressed;
    public boolean navUpPressed;
    public boolean navDownPressed;

    // Phím quản lý công trình phòng thủ khi đứng cạnh công trình
    public boolean repairPressed;        // R: sửa công trình (tốn Giấy nháp)
    public boolean upgradePressed;       // U: nâng cấp công trình (tốn Mảnh bê tông)
    public boolean dismantlePressed;     // X: tháo dỡ công trình
    public boolean cycleTargetPressed;   // T: đổi chế độ ưu tiên ngắm của tháp pháo

    @Override
    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();
        if (code >= KeyEvent.VK_1 && code <= KeyEvent.VK_3) slotPressed = code - KeyEvent.VK_1;
        if (code == KeyEvent.VK_Q && !discardHeld) { discardPressed = true; discardHeld = true; }
        if (code == KeyEvent.VK_W) upPressed = true;
        if (code == KeyEvent.VK_A) leftPressed = true;
        if (code == KeyEvent.VK_S) downPressed = true;
        if (code == KeyEvent.VK_D) rightPressed = true;
        if (code == KeyEvent.VK_SPACE) shootPressed = true;
        if (code == KeyEvent.VK_H) debugDamagePressed = true;
        if (code == KeyEvent.VK_F1) debugTogglePressed = true;
        if (code == KeyEvent.VK_ESCAPE) pausePressed = true;
        if (code == KeyEvent.VK_E && !interactHeld) {
            interactPressed = true;
            interactHeld = true;
        }
        if (code == KeyEvent.VK_TAB && !tabDown) {
            inventoryPressed = true;
            tabDown = true;
        }
        if (code == KeyEvent.VK_UP) navUpPressed = true;
        if (code == KeyEvent.VK_LEFT) navLeftPressed = true;
        if (code == KeyEvent.VK_DOWN) navDownPressed = true;
        if (code == KeyEvent.VK_RIGHT) navRightPressed = true;

        if (code == KeyEvent.VK_R) repairPressed = true;
        if (code == KeyEvent.VK_U) upgradePressed = true;
        if (code == KeyEvent.VK_X) dismantlePressed = true;
        if (code == KeyEvent.VK_T) cycleTargetPressed = true;
        if (code == KeyEvent.VK_ENTER && !enterHeld) {
            restartPressed = true;
            interactPressed = true;
            enterHeld = true;
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        int code = e.getKeyCode();
        if (code == KeyEvent.VK_Q) discardHeld = false;
        if (code == KeyEvent.VK_W) upPressed = false;
        if (code == KeyEvent.VK_A) leftPressed = false;
        if (code == KeyEvent.VK_S) downPressed = false;
        if (code == KeyEvent.VK_D) rightPressed = false;
        if (code == KeyEvent.VK_SPACE) shootPressed = false;
        if (code == KeyEvent.VK_E) interactHeld = false;
        if (code == KeyEvent.VK_TAB) tabDown = false;
        if (code == KeyEvent.VK_ENTER) enterHeld = false;
    }

    public void resetOneShotKeys() {
        debugDamagePressed = false;
        debugTogglePressed = false;
        pausePressed = false;
        inventoryPressed = false;
        discardPressed = false;
        slotPressed = -1;
        navLeftPressed = false;
        navRightPressed = false;
        navUpPressed = false;
        navDownPressed = false;
        restartPressed = false;
        interactPressed = false;
        repairPressed = false;
        upgradePressed = false;
        dismantlePressed = false;
        cycleTargetPressed = false;
    }

    @Override
    public void keyTyped(KeyEvent e) {
    }
}
