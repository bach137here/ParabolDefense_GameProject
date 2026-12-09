package story;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Danh mục và bộ nhớ đệm các chương cốt truyện để mở rộng thêm Chương II, III... dễ dàng. */
public final class StoryRegistry {

    public record ChapterMeta(
            String id,
            int number,
            String title,
            String subtitle,
            boolean unlocked
    ) {
    }

    private static final List<ChapterMeta> CATALOG = List.of(
            new ChapterMeta(
                    "chapter1",
                    1,
                    "Bảo Vệ Cổng Parabol · Năm 3636",
                    "14 đợt giữ Cổng Parabol · cùng Sanbaka",
                    true
            ),
            new ChapterMeta(
                    "chapter2",
                    2,
                    "Sân Khấu Đạn Vòng · Khu Hội Trường",
                    "10 đợt · Khu Hội Trường · Phù Thủy Đạn Vòng",
                    false
            ),
            new ChapterMeta(
                    "chapter3",
                    3,
                    "Đỉnh Tháp Đồng Hồ 23:59",
                    "10 đợt · Tháp Đồng Hồ · Chiến Giáp Mecha",
                    false
            )
    );

    private static final Map<String, StoryChapter> CACHE = new ConcurrentHashMap<>();

    private StoryRegistry() {
    }

    public static List<ChapterMeta> catalog() {
        return CATALOG;
    }

    public static String nextChapterId(String currentId) {
        if ("chapter1".equals(currentId)) {
            return "chapter2";
        }
        if ("chapter2".equals(currentId)) {
            return "chapter3";
        }
        return null;
    }

    public static String previousChapterId(String currentId) {
        if ("chapter2".equals(currentId)) {
            return "chapter1";
        }
        if ("chapter3".equals(currentId)) {
            return "chapter2";
        }
        return null;
    }
    public static StoryChapter loadChapter(String id) {
        return CACHE.computeIfAbsent(id, key -> StoryLoader.load("/story/" + key + ".json"));
    }
}
