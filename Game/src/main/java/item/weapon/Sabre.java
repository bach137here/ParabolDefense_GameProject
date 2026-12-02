package item.weapon;

public final class Sabre extends Weapon {
    private static final int PRICE = 180;
    private static final int BASE_DAMAGE = 6;
    private static final int COOLDOWN_FRAMES = 15;
    private static final int REACH_PIXELS = 76;

    Sabre() {
        super("Kiếm", "sabre", PRICE, BASE_DAMAGE, COOLDOWN_FRAMES, REACH_PIXELS);
    }

    @Override
    public String featureAtLevel(int level) {
        return switch (level) {
            case 2 -> "Lướt xa hơn";
            case 3 -> "Tăng tốc độ lướt kiếm";
            case 4 -> "Hồi 1 HP khi lướt trúng ít nhất một quái";
            default -> "Lướt kiếm xuyên đội hình quái";
        };
    }
}
