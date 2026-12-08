package game;

import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

/** Tiện ích phát âm thanh ngắn, tự bỏ qua an toàn khi chạy headless hoặc thiếu thiết bị âm thanh. */
public final class SoundEffect {

    private static final long MIN_REPEAT_NANOS = TimeUnit.MILLISECONDS.toNanos(65);
    private static volatile float volume = 0.62f;
    private static final Map<String, Long> lastPlayback = new HashMap<>();
    private static final ThreadPoolExecutor playback = new ThreadPoolExecutor(
            1, 1, 0, TimeUnit.MILLISECONDS, new ArrayBlockingQueue<>(16),
            task -> {
                Thread thread = new Thread(task, "game-sound-effects");
                thread.setDaemon(true);
                return thread;
            },
            new ThreadPoolExecutor.DiscardOldestPolicy());

    private SoundEffect() {
    }

    public static float getVolume() {
        return volume;
    }

    public static void setVolume(float value) {
        if (Float.isFinite(value)) volume = Math.clamp(value, 0f, 1f);
    }

    /** Phát tệp WAV trong {@code /sounds/<resourceName>.wav}. */
    public static void play(String resourceName) {
        if (GraphicsEnvironment.isHeadless() || resourceName == null || resourceName.isBlank()) {
            return;
        }
        playback.execute(() -> playOnAudioThread(resourceName));
    }

    private static void playOnAudioThread(String resourceName) {
        long now = System.nanoTime();
        Long last = lastPlayback.get(resourceName);
        if (last != null && now - last < MIN_REPEAT_NANOS) {
            return;
        }
        lastPlayback.put(resourceName, now);

        Clip clip = null;
        boolean started = false;
        try {
            clip = openClip(resourceName);
            if (clip == null) return;
            setClipVolume(clip);
            Clip playing = clip;
            playing.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    playing.close();
                }
            });
            clip.start();
            started = true;
        } catch (IOException | UnsupportedAudioFileException | LineUnavailableException
                 | IllegalArgumentException | IllegalStateException | SecurityException ignored) {
            // Bỏ qua lỗi thiết bị âm thanh để không gián đoạn gameplay hoặc test.
        } finally {
            if (clip != null && !started) {
                clip.close();
            }
        }
    }

    static void setClipVolume(Clip clip) {
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        float db = volume <= 0f ? gain.getMinimum() : (float) (20.0 * Math.log10(volume));
        gain.setValue(Math.clamp(db, gain.getMinimum(), gain.getMaximum()));
    }

    static Clip openClip(String resourceName)
            throws IOException, UnsupportedAudioFileException, LineUnavailableException {
        URL resource = SoundEffect.class.getResource("/sounds/" + resourceName + ".wav");
        if (resource == null) return null;
        Clip clip = AudioSystem.getClip();
        boolean ready = false;
        try {
            try (AudioInputStream audio = AudioSystem.getAudioInputStream(resource)) {
                clip.open(audio);
            }
            ready = true;
            return clip;
        } finally {
            if (!ready) clip.close();
        }
    }
}
