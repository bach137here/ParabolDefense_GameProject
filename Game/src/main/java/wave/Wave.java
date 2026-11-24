package wave;

public class Wave {

    private final int waveNumber;
    private final int monsterCount;

    public Wave(int waveNumber) {
        this.waveNumber = waveNumber;
        monsterCount = 5 + waveNumber * 3;
    }

    public int getWaveNumber() {
        return waveNumber;
    }

    public int getMonsterCount() {
        return monsterCount;
    }

    public boolean hasBoss() {
        return waveNumber % 5 == 0;
    }
}