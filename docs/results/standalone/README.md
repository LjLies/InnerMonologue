# Standalone action wording and list expansion

Gemma 4 E2B ran on CPU with LiteRT-LM 0.20.1, greedy sampling and a 4096-token
context. The run used 344 requests. Four prompt variants each saw the existing
68-note English and Italian battery and 12 notes with references such as “it”
and “al riguardo.” Eight expansion cases each ran without a hint, with the
app's count hint, and with an alternate hint that emphasizes corrections.

[The comparison](comparison.md) shows the app-filtered outputs across the
68-note battery. [The raw responses](answers.jsonl) include the extra cases
and the exact user messages. The scores count matches to the expected group
(none, single to-do, single reminder, or multiple actions). They do not measure
the accuracy of reminder times or every item in a list.

| Prompt | Group matches out of 68 | Changes against baseline |
| --- | ---: | --- |
| App baseline | 55 | |
| Standalone rule | 57 | Gains n3 and a18 |
| Explicit subject | 56 | Gains n19 and a18, loses t7 |
| Bilingual examples | 55 | Gains a18, loses a14 |
| Standalone rule on ordinary extraction for notes outside the reminder-language check | 57 | Gains n3 and a18 |

The standalone rule recovered “Do something about the leaking roof” in the
English case s1. In the Italian case s3 it grouped the landlord call and the
follow-up into a single task. The explicit-subject variant lost the Italian
bathroom lightbulb (t7) after filtering, and the bilingual examples lost the
Italian grocery list (a14). Both also changed the English flat-tyre reminder
to “Fix it” (s7).

The standalone rule changed reminder fields when used without the reminder
check. In a10 (“Ricordami alle tre di chiamare Marta e alle cinque di andare
in posta”), the baseline added “morning” for both hours. The standalone
rule left the hours bare, which the app reads as 15:00 and 17:00. Afternoon
fits the context and the transcript gives neither part of day. With the
default night window the morning values require review, so this also affects
whether the app can schedule directly. In a6 (rent on Monday and insurance
on Wednesday), the baseline inserted midnight and the variant inserted
“morning.” In a16 (take the car to the tyre shop Thursday and collect it
Friday), the variant left the clocks out. Both weekday-only cases move from
midnight to 09:00. The draft uses the existing reminder prompt for these
notes while the time changes can be tested independently.

Every variant missed n6, n12, n14, n21, n22, n25, r6, t8, a2 and a17. In r6
the app filter misses “Don't let me forget.” In t8, “Devo ricordarmi di
rinnovare l'abbonamento della palestra” produces a to-do that repeats the note,
so the app filter discards it. All variants bundled the items in a2 (painting supplies) and a17
(hardware).

Both count hints separated milk, bread and butter in Italian and English.
Both brought back tea in “I need tea, no wait, coffee and sugar.” Both handled
the Italian correction in the parallel case. The app keeps the original
count hint for expansion retries.

## Reproducing the run

Install `litert-lm==0.20.1` and use the Gemma model pinned in
`app/src/main/java/io/github/ljlies/innermonologue/ai/Model.kt`. In a scratch
directory, place the model at `gemma.litertlm` and run the absolute path to
`evaluate.py`. It appends responses to `answers.jsonl` and resumes from existing
trial IDs. To regenerate the filtered report, run `./gradlew
:app:compileDebugKotlin` from the repository root, then run `python3 score.py`
from this directory with the Gradle cache and Java available in the environment.

## Short English follow-ups

A follow-up such as “Do something about it” can lose its referent or disappear
as a separate task under the standalone rule. The app uses the previously
tested explicit-subject wording (B) for this phrasing in ordinary method F
to-do extraction. It retains the original reminder prompt and the existing
expansion prompt. The other to-do notes still use the standalone rule (A).

The [follow-up probes](followup-answers.jsonl) cover nine public notes under
all four prompts. A left the dangerous-crossing item as “Do something about
it.” B and C both named the crossing. B kept both tasks and named the subject
in all five public English two-task follow-up notes. When the note gave no
subject, B left “it” alone. The bilingual-examples wording (C) also passed the
five two-task probes. B is shorter and scored better than C when each was
applied across the broader battery.

The 68 original cases use the same prompts they did before this change and
still score 57/68 with the selected routing. The scoring script now queries the
compiled app to determine the selected prompt. To repeat the follow-up probes,
run `followups.py` from the scratch directory with the model.
