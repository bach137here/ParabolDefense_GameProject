package item.weapon;

public final class Pistol extends Weapon {
    private static final int PRICE = 0;
    private static final int BASE_DAMAGE = 2;
    private static final int COOLDOWN_FRAMES = 15;
    private static final int REACH_PIXELS = 0;

    Pistol() {
        super("Súng ngắn", "sidearm", PRICE, BASE_DAMAGE, COOLDOWN_FRAMES, REACH_PIXELS);
    }
}
