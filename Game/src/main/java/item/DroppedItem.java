package item;

import entity.Entity;
import game.GamePanel;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/** Vật phẩm nằm trên bản đồ chờ người chơi nhặt. */
public class DroppedItem extends Entity {
    private static final int LIFETIME_FRAMES = 900;
    private static final int BLINK_FRAMES = 180;
    private static final int PICKUP_PADDING = 16;
    private static final int DRAW_SIZE = 32;

    private final ItemType type;
    private final boolean playerDrop;
    final boolean courtyard;
    private boolean waitingForDeparture;
    private int age;

    /** Tạo vật phẩm rơi tại tọa độ thế giới đã cho. */
    public DroppedItem(GamePanel gp, ItemType type, int x, int y) {
        this(gp, type, x, y, false);
    }

    DroppedItem(GamePanel gp, ItemType type, int x, int y, boolean playerDrop) {
        super(gp);
        this.playerDrop = playerDrop;
        courtyard = !playerDrop || gp.isInCourtyard();
        waitingForDeparture = playerDrop;
        if (type == null) {
            throw new IllegalArgumentException("Loại vật phẩm không được null");
        }
        this.type = type;
        this.x = x;
        this.y = y;
        solidArea = new Rectangle(8, 8, 32, 32);
    }

    /** Trả về loại vật phẩm. */
    public ItemType getType() {
        return type;
    }

    /** Trả về vùng nhặt trong tọa độ thế giới. */
    public Rectangle pickupArea() {
        Rectangle hitbox = new Rectangle(x + solidArea.x, y + solidArea.y,
                solidArea.width, solidArea.height);
        hitbox.grow(PICKUP_PADDING, PICKUP_PADDING);
        return hitbox;
    }

    boolean canPickUp(boolean touching) {
        if (!touching) waitingForDeparture = false;
        return touching && !waitingForDeparture;
    }

    /** Tăng tuổi vật phẩm và hết hạn sau 900 khung hình. */
    @Override
    public void update() {
        age++;
        if (!playerDrop && age >= LIFETIME_FRAMES) {
            alive = false;
        }
    }

    /** Vẽ biểu tượng nhấp nhô và nhấp nháy ở cuối thời gian tồn tại. */
    @Override
    public void draw(Graphics2D g2) {
        if (!alive || (!playerDrop && age >= LIFETIME_FRAMES - BLINK_FRAMES && age / 8 % 2 == 0)) {
            return;
        }
        int bob = (int) Math.round(2.0 * Math.sin(age * 0.12));
        int drawX = x + (gp.tileSize - DRAW_SIZE) / 2;
        int drawY = y + (gp.tileSize - DRAW_SIZE) / 2 + bob;
        g2.drawImage(gp.assets.getImage(type.iconName()), drawX, drawY,
                DRAW_SIZE, DRAW_SIZE, null);
    }
}
