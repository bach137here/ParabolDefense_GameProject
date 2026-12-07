package story;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import entity.monster.MonsterType;
import entity.monster.Specialist;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Trình nạp kịch bản cốt truyện từ JSON bằng Jackson streaming parser (không cần thêm dependency).
 * Hỗ trợ mở rộng nhiều chương mới chỉ bằng cách thêm file {@code /story/chapterN.json}.
 */
public final class StoryLoader {

    private static final JsonFactory FACTORY = new JsonFactory();

    private StoryLoader() {
    }

    public static StoryChapter load(String resourcePath) {
        try (InputStream input = StoryLoader.class.getResourceAsStream(resourcePath)) {
            if (input == null) {
                throw new IllegalStateException("Không tìm thấy tệp cốt truyện: " + resourcePath);
            }
            try (JsonParser p = FACTORY.createParser(input)) {
                if (p.nextToken() != JsonToken.START_OBJECT) {
                    throw new IOException("Tệp cốt truyện phải là JSON object: " + resourcePath);
                }
                return parseChapter(p, resourcePath);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Lỗi đọc cốt truyện " + resourcePath + ": " + e.getMessage(), e);
        }
    }

    private static StoryChapter parseChapter(JsonParser p, String src) throws IOException {
        String id = null;
        int number = 1;
        String title = "";
        String subtitle = "";
        String summary = "";
        List<StoryBeat> intro = List.of();
        List<ChapterStage> stages = List.of();
        List<StoryBeat> epilogue = List.of();

        while (p.nextToken() != JsonToken.END_OBJECT) {
            String field = p.getCurrentName();
            p.nextToken();
            switch (field) {
                case "id" -> id = p.getValueAsString();
                case "number" -> number = p.getIntValue();
                case "title" -> title = p.getValueAsString("");
                case "subtitle" -> subtitle = p.getValueAsString("");
                case "summary" -> summary = p.getValueAsString("");
                case "introScenes" -> intro = parseBeatList(p, src);
                case "stages" -> stages = parseStageList(p, src);
                case "epilogueScenes" -> epilogue = parseBeatList(p, src);
                default -> p.skipChildren();
            }
        }
        if (id == null || id.isBlank() || stages.isEmpty()) {
            throw new IOException("Thiếu id hoặc danh sách stages hợp lệ trong " + src);
        }
        return new StoryChapter(id, number, title, subtitle, summary, intro, stages, epilogue);
    }

    private static List<StoryBeat> parseBeatList(JsonParser p, String src) throws IOException {
        if (p.currentToken() != JsonToken.START_ARRAY) {
            throw new IOException("Cần JSON array cho danh sách StoryBeat trong " + src);
        }
        List<StoryBeat> beats = new ArrayList<>();
        while (p.nextToken() != JsonToken.END_ARRAY) {
            if (p.currentToken() != JsonToken.START_OBJECT) {
                throw new IOException("Mỗi StoryBeat phải là JSON object trong " + src);
            }
            beats.add(parseBeat(p, src));
        }
        return beats;
    }

    private static StoryBeat parseBeat(JsonParser p, String src) throws IOException {
        String badge = "";
        String title = "";
        String speakerName = "SANBAKA";
        String speakerRole = "";
        String portraitAsset = "story/sanbaka_confident";
        StoryBeat.SpeakerSide speakerSide = StoryBeat.SpeakerSide.RIGHT_HEROINE;
        StoryBeat.SceneKey sceneKey = StoryBeat.SceneKey.IN_GAME_OVERLAY;
        List<String> lines = List.of();
        List<StoryChoice> choices = List.of();
        String requiresFlag = "";
        String hideIfFlag = "";

        while (p.nextToken() != JsonToken.END_OBJECT) {
            String field = p.getCurrentName();
            p.nextToken();
            switch (field) {
                case "badge" -> badge = p.getValueAsString("");
                case "title" -> title = p.getValueAsString("");
                case "speakerName" -> speakerName = p.getValueAsString("SANBAKA");
                case "speakerRole" -> speakerRole = p.getValueAsString("");
                case "portraitAsset" -> portraitAsset = p.getValueAsString("story/sanbaka_confident");
                case "speakerSide" -> speakerSide = StoryBeat.SpeakerSide.valueOf(p.getValueAsString());
                case "sceneKey" -> sceneKey = StoryBeat.SceneKey.valueOf(p.getValueAsString());
                case "lines" -> lines = parseStringList(p, src);
                case "choices" -> choices = parseChoiceList(p, src);
                case "requiresFlag" -> requiresFlag = p.getValueAsString("");
                case "hideIfFlag" -> hideIfFlag = p.getValueAsString("");
                default -> p.skipChildren();
            }
        }
        return new StoryBeat(badge, title, speakerName, speakerRole, portraitAsset, speakerSide, sceneKey, lines, choices, requiresFlag, hideIfFlag);
    }

    private static List<StoryChoice> parseChoiceList(JsonParser p, String src) throws IOException {
        if (p.currentToken() != JsonToken.START_ARRAY) {
            throw new IOException("Cần JSON array cho choices trong " + src);
        }
        List<StoryChoice> choices = new ArrayList<>();
        while (p.nextToken() != JsonToken.END_ARRAY) {
            if (p.currentToken() != JsonToken.START_OBJECT) {
                throw new IOException("Mỗi StoryChoice phải là JSON object trong " + src);
            }
            String label = "";
            String flagKey = "";
            StoryBeat reaction = null;
            while (p.nextToken() != JsonToken.END_OBJECT) {
                String field = p.getCurrentName();
                p.nextToken();
                switch (field) {
                    case "label" -> label = p.getValueAsString("");
                    case "flagKey" -> flagKey = p.getValueAsString("");
                    case "reaction" -> reaction = parseBeat(p, src);
                    default -> p.skipChildren();
                }
            }
            if (reaction == null) {
                throw new IOException("StoryChoice '" + label + "' thiếu reaction trong " + src);
            }
            choices.add(new StoryChoice(label, flagKey, reaction));
        }
        return choices;
    }

    private static List<ChapterStage> parseStageList(JsonParser p, String src) throws IOException {
        if (p.currentToken() != JsonToken.START_ARRAY) {
            throw new IOException("Cần JSON array cho stages trong " + src);
        }
        List<ChapterStage> stages = new ArrayList<>();
        while (p.nextToken() != JsonToken.END_ARRAY) {
            if (p.currentToken() != JsonToken.START_OBJECT) {
                throw new IOException("Mỗi stage phải là JSON object trong " + src);
            }
            stages.add(parseStage(p, src));
        }
        return stages;
    }

    private static ChapterStage parseStage(JsonParser p, String src) throws IOException {
        int stageNumber = 1;
        String title = "";
        int monsterCount = 8;
        int spawnInterval = 90;
        List<MonsterType> monsterPool = List.of(MonsterType.DEADLINE_GHOST);
        List<Specialist.Role> specialistRoles = List.of();
        boolean hasIceBearBoss = false;
        boolean hasBulletHellBoss = false;
        boolean hasCalculusBoss = false;
        boolean hasTouhouBoss = false;
        boolean hasChronosBoss = false;
        double hpScale = 1.0;
        int breakSeconds = 30;
        List<StoryBeat> dialogue = List.of();
        List<StoryBeat> cutscene = List.of();

        while (p.nextToken() != JsonToken.END_OBJECT) {
            String field = p.getCurrentName();
            p.nextToken();
            switch (field) {
                case "stageNumber" -> stageNumber = p.getIntValue();
                case "title" -> title = p.getValueAsString("");
                case "monsterCount" -> monsterCount = p.getIntValue();
                case "spawnInterval" -> spawnInterval = p.getIntValue();
                case "monsterPool" -> monsterPool = parseMonsterTypes(p, src);
                case "specialistRoles" -> specialistRoles = parseSpecialistRoles(p, src);
                case "hasIceBearBoss" -> hasIceBearBoss = p.getBooleanValue();
                case "hasBulletHellBoss" -> hasBulletHellBoss = p.getBooleanValue();
                case "hasCalculusBoss" -> hasCalculusBoss = p.getBooleanValue();
                case "hasTouhouBoss" -> hasTouhouBoss = p.getBooleanValue();
                case "hasChronosBoss" -> hasChronosBoss = p.getBooleanValue();
                case "hpScale" -> hpScale = p.getDoubleValue();
                case "breakSeconds" -> breakSeconds = p.getIntValue();
                case "dialogue" -> dialogue = parseBeatList(p, src);
                case "cutscene" -> cutscene = parseBeatList(p, src);
                default -> p.skipChildren();
            }
        }
        return new ChapterStage(
                stageNumber, title, monsterCount, spawnInterval,
                monsterPool, specialistRoles,
                hasIceBearBoss, hasBulletHellBoss, hasCalculusBoss,
                hasTouhouBoss, hasChronosBoss,
                hpScale, breakSeconds, dialogue, cutscene
        );
    }

    private static List<String> parseStringList(JsonParser p, String src) throws IOException {
        if (p.currentToken() != JsonToken.START_ARRAY) {
            throw new IOException("Cần JSON array các chuỗi trong " + src);
        }
        List<String> list = new ArrayList<>();
        while (p.nextToken() != JsonToken.END_ARRAY) {
            list.add(p.getValueAsString(""));
        }
        return list;
    }

    private static List<MonsterType> parseMonsterTypes(JsonParser p, String src) throws IOException {
        List<MonsterType> list = new ArrayList<>();
        for (String name : parseStringList(p, src)) {
            list.add(MonsterType.valueOf(name));
        }
        return list;
    }

    private static List<Specialist.Role> parseSpecialistRoles(JsonParser p, String src) throws IOException {
        List<Specialist.Role> list = new ArrayList<>();
        for (String name : parseStringList(p, src)) {
            list.add(Specialist.Role.valueOf(name));
        }
        return list;
    }
}
