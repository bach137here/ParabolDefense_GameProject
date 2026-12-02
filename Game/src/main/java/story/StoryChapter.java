package story;

import java.util.List;

/** Dữ liệu hoàn chỉnh của một chương cốt truyện được nạp từ tài nguyên JSON. */
public record StoryChapter(
        String id,
        int number,
        String title,
        String subtitle,
        String summary,
        List<StoryBeat> introScenes,
        List<ChapterStage> stages,
        List<StoryBeat> epilogueScenes
) {
    public StoryChapter {
        introScenes = introScenes == null ? List.of() : List.copyOf(introScenes);
        stages = stages == null ? List.of() : List.copyOf(stages);
        epilogueScenes = epilogueScenes == null ? List.of() : List.copyOf(epilogueScenes);
    }
}
