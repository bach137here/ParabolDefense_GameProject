package game;

import entity.monster.CalculusBookBoss;
import entity.monster.ChronosOverlordBoss;
import entity.monster.IceBearBoss;
import entity.monster.Monster;
import entity.monster.MonsterType;
import entity.monster.TouhouBoss;
import java.awt.GraphicsEnvironment;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;

/** Phát nhạc nền thích ứng theo màn chơi/boss và giữ nguyên thanh chỉnh âm lượng. */
final class GameMusic {
    private static final float FADE_FLOOR_DB = -54f;

    enum Track {
        MENU("bgm_menu", -17f),
        CALM("bgm_calm", -3f),
        BATTLE("bgm_battle", -16f),
        BOSS("bgm_boss", -16f),
        ICE("bgm_ice", -3f),
        CHRONOS("bgm_chronos", -6f),
        CALCULUS("bgm_calculus", -6f),
        TOUHOU("bgm_touhou", -6f),
        SILENCE(null, -60f);

        final String resource;
        final float gainDb;

        Track(String resource, float gainDb) {
            this.resource = resource;
            this.gainDb = gainDb;
        }
    }

    private record Scene(Track track, boolean paused) {}

    private final ExecutorService audio = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "game-music");
        thread.setDaemon(true);
        return thread;
    });
    private volatile Scene requested = new Scene(Track.SILENCE, false);
    private Track current = Track.SILENCE;
    private Clip clip;
    private volatile float volume = SoundEffect.getVolume();
    private volatile float scheduledVolume = volume;
    private boolean crowded;

    Track selectTrack(GameState state, List<Monster> monsters) {
        return switch (state) {
            case TITLE, INTRO -> {
                crowded = false;
                yield Track.MENU;
            }
            case WORKSHOP -> Track.CALM;
            case PLAYING -> battleTrack(monsters);
            case PAUSED -> requested.track();
            case GAME_OVER -> {
                crowded = false;
                yield Track.SILENCE;
            }
        };
    }

    private Track battleTrack(List<Monster> monsters) {
        int alive = 0;
        boolean genericBoss = false;
        for (Monster monster : monsters) {
            if (!monster.isAlive()) continue;
            if (monster instanceof ChronosOverlordBoss) return Track.CHRONOS;
            if (monster instanceof TouhouBoss) return Track.TOUHOU;
            if (monster instanceof CalculusBookBoss) return Track.CALCULUS;
            if (monster instanceof IceBearBoss) return Track.ICE;
            if (monster.getType() == MonsterType.BOSS) {
                genericBoss = true;
            } else {
                alive++;
            }
        }
        if (genericBoss) return Track.BOSS;
        if (alive >= 6) crowded = true;
        if (alive <= 2) crowded = false;
        return crowded ? Track.BATTLE : Track.CALM;
    }

    void update(GameState state, List<Monster> monsters) {
        if (GraphicsEnvironment.isHeadless()) return;
        Track track = selectTrack(state, monsters);
        Scene scene = new Scene(track, state == GameState.PAUSED);
        if (scene.equals(requested)) return;
        requested = scene;
        audio.execute(() -> {
            if (scene == requested) changeScene(scene);
        });
    }

    void setVolume(float value) {
        float clamped = Math.clamp(value, 0f, 1f);
        volume = clamped;
        if (clamped > 0f && clamped < 1f && Math.abs(clamped - scheduledVolume) < 0.01f) return;
        scheduledVolume = clamped;
        audio.execute(this::applyVolume);
    }

    static float computeGainDb(Track track, float vol, float minDb, float maxDb) {
        if (track.resource == null || vol <= 0f) return minDb;
        float db = track.gainDb + (float) (20.0 * Math.log10(vol));
        return Math.clamp(db, minDb, maxDb);
    }

    private float targetGainDb(FloatControl gain, Track track) {
        return computeGainDb(track, volume, gain.getMinimum(), gain.getMaximum());
    }

    private void applyVolume() {
        if (clip == null || !clip.isOpen() || requested.paused()) return;
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        gain.setValue(targetGainDb(gain, current));
    }

    private void changeScene(Scene scene) {
        try {
            if (current != scene.track()) {
                fadeOut(scene);
                if (scene != requested) return;
                closeClip();
                Track targetTrack = scene.track();
                if (targetTrack.resource != null) {
                    clip = SoundEffect.openClip(targetTrack.resource);
                    setMutedFloor();
                }
                current = targetTrack;
            }
            if (clip == null || scene != requested) return;
            if (scene.paused()) {
                fadeOut(scene);
                if (scene != requested) return;
                clip.stop();
            } else {
                if (!clip.isRunning()) {
                    setMutedFloor();
                    clip.loop(Clip.LOOP_CONTINUOUSLY);
                }
                fadeIn(scene);
            }
        } catch (Exception ignored) {
            closeClip();
        }
    }

    private void setMutedFloor() {
        if (clip == null || !clip.isOpen() || !clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        float floor = volume <= 0f
                ? gain.getMinimum()
                : Math.clamp(FADE_FLOOR_DB, gain.getMinimum(), gain.getMaximum());
        gain.setValue(floor);
    }

    private void fadeOut(Scene scene) throws InterruptedException {
        if (clip == null || !clip.isOpen() || !clip.isRunning()) return;
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        float floor = Math.clamp(FADE_FLOOR_DB, gain.getMinimum(), gain.getMaximum());
        float start = gain.getValue();
        if (start <= floor + 0.5f) return;
        for (int step = 1; step <= 12 && scene == requested; step++) {
            gain.setValue(start + (floor - start) * step / 12f);
            Thread.sleep(12);
        }
    }

    private void fadeIn(Scene scene) throws InterruptedException {
        if (clip == null || !clip.isOpen()) return;
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        if (volume <= 0f) {
            gain.setValue(gain.getMinimum());
            return;
        }
        float start = gain.getValue();
        for (int step = 1; step <= 12 && scene == requested; step++) {
            float target = targetGainDb(gain, current);
            gain.setValue(start + (target - start) * step / 12f);
            Thread.sleep(12);
        }
        if (scene == requested) {
            gain.setValue(targetGainDb(gain, current));
        }
    }

    private void closeClip() {
        if (clip == null) return;
        clip.close();
        clip = null;
    }
}
