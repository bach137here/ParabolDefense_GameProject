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
                    "Sắp mở khóa · Quay lại cứu Sanbaka",
                    false
            )
    );

    private static final Map<String, StoryChapter> CACHE = new ConcurrentHashMap<>();

    private StoryRegistry() {
    }

    public static List<ChapterMeta> catalog() {
        return CATALOG;
    }

    public static StoryChapter loadChapter(String id) {
        return CACHE.computeIfAbsent(id, key -> StoryLoader.load("/story/" + key + ".json"));
    }
}
