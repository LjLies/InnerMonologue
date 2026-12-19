# Second cloud comparison

The [summary](summary.md) compares the original 46 notes, with an additional
[eight-note English and Italian label probe](label-report.md). The
[main per-note report](report.md) shows the spoken words, returned fields,
and timing results. The [system prompts](prompts.json), [model settings](run.json),
and [full responses](results.jsonl) record the exact inputs and outputs used.

## What changed when only the transcript check changed

The original answers produced 53 correct alarms, two wrong alarms, and
14 unnecessary reviews with the strict check. The two-piece check recovered
10 correct alarms without adding a wrong or extra one. This includes both
Anna-and-cat notes. With no source requirements the same answers recovered
four more correct alarms and removed the four remaining unnecessary reviews.
It also turned the Italian standalone “Ricordami un'ora prima” label into
an extra alarm at 14:00 on December 10 (case `i09`). The time is the correct
lead time for the dentist. The reminder text omits the dentist and fails
the expected action label. The open check accepts the phrase's InTime
reading without comparing it to the full-note times.

The original wording with the two-piece check outscored the three new
spoken-time instructions. The eight-note label probe found the same nine
complete labels out of 16 for the original and revised label rule using
the same time wording. Both retained some vague pronouns. In one Italian
note the revised rule attached “send it” to the cracked glass instead of
the photo of it.

The shorter ID prompt improved on the original ID prompt. With the optional
JSON fallback, Gemma never emitted JSON on the main battery. It sometimes
chose a valid but unrelated ID, so the app had no fallback field to use.

JSON first outperformed spoken time first on correct alarms, unnecessary
reviews, and wrong review prefills. Both field orders missed 10 expected
reminders. Gemma emitted five reminder lines without the required three
fields with spoken time first, and eight with JSON first. In the filter
notes the JSON-first prompt put the reminder text in a JSON object and
omitted the other fields. The replay discarded those rows.

The original phrase prompt and the two-piece check gave the strongest
balance in this battery. It scheduled 63 correct alarms, with two wrong
alarms and four unnecessary reviews. Current JSON gave 60 correct alarms,
nine wrong or extra alarms, and one unnecessary review. Removing the six
ambiguous-time notes still favored the two-piece check on both correct and
wrong alarms, with three additional unnecessary reviews.

## Direction for further testing

Carry forward the original phrase prompt with the two-piece transcript
check. Exact unique phrases go straight to InTime. A composed phrase must
contain two unique pieces of the transcript and resolve to exactly one
full-note candidate time. Keep the open check as a comparison.

The three-field format produced too many missed reminders, malformed rows,
and reviews to carry forward. [Replaying the same responses](summary.md#three-field-timing-policy-replay)
with InTime preferred even on disagreement recovered three to four correct
alarms per format and added three wrong alarms per format. The original
disagreement review used InTime's time as the prefill. Disagreement itself
does not identify the right interpretation. Automatically arming the JSON
fallback also produced more wrong or extra alarms than the phrase route.

## Spoken words and the transcript check

All three wording variants keep relative times as spoken and ask for enough
detail to describe the time, without a specific rule about days.

| Route | Change |
| --- | --- |
| `phrase-complete` | Use the speaker's complete time words to describe when the reminder should ring. |
| `phrase-details` | Use the speaker's time words with all the available details needed to tell when the reminder should ring. |
| `phrase-standalone` | Use the speaker's own time words to describe when the reminder should ring on its own. |
| `phrase-label` | Keep the `phrase-standalone` time rule. Ask for a reminder that makes sense on its own, name what a pronoun refers to when clear, and omit lead-ins such as “remind me.” |

The replay varies the transcript check independently using the original phrase
answers. The strict check accepts a single contiguous occurrence. The
two-piece check also accepts a phrase composed of two unique non-overlapping
source pieces when its resolved timestamp equals exactly one candidate from
InTime's full-note reading. The open check accepts any phrase InTime can parse.
The two-piece check verifies the words and time. A valid time can still belong to
a different action. The phrase wording runs use the two-piece check.

The same standalone-label instructions appear in both three-field prompts.
The targeted labels probe compares them with the same phrase prompt before and
after the label change. Its expected labels require an action and a useful
referent where both are available from the note. Each note has two reminders,
and the matching ignores their order and alarm times.

## Choosing the time

| Route | Format and replay policy |
| --- | --- |
| `ids-clean` | Return the matching ID or UNRESOLVED. The ID instructions omit references to time JSON. |
| `ids-json` | Return the matching ID, model JSON for an unmatched time, or UNRESOLVED. A JSON time can prefill review. |
| `spoken-json` | Always return spoken time, time JSON, then reminder text. |
| `json-spoken` | Always return time JSON, spoken time, then reminder text. |

The two three-field prompts differ in field order and the matching order of
instructions and examples. The replay tries the spoken phrase with the two-piece
check. A usable JSON time can prefill review when the phrase fails. If both
readings resolve and disagree after night-hour adjustment, review is prefilled
with the InTime reading. No fallback or disagreement arms an alarm by itself.
The report counts whether each available review prefill is correct.

The baseline and the new routes preserve the earlier full-transcript InTime
override when exactly one reminder survives filtering. This can affect a note
whose two reminders were merged. Three-field rows must contain three fields
and a nonempty plain-text label. The current app's parser and reminder filter
otherwise continue to apply in replay.

## Reproduce

From the repository root, initialize the InTime submodule and compile the app
and library as described in the [first comparison](../README.md). Use the same
LiteRT-LM environment, model, and JSON-java jar.

```bash
trial_dir=docs/results/multi-reminder-trials
python3 "$trial_dir/run.py" --model "$model_file" --json-jar "$json_jar" \
  --cache "$model_cache" --out "$trial_output" \
  --routes phrase-complete phrase-details phrase-standalone phrase-label \
    ids-clean ids-json spoken-json json-spoken
python3 "$trial_dir/run.py" --model "$model_file" --json-jar "$json_jar" \
  --cache "$model_cache" --out "$trial_output/labels" \
  --cases "$trial_dir/followup/labels.jsonl" \
  --routes json phrase-standalone phrase-label spoken-json json-spoken
python3 "$trial_dir/followup_score.py" --json-jar "$json_jar" \
  --run "$trial_output" --out "$report_output"
python3 "$trial_dir/score.py" "$trial_dir/cases.jsonl" "$report_output/results.jsonl" \
  --report "$report_output/report.md"
python3 "$trial_dir/score.py" "$trial_dir/followup/labels.jsonl" "$report_output/label-results.jsonl" \
  --report "$report_output/label-report.md"
```

This comparison runs ACTIONS once per note per prompt. It does not change app
behavior, run TIDY routing, or set device alarms.
