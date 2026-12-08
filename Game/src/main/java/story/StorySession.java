package story;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/** Trạng thái phiên chơi cốt truyện hiện tại, lưu lại các lựa chọn (flags) của người chơi. */
public final class StorySession {

    private final StoryChapter chapter;
    private final Set<String> flags = new LinkedHashSet<>();

    public StorySession(StoryChapter chapter) {
        this(chapter, Set.of());
    }

    public StorySession(StoryChapter chapter, Set<String> carriedFlags) {
        this.chapter = Objects.requireNonNull(chapter, "chapter must not be null");
        carriedFlags.forEach(this::recordFlag);
    }

    public StoryChapter getChapter() {
        return chapter;
    }

    public void recordFlag(String flag) {
        if (flag != null && !flag.isBlank()) {
            flags.add(flag.strip());
        }
    }

    public boolean hasFlag(String flag) {
        return flag != null && flags.contains(flag.strip());
    }

    public Set<String> getFlags() {
        return Collections.unmodifiableSet(flags);
    }
}
