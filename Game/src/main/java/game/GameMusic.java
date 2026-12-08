package game;

import java.awt.GraphicsEnvironment;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;

/** Phát nhạc nền theo màn chơi và tiếp tục tại vị trí cũ sau khi tạm dừng. */
final class GameMusic {
    private enum Track {
        MENU("bgm_menu"), BATTLE("bgm_battle"), BOSS("bgm_boss"), SILENCE(null);

        private final String resource;

        Track(String resource) {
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
    private volatile float volume = SoundEffect.getVolume();
    private volatile float scheduledVolume = volume;

    void update(GameState state, boolean bossActive) {
        if (GraphicsEnvironment.isHeadless()) return;
        Track track = switch (state) {
            case TITLE, INTRO -> Track.MENU;
            case PLAYING, WORKSHOP -> bossActive ? Track.BOSS : Track.BATTLE;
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

    void setVolume(float value) {
        volume = Math.clamp(value, 0f, 1f);
        if (Math.abs(volume - scheduledVolume) < 0.01f) return;
        scheduledVolume = volume;
        audio.execute(this::applyVolume);
    }

    private void applyVolume() {
        if (clip == null || !clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        float db = volume <= 0f ? gain.getMinimum() : -12.0f + (float) (20.0 * Math.log10(volume));
        gain.setValue(Math.clamp(db, gain.getMinimum(), gain.getMaximum()));
    }

    private void changeScene(Scene scene) {
        try {
            if (current != scene.track()) {
                closeClip();
                current = scene.track();
                if (current.resource != null) {
                    clip = SoundEffect.openClip(current.resource);
                    applyVolume();
                }
            }
            if (clip == null || scene != requested) return;
            if (scene.paused()) {
                clip.stop();
            } else {
                clip.loop(Clip.LOOP_CONTINUOUSLY);
            }
        } catch (Exception ignored) {
            closeClip();
        }
    }

    private void closeClip() {
        if (clip == null) return;
        clip.close();
        clip = null;
    }
}
