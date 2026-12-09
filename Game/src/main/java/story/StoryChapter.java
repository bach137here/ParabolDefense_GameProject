package story;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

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

    /** Tập hợp toàn bộ cờ lựa chọn thuộc riêng chương này (mở đầu, cutscene, thoại trận và hậu kỳ). */
    public Set<String> ownChoiceFlags() {
        Set<String> own = new LinkedHashSet<>();
        collectChoiceFlags(introScenes, own);
        for (ChapterStage stage : stages) {
            if (stage != null) {
                collectChoiceFlags(stage.cutscene(), own);
                collectChoiceFlags(stage.dialogue(), own);
            }
        }
        collectChoiceFlags(epilogueScenes, own);
        return Collections.unmodifiableSet(own);
    }

    private static void collectChoiceFlags(List<StoryBeat> beats, Set<String> target) {
        if (beats == null) {
            return;
        }
        for (StoryBeat beat : beats) {
            if (beat == null) {
                continue;
            }
            for (StoryChoice choice : beat.choices()) {
                if (choice != null && choice.flagKey() != null && !choice.flagKey().isBlank()) {
                    target.add(choice.flagKey().strip());
                }
            }
        }
    }
}
