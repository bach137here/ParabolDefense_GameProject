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
    public int windupFrames(int fps) { return Math.max(1, Math.round(fps * 0.4f)); }
    @Override
    public String featureAtLevel(int level) {
        return switch (level) {
            case 2 -> "Mở rộng vùng chấn động";
            case 3 -> "Chấn động làm chậm quái trong một giây";
            case 4 -> "Tăng lực đẩy và bán kính chấn động";
            default -> "Nhảy lên rồi giáng búa";
        };
    }
}
