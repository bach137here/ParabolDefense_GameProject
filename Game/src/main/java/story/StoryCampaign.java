package story;

/** Điểm truy cập nhanh các chương cốt truyện đã nạp từ tài nguyên JSON. */
public final class StoryCampaign {

    private StoryCampaign() {
    }

    public static StoryChapter chapter1() {
        return StoryRegistry.loadChapter("chapter1");
    }

    public static StoryChapter chapter2() {
        return StoryRegistry.loadChapter("chapter2");
    }

    public static StoryChapter chapter3() {
        return StoryRegistry.loadChapter("chapter3");
    }

    public static StoryChapter chapter(String id) {
        return StoryRegistry.loadChapter(id);
    }
}
