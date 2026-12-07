package wave;

import entity.monster.MonsterType;

import java.util.List;

/**
 * Cấu hình dữ liệu cho từng đợt quái (Wave 1 -> Wave 10):
 * số lượng quái, nhịp độ xuất hiện giảm dần và danh sách loại quái được mở khóa theo wave.
 */
public class Wave {

    private final int waveNumber;
    private final int monsterCount;

    public Wave(int waveNumber) {
        this.waveNumber = waveNumber;
        this.monsterCount = Math.min(48, 8 + (waveNumber - 1) * 2);
    }

    public int getWaveNumber() {
        return waveNumber;
    }

    public int getMonsterCount() {
        return monsterCount;
    }

    /** Cứ mỗi 5 wave (Wave 5, Wave 10) xuất hiện Boss Cuối Kỳ. */
    public boolean hasBoss() {
        return waveNumber % 5 == 0;
    }

    /** Khoảng nghỉ giữa 2 lần spawn (frame), giảm dần ở các wave sau để tăng kịch tính. */
    public int getSpawnInterval() {
        return Math.max(40, 108 - (waveNumber - 1) * 4);
    }

    /** Danh sách các loại quái được phép xuất hiện trong wave hiện tại. */
    public List<MonsterType> getAvailableTypes() {
        return switch (waveNumber) {
            case 1 -> List.of(MonsterType.DEADLINE_GHOST, MonsterType.GIAI_TICH_1);
            case 2 -> List.of(MonsterType.DEADLINE_GHOST, MonsterType.GIAI_TICH_1, MonsterType.DAI_SO, MonsterType.GIAI_TICH_2);
            case 3 -> List.of(MonsterType.DEADLINE_GHOST, MonsterType.GIAI_TICH_2, MonsterType.DAI_SO, MonsterType.POINT_F);
            case 4 -> List.of(MonsterType.DEADLINE_GHOST, MonsterType.GIAI_TICH_2, MonsterType.GIAI_TICH_3, MonsterType.POINT_F, MonsterType.MIDTERM);
            case 5 -> List.of(MonsterType.DEADLINE_GHOST, MonsterType.GIAI_TICH_3, MonsterType.MIDTERM, MonsterType.POINT_F);
            default -> List.of(
                    MonsterType.DEADLINE_GHOST,
                    MonsterType.GIAI_TICH_2,
                    MonsterType.GIAI_TICH_3,
                    MonsterType.DAI_SO,
                    MonsterType.POINT_F,
                    MonsterType.MIDTERM,
                    MonsterType.BTL
            );
        };
    }

    /** Hệ số tăng máu theo wave: tăng nhẹ Đợt 4-5, +18%/đợt ở Đợt 6-20 và cộng dồn hàm mũ nhẹ từ Đợt 21+. */
    public double getHpScale() {
        if (waveNumber <= 3) {
            return 1.0;
        }
        if (waveNumber <= 5) {
            return 1.0 + (waveNumber - 3) * 0.075;
        }
        if (waveNumber <= 20) {
            return 1.15 + (waveNumber - 5) * 0.18;
        }
        return 3.85 * Math.pow(1.06, waveNumber - 20);
    }
}
