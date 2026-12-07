package story;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/** Lưu tiến độ hoàn thành các chương và các cờ cốt truyện kế thừa xuyên suốt chiến dịch. */
public final class StoryCampaignProgress {

    private final Set<String> carriedFlags = new LinkedHashSet<>();
    private final Set<String> completedChapters = new LinkedHashSet<>();

    /** Ghi nhận toàn bộ cờ lựa chọn từ phiên chơi vừa kết thúc để truyền sang chương kế tiếp. */
    public void absorb(StorySession session) {
        if (session == null) {
            return;
        }
        for (String flag : session.getFlags()) {
            if (flag != null && !flag.isBlank()) {
                carriedFlags.add(flag.strip());
            }
        }
    }

    public void markCompleted(String chapterId) {
        if (chapterId != null && !chapterId.isBlank()) {
            completedChapters.add(chapterId.strip());
        }
    }

    public boolean isCompleted(String chapterId) {
        return chapterId != null && completedChapters.contains(chapterId.strip());
    }

    public Set<String> getCarriedFlags() {
        return Collections.unmodifiableSet(carriedFlags);
    }

    public void reset() {
        carriedFlags.clear();
        completedChapters.clear();
    }
}
