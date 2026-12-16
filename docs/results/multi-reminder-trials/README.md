# Cloud trials for matching reminders and times

Design and decisions are in [the saved design note](../../multi-reminder-design.md).
This is an offline experiment. It does not change note processing or schedule
real alarms.

## Routes

| Route | What ACTIONS returns | How a reminder time is selected |
| --- | --- | --- |
| json | Existing method F time fields | The app's current JSON parser and scheduling rules |
| phrase | Exact time words and an action label | InTime parses the phrase alone, after verifying it occurs once in the note |
| ids | Candidate ID or UNRESOLVED and an action label | InTime analyzes the full note before ACTIONS. The app looks up the returned ID. |
| ids-shuffled | Same instructions and IDs as ids | Present the same candidates in reverse order to test whether Gemma follows the IDs |

No fallback JSON is available to the two ID routes. ACTIONS can reword labels.
The replay does not guess an association from label similarity or proximity.
There is one ACTIONS generation per note per route, with no model cross-check
or retry. The proposal's suggestion UI is out of scope for this first timing
experiment.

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
