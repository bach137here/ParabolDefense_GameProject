package story;

import entity.monster.MonsterType;
import entity.monster.Specialist;
import java.util.List;

/** Cấu hình một wave thuộc chiến dịch cốt truyện, hỗ trợ chuỗi nhiều thoại đa nhân vật. */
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
        double hpScale,
        int breakSeconds,
        List<StoryBeat> dialogue
) {
    public ChapterStage {
        monsterPool = monsterPool == null ? List.of() : List.copyOf(monsterPool);
        specialistRoles = specialistRoles == null ? List.of() : List.copyOf(specialistRoles);
        dialogue = dialogue == null ? List.of() : List.copyOf(dialogue);
    }

    public boolean hasDialogue() {
        return !dialogue.isEmpty();
    }
}
