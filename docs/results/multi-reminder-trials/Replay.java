import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

import intime.FoundTime;
import intime.InTime;
import intime.Parts;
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

    static List<Candidate> find(String text, String lang, LocalDateTime now) {
        var results = new ArrayList<Candidate>();
        for (var found : InTime.analyse(text, lang, now).getTimes()) {
            var p = found.getParts();
            var withoutDuration = p.copy(p.getInSpan(), p.getDay(), p.getClock(), p.getPartOfDay(),
                p.getSameTime(), p.getAnchor(), null, p.getUntil(), p.getPast());
            if (found.getPast() || withoutDuration.isEmpty()) continue;
            var at = InTime.resolve(p, now).getStart();
            if (at == null) continue;
            var how = Night.INSTANCE.saidOf(p.getInSpan() != null,
                p.getDay() != null ? p.getDay() : p.getAnchor() != null ? p.getAnchor().getDay() : null,
                p.getClock(), p.getPartOfDay(), p.getSameTime());
            results.add(new Candidate("T" + (results.size() + 1), found, at, how));
        }
        return results;
    }

    static Candidate best(List<Candidate> candidates, LocalDateTime now) {
        Candidate best = null;
        for (var c : candidates) {
            if (best == null || c.found.getScore() > best.found.getScore()) best = c;
        }
        return best == null || best.at.isBefore(now.minusHours(1)) ? null : best;
    }

    record SourceSpan(int start, int end) {}

    static SourceSpan uniqueVerbatim(String note, String phrase) {
        if (phrase.isBlank()) return null;
        var pattern = Pattern.compile("(?<![\\p{L}\\p{N}])" + Pattern.quote(phrase) + "(?![\\p{L}\\p{N}])",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        var matches = pattern.matcher(note);
        if (!matches.find()) return null;
        var span = new SourceSpan(matches.start(), matches.end());
        return matches.find() ? null : span;
    }

    static boolean twoSourcePieces(String note, String phrase) {
        var cuts = SPACE.matcher(phrase);
        while (cuts.find()) {
            SourceSpan first = uniqueVerbatim(note, phrase.substring(0, cuts.start()));
            SourceSpan second = uniqueVerbatim(note, phrase.substring(cuts.end()));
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

    static Candidate spokenCandidate(String note, String lang, String words, List<Candidate> found,
                                     String gate, LocalDateTime now) {
        var phrase = words.trim().replace("?", "").trim();
        if (phrase.isEmpty() || phrase.equalsIgnoreCase("UNRESOLVED")) return null;
        boolean exact = uniqueVerbatim(note, phrase) != null;
        var candidate = best(find(phrase, lang, now), now);
        if (candidate == null) return null;
        boolean shared = !exact && gate.equals("pieces") && twoSourcePieces(note, phrase)
            && found.stream().filter(c -> c.at.equals(candidate.at)).count() == 1;
        if (!exact && !shared && !gate.equals("open")) return null;
        return candidate;
    }

    static Reading spoken(String note, String words, Candidate candidate, String gate) {
        if (candidate == null) return null;
        var phrase = words.trim().replace("?", "").trim();
        boolean exact = uniqueVerbatim(note, phrase) != null;
        String source = exact ? "InTime phrase"
            : gate.equals("pieces") ? "InTime two source pieces" : "InTime unchecked phrase";
        return new Reading(candidate.at, candidate.how, words.contains("?"), source);
    }

    static Reading modelTime(String note, String time, LocalDateTime now) {
        var fields = When.INSTANCE.fields(time);
        if (fields == null || fields.getEmpty()) return null;
        fields = When.INSTANCE.withSameTime(fields, note);
        var at = When.INSTANCE.at(fields, now);
        return at == null ? null : new Reading(at, Night.INSTANCE.saidOf(fields), true, "model JSON (review)");
    }

    record Dual(String spoken, String json) {}

    static Parts modelParts(String text, String lang, LocalDateTime now) {
        try {
            var raw = new JSONObject(text.replace("?", "").trim());
            if (!raw.has("day") && raw.has("weekday")) raw.put("day", raw.opt("weekday"));
            if (!raw.has("day") && raw.has("date")) raw.put("day", raw.opt("date"));
            for (String key : List.of("day", "part_of_day")) {
                if (raw.opt(key) instanceof String value) raw.put(key, value.toLowerCase(Locale.ROOT).trim());
            }
            if (raw.opt("day") instanceof String day && !day.isBlank()) {
                var canonical = InTime.analyse(day, lang, now).getParts().getDay();
                if (canonical != null) raw.put("day", canonical);
            }
            if (raw.opt("in") instanceof JSONObject offset) {
                for (String unit : List.of("weeks", "days", "hours", "minutes")) {
                    if (offset.opt(unit) instanceof Number n && n.doubleValue() != n.intValue()) return null;
                }
            }
            var parts = Parts.Companion.fromJson(raw.toString());
            return parts.isEmpty() ? null : parts;
        } catch (RuntimeException invalid) {
            return null;
        }
    }

    static String clockKey(String clock) {
        if (clock == null) return null;
        var m = Pattern.compile("^([01]?\\d|2[0-3])(?::([0-5]\\d))?$").matcher(clock);
        return m.matches() ? Integer.parseInt(m.group(1)) + ":" + (m.group(2) == null ? "00" : m.group(2)) : null;
    }

    static String explicitClock(Parts value) {
        String clock = clockKey(value.getClock());
        if (clock == null) return null;
        int split = clock.indexOf(':');
        int hour = Integer.parseInt(clock.substring(0, split));
        String part = value.getPartOfDay();
        if (hour >= 1 && hour <= 11) {
            if (part != null && List.of("evening", "afternoon", "night").contains(part)) hour += 12;
            else if (!"morning".equals(part)) return null;
        } else if (hour == 12 && "midnight".equals(part)) hour = 0;
        return hour + clock.substring(split);
    }

    static boolean same(String a, String b) { return a != null && a.equals(b); }
    static boolean conflicts(String a, String b) { return a != null && b != null && !a.equals(b); }
    static <T> T first(T a, T b) { return a == null ? b : a; }

    static int matchStrength(Parts model, Parts found) {
        if (model == null || model.getPast() || found.getPast() || model.getAnchor() != null
            || found.getAnchor() != null) return 0;
        if (model.getInSpan() != null || found.getInSpan() != null)
            return model.getInSpan() != null && model.getInSpan().equals(found.getInSpan()) ? 2 : 0;
        String aClock = clockKey(model.getClock()), bClock = clockKey(found.getClock());
        boolean clockMatch = same(aClock, bClock) || same(explicitClock(model), explicitClock(found));
        if (conflicts(model.getDay(), found.getDay()) || conflicts(aClock, bClock) && !clockMatch) return 0;
        int day = same(model.getDay(), found.getDay()) ? 1 : 0;
        int clock = clockMatch ? 1 : 0;
        // A part of day adds evidence only alongside an actual day or clock.
        return day + clock == 0 ? 0
            : 2 * (day + clock) + (same(model.getPartOfDay(), found.getPartOfDay()) ? 1 : 0);
    }

    static Map<ActionPrompt.Action.Remind, Candidate> pairJson(
            List<ActionPrompt.Action.Remind> reminders, List<Candidate> candidates, String lang, LocalDateTime now) {
        var upcoming = candidates.stream().filter(c -> c.at.isAfter(now)).toList();
        var fields = reminders.stream().map(a -> modelParts(a.getWhenText(), lang, now)).toList();
        int[][] scores = new int[reminders.size()][upcoming.size()];
        for (int i = 0; i < reminders.size(); i++)
            for (int j = 0; j < upcoming.size(); j++)
                scores[i][j] = matchStrength(fields.get(i), upcoming.get(j).found.getParts());
        Map<ActionPrompt.Action.Remind, Candidate> paired = new IdentityHashMap<>();
        for (int i = 0; i < reminders.size(); i++) {
            int best = 0, selected = -1;
            for (int j = 0; j < upcoming.size(); j++) {
                if (scores[i][j] > best) { best = scores[i][j]; selected = j; }
                else if (scores[i][j] == best) selected = -1;
            }
            if (selected < 0) continue;
            boolean reciprocal = true;
            for (int other = 0; other < reminders.size(); other++)
                if (other != i && scores[other][selected] >= best) reciprocal = false;
            if (reciprocal) paired.put(reminders.get(i), upcoming.get(selected));
        }
        return paired;
    }

    static Parts mergeParts(Parts local, Parts model) {
        if (model == null || local.getPast() || model.getPast()) return local;
        // Relative offsets and anchors form one meaning. Fill only missing calendar fields.
        if (local.getInSpan() != null || model.getInSpan() != null
            || local.getAnchor() != null || model.getAnchor() != null
            || local.getUntil() != null || model.getUntil() != null
            || local.getSameTime() || model.getSameTime()) return local;
        String modelClock = clockKey(model.getClock()) == null ? null : model.getClock();
        String part = model.getPartOfDay();
        if (part != null && !List.of("morning", "afternoon", "evening", "night", "noon", "midnight").contains(part))
            part = null;
        return local.copy(local.getInSpan(), first(local.getDay(), model.getDay()),
            first(local.getClock(), modelClock), first(local.getPartOfDay(), part), local.getSameTime(),
            local.getAnchor(), local.getDuration(), local.getUntil(), local.getPast());
    }

    static Reading merged(Candidate candidate, Parts model, boolean uncertain, LocalDateTime now, JSONObject output) {
        if (candidate == null || model == null) return null;
        Parts original = candidate.found.getParts();
        Parts combined = mergeParts(original, model);
        output.put("in_time_parts", new JSONObject(original.toJson()))
            .put("model_parts", new JSONObject(model.toJson()))
            .put("merged_parts", new JSONObject(combined.toJson()))
            .put("in_time_at", Night.INSTANCE.place(candidate.at, candidate.how, NIGHT).getAt().toString());
        var at = InTime.resolve(combined, now).getStart();
        if (at == null || at.isBefore(now)) return null;
        var how = Night.INSTANCE.saidOf(combined.getInSpan() != null,
            combined.getDay() != null ? combined.getDay() : combined.getAnchor() != null ? combined.getAnchor().getDay() : null,
            combined.getClock(), combined.getPartOfDay(), combined.getSameTime());
        return new Reading(at, how, uncertain, "InTime and model fields");
    }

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
                               List<Candidate> found, Dual pair, LocalDateTime now) {
        String note = row.getString("note"), route = row.getString("route"), time = action.getWhenText();
        Reading reading = null;
        Reading backup = null;
        var extra = new JSONObject();
        if (pair != null || route.startsWith("phrase")) {
            String words = pair == null ? time : pair.spoken;
            String gate = row.optString("gate", "pieces");
            var candidate = spokenCandidate(note, row.getString("lang"), words, found, gate, now);
            reading = spoken(note, words, candidate, gate);
            if (pair != null) {
                backup = modelTime(note, pair.json, now);
                extra.put("spoken", pair.spoken).put("time_json", pair.json)
                    .put("phrase_at", reading == null ? JSONObject.NULL : reading.placed().getAt().toString())
                    .put("json_at", backup == null ? JSONObject.NULL : backup.placed().getAt().toString());
                time = pair.spoken + " | " + pair.json;
                if (row.optBoolean("merge_fields")) {
                    var merged = merged(candidate, modelParts(pair.json, row.getString("lang"), now),
                        words.contains("?"), now, extra);
                    if (merged != null) {
                        reading = merged;
                        backup = null;
                    }
                }
            }
        } else {
            for (var c : found) {
                if (c.id.equals(time) && c.at.isAfter(now)) {
                    reading = new Reading(c.at, c.how, false, "InTime " + c.id);
                    break;
                }
            }
            if (reading == null && route.equals("ids-json")) backup = modelTime(note, time, now);
        }
        boolean conflict = !row.optBoolean("trust_in_time") && reading != null && backup != null
            && !reading.placed().getAt().equals(backup.placed().getAt());
        if (reading == null && backup != null) {
            reading = row.optBoolean("arm_json_backup") && !backup.at.isBefore(now)
                && pair != null && !pair.json.contains("?")
                ? new Reading(backup.at, backup.how, false, "model JSON (automatic backup)") : backup;
        }
        var placed = reading == null ? null : reading.placed();
        return extra.put("kind", "REMIND").put("text", action.getWhat())
            .put("when", time).put("source", reading == null ? "unresolved" : reading.source)
            .put("at", placed == null ? JSONObject.NULL : placed.getAt().toString())
            .put("check", !action.getSure() || conflict || reading == null || reading.check || placed.getCheck());
    }

    static JSONArray actions(JSONObject row, List<Candidate> found, LocalDateTime now) {
        String note = row.getString("note"), lang = row.getString("lang"), route = row.getString("route");
        boolean dual = route.equals("spoken-json") || route.equals("json-spoken");
        var dualFields = new HashMap<String, Dual>();
        String answer = row.getString("answer");
        if (dual) answer = dualInput(answer, route.equals("spoken-json"), dualFields);
        var parsed = PARSER.check(PARSER.parse(answer, 0), note, List.of());
        var reminderRows = parsed.stream().filter(ActionPrompt.Action.Remind.class::isInstance)
            .map(ActionPrompt.Action.Remind.class::cast).toList();
        int reminders = reminderRows.size();
        Candidate single = reminders == 1 && !row.optBoolean("ignore_single_override") ? best(found, now) : null;
        boolean merge = row.optBoolean("merge_fields");
        var pairs = merge && route.equals("json") && single == null
            ? pairJson(reminderRows, found, lang, now) : Map.<ActionPrompt.Action.Remind, Candidate>of();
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
                if (dual && row.optBoolean("json_field_only") && single == null) {
                    var fields = dualFields.get(time);
                    var model = modelTime(note, fields.json, now);
                    var placed = model == null ? null : model.placed();
                    results.put(new JSONObject().put("kind", "REMIND").put("text", remind.getWhat())
                        .put("when", fields.json).put("source", "model JSON field")
                        .put("at", placed == null ? JSONObject.NULL : placed.getAt().toString())
                        .put("check", placed == null || fields.json.contains("?") || placed.getCheck()));
                    continue;
                }
                if (merge && (route.equals("json") || dual && single != null)) {
                    var candidate = single != null ? single : pairs.get(remind);
                    String rawJson = dual ? dualFields.get(time).json : time;
                    var audit = new JSONObject();
                    var merged = merged(candidate, modelParts(rawJson, lang, now),
                        !remind.getSure() || rawJson.contains("?"), now, audit);
                    if (merged != null) {
                        var placement = merged.placed();
                        results.put(audit.put("kind", "REMIND").put("text", remind.getWhat())
                            .put("when", rawJson).put("source", merged.source)
                            .put("at", placement.getAt().toString()).put("check", merged.check || placement.getCheck()));
                        continue;
                    }
                }
                if (single == null && (row.has("gate") && route.startsWith("phrase")
                    || dual || route.equals("ids-clean") || route.equals("ids-json"))) {
                    results.put(followup(row, remind, found, dualFields.get(time), now));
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
                        at = When.INSTANCE.at(fields, now);
                        how = Night.INSTANCE.saidOf(fields);
                    }
                    check |= reminders == 1; // both test languages are supported by InTime
                    source = "model JSON";
                } else if (route.startsWith("phrase")) {
                    SourceSpan span = uniqueVerbatim(note, time);
                    Candidate picked = null;
                    source = "phrase unresolved";
                    if (span != null && route.equals("phrase-source")) {
                        var matches = found.stream().filter(c -> c.at.isAfter(now)
                            && c.found.getStart() <= span.start && span.end <= c.found.getEnd()).toList();
                        if (matches.size() == 1) {
                            picked = matches.getFirst();
                            source = "InTime source " + picked.id;
                        }
                    }
                    if (span != null && picked == null) {
                        picked = best(find(time, lang, now), now);
                        if (picked != null) source = "InTime phrase";
                    }
                    if (picked != null) {
                        at = picked.at;
                        how = picked.how;
                    }
                } else {
                    var id = ID.matcher(time).matches() ? time : "";
                    var picked = found.stream().filter(c -> c.id.equals(id) && c.at.isAfter(now)).findFirst().orElse(null);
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

    record Fixture(String text, String lang, LocalDateTime now) {}

    public static void main(String[] args) throws Exception {
        var reader = new BufferedReader(new InputStreamReader(System.in));
        var candidatesByFixture = new HashMap<Fixture, List<Candidate>>();
        for (String line; (line = reader.readLine()) != null;) {
            var row = new JSONObject(line);
            var now = row.has("now") ? LocalDateTime.parse(row.getString("now").replace(' ', 'T')) : NOW;
            var fixture = new Fixture(row.getString("note"), row.getString("lang"), now);
            var found = candidatesByFixture.computeIfAbsent(fixture, f -> find(f.text, f.lang, f.now));
            if (row.has("answer")) row.put("actions", actions(row, found, now));
            else {
                var candidates = new JSONArray();
                for (var c : found) if (c.at.isAfter(now)) candidates.put(c.describe(row.getString("note")));
                row.put("candidates", candidates);
                if (row.optBoolean("classify_input")) {
                    var analysed = InTime.analyse(row.getString("note"), row.getString("lang"), now);
                    row.put("time_only", !analysed.getUnits().isEmpty() && analysed.getUnits().stream()
                        .allMatch(u -> u.getKnown() || u.getKind().name().equals("PUNCT")));
                }
            }
            System.out.println(row);
        }
    }
}
