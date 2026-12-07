package story;

import java.util.ArrayList;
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
        List<StoryChoice> choices,
        String requiresFlag,
        String hideIfFlag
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
        IN_GAME_OVERLAY,
        LAB_ACCIDENT,
        RIFT_OPEN,
        CHRONOS_TEASER,
        SANBAKA_FAREWELL,
        MORNING_YARD,
        DANMAKU_REALM,
        DEEP_WITCH_ARENA,
        CHRONOS_AMBUSH,
        TIME_CITADEL,
        MECHA_AWAKENING,
        CHRONOS_FINAL_BATTLE,
        TRUE_DAWN
    }

    public StoryBeat(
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
        this(badge, title, speakerName, speakerRole, portraitAsset, speakerSide, sceneKey, lines, choices, "", "");
    }

    public StoryBeat {
        lines = lines == null ? List.of() : List.copyOf(lines);
        choices = choices == null ? List.of() : List.copyOf(choices);
        speakerSide = speakerSide == null ? SpeakerSide.RIGHT_HEROINE : speakerSide;
        sceneKey = sceneKey == null ? SceneKey.IN_GAME_OVERLAY : sceneKey;
        requiresFlag = requiresFlag == null ? "" : requiresFlag.strip();
        hideIfFlag = hideIfFlag == null ? "" : hideIfFlag.strip();
    }

    public boolean hasChoices() {
        return !choices.isEmpty();
    }

    /** Kiểm tra phân cảnh có hiển thị với các lựa chọn hiện tại trong {@code StorySession} hay không. */
    public boolean isVisibleFor(StorySession session) {
        if (!requiresFlag.isEmpty()) {
            for (String raw : requiresFlag.split(",")) {
                String token = raw.strip();
                if (!token.isEmpty() && (session == null || !session.hasFlag(token))) {
                    return false;
                }
            }
        }
        if (!hideIfFlag.isEmpty()) {
            for (String raw : hideIfFlag.split(",")) {
                String token = raw.strip();
                if (!token.isEmpty() && session != null && session.hasFlag(token)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Lọc các phân cảnh đủ điều kiện hiển thị theo {@code StorySession}. */
    public static List<StoryBeat> filterVisible(List<StoryBeat> beats, StorySession session) {
        List<StoryBeat> visible = new ArrayList<>();
        if (beats == null) {
            return visible;
        }
        for (StoryBeat beat : beats) {
            if (beat != null && beat.isVisibleFor(session)) {
                visible.add(beat);
            }
        }
        return visible;
    }
}
