package story;

import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Properties;
import java.util.Set;

/** Lưu tiến độ hoàn thành các chương và các cờ cốt truyện kế thừa xuyên suốt chiến dịch. */
public final class StoryCampaignProgress {

    private final Set<String> carriedFlags = new LinkedHashSet<>();
    private final Set<String> completedChapters = new LinkedHashSet<>();

    public StoryCampaignProgress() {
        if (!GraphicsEnvironment.isHeadless()) {
            loadFromDisk();
        }
    }

    /** Ghi nhận toàn bộ cờ lựa chọn từ phiên chơi vừa kết thúc, thay thế các cờ cũ thuộc riêng chương đó. */
    public void absorb(StorySession session) {
        if (session == null) {
            return;
        }
        boolean changed = carriedFlags.removeAll(session.getChapter().ownChoiceFlags());
        for (String flag : session.getFlags()) {
            if (flag != null && !flag.isBlank()) {
                changed |= carriedFlags.add(flag.strip());
            }
        }
        if (changed && !GraphicsEnvironment.isHeadless()) {
            saveToDisk();
        }
    }

    public void markCompleted(String chapterId) {
        if (chapterId != null && !chapterId.isBlank()) {
            if (completedChapters.add(chapterId.strip()) && !GraphicsEnvironment.isHeadless()) {
                saveToDisk();
            }
        }
    }

    public boolean isCompleted(String chapterId) {
        return chapterId != null && completedChapters.contains(chapterId.strip());
    }

    /** Chương 1 mở sẵn; các chương sau chỉ mở khi chương liền trước đã hoàn thành. */
    public boolean isUnlocked(String chapterId) {
        if (chapterId == null || chapterId.isBlank()) {
            return false;
        }
        String prev = StoryRegistry.previousChapterId(chapterId.strip());
        return prev == null || isCompleted(prev);
    }

    public Set<String> getCarriedFlags() {
        return Collections.unmodifiableSet(carriedFlags);
    }

    public void reset() {
        carriedFlags.clear();
        completedChapters.clear();
        if (!GraphicsEnvironment.isHeadless()) {
            saveToDisk();
        }
    }

    private static Path progressFile() {
        return Path.of(System.getProperty("user.home"), ".echoes_story_progress.properties");
    }

    private void loadFromDisk() {
        Path path = progressFile();
        if (!Files.isRegularFile(path)) {
            return;
        }
        Properties props = new Properties();
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            props.load(reader);
            parseCsvInto(props.getProperty("completed"), completedChapters);
            parseCsvInto(props.getProperty("flags"), carriedFlags);
        } catch (IOException | SecurityException ignored) {
            /* ignore disk I/O errors */
        }
    }

    private void saveToDisk() {
        Properties props = new Properties();
        props.setProperty("completed", String.join(",", completedChapters));
        props.setProperty("flags", String.join(",", carriedFlags));
        try (Writer writer = Files.newBufferedWriter(progressFile(), StandardCharsets.UTF_8)) {
            props.store(writer, "Echoes Story Campaign Progress");
        } catch (IOException | SecurityException ignored) {
            /* ignore disk I/O errors */
        }
    }

    private static void parseCsvInto(String csv, Set<String> target) {
        if (csv == null || csv.isBlank()) {
            return;
        }
        for (String token : csv.split(",")) {
            String trimmed = token.strip();
            if (!trimmed.isEmpty()) {
                target.add(trimmed);
            }
        }
    }
}
