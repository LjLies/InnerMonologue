# Wider check of reminder extraction

This follow-up compares the current JSON response with the original spoken
phrase prompt, two alternative wordings, and the shorter ID prompt. The
phrase prompts use the same Gemma responses for both the two-piece check
and the open check. The replay preserves the existing whole-note InTime
override when exactly one reminder survives filtering.

## Result

The [score tables](summary.md) and [older per-note replies](older-report.md)
show a tradeoff on the 119 notes. Current JSON gave 61 correct alarms,
four wrong or extra alarms, and nine unnecessary reviews. The original
phrase prompt with the open check gave 65 correct, nine wrong or extra, and
zero unnecessary reviews. The phrase prompt that asks for understandable
reminder text gave 67 correct, eight wrong or extra, and zero unnecessary
reviews with the open check. It also improved correct to-dos from 55 to
61, with 28 extra to-dos versus 26 for current JSON.

The phrase prompts did not consistently preserve shared days or implied
units. In “Ricordami domani alle 9 di chiamare la banca, alle 11 di andare
dal dentista e la sera di comprare il pane,” the copied “la sera” could
schedule tonight. In “Ricordami fra dieci minuti di girare l'arrosto, fra
venti di toglierlo, e stasera alle nove di chiamare Luca,” the new wording
could return just “fra venti,” which scheduled 20:00 for taking out the
roast instead of 15:40. Both fragments occur in the notes, so the two-piece
check also admits them. Keep current JSON in production while testing
how to preserve the context needed to interpret copied phrases.

## Source notes and what counts as success

The 119 English and Italian notes include the 68 list and routing cases,
13 earlier ACTIONS cases, 16 samples from the timing battery, 12 earlier
reference-resolution holdouts, and 10 multiple-reminder notes from G8.
Sources and expected actions are in [the fixture generator](make_cases.py).
For the timing samples we use relative or day-part expressions and move
the original fixed recording clock and expected dates back one day to
match this replay. The remaining targets are hand-labelled for the same
fixed Wednesday afternoon. The report shows a separate view excluding
notes whose time wording admits multiple readings.

These cases test ACTIONS, including no-action notes, ordinary to-dos,
and reminders. They do not measure TIDY routing. The action-text matcher
requires terms from each expected label. It cannot judge how easily the
speaker would recover a missing referent from another named object. The
score shows separately when an alarm has the time of a missed reminder
but its text does not match the expected action.

## New wording

The new phrase instruction, including the common missing-time rule, is:

> For "when", copy the speaker’s time words. You can join time words from separate parts of the note. Keep relative times in the speaker’s words. Write UNRESOLVED for time words the note does not supply.

It keeps the original instructions for the visible reminder text. The
other variant keeps its existing spoken-time rule and asks Gemma to name
what a pronoun refers to when the note makes it clear.

On the first 46 notes, the new permission with the open check had 67
correct alarms, two wrong alarms, and zero unnecessary reviews. On the
original dentist note it wrote `Domani alle 14:00 | dentista`. With
“ricordamelo” substituted, it still obtained 14:00, but the reply left
the dentist out. The shorter ID prompt on the revised note returned
`T1 | Ricordami un'ora prima il dentista`, and InTime supplied 14:00.
See the [original replies](join-original-results.jsonl) and the [one-word
substitution results](dentist-results.jsonl).

## Three fields without the transcript check

Without the transcript check, and with InTime preferred on disagreement,
spoken time first produced 52 correct alarms and 15 wrong or extra alarms.
JSON first produced 55 correct and six wrong or extra, with three unnecessary
reviews. Automatically scheduling JSON fallback alarms gave the JSON-first
format 56 correct and nine wrong or extra alarms. The saved
[replay results](open-three-field-results.jsonl) preserve the raw model
responses and both readings.

The wider comparison uses the [same model and fixed settings](../followup/run.json).
