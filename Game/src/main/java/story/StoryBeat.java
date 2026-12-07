package story;

import java.util.List;

/** Một phân cảnh dẫn chuyện hoặc đoạn thoại đa nhân vật (có thể kèm lựa chọn tương tác). */
public record StoryBeat(
        String badge,
        String title,
        String speakerName,
        String speakerRole,
        String portraitAsset,
        SpeakerSide speakerSide,
        SceneKey sceneKey,
        List<String> lines,
        List<StoryChoice> choices
) {
    /** Vị trí và vai trò hiển thị chân dung người nói trên khung thoại. */
    public enum SpeakerSide {
        RIGHT_HEROINE,
        LEFT_PLAYER,
        LEFT_ENEMY
    }

    /** Bối cảnh minh họa đi kèm phân cảnh. */
    public enum SceneKey {
        GATE_DUSK,
        MONSTER_INVASION,
        WORKSHOP_BLUEPRINT,
        CHAPTER1_ICE_BEAR,
        FINAL_BOSS_TEASER,
        IN_GAME_OVERLAY
    }

    public StoryBeat {
        lines = lines == null ? List.of() : List.copyOf(lines);
        choices = choices == null ? List.of() : List.copyOf(choices);
        speakerSide = speakerSide == null ? SpeakerSide.RIGHT_HEROINE : speakerSide;
        sceneKey = sceneKey == null ? SceneKey.IN_GAME_OVERLAY : sceneKey;
    }

    public boolean hasChoices() {
        return !choices.isEmpty();
    }
}
