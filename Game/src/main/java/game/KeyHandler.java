package game;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;

public class KeyHandler implements KeyListener {

    public item.ItemType buildType;
    private boolean sandbagHeld, turretHeld;
    public boolean upPressed, downPressed, leftPressed, rightPressed;
    public boolean shootPressed;
    public boolean debugDamagePressed;
    public boolean debugTogglePressed;
    public boolean pausePressed;
    public boolean inventoryPressed;
    private boolean tabDown;
    public boolean restartPressed;
    private boolean enterHeld;
    public boolean interactPressed;
    private boolean interactHeld;

    @Override
    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();
        if (code == KeyEvent.VK_1 && !sandbagHeld) { buildType = item.ItemType.SANDBAG; sandbagHeld = true; }
        if (code == KeyEvent.VK_2 && !turretHeld) { buildType = item.ItemType.AUTOTURRET; turretHeld = true; }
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
        if (code == KeyEvent.VK_ENTER && !enterHeld) {
            restartPressed = true;
            enterHeld = true;
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        int code = e.getKeyCode();
        if (code == KeyEvent.VK_1) sandbagHeld = false;
        if (code == KeyEvent.VK_2) turretHeld = false;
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
        buildType = null;
        debugDamagePressed = false;
        debugTogglePressed = false;
        pausePressed = false;
        inventoryPressed = false;
        restartPressed = false;
        interactPressed = false;
    }

    @Override
    public void keyTyped(KeyEvent e) {
    }
}
