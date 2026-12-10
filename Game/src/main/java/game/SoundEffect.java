package game;

import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

/**
 * Tiện ích phát âm thanh ngắn, tự bỏ qua an toàn khi chạy headless hoặc thiếu thiết bị âm thanh.
 *
 * <p>Tối ưu: cache sẵn dữ liệu PCM 16-bit trong RAM và tái sử dụng nhóm {@link Clip} (tối đa 4 clip/hiệu ứng)
 * trên luồng âm thanh để tránh mở/đóng thiết bị âm thanh OS và đọc đĩa liên tục khi bắn liên thanh.
 */
public final class SoundEffect {

    private record SoundData(AudioFormat format, byte[] pcm) {}

    private static final int MAX_CLIPS_PER_SOUND = 2;
    private static final int MAX_TOTAL_CLIPS = 28;
    private static int totalOpenClips = 0;
    private static volatile float volume = 0.90f;
    private static final Map<String, Long> lastPlayback = new HashMap<>();
    private static final Map<String, SoundData> pcmCache = new HashMap<>();
    private static final Map<String, List<Clip>> clipPools = new HashMap<>();
    private static final ThreadPoolExecutor playback = new ThreadPoolExecutor(
            1, 1, 0, TimeUnit.MILLISECONDS, new ArrayBlockingQueue<>(24),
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

    static long repeatMillis(String resourceName) {
        return switch (resourceName) {
            case "monster_murmur" -> 4200;
            case "boss_growl" -> 2200;
            case "claw", "monster_die" -> 380;
            case "hit", "coin", "pickup" -> 150;
            default -> 65;
        };
    }

    private static void playOnAudioThread(String resourceName) {
        long now = System.nanoTime();
        Long last = lastPlayback.get(resourceName);
        if (last != null && now - last < TimeUnit.MILLISECONDS.toNanos(repeatMillis(resourceName))) {
            return;
        }
        lastPlayback.put(resourceName, now);

        try {
            List<Clip> pool = clipPools.computeIfAbsent(resourceName, k -> new ArrayList<>(MAX_CLIPS_PER_SOUND));
            Clip clip = null;
            for (int i = 0; i < pool.size(); i++) {
                Clip candidate = pool.get(i);
                if (candidate.isOpen() && !candidate.isRunning()) {
                    clip = candidate;
                    break;
                }
            }
            if (clip == null) {
                if (pool.size() < MAX_CLIPS_PER_SOUND) {
                    SoundData data = loadPcm(resourceName);
                    if (data == null) return;
                    if (totalOpenClips >= MAX_TOTAL_CLIPS) {
                        evictIdleClip(resourceName);
                    }
                    Clip opened = AudioSystem.getClip();
                    boolean ready = false;
                    try {
                        opened.open(data.format(), data.pcm(), 0, data.pcm().length);
                        ready = true;
                    } finally {
                        if (!ready) opened.close();
                    }
                    clip = opened;
                    pool.add(clip);
                    totalOpenClips++;
                } else {
                    clip = pool.remove(0);
                    pool.add(clip);
                    clip.stop();
                }
            }
            clip.setFramePosition(0);
            setClipVolume(clip);
            clip.start();
        } catch (IOException | UnsupportedAudioFileException | LineUnavailableException
                 | IllegalArgumentException | IllegalStateException | SecurityException ignored) {
            // Bỏ qua lỗi thiết bị âm thanh để không gián đoạn gameplay hoặc test.
        }
    }

    private static void evictIdleClip(String excludeResource) {
        for (var entry : clipPools.entrySet()) {
            if (entry.getKey().equals(excludeResource)) continue;
            List<Clip> list = entry.getValue();
            for (int i = 0; i < list.size(); i++) {
                Clip c = list.get(i);
                if (!c.isRunning()) {
                    list.remove(i);
                    c.close();
                    totalOpenClips = Math.max(0, totalOpenClips - 1);
                    return;
                }
            }
        }
    }

    private static SoundData loadPcm(String resourceName)
            throws IOException, UnsupportedAudioFileException {
        SoundData cached = pcmCache.get(resourceName);
        if (cached != null) return cached;
        URL resource = SoundEffect.class.getResource("/sounds/" + resourceName + ".wav");
        if (resource == null) return null;
        try (AudioInputStream raw = AudioSystem.getAudioInputStream(resource)) {
            AudioFormat base = raw.getFormat();
            SoundData loaded;
            if (base.getEncoding() == AudioFormat.Encoding.PCM_SIGNED && base.getSampleSizeInBits() == 16) {
                loaded = new SoundData(base, raw.readAllBytes());
            } else {
                AudioFormat decoded = new AudioFormat(
                        AudioFormat.Encoding.PCM_SIGNED,
                        base.getSampleRate(),
                        16,
                        base.getChannels(),
                        base.getChannels() * 2,
                        base.getSampleRate(),
                        false
                );
                try (AudioInputStream pcm = AudioSystem.getAudioInputStream(decoded, raw)) {
                    loaded = new SoundData(decoded, pcm.readAllBytes());
                }
            }
            pcmCache.put(resourceName, loaded);
            return loaded;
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
            try (AudioInputStream raw = AudioSystem.getAudioInputStream(resource)) {
                AudioFormat base = raw.getFormat();
                if (base.getEncoding() == AudioFormat.Encoding.PCM_SIGNED && base.getSampleSizeInBits() == 16) {
                    clip.open(raw);
                } else {
                    AudioFormat decoded = new AudioFormat(
                            AudioFormat.Encoding.PCM_SIGNED,
                            base.getSampleRate(),
                            16,
                            base.getChannels(),
                            base.getChannels() * 2,
                            base.getSampleRate(),
                            false
                    );
                    try (AudioInputStream pcm = AudioSystem.getAudioInputStream(decoded, raw)) {
                        clip.open(pcm);
                    }
                }
            }
            ready = true;
            return clip;
        } finally {
            if (!ready) clip.close();
        }
    }
}
