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
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

/** Tiện ích phát âm thanh ngắn, tự bỏ qua an toàn khi chạy headless hoặc thiếu thiết bị âm thanh. */
public final class SoundEffect {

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
        long repeatMillis = switch (resourceName) {
            case "monster_murmur" -> 4200;
            case "boss_growl" -> 2200;
            case "claw", "monster_die" -> 380;
            case "hit", "coin", "pickup" -> 150;
            default -> 65;
        };
        if (last != null && now - last < TimeUnit.MILLISECONDS.toNanos(repeatMillis)) {
            return;
        }
        lastPlayback.put(resourceName, now);

        Clip clip = null;
        boolean started = false;
        try {
            clip = openClip(resourceName);
            if (clip == null) return;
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
