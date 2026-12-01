package wave;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonToken;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Picks one speaker at a random position in every group of ten spawns. */
final class MonsterDialogue {
    private static final String RESOURCE = "/dialogue/monsters.json";
    private static final List<String> LINES = load();
    private final Random random = new Random();
    private int index;
    private int speaker;

    String nextLine() {
        if (index == 0) speaker = random.nextInt(10);
        boolean speaks = index == speaker;
        index = (index + 1) % 10;
        return speaks && !LINES.isEmpty() ? LINES.get(random.nextInt(LINES.size())) : null;
    }

    private static List<String> load() {
        var lines = new ArrayList<String>();
        try (var input = MonsterDialogue.class.getResourceAsStream(RESOURCE)) {
            if (input == null) throw new IOException("Missing resource");
            try (var parser = new JsonFactory().createParser(input)) {
                if (parser.nextToken() != JsonToken.START_ARRAY) throw new IOException("Expected a JSON array");
                while (parser.nextToken() != JsonToken.END_ARRAY) {
                    if (!parser.hasToken(JsonToken.VALUE_STRING)) throw new IOException("Expected a dialogue string");
                    String line = parser.getText().strip();
                    if (!line.isEmpty()) lines.add(line);
                }
                if (parser.nextToken() != null) throw new IOException("Unexpected trailing content");
            }
        } catch (IOException e) {
            System.err.println(RESOURCE + ": " + e.getMessage());
            return List.of();
        }
        return List.copyOf(lines);
    }
}
