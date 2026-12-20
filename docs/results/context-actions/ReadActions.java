import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Collections;
import org.json.JSONArray;
import org.json.JSONObject;
import io.github.ljlies.innermonologue.ai.ActionPrompt;
import io.github.ljlies.innermonologue.data.Night;
import io.github.ljlies.innermonologue.data.When;

class ReadActions {
    static String decode(String encoded) {
        return new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
    }

    public static void main(String[] args) throws Exception {
        var reader = new BufferedReader(new InputStreamReader(System.in));
        var parser = ActionPrompt.INSTANCE;
        var now = LocalDateTime.of(2026, 12, 10, 15, 20);
        for (String line; (line = reader.readLine()) != null;) {
            var fields = line.split("\t", 2);
            var transcript = decode(fields[0]);
            var actions = parser.check(parser.parse(decode(fields[1]), 0), transcript, Collections.emptyList());
            var result = new JSONArray();
            for (var action : actions) {
                if (action instanceof ActionPrompt.Action.Todo todo) {
                    result.put(new JSONObject().put("kind", "TODO").put("text", todo.getText()));
                } else if (action instanceof ActionPrompt.Action.Remind reminder) {
                    var modelFields = When.INSTANCE.fields(reminder.getWhenText());
                    var normalized = modelFields == null ? null : When.INSTANCE.withSameTime(modelFields, transcript);
                    var at = normalized == null ? null : When.INSTANCE.at(normalized, now);
                    var night = at == null ? null : Night.INSTANCE.place(
                        at, Night.INSTANCE.saidOf(normalized), Night.Window.Companion.getDEFAULT());
                    result.put(new JSONObject()
                        .put("kind", "REMIND").put("text", reminder.getWhat())
                        .put("when", reminder.getWhenText())
                        .put("at", night == null ? JSONObject.NULL : night.getAt().toString())
                        .put("check", night == null || night.getCheck() || !reminder.getSure()));
                }
            }
            System.out.println(result);
        }
    }
}
