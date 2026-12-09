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

/** Phát nhạc nền theo màn chơi và tiếp tục tại vị trí cũ sau khi tạm dừng. */
final class GameMusic {
    private enum Track {
        MENU("bgm_menu", -17), CALM("bgm_calm", -3), BATTLE("bgm_battle", -16),
        BOSS("bgm_boss", -16), ICE("bgm_ice", -3), CHRONOS("bgm_chronos", -6),
        CALCULUS("bgm_calculus", -6), TOUHOU("bgm_touhou", -6), SILENCE(null, -60);

        private final String resource;
        private final float gainDb;

        Track(String resource, float gainDb) {
            this.gainDb = gainDb;
            this.resource = resource;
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

    private boolean crowded;

    private Track battleTrack(List<Monster> monsters) {
        int alive = 0;
        for (Monster monster : monsters) {
            if (!monster.isAlive()) continue;
            if (monster instanceof IceBearBoss) return Track.ICE;
            if (monster instanceof CalculusBookBoss) return Track.CALCULUS;
            if (monster instanceof ChronosOverlordBoss) return Track.CHRONOS;
            if (monster instanceof TouhouBoss) return Track.TOUHOU;
            if (monster.getType() == MonsterType.BOSS) return Track.BOSS;
            alive++;
        }
        if (alive >= 6) crowded = true;
        if (alive <= 2) crowded = false;
        return crowded ? Track.BATTLE : Track.CALM;
    }

    void update(GameState state, List<Monster> monsters) {
        if (GraphicsEnvironment.isHeadless()) return;
        Track track = switch (state) {
            case TITLE, INTRO -> Track.MENU;
            case WORKSHOP -> Track.CALM;
            case PLAYING -> battleTrack(monsters);
            case PAUSED -> requested.track();
            case GAME_OVER -> Track.SILENCE;
        };
        Scene scene = new Scene(track, state == GameState.PAUSED);
        if (scene.equals(requested)) return;
        requested = scene;
        audio.execute(() -> {
            if (scene == requested) changeScene(scene);
        });
    }

    private void changeScene(Scene scene) {
        try {
            if (current != scene.track()) {
                if (clip != null && clip.isRunning()) fadeTo(-54f);
                closeClip();
                current = scene.track();
                if (current.resource != null) {
                    clip = SoundEffect.openClip(current.resource);
                    if (clip != null && clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                        gain.setValue(Math.clamp(-54f, gain.getMinimum(), gain.getMaximum()));
                    }
                }
            }
            if (clip == null || scene != requested) return;
            if (scene.paused()) {
                fadeTo(-54f);
                clip.stop();
            } else {
                clip.loop(Clip.LOOP_CONTINUOUSLY);
                fadeTo(current.gainDb);
            }
        } catch (Exception ignored) {
            closeClip();
        }
    }

    private void fadeTo(float target) throws InterruptedException {
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        float start = gain.getValue();
        float end = Math.clamp(target, gain.getMinimum(), gain.getMaximum());
        for (int step = 1; step <= 12; step++) {
            gain.setValue(start + (end - start) * step / 12);
            Thread.sleep(12);
        }
    }

    private void closeClip() {
        if (clip == null) return;
        clip.close();
        clip = null;
    }
}
