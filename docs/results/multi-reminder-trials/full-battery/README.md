# Full reminder battery and field merge

The [completed report](results.md) covers all 2,063 inputs across six
prompts. We verified 12,378 unique replies and 22,693 timing-policy replay
rows. Keep the current app timing behavior. The whole-note field merge
was feasible without an additional model call, but it reduced correct
alarms in the labelled app notes from 131 to 126 and reference-time hits
in the InTime note fixtures from 116 to 101.

## Inputs

The frozen inventory contains 2,063 note-like texts. It includes all 731
recoverable InnerMonologue notes and 1,332 additional InTime fixtures.
There were 727 InTime-only inputs excluded as bare time expressions.
The initial filter used InTime's token classification, retained explicit
reminder wording, and kept uncertain notes in the run. The two original
repository corpora overlap on two texts. An input may be ambiguous about
whether it is a note or an expression, and saved results cannot account
for unsaved sessions.

The local manifest preserves note wording, fixture recording times,
languages, and any available reference data. Some notes came from private
runs and have no public transcript. The raw full-battery corpus and outputs
stay in the workspace. The public report contains aggregate counts and
examples already present in the repository.

There are six Gemma prompts. The app JSON prompt, original copied-word
prompt, permission to join time words, standalone reminder text wording,
short ID prompt, and JSON-first three-field prompt. The different phrase
checks and merge rules reuse those replies. A past reply can be reused
when the model, settings, complete system prompt, and complete request
match. The JVM uses the same pinned InTime library as the earlier runs.
InTime fixture notes use their original recording times.

The app comparison has 174 notes with saved action and time labels.
InTime's fixtures describe a reference time but generally have no expected
app action text. The time-reference comparison uses notes with an explicit
reminder request and a recorded reading. It scores whether the time
appears, with other alarms counted separately. Unlabelled notes contribute
output counts and cases for review. They do not contribute to an accuracy
score. The app's current action filter is still in the replay, so results
for languages its reminder filter misses also reflect that limitation.

## Where merging is possible

- The shipped JSON response plus one reminder from the whole transcript
  already supplies both readings. The single-reminder shortcut assumes
  the two readings refer to the same action.
- With several reminders, pair the whole-note InTime candidates to each
  Gemma JSON. Require a common day, clock or relative offset. A shared
  part of day adds evidence alongside a common day or clock. Reject pairs
  that disagree on a stated day or clock. Require a unique best match from
  both the Gemma action and the InTime candidate. Leave unpaired actions
  to the existing JSON behavior. Normalize a day such as `venerdì` to
  `friday` before comparing. Compare explicit clock equivalents such as
  7 PM and 19:00 as the same clock, without assuming AM or PM to make a match.
- The three-field format supplies a time phrase and JSON on the same row.
  Both can be read even when the phrase and JSON yield different times.
  The replay still records missing or malformed rows.
- Phrase-only and ID-only replies provide no Gemma JSON to fill fields.
  The earlier ID-or-JSON prompt yielded either a candidate or a JSON reply.
  A candidate-plus-JSON prompt could provide both, but is unnecessary to
  test the whole-note pairing proposal.

For a matched pair the replay preserves InTime's present fields and fills
missing day, clock or part of day from Gemma. Relative offsets, anchors,
same-time instructions and endpoints stay together. This avoids combining
a new absolute time with a relative instruction. A merge that cannot
resolve in the future falls back to the original path. This is a research
replay, with no change to production timing.

## Early checks on saved replies

The [replay of the original 46 notes and 119 older notes](saved-replies.md)
uses only previously generated replies. Field pairing and merging into the
existing JSON replies tied the existing route on the 46 notes. On the 119
older notes it gave 56 correct alarms, three wrong-time alarms and two
extra alarms. The existing route gave 61, two and two respectively.

The three-field route can benefit from filling a missing field. In the
basil example, the copied time resolved to 18:00 that day and Gemma's
`"day": "tomorrow"` moved it to the correct 18:00 the following day. The
existing JSON route can also import a wrong value. In the Italian vehicle
tax example, the two readings agreed on Saturday and 8:30. Gemma added
`"part_of_day": "evening"`, moving InTime's 08:30 to 20:30.

On completing all 731 app notes, the JSON-route merge changed five alarms
among the 174 labelled app notes. Manually checking those five outputs:

- “At six” for purchasing groceries and “alle cinque” for calling mum
  acquired an unsupported morning qualifier. Both went into night-hours
  review instead of arming at 18:00 and 17:00 respectively.
- In “at ten to six” for finishing meeting notes, Gemma read the clock
  as 10 and supplied “morning.” Keeping InTime's correct 5:50 clock but
  borrowing the qualifier still turned 17:50 into a 05:50 review.
- In the bank, dentist and bread note, the whole-note InTime reading
  attached “evening” to 11. That overrode Gemma's correct morning
  qualification and turned the dentist's 11:00 into a 23:00 review.
- A bill reminder specified December 15 without a clock. Importing
  “afternoon” changed the app's default from 09:00 to 15:00. The benchmark
  expects the default. There is no literal 09:00 in the note.

On the first 46 notes, looking only at the two JSON formats, the three
additional wrong or extra alarms were on three distinct notes. A paired
resampling interval spans 0 to 7 additional alarms per 46 notes and an
exact sign-flip test gives 0.25. The wider report resamples by note so
multiple reminders in a note travel together. The test notes are not a
random sample of usage.

## Resume and inspect the run

The local workspace directory is
`/workspace/scratch/multi-reminder-full`. The two cohort files are
`inner.jsonl` and `intime-battery.jsonl`. Verify them with
[`manifest.sha256`](manifest.sha256). Each cohort appends replies to its own
`raw.jsonl`. The runner checks the saved prompt and request before reusing
a reply. It tests all prompts for one batch at a time so paired results
become available before every input finishes.

With the same Python environment and Gradle app classes as the earlier
runs, resume either cohort with:

```bash
trial_dir=docs/results/multi-reminder-trials
python3 "$trial_dir/run.py" --model "$model_file" --cache "$model_cache" \
  --json-jar "$json_jar" --out "$scratch/inner" --cases "$scratch/inner.jsonl" \
  --cycle-size 64 --routes json phrase phrase-join phrase-label ids-clean json-spoken
python3 "$trial_dir/full-battery/analyse.py" --scratch "$scratch" \
  --json-jar "$json_jar" --out "$scratch/analysis"
```

For the InTime cohort use `intime` for the output directory and
`intime-battery.jsonl` for the cases. The report uses only inputs that have
replies for all six prompts. It does not publish private raw transcripts.
