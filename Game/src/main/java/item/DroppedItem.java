package item;


import view.Viewport;
import entity.Entity;
import game.GamePanel;
import item.weapon.Weapon;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/** Vật phẩm hoặc vũ khí nằm trên bản đồ chờ người chơi nhặt. */
public class DroppedItem extends Entity {
    public static final int LIFETIME_FRAMES = 900;
    private static final int BLINK_FRAMES = 180;
    private static final int PICKUP_PADDING = 16;
    private static final int DRAW_SIZE = 32;

    private final ItemType type;
    private final Weapon weapon;
    private final int weaponLevel;
    private final int weaponMastery;
    private final boolean expires;
    final boolean courtyard;
    private boolean waitingForDeparture;
    private int age;

    /** Tạo vật phẩm rơi trên sân (quái rơi / tháo dỡ tràn ô). */
    public DroppedItem(GamePanel gp, ItemType type, int x, int y) {
        this(gp, type, x, y, false, true);
    }

    /** Tạo vật phẩm rơi tại khu vực hiện tại (người chơi thả hoặc tràn thưởng cốt truyện). */
    DroppedItem(GamePanel gp, ItemType type, int x, int y, boolean playerDrop) {
        this(gp, type, x, y, playerDrop, !playerDrop || gp.isInCourtyard());
    }

    DroppedItem(GamePanel gp, ItemType type, int x, int y, boolean waitingForDeparture, boolean inCourtyard) {
        super(gp);
        if (type == null) {
            throw new IllegalArgumentException("Loại vật phẩm không được null");
        }
        this.type = type;
        this.weapon = null;
        this.weaponLevel = 0;
        this.weaponMastery = 0;
        // Chỉ nguyên liệu thô mới có thời gian biến mất; đồ chế tạo & vật phẩm thanh nhanh tồn tại vĩnh viễn
        this.expires = type.isMaterial();
        this.courtyard = inCourtyard;
        this.waitingForDeparture = waitingForDeparture;
        this.x = x;
        this.y = y;
        solidArea = new Rectangle(8, 8, 32, 32);
    }

    /** Tạo vũ khí rơi do người chơi ném ra (không bao giờ tự biến mất, giữ nguyên cấp và tiến độ). */
    DroppedItem(GamePanel gp, Weapon weapon, int weaponLevel, int weaponMastery, int x, int y) {
        super(gp);
        if (weapon == null) {
            throw new IllegalArgumentException("Vũ khí không được null");
        }
        this.type = null;
        this.weapon = weapon;
        this.weaponLevel = Math.max(1, weaponLevel);
        this.weaponMastery = Math.max(0, weaponMastery);
        this.expires = false;
        this.courtyard = gp.isInCourtyard();
        this.waitingForDeparture = true;
        this.x = x;
        this.y = y;
        solidArea = new Rectangle(8, 8, 32, 32);
    }

    /** Trả về loại vật phẩm (hoặc null nếu đây là vũ khí rơi). */
    public ItemType getType() {
        return type;
    }

    /** Trả về vũ khí rơi (hoặc null nếu đây là vật phẩm thường). */
    public Weapon getWeapon() {
        return weapon;
    }

    public int getWeaponLevel() {
        return weaponLevel;
    }

    public int getWeaponMastery() {
        return weaponMastery;
    }

    public boolean isWeapon() {
        return weapon != null;
    }

    public boolean isInCourtyard() {
        return courtyard;
    }

    public boolean expiresOverTime() {
        return expires;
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

    /** Tăng tuổi vật phẩm; chỉ nguyên liệu thô hết hạn sau 900 khung hình (15 giây). */
    @Override
    public void update() {
        age++;
        if (expires && age >= LIFETIME_FRAMES) {
            alive = false;
        }
    }

    /** Vẽ biểu tượng nhấp nhô (và nhấp nháy ở cuối thời gian tồn tại đối với nguyên liệu). */
    @Override
    public void draw(Graphics2D g2) {
        if (!alive || (expires && age >= LIFETIME_FRAMES - BLINK_FRAMES && age / 8 % 2 == 0)) {
            return;
        }
        int bob = (int) Math.round(2.0 * Math.sin(age * 0.12));
        int drawX = x + (Viewport.TILE - DRAW_SIZE) / 2;
        int drawY = y + (Viewport.TILE - DRAW_SIZE) / 2 + bob;
        String iconKey = weapon != null ? weapon.icon : type.iconName();
        g2.drawImage(gp.assets.getImage(iconKey), drawX, drawY,
                DRAW_SIZE, DRAW_SIZE, null);
        if (weapon != null && weaponLevel > 1) {
            Graphics2D badge = (Graphics2D) g2.create();
            ui.UIFont.enableTextAntialiasing(badge);
            String lvl = "C" + weaponLevel;
            int tx = drawX + DRAW_SIZE - ui.UIFont.stringWidth(badge, lvl, Font.BOLD, 10) - 1;
            int ty = drawY + DRAW_SIZE - 1;
            badge.setColor(new Color(16, 24, 28));
            ui.UIFont.draw(badge, lvl, tx + 1, ty + 1, Font.BOLD, 10);
            badge.setColor(new Color(249, 201, 118));
            ui.UIFont.draw(badge, lvl, tx, ty, Font.BOLD, 10);
            badge.dispose();
        }
    }
}
