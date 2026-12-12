package world;

/**
 * Ví và điểm số của một lượt chơi: xu hiện có, tổng xu đã kiếm, số quái đã hạ.
 *
 * <p>Trước đây những con số này nằm trong {@code WaveManager} (cùng 8 method kinh tế), khiến gói
 * {@code item} phải gọi ngược sang lịch sinh quái chỉ để trừ tiền. Nay module này là nơi duy nhất
 * giữ số dư, không biết gì về quái, về bản đồ hay về Swing — nên test được bằng vài dòng.
 *
 * <p>Luật "phải chừa đủ tiền mua Kiếm" không nằm ở đây: nó phụ thuộc việc trên sân còn quái có khiên
 * hay không, nên người gọi truyền vào qua {@link #spendForShop(int, boolean, int)}.
 */
public final class Wallet {

    /** Số xu mỗi lượt chơi bắt đầu với. */
    public static final int STARTING_COINS = 1200;

    private int coins = STARTING_COINS;
    private int totalEarned;
    private int defeated;

    /** Số xu đang có. */
    public int coins() {
        return coins;
    }

    /** Tổng số xu đã kiếm được trong lượt này (không giảm khi tiêu). */
    public int totalEarned() {
        return totalEarned;
    }

    /** Số quái đã hạ trong lượt này. */
    public int defeated() {
        return defeated;
    }

    /** Cộng xu (thưởng cốt truyện, hoàn tiền...). Số âm bị bỏ qua. */
    public void add(int amount) {
        if (amount <= 0) return;
        coins += amount;
        totalEarned += amount;
    }

    /** Ghi nhận một quái bị hạ: cộng thưởng và tăng bộ đếm. */
    public void recordKill(int reward) {
        add(reward);
        defeated++;
    }

    /** Trừ tiền nếu đủ; trả về false và không đổi số dư khi thiếu. */
    public boolean spend(int cost) {
        if (cost < 0 || coins < cost) return false;
        coins -= cost;
        return true;
    }

    /** Cho biết có đủ tiền cho một món giá {@code price} hay không. */
    public boolean canAfford(int price) {
        return price >= 0 && coins >= price;
    }

    /**
     * Trừ tiền cho một giao dịch ở Xưởng.
     *
     * @param price           giá món đồ
     * @param mustKeepReserve true khi người chơi buộc phải chừa lại {@code reservePrice}
     *                        (ví dụ còn quái có khiên mà chưa có vũ khí cận chiến)
     * @param reservePrice    số xu tối thiểu phải giữ lại, chỉ dùng khi {@code mustKeepReserve}
     */
    public boolean spendForShop(int price, boolean mustKeepReserve, int reservePrice) {
        if (price < 0) return false;
        if (mustKeepReserve && coins - price < reservePrice) return false;
        return spend(price);
    }

    /** Nâng số dư lên tối thiểu {@code minimum} nếu đang thấp hơn (dùng cho hướng dẫn/màn thử). */
    public void ensureMinimum(int minimum) {
        if (minimum > coins) coins = minimum;
    }

    /** Đưa ví về trạng thái đầu lượt chơi. */
    public void reset() {
        coins = STARTING_COINS;
        totalEarned = 0;
        defeated = 0;
    }
}