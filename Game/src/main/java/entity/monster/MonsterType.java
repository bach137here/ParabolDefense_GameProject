package entity.monster;

/**
 * Cấu hình dữ liệu cho toàn bộ 9 loại quái (Composition thay cho việc lặp class).
 *
 * <p>Mỗi loại quái gắn với một {@link Role} chiến thuật để phân tầng rõ ràng:
 * <ul>
 *     <li>{@code RUNNER}: chạy nhanh, máu ít, áp sát theo đàn ({@link #DEADLINE_GHOST}).</li>
 *     <li>{@code STANDARD}: quái môn học cân bằng ({@link #GIAI_TICH_1}, {@link #GIAI_TICH_2}, {@link #GIAI_TICH_3}, {@link #DAI_SO}).</li>
 *     <li>{@code SIEGE}: máu dày, gây sát thương nhân hệ số lên công trình phòng thủ ({@link #MIDTERM}, {@link #BTL}).</li>
 *     <li>{@code RANGED}: giữ khoảng cách bắn đạn về phía công trình/cổng ({@link #POINT_F}).</li>
 *     <li>{@code BOSS}: kích thước 96x96, nhiều phase, bắn đạn vòng ({@link #BOSS}).</li>
 * </ul>
 */
public enum MonsterType {
    DEADLINE_GHOST("ghost", Role.RUNNER, 3, 3, 1, 45, 1.0, 50, 48),
    GIAI_TICH_1("giaitich1", Role.STANDARD, 4, 2, 1, 60, 1.0, 60, 48),
    GIAI_TICH_2("giaitich2", Role.STANDARD, 6, 2, 1, 60, 1.0, 80, 48),
    GIAI_TICH_3("giaitich3", Role.STANDARD, 8, 2, 2, 55, 1.0, 100, 48),
    DAI_SO("daiso", Role.STANDARD, 6, 2, 1, 60, 1.0, 80, 48),
    MIDTERM("midterm", Role.SIEGE, 12, 2, 2, 55, 1.5, 120, 48),
    BTL("btl", Role.SIEGE, 20, 1, 3, 70, 2.0, 160, 48),
    POINT_F("pointf", Role.RANGED, 9, 2, 2, 90, 1.0, 140, 48),
    BOSS("boss", Role.BOSS, 60, 1, 4, 75, 1.5, 500, 96);

    /** Bảng rơi ứng với vai trò: nhóm công thành rơi bảng nặng hơn. */
    public item.LootTable lootTable() {
        return getRole() == Role.SIEGE ? item.LootTable.POINT_F : item.LootTable.GHOST;
    }

    /** Vai trò chiến thuật của quái trong đợt tấn công. */
    public enum Role {
        RUNNER, STANDARD, RANGED, SIEGE, BOSS
    }

    private final String spritePrefix;
    private final Role role;
    private final int maxHp;
    private final int speed;
    private final int attackPower;
    private final int attackInterval;
    private final double defenseDamageMultiplier;
    private final int coinReward;
    private final int drawSize;

    MonsterType(
            String spritePrefix,
            Role role,
            int maxHp,
            int speed,
            int attackPower,
            int attackInterval,
            double defenseDamageMultiplier,
            int coinReward,
            int drawSize
    ) {
        this.spritePrefix = spritePrefix;
        this.role = role;
        this.maxHp = maxHp;
        this.speed = speed;
        this.attackPower = attackPower;
        this.attackInterval = attackInterval;
        this.defenseDamageMultiplier = defenseDamageMultiplier;
        this.coinReward = coinReward;
        this.drawSize = drawSize;
    }

    public String getSpritePrefix() {
        return spritePrefix;
    }

    public Role getRole() {
        return role;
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

    public int getAttackInterval() {
        return attackInterval;
    }

    public double getDefenseDamageMultiplier() {
        return defenseDamageMultiplier;
    }

    public int getCoinReward() {
        return coinReward;
    }

    public int getDrawSize() {
        return drawSize;
    }
}
