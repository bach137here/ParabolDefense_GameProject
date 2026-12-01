package item.weapon;

public final class Hammer extends Weapon {
    private static final int PRICE = 540;
    private static final int BASE_DAMAGE = 12;
    private static final int COOLDOWN_FRAMES = 55;
    private static final int REACH_PIXELS = 94;

    Hammer() {
        super("Búa tạ", "hammer", PRICE, BASE_DAMAGE, COOLDOWN_FRAMES, REACH_PIXELS);
    }

    @Override
    public int windupFrames(int fps) { return Math.max(20, fps / 2); }
}
