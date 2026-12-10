package story;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/** Trạng thái phiên chơi cốt truyện hiện tại, lưu lại các lựa chọn (flags) của người chơi. */
public final class StorySession {

    private final StoryChapter chapter;
    private final Set<String> flags = new LinkedHashSet<>();
    private final Set<String> appliedEffects = new LinkedHashSet<>();

    public StorySession(StoryChapter chapter) {
        this(chapter, Set.of());
    }

    /** Khởi tạo phiên chơi cốt truyện kèm các cờ kế thừa từ những chương trước (bỏ qua cờ cũ của chính chương đang chơi). */
    public StorySession(StoryChapter chapter, Set<String> carriedFlags) {
        this.chapter = Objects.requireNonNull(chapter, "chapter must not be null");
        Set<String> ownFlags = chapter.ownChoiceFlags();
        if (carriedFlags != null) {
            for (String raw : carriedFlags) {
                if (raw != null && !raw.isBlank()) {
                    String key = raw.strip();
                    if (!ownFlags.contains(key)) {
                        flags.add(key);
                        appliedEffects.add(key);
                    }
                }
            }
        }
    }

    public StoryChapter getChapter() {
        return chapter;
    }

    public void recordFlag(String flag) {
        if (flag != null && !flag.isBlank()) {
            flags.add(flag.strip());
        }
    }

    /** Ghi nhận lựa chọn mới trên một {@link StoryBeat}, tự gỡ các cờ anh em cùng câu hỏi trước đó. */
    public void recordChoice(StoryBeat beat, StoryChoice chosen) {
        if (beat != null) {
            for (StoryChoice choice : beat.choices()) {
                if (choice.flagKey() != null && !choice.flagKey().isBlank()) {
                    flags.remove(choice.flagKey().strip());
                }
            }
        }
        if (chosen != null) {
            recordFlag(chosen.flagKey());
        }
    }

    public boolean hasFlag(String flag) {
        return flag != null && flags.contains(flag.strip());
    }

    /** Đánh dấu hiệu ứng gameplay của một cờ là đã áp dụng một lần duy nhất trong phiên chơi. */
    public boolean tryMarkEffectApplied(String flag) {
        if (flag == null || flag.isBlank()) {
            return false;
        }
        String key = flag.strip();
        if (!flags.contains(key) || appliedEffects.contains(key)) {
            return false;
        }
        appliedEffects.add(key);
        return true;
    }

    public Set<String> getFlags() {
        return Collections.unmodifiableSet(flags);
    }
}
