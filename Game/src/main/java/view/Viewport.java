package view;

/**
 * Hình học màn hình logic — module duy nhất biết kích thước sân chơi và cách quy đổi
 * giữa toạ độ pixel của {@code JPanel} và toạ độ logic của game.
 *
 * <p>Trước đây những con số này là field {@code public} của {@code GamePanel}, nên 25 file
 * phải đọc {@code Viewport.WIDTH} / {@code Viewport.TILE} và {@code MouseHandler} phải chép
 * lại đúng công thức scale/offset của {@code paintComponent}. Nay cả hai phía cùng hỏi
 * module này, nên chỉ còn một chỗ để sửa.
 *
 * <p>Đây là module thuần tính toán: không Swing, không trạng thái, test được không cần cửa sổ.
 */
public final class Viewport {

    /** Chiều rộng sân chơi theo toạ độ logic. */
    public static final int WIDTH = 1024;

    /** Chiều cao sân chơi theo toạ độ logic. */
    public static final int HEIGHT = 572;

    /** Cạnh một ô lưới đặt công trình (16 pixel gốc × 3 lần phóng). */
    public static final int TILE = 48;

    private Viewport() {
    }

    /**
     * Tỉ lệ phóng khi cửa sổ không đúng tỉ lệ 1024:572 — lấy cạnh nhỏ hơn để letterbox.
     */
    public static double scaleFor(int panelWidth, int panelHeight) {
        double scale = Math.min(Math.max(1, panelWidth) / (double) WIDTH,
                Math.max(1, panelHeight) / (double) HEIGHT);
        return scale > 0 ? scale : 1.0;
    }

    /** Phần bù ngang khi sân chơi được canh giữa cửa sổ. */
    public static double offsetX(int panelWidth, int panelHeight) {
        return (panelWidth - WIDTH * scaleFor(panelWidth, panelHeight)) / 2.0;
    }

    /** Phần bù dọc khi sân chơi được canh giữa cửa sổ. */
    public static double offsetY(int panelWidth, int panelHeight) {
        return (panelHeight - HEIGHT * scaleFor(panelWidth, panelHeight)) / 2.0;
    }

    /** Đổi toạ độ X của chuột trên panel sang toạ độ logic. */
    public static double toLogicalX(int panelX, int panelWidth, int panelHeight) {
        return Math.clamp((panelX - offsetX(panelWidth, panelHeight)) / scaleFor(panelWidth, panelHeight),
                0.0, WIDTH);
    }

    /** Đổi toạ độ Y của chuột trên panel sang toạ độ logic. */
    public static double toLogicalY(int panelY, int panelWidth, int panelHeight) {
        return Math.clamp((panelY - offsetY(panelWidth, panelHeight)) / scaleFor(panelWidth, panelHeight),
                0.0, HEIGHT);
    }

    /** Mép trái của ô lưới chứa toạ độ cho trước. */
    public static int snapToTile(int coordinate) {
        return Math.floorDiv(coordinate, TILE) * TILE;
    }
}