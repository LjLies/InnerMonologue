# Context shared by several actions

The app should extract distinct actions and write each so it is useful on its
own. A shared noun can come from another action, a different sentence, or a
clarification later in the note. An unclear reference should remain unclear
when the note supplies no referent. The wording must also preserve the kind
of action and, for reminders, the time the speaker gave.

The evaluation uses the app's pinned Gemma 4 E2B with LiteRT-LM 0.20.1 on CPU,
greedy sampling and a 4096-token context. It compares the pre-change method F
prompt, the three [earlier prompt variants](../standalone/README.md), and
general-purpose instructions and examples. The candidate prompts are in
[prompts.json](prompts.json), and [evaluate.py](evaluate.py) builds the full
system prompt for each candidate.

The [24 development notes](cases.jsonl) cover attached Italian pronouns,
English pronouns, contextual references without a pronoun, shared shopping
verbs, actions that combine a to-do and a reminder, and notes that should
produce no action. The [12 holdout notes](holdout.jsonl) were set aside from
prompt writing. [Six forward-reference notes](later-context.jsonl) compare
“named earlier” with “named elsewhere.” Each of those two prompts is otherwise
identical. The existing 68-note battery checks expected action grouping after
the app's parser and filter. Its group score does not detect a missing list
item or a changed alarm. Reminder time comparisons therefore use the app's
`When` and `Night` code at a fixed recording time (2026-12-10 15:20) and
report each change independently of the group score. These are model-derived
times before InTime can override the time of a single reminder.

## Reproducing the evaluation

From a scratch directory with the pinned model named `gemma.litertlm` and
`litert-lm==0.20.1` installed, run the absolute path to `evaluate.py` with
a suite name and the desired variant names. For example, use
`evaluate.py later split_protect elsewhere`. The output is append-only and
the suite skips recorded case and variant pairs. For group scores and
model-derived times, compile the app with `./gradlew :app:compileDebugKotlin`
and run `compare.py` with a JSON-java jar (tested with version 20250517),
the existing `../standalone/answers.jsonl`, and the new response files.

## Selection and regressions

The ordinary method F extraction call uses the `elsewhere` system prompt for
every transcript. It replaces the prior phrase-based selection with one
general instruction and two examples. It has no additional inference call.
Tidy-up, alternate timing methods and manual count-hinted expansion retain
their existing prompts. We tested the new system with the expansion hint,
but kept the original there after seeing time-field changes on the paired
clock cases.

| Prompt | Expected grouping on the 68 existing cases |
| --- | ---: |
| Original method F | 55 |
| Earlier standalone rule (A), applied to all cases | 57 |
| Earlier explicit-subject rule (B), applied to all cases | 56 |
| Earlier bilingual examples (C), applied to all cases | 55 |
| New split-action instructions | 59 |
| New split-action instructions with explicit reminder preservation, “earlier” | 59 |
| Selected wording with explicit reminder preservation, “elsewhere” | 58 |

The selected wording produced complete, usable results on 15 of 24
development notes and 6 of 12 holdout notes, compared with 6 of 24 and 2 of 12
for original method F. These are manual checks of the filtered output against
the intended actions, including whether the references make sense, whether
the reminder is retained, and whether extra actions were added. It separated
the budget spreadsheet tasks, named the broken lock in both actions, and
split the shopping lists in both languages. Short Italian follow-ups still
often retain an attached pronoun or vague phrase. Some variants also invented
to-dos for the printer that had run out of toner, a failure shared with the
original prompt.

“Earlier” and “elsewhere” produced identical answers on the six matched
forward-reference probes. Both named the telescope and bicycle in the
follow-up actions. Both left the refund detached from its subject and dropped
the reason for thanking someone. We chose “elsewhere” because it describes the
intended behavior and the wider runs kept weekday-only alarms usable. The
“earlier” version returned `"clock":"any"` for both weekday alarms in a6.
The shorter split-action variant also lost a reminder in en10 and imported a
referent from an example in it8.

| Broad case | Model-derived time change under the selected prompt |
| --- | --- |
| r5, shopping “at six” | Drops the inferred morning qualifier. InTime independently reads this single reminder as 18:00 in both builds. |
| a6, rent Monday and insurance Wednesday | Gives 09:00 on the specified weekdays, compared with the original invented midnight times. |
| a10, call Marta “alle tre” and go to the post office “alle cinque” | Leaves the hours bare. The app interprets them as 15:00 and 17:00, whereas the old model added morning. At the audit recording time of 15:20, the two next occurrences land on different dates. |
| a16, take the car to the shop Thursday and collect it Friday | Leaves the clocks unspecified, allowing the default 09:00 instead of midnight. The label “Ritirare la macchina” still does not name the shop. |

The broad score gains a2, a17 and a18 (separates lists) and n19 (drops a
task belonging to someone else). It loses t7, the bathroom lightbulb. Gemma
echoes the original words, which the app's existing filter drops. Group scoring
also misses an extra “Fare la spesa” heading emitted as an action in a14.
In the holdout, several follow-ups still ended with “that,” “the same issue”
or another vague reference. The English correction “tea, no wait, coffee and
sugar” still brings back tea when given the expansion hint in either system.

[Raw development outputs](probe-answers.jsonl) ·
[Regression outputs](regression-answers.jsonl) ·
[Holdout and forward-reference outputs](held-answers.jsonl) ·
[Expansion comparison outputs](expansion-answers.jsonl)

## Retired scratchpad experiment

Prompt K (`key_details`) asked Gemma to emit a `CONTEXT:` line before the
actions. The app discarded that line. In en5 the prompt resolved “the former”
to the parking pass instead of the library books. Removing the scratchpad
instruction and its matching lines in the examples recovered the correct
referent in a replay. Five additional checks showed no clear advantage for
keeping the scratchpad. K is retired from further evaluation. Its exact
wording and original outputs remain in the comparison. The runner's
`--include-retired` option allows reproducing the historical result.
