import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

import intime.FoundTime;
import intime.InTime;
import io.github.ljlies.innermonologue.ai.ActionPrompt;
import io.github.ljlies.innermonologue.data.Night;
import io.github.ljlies.innermonologue.data.When;

/** Replays the timing decisions without writing a note, scheduling an alarm or running Android. */
class Replay {
    static final LocalDateTime NOW = LocalDateTime.parse("2026-12-09T15:20");
    static final Night.Window NIGHT = Night.Window.Companion.getDEFAULT();
    static final ActionPrompt PARSER = ActionPrompt.INSTANCE;
    static final Pattern ID = Pattern.compile("T[1-9][0-9]*");
    static final Pattern REMIND_LINE = Pattern.compile("^[\\s*#>\\-]*(?:REMIND|REMINDER)\\s*:\\s*(.*)$",
        Pattern.CASE_INSENSITIVE);
    static final Pattern SPACE = Pattern.compile("\\s+");

    record Candidate(String id, FoundTime found, LocalDateTime at, Night.Said how) {
        JSONObject describe(String text) {
            var placed = Night.INSTANCE.place(at, how, NIGHT);
            return new JSONObject().put("id", id).put("words", found.matchedText(text))
                .put("start", found.getStart()).put("end", found.getEnd())
                .put("at", placed.getAt().toString()).put("check", placed.getCheck())
                .put("parts", new JSONObject(found.getParts().toJson()));
        }
    }

    static List<Candidate> find(String text, String lang) {
        var results = new ArrayList<Candidate>();
        for (var found : InTime.analyse(text, lang, NOW).getTimes()) {
            var p = found.getParts();
            var withoutDuration = p.copy(p.getInSpan(), p.getDay(), p.getClock(), p.getPartOfDay(),
                p.getSameTime(), p.getAnchor(), null, p.getUntil(), p.getPast());
            if (found.getPast() || withoutDuration.isEmpty()) continue;
            var at = InTime.resolve(p, NOW).getStart();
            if (at == null) continue;
            var how = Night.INSTANCE.saidOf(p.getInSpan() != null,
                p.getDay() != null ? p.getDay() : p.getAnchor() != null ? p.getAnchor().getDay() : null,
                p.getClock(), p.getPartOfDay(), p.getSameTime());
            results.add(new Candidate("T" + (results.size() + 1), found, at, how));
        }
        return results;
    }

    static Candidate best(List<Candidate> candidates) {
        Candidate best = null;
        for (var c : candidates) {
            if (best == null || c.found.getScore() > best.found.getScore()) best = c;
        }
        return best == null || best.at.isBefore(NOW.minusHours(1)) ? null : best;
    }

    record Span(int start, int end) {}

    static Span uniqueVerbatim(String note, String phrase) {
        if (phrase.isBlank()) return null;
        var pattern = Pattern.compile("(?<![\\p{L}\\p{N}])" + Pattern.quote(phrase) + "(?![\\p{L}\\p{N}])",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        var matches = pattern.matcher(note);
        if (!matches.find()) return null;
        var span = new Span(matches.start(), matches.end());
        return matches.find() ? null : span;
    }

    static boolean twoSourcePieces(String note, String phrase) {
        var cuts = SPACE.matcher(phrase);
        while (cuts.find()) {
            Span first = uniqueVerbatim(note, phrase.substring(0, cuts.start()));
            Span second = uniqueVerbatim(note, phrase.substring(cuts.end()));
            if (first != null && second != null && (first.end <= second.start || second.end <= first.start))
                return true;
        }
        return false;
    }

    record Reading(LocalDateTime at, Night.Said how, boolean check, String source) {
        Night.Outcome placed() {
            return at == null ? null : Night.INSTANCE.place(at, how, NIGHT);
        }
    }

    static Reading spoken(String note, String lang, String words, List<Candidate> found, String gate) {
        var phrase = words.trim().replace("?", "").trim();
        if (phrase.isEmpty() || phrase.equalsIgnoreCase("UNRESOLVED")) return null;
        boolean exact = uniqueVerbatim(note, phrase) != null;
        var candidate = best(find(phrase, lang));
        if (candidate == null) return null;
        boolean shared = !exact && gate.equals("pieces") && twoSourcePieces(note, phrase)
            && found.stream().filter(c -> c.at.equals(candidate.at)).count() == 1;
        if (!exact && !shared && !gate.equals("open")) return null;
        String source = exact ? "InTime phrase" : shared ? "InTime two source pieces" : "InTime unchecked phrase";
        return new Reading(candidate.at, candidate.how, words.contains("?"), source);
    }

    static Reading modelTime(String note, String time) {
        var fields = When.INSTANCE.fields(time);
        if (fields == null || fields.getEmpty()) return null;
        fields = When.INSTANCE.withSameTime(fields, note);
        var at = When.INSTANCE.at(fields, NOW);
        return at == null ? null : new Reading(at, Night.INSTANCE.saidOf(fields), true, "model JSON (review)");
    }

    record Dual(String spoken, String json) {}

    static String dualInput(String answer, boolean spokenFirst, Map<String, Dual> fields) {
        var normalized = new ArrayList<String>();
        for (String line : answer.lines().toList()) {
            var reminder = REMIND_LINE.matcher(line);
            if (!reminder.matches()) {
                normalized.add(line);
                continue;
            }
            String[] parts = reminder.group(1).split("\\|", -1);
            if (parts.length != 3 || parts[2].isBlank() || parts[2].stripLeading().startsWith("{")) continue;
            String key = "DUAL" + fields.size();
            fields.put(key, new Dual(parts[spokenFirst ? 0 : 1].trim(), parts[spokenFirst ? 1 : 0].trim()));
            normalized.add("REMIND: " + key + " | " + parts[2].trim());
        }
        return String.join("\n", normalized);
    }

    static JSONObject followup(JSONObject row, ActionPrompt.Action.Remind action,
                               List<Candidate> found, Dual pair) {
        String note = row.getString("note"), route = row.getString("route"), time = action.getWhenText();
        Reading reading = null;
        Reading backup = null;
        var extra = new JSONObject();
        if (pair != null || route.startsWith("phrase")) {
            String words = pair == null ? time : pair.spoken;
            reading = spoken(note, row.getString("lang"), words, found, row.optString("gate", "pieces"));
            if (pair != null) {
                backup = modelTime(note, pair.json);
                extra.put("spoken", pair.spoken).put("time_json", pair.json)
                    .put("phrase_at", reading == null ? JSONObject.NULL : reading.placed().getAt().toString())
                    .put("json_at", backup == null ? JSONObject.NULL : backup.placed().getAt().toString());
                time = pair.spoken + " | " + pair.json;
            }
        } else {
            for (var c : found) {
                if (c.id.equals(time) && c.at.isAfter(NOW)) {
                    reading = new Reading(c.at, c.how, false, "InTime " + c.id);
                    break;
                }
            }
            if (reading == null && route.equals("ids-json")) backup = modelTime(note, time);
        }
        boolean conflict = !row.optBoolean("trust_in_time") && reading != null && backup != null
            && !reading.placed().getAt().equals(backup.placed().getAt());
        if (reading == null && backup != null) {
            reading = row.optBoolean("arm_json_backup") && !backup.at.isBefore(NOW)
                && pair != null && !pair.json.contains("?")
                ? new Reading(backup.at, backup.how, false, "model JSON (automatic backup)") : backup;
        }
        var placed = reading == null ? null : reading.placed();
        return extra.put("kind", "REMIND").put("text", action.getWhat())
            .put("when", time).put("source", reading == null ? "unresolved" : reading.source)
            .put("at", placed == null ? JSONObject.NULL : placed.getAt().toString())
            .put("check", !action.getSure() || conflict || reading == null || reading.check || placed.getCheck());
    }

    static JSONArray actions(JSONObject row, List<Candidate> found) {
        String note = row.getString("note"), lang = row.getString("lang"), route = row.getString("route");
        boolean dual = route.equals("spoken-json") || route.equals("json-spoken");
        var dualFields = new HashMap<String, Dual>();
        String answer = row.getString("answer");
        if (dual) answer = dualInput(answer, route.equals("spoken-json"), dualFields);
        var parsed = PARSER.check(PARSER.parse(answer, 0), note, List.of());
        long reminders = parsed.stream().filter(a -> a instanceof ActionPrompt.Action.Remind).count();
        Candidate single = reminders == 1 ? best(found) : null;
        var results = new JSONArray();
        for (var a : parsed) {
            if (a instanceof ActionPrompt.Action.Todo todo) {
                results.put(new JSONObject().put("kind", "TODO").put("text", todo.getText()));
            } else if (a instanceof ActionPrompt.Action.Remind remind) {
                String time = remind.getWhenText();
                LocalDateTime at = null;
                Night.Said how = Night.Said.OTHER;
                boolean check = !remind.getSure();
                String source;
                if (single == null && (row.has("gate") || dual || route.equals("ids-clean") || route.equals("ids-json"))) {
                    results.put(followup(row, remind, found, dualFields.get(time)));
                    continue;
                }
                if (single != null) {
                    at = single.at;
                    how = single.how;
                    check = false;
                    source = "InTime full transcript (single)";
                } else if (route.equals("json")) {
                    var fields = When.INSTANCE.fields(time);
                    if (fields != null) {
                        fields = When.INSTANCE.withSameTime(fields, note);
                        at = When.INSTANCE.at(fields, NOW);
                        how = Night.INSTANCE.saidOf(fields);
                    }
                    check |= reminders == 1; // both test languages are supported by InTime
                    source = "model JSON";
                } else if (route.startsWith("phrase")) {
                    Span span = uniqueVerbatim(note, time);
                    Candidate picked = null;
                    source = "phrase unresolved";
                    if (span != null && route.equals("phrase-source")) {
                        var matches = found.stream().filter(c -> c.at.isAfter(NOW)
                            && c.found.getStart() <= span.start && span.end <= c.found.getEnd()).toList();
                        if (matches.size() == 1) {
                            picked = matches.getFirst();
                            source = "InTime source " + picked.id;
                        }
                    }
                    if (span != null && picked == null) {
                        picked = best(find(time, lang));
                        if (picked != null) source = "InTime phrase";
                    }
                    if (picked != null) {
                        at = picked.at;
                        how = picked.how;
                    }
                } else {
                    var id = ID.matcher(time).matches() ? time : "";
                    var picked = found.stream().filter(c -> c.id.equals(id) && c.at.isAfter(NOW)).findFirst().orElse(null);
                    if (picked != null) {
                        at = picked.at;
                        how = picked.how;
                    }
                    source = picked == null ? "ID unresolved" : "InTime " + picked.id;
                }
                if (dual) {
                    var fields = dualFields.get(time);
                    time = fields.spoken + " | " + fields.json;
                }
                var placed = at == null ? null : Night.INSTANCE.place(at, how, NIGHT);
                results.put(new JSONObject().put("kind", "REMIND").put("text", remind.getWhat())
                    .put("when", time).put("source", source)
                    .put("at", placed == null ? JSONObject.NULL : placed.getAt().toString())
                    .put("check", check || placed == null || placed.getCheck()));
            }
        }
        return results;
    }

    public static void main(String[] args) throws Exception {
        var reader = new BufferedReader(new InputStreamReader(System.in));
        for (String line; (line = reader.readLine()) != null;) {
            var row = new JSONObject(line);
            var found = find(row.getString("note"), row.getString("lang"));
            if (row.has("answer")) row.put("actions", actions(row, found));
            else {
                var candidates = new JSONArray();
                for (var c : found) if (c.at.isAfter(NOW)) candidates.put(c.describe(row.getString("note")));
                row.put("candidates", candidates);
            }
            System.out.println(row);
        }
    }
}
