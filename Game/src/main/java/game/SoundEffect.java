package game;

import java.awt.GraphicsEnvironment;
import java.io.BufferedInputStream;
import java.io.InputStream;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;

/** Tiện ích phát âm thanh ngắn, tự bỏ qua an toàn khi chạy headless hoặc thiếu thiết bị âm thanh. */
public final class SoundEffect {

    private SoundEffect() {
    }

    /** Phát tệp WAV trong {@code /sounds/<resourceName>.wav}. */
    public static void play(String resourceName) {
        if (GraphicsEnvironment.isHeadless() || resourceName == null || resourceName.isBlank()) {
            return;
        }
        String path = "/sounds/" + resourceName + ".wav";
        try (InputStream raw = SoundEffect.class.getResourceAsStream(path)) {
            if (raw == null) {
                return;
            }
            try (BufferedInputStream buffered = new BufferedInputStream(raw);
                 AudioInputStream audio = AudioSystem.getAudioInputStream(buffered)) {
                Clip clip = AudioSystem.getClip();
                clip.addLineListener(event -> {
                    if (event.getType() == LineEvent.Type.STOP) {
                        clip.close();
                    }
                });
                clip.open(audio);
                clip.start();
            }
        } catch (Exception ignored) {
            // Bỏ qua lỗi thiết bị âm thanh để không gián đoạn gameplay hoặc test.
        }
    }
}
