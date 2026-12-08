package game;

import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import javax.swing.SwingUtilities;

/**
 * Bộ lắng nghe chuột quy đổi tọa độ JPanel (kể cả khi cửa sổ resize / full-screen letterbox)
 * sang tọa độ logic của game ({@code 1024 x 572}) để ngắm bắn 360° cho {@code BattleMecha}.
 *
 * <p><b>Hướng dẫn tích hợp (bạn tự nối vào GamePanel):</b>
 * <ol>
 *     <li>Khai báo {@code public MouseHandler mouseH = new MouseHandler(this);} trong {@link GamePanel}.</li>
 *     <li>Trong constructor {@code GamePanel()}, đăng ký:
 *         {@code this.addMouseListener(mouseH);} và {@code this.addMouseMotionListener(mouseH);}.</li>
 *     <li>Cuối hàm {@code GamePanel.update()}, gọi {@code mouseH.resetOneShotClicks();} ngay cạnh {@code keyH.resetOneShotKeys();}.</li>
 * </ol>
 */
public class MouseHandler implements MouseListener, MouseMotionListener {

    private final GamePanel gp;

    /** Tọa độ chuột trong không gian logic của bản đồ (0..1024, 0..572). */
    public double mouseX = GameMap.WIDTH / 2.0;
    public double mouseY = GameMap.HEIGHT / 2.0;

    /** Trạng thái giữ chuột trái (bắn chính) và chuột phải (pháo năng lượng). */
    public boolean leftPressed;
    public boolean rightPressed;

    /** Cờ nhấn 1 lần mỗi frame (reset bằng {@link #resetOneShotClicks()}). */
    public boolean leftClicked;
    public boolean rightClicked;

    public MouseHandler(GamePanel gp) {
        this.gp = gp;
    }

    /**
     * Quy đổi tọa độ pixel trên JPanel sang tọa độ logic {@code 1024 x 572}
     * khớp đúng với phép {@code scale} và {@code offsetX/offsetY} trong {@code GamePanel.paintComponent}.
     */
    private void updateLogicalPosition(MouseEvent e) {
        int panelW = Math.max(1, gp.getWidth());
        int panelH = Math.max(1, gp.getHeight());
        double scale = Math.min(panelW / (double) gp.screenWidth, panelH / (double) gp.screenHeight);
        if (scale <= 0) {
            scale = 1.0;
        }
        double offsetX = (panelW - gp.screenWidth * scale) / 2.0;
        double offsetY = (panelH - gp.screenHeight * scale) / 2.0;

        mouseX = Math.clamp((e.getX() - offsetX) / scale, 0.0, gp.screenWidth);
        mouseY = Math.clamp((e.getY() - offsetY) / scale, 0.0, gp.screenHeight);
    }

    @Override
    public void mousePressed(MouseEvent e) {
        updateLogicalPosition(e);
        if (SwingUtilities.isLeftMouseButton(e)) {
            if (!leftPressed) {
                leftClicked = true;
            }
            leftPressed = true;
        } else if (SwingUtilities.isRightMouseButton(e)) {
            if (!rightPressed) {
                rightClicked = true;
            }
            rightPressed = true;
        }
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        updateLogicalPosition(e);
        if (SwingUtilities.isLeftMouseButton(e)) {
            leftPressed = false;
        } else if (SwingUtilities.isRightMouseButton(e)) {
            rightPressed = false;
        }
    }

    @Override
    public void mouseMoved(MouseEvent e) {
        updateLogicalPosition(e);
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        updateLogicalPosition(e);
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        /* unused */
    }

    @Override
    public void mouseEntered(MouseEvent e) {
        updateLogicalPosition(e);
    }

    @Override
    public void mouseExited(MouseEvent e) {
        /* unused */
    }

    /** Reset các cờ nhấn 1 lần và trạng thái giữ nếu cửa sổ mất focus hoặc khi pause. */
    public void resetOneShotClicks() {
        leftClicked = false;
        rightClicked = false;
    }

    /** Xóa toàn bộ trạng thái chuột khi Pause hoặc Restart. */
    public void clearAll() {
        leftPressed = false;
        rightPressed = false;
        resetOneShotClicks();
    }
}
