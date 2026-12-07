package story;

/** Điểm truy cập nhanh các chương cốt truyện đã nạp từ tài nguyên JSON. */
public final class StoryCampaign {

    private StoryCampaign() {
    }

    public static StoryChapter chapter1() {
        return StoryRegistry.loadChapter("chapter1");
    }
}
