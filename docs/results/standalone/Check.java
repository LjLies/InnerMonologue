import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collections;
import io.github.ljlies.innermonologue.ai.ActionPrompt;

class Check {
    static String decode(String encoded) {
        return new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
    }

    public static void main(String[] args) throws Exception {
        var reader = new BufferedReader(new InputStreamReader(System.in));
        var prompt = ActionPrompt.INSTANCE;
        for (String line; (line = reader.readLine()) != null;) {
            var fields = line.split("\t", -1);
            var transcript = decode(fields[0]);
            var actions = prompt.check(prompt.parse(decode(fields[1]), 0), transcript, Collections.emptyList());
            String label = actions.isEmpty() ? "N" : actions.size() > 1 ? "A"
                : actions.get(0) instanceof ActionPrompt.Action.Todo ? "T" : "R";
            System.out.println(prompt.asksToRemind(transcript) + "\t" + label + "\t" + actions.toString().replace("\n", " "));
        }
    }
}
