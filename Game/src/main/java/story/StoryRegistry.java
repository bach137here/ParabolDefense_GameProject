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
                    "23:59 · Đêm Không Ngày Mai",
                    "14 đợt trước bình minh · Câu chuyện cùng Sanbaka",
                    true
            ),
            new ChapterMeta(
                    "chapter2",
                    2,
                    "Bóng Mờ Sau Bình Minh",
                    "10 đợt · Vũ trụ Đạn Vòng · Phù Thủy Tầng Sâu",
                    false
            ),
            new ChapterMeta(
                    "chapter3",
                    3,
                    "Chúa Tể 23:59",
                    "10 đợt · Vũ trụ Thời Gian · Chiến Giáp Mecha",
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
