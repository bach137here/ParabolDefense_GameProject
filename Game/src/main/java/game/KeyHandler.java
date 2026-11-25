package game;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;

public class KeyHandler implements KeyListener {

    public boolean upPressed, downPressed, leftPressed, rightPressed;
    public boolean shootPressed;         // SPACE: giữ phím là bắn liên tục (true khi đang giữ)

    // Phím "nhấn 1 lần": GamePanel reset về false ở cuối mỗi frame
    public boolean debugDamagePressed;   // H: trừ 1 HP để thử
    public boolean debugTogglePressed;   // F1: bật/tắt debug
    public boolean pausePressed;         // ESC: pause / tiếp tục
    public boolean inventoryPressed;     // TAB: mở/đóng túi đồ một lần
    private boolean tabDown;

    public boolean navLeftPressed;  // A: di chuyển con trỏ sang trái trong menu
    public boolean navRightPressed; // D: di chuyển con trỏ sang phải trong menu
    public boolean navUpPressed;   // W: di chuyển con trỏ lên trên trong menu
    public boolean navDownPressed; // S: di chuyển con trỏ xuống dưới trong menu
    public boolean interactPressed;      // E hoặc ENTER: đặt công trình / tương tác

    @Override
    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();

        if (code == KeyEvent.VK_W) upPressed = true;
        if (code == KeyEvent.VK_A) leftPressed = true;
        if (code == KeyEvent.VK_S) downPressed = true;
        if (code == KeyEvent.VK_D) rightPressed = true;
        if (code == KeyEvent.VK_SPACE) shootPressed = true;
        if (code == KeyEvent.VK_H) debugDamagePressed = true;
        if (code == KeyEvent.VK_F1) debugTogglePressed = true;
        if (code == KeyEvent.VK_ESCAPE) pausePressed = true;
        if (code == KeyEvent.VK_TAB && !tabDown) {
            inventoryPressed = true;
            tabDown = true;
        }

        if (code == KeyEvent.VK_E || code == KeyEvent.VK_ENTER) interactPressed = true;
        if (code == KeyEvent.VK_W) navUpPressed = true;
        if (code == KeyEvent.VK_A) navLeftPressed = true;
        if (code == KeyEvent.VK_S) navDownPressed = true;
        if (code == KeyEvent.VK_D) navRightPressed = true;
    }

    @Override
    public void keyReleased(KeyEvent e) {
        int code = e.getKeyCode();

        if (code == KeyEvent.VK_W) upPressed = false;
        if (code == KeyEvent.VK_A) leftPressed = false;
        if (code == KeyEvent.VK_S) downPressed = false;
        if (code == KeyEvent.VK_D) rightPressed = false;
        if (code == KeyEvent.VK_SPACE) shootPressed = false;
        if (code == KeyEvent.VK_TAB) tabDown = false;
    }

    public void resetOneShotKeys() {
        debugDamagePressed = false;
        debugTogglePressed = false;
        pausePressed = false;
        inventoryPressed = false;   
        navLeftPressed = false;
        navRightPressed = false;
        navUpPressed = false;
        navDownPressed = false;
        interactPressed = false;
    }

    @Override
    public void keyTyped(KeyEvent e) {
    }
}
