package story;

import entity.monster.MonsterType;
import entity.monster.Specialist;
import java.util.List;

/** Cấu hình một wave thuộc chiến dịch cốt truyện, hỗ trợ chuỗi nhiều thoại đa nhân vật và cutscene giữa trận. */
public record ChapterStage(
        int stageNumber,
        String title,
        int monsterCount,
        int spawnInterval,
        List<MonsterType> monsterPool,
        List<Specialist.Role> specialistRoles,
        boolean hasIceBearBoss,
        boolean hasBulletHellBoss,
        boolean hasCalculusBoss,
        boolean hasTouhouBoss,
        boolean hasChronosBoss,
        double hpScale,
        int breakSeconds,
        List<StoryBeat> dialogue,
        List<StoryBeat> cutscene
) {
    public ChapterStage(
            int stageNumber,
            String title,
            int monsterCount,
            int spawnInterval,
            List<MonsterType> monsterPool,
            List<Specialist.Role> specialistRoles,
            boolean hasIceBearBoss,
            boolean hasBulletHellBoss,
            boolean hasCalculusBoss,
            double hpScale,
            int breakSeconds,
            List<StoryBeat> dialogue,
            List<StoryBeat> cutscene
    ) {
        this(stageNumber, title, monsterCount, spawnInterval, monsterPool, specialistRoles,
                hasIceBearBoss, hasBulletHellBoss, hasCalculusBoss, false, false,
                hpScale, breakSeconds, dialogue, cutscene);
    }

    public ChapterStage {
        monsterPool = monsterPool == null ? List.of() : List.copyOf(monsterPool);
        specialistRoles = specialistRoles == null ? List.of() : List.copyOf(specialistRoles);
        dialogue = dialogue == null ? List.of() : List.copyOf(dialogue);
        cutscene = cutscene == null ? List.of() : List.copyOf(cutscene);
    }

    public boolean hasDialogue() {
        return !dialogue.isEmpty();
    }

    public boolean hasCutscene() {
        return !cutscene.isEmpty();
    }
}
