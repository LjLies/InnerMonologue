# Cloud trials for matching reminders and times

Design and decisions are in [the saved design note](../../multi-reminder-design.md).
This offline experiment replays the app's timing decisions without changing
note processing or scheduling real alarms. See the [per-note report](report.md),
[exact system prompts](prompts.json), [requests and responses](results.jsonl),
and [model configuration](run.json).

The [second comparison](followup/README.md) tests the two three-field orders,
optional JSON after ID matching, simpler spoken-time instructions, and a
transcript check that can accept two separate pieces of the original wording.

## Routes

| Route | What ACTIONS returns | How a reminder time is selected |
| --- | --- | --- |
| json | Existing method F time fields | The app's current JSON parser and scheduling rules |
| phrase | Exact time words and an action label | InTime parses the phrase alone, after verifying it occurs once in the note |
| phrase-source | Reuses the phrase responses | If exactly one InTime candidate contains the unique copied source span, use its time. Otherwise parse the phrase alone. |
| ids | Candidate ID or UNRESOLVED and an action label | InTime analyzes the full note before ACTIONS. The app looks up the returned ID. |
| ids-shuffled | Same instructions and IDs as ids | Present the same candidates in reverse order to test whether Gemma follows the IDs |
| ids-context | Candidate ID or UNRESOLVED, with surrounding words shown | Show five words of the original note on each side of the bracketed time span to help Gemma associate it with the action |

The ID routes use IDs alone. ACTIONS can reword labels. The app looks up a
returned ID directly. For the phrase-source replay it uses exact containment
of the copied time words in an InTime source span. There is one ACTIONS
generation per note per prompt route, with no model cross-check or retry.
The proposal's suggestion UI is out of scope for this first timing experiment.

## Findings

The phrase prompt produced the fewest wrong or extra alarms, two versus nine
for JSON. It also sent 14 otherwise schedulable reminders to review, versus
one for JSON. Looking up exact copied phrases in the full-note InTime spans
did not change any outcome. In both shared-day examples, Gemma combined
“tomorrow” with a clock from another part of the note, so the resulting phrase
had no exact source span to look up.

The ID routes produced six to eight wrong or extra alarms. With the
surrounding words shown, the ID route produced 62 correct alarms versus
60 for JSON on all 46 notes. With the six ambiguous-time notes excluded,
it produced 51 versus 52, with eight wrong or extra alarms versus seven.
Neither ID wording improved on the baseline enough to justify rollout or
a fallback JSON field in this round.

- InTime supplied 64 of the 70 distinct expected timed alarms. It lost the
  first alarm when two reminders used the same clock on different dates
  (`e03`, `i03` and `p05e`). It also lost the corrected 09:00 time in
  both bin examples (`e12`, `i12`). In the Christmas Eve note (`i10`),
  it interpreted 10:00 as 22:00 even when Gemma repeated the time accurately.
  InTime marks December 24 as a holiday eve. For a clock between 1 and 11
  with no stated part of day, the holiday-eve rule supplies “evening,” and
  the resolver adds 12 hours. The rule also applies to the explicitly
  written `10:00` in this case.
- A valid ID can still be wrong. In `e08`, Gemma gave the technician-dependent
  boiler reminder the dog's 18:00 alarm. In `i11`, showing the candidates in
  reverse order changed the evening pill from tonight to tomorrow. The
  candidate IDs and their times were identical in both presentations.
- InTime calculated 14:00 for the lead time in both dentist notes (`e09`,
  `i09`). With surrounding words, Gemma paired the English time with the
  dentist. In Italian it still emitted “Ricordami un'ora prima” by itself.
  Correct time parsing and an understandable reminder label are separate
  requirements.

## Scope and reproducibility

The 46 hand-labeled notes cover English and Italian, including the six earlier
phrase-copy probes. They share the fixed recording time 2026-12-09 15:20 and
the default 23:00–07:00 night window. The scorer also reports metrics with
the ambiguous bare-clock probes removed. Expected labels are checked
independently of time and row order. Review ambiguous label matches manually.

The JVM replay imports the app's ActionPrompt parser and filter, InTime,
When and Night from the project. It replays the scheduling decision after
ACTIONS and retains the original full-note InTime override when exactly one
accepted reminder survives, in all four routes. If a route merges two
reminders, that single override can still pick one time and does not restore
the missing action. Reviews with no candidate show a null time in the results
rather than the app's placeholder date and clock. TIDY count routing,
database writes, card pin state and notifications are outside this harness.
Keep those distinctions when interpreting a potential alarm in the report.

Source for the baseline is main at 6ba5467, with InTime at f24c846.
The tests use the pinned Gemma 4 E2B on LiteRT-LM 0.20.1 CPU, greedy
sampling and a 4096-token context.

From the repo root, after initializing InTime and running
`./gradlew :app:compileDebugKotlin :intime:jar`, run with the pinned
`gemma.litertlm` file, the LiteRT-LM Python environment, and JSON-java
(tested with 20250517):

```sh
python3 docs/results/multi-reminder-trials/run.py \
  --model /path/to/gemma.litertlm --json-jar /path/to/json-20250517.jar \
  --cache /path/to/model-cache --out /path/to/trial-output
python3 docs/results/multi-reminder-trials/score.py \
  docs/results/multi-reminder-trials/cases.jsonl /path/to/trial-output/results.jsonl \
  --report /path/to/report.md --details /path/to/scored.jsonl
```

The runner records exact prompts and request text and resumes existing
case/route pairs only when the prompt and input still match.
