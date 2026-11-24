package entity.monster;

/**
 * Cấu hình dữ liệu cho toàn bộ các loại quái (Composition thay cho việc lặp class).
 */
public enum MonsterType {
    DEADLINE_GHOST("ghost", 3, 3, 1, 5, 48),
    GIAI_TICH_1("giaitich1", 4, 2, 1, 6, 48),
    GIAI_TICH_2("giaitich2", 5, 2, 1, 8, 48),
    GIAI_TICH_3("giaitich3", 6, 2, 2, 10, 48),
    DAI_SO("daiso", 5, 2, 1, 8, 48),
    MIDTERM("midterm", 7, 2, 2, 12, 48),
    BTL("btl", 10, 1, 3, 15, 48),
    POINT_F("pointf", 8, 2, 2, 14, 48),
    BOSS("boss", 60, 1, 4, 50, 96);

    private final String spritePrefix;
    private final int maxHp;
    private final int speed;
    private final int attackPower;
    private final int coinReward;
    private final int drawSize;

    MonsterType(String spritePrefix, int maxHp, int speed, int attackPower, int coinReward, int drawSize) {
        this.spritePrefix = spritePrefix;
        this.maxHp = maxHp;
        this.speed = speed;
        this.attackPower = attackPower;
        this.coinReward = coinReward;
        this.drawSize = drawSize;
    }

    public String getSpritePrefix() {
        return spritePrefix;
    }

    public int getMaxHp() {
        return maxHp;
    }

    public int getSpeed() {
        return speed;
    }

    public int getAttackPower() {
        return attackPower;
    }

    public int getCoinReward() {
        return coinReward;
    }

    public int getDrawSize() {
        return drawSize;
    }
}
