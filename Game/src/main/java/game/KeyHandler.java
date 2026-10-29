package game;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;

public class KeyHandler implements KeyListener{

    public boolean upPressed, downPressed, leftPressed, rightPressed;

    // ===== BAI 1: phim "NHAN 1 LAN" (one-shot) =====
    // Phim di chuyen thi giu van la true, nhung phim hanh dong (danh, doi vu khi, test)
    // chi can biet "vua bam trong frame nay". Vi vay GamePanel phai reset no ve false
    // o cuoi moi frame, neu khong giu phim se kich hoat lien tuc (HP tut lien tuc!).
    public boolean debugDamagePressed;   // ban phim H: tru 1 HP de test (Bai 1)

    // ===== BAI 2: phim bat/tat che do debug (F1) =====
    public boolean debugTogglePressed;

    // Bai 6 se them tiep: attackPressed (SPACE), switchWeaponPressed (Q)

    @Override
    public void keyPressed(KeyEvent e) {
     
        int code = e.getKeyCode();
        
        //VK: Virtual Key
        if (code == KeyEvent.VK_W){
            upPressed = true;
        }
        if (code == KeyEvent.VK_A){
            leftPressed = true;
        }
        if (code == KeyEvent.VK_S){
            downPressed = true;
        }
        if (code == KeyEvent.VK_D){
            rightPressed = true;
        }
        if (code == KeyEvent.VK_H){
            debugDamagePressed = true;
        }
        // BAI 2: F1 bat/tat che do debug (de quay video demo khong bi hitbox do che mat nhan vat)
        if (code == KeyEvent.VK_F1){
            debugTogglePressed = true;
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        
        int code = e.getKeyCode();
        
        //VK: Virtual Key
        if (code == KeyEvent.VK_W){
            upPressed = false;
        }
        if (code == KeyEvent.VK_A){
            leftPressed = false;
        }
        if (code == KeyEvent.VK_S){
            downPressed = false;
        }
        if (code == KeyEvent.VK_D){
            rightPressed = false;
        }
    }

    // Goi ham nay o CUOI moi frame trong GamePanel.update():
    // tra tat ca phim one-shot ve false de lan sau bam moi tinh tiep
    public void resetOneShotKeys(){
        debugDamagePressed = false;
        debugTogglePressed = false;   // BAI 2
    }

    @Override
    public void keyTyped(KeyEvent e) {

        
    }
    
}
