package item.weapon;

public final class Sabre extends Weapon {
    private static final int PRICE = 180;
    private static final int BASE_DAMAGE = 6;
    private static final int COOLDOWN_FRAMES = 2;
    private static final int REACH_PIXELS = 76;

    Sabre() {
        super("Kiếm", "sabre", PRICE, BASE_DAMAGE, COOLDOWN_FRAMES, REACH_PIXELS);
    }

    @Override
    public int windupFrames(int fps) {
        return 2 * fps;
    }
}
