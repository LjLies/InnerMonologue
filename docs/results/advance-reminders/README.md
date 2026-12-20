# Reminders before an appointment

The date and clock belong to the event, and “an hour before” belongs to the
reminder. InTime already recognizes offset words. On a date-only note, the
previous best reading dropped a subday offset and resolved the appointment
date at 09:00. It subtracted from a stated clock without carrying a change of
date. For December 10 at 00:30, “an hour before” consequently resolved to
December 10 at 23:30, nearly a day late.

InTime now exposes the unshifted event, the signed offset and the two
source spans for a detached offset in a reminder request. InnerMonologue
resolves the event, subtracts the offset, and applies its night rules to the
resulting alarm. An hourly offset with no stated event clock leaves a
reminder to check. The appointment date stays visible and the editing
dialog starts from the app's usual 09:00. A calendar-day offset with only
an event date uses 09:00 on the derived day. Missing or multiple possible
anchors and offsets that have already elapsed also go to review. A single
confirmed reminder can do this after the first pass under G8.

## Existing model prompts

[Raw outputs](gemma-e2b.jsonl) cover eight English and Italian notes on
both passes of the current prompts, using the pinned Gemma 4 E2B on CPU
with LiteRT-LM 0.20.1, greedy sampling, and a 4096-token context. The first
pass used the default writing style, counts enabled and no existing
categories. The second pass used the default method F instructions from
`app/src/test/resources/todo-tested-prompt.txt`, with no expected-count hint.

The first pass returned one reminder and zero to-dos on each of the seven
advance requests and zero of both on the appointment-only control. The
second pass either invented a clock, returned the event time, guessed a
different day, or produced two reminder lines for one request. It also
proposed an unsolicited reminder for the control, which the app's existing
reminder-language check drops. Neither prompt changed.

| Note | Model time on extraction | New scheduling |
| --- | --- | --- |
| Dentist on 10 Dicember, un'ora prima | Dec 10 at 12:00 | Dec 10, check time |
| Dentist tomorrow at 15:00, un'ora prima | Tomorrow at 15:00 | Tomorrow at 14:00 |
| Haircut in a week, il giorno prima | Day after tomorrow, morning | Six days after recording at 09:00 |
| Dentist on December 10 at 00:30, an hour before | Appointment time and a separate one-hour delay | December 9 at 23:30, check time during default night hours |

The app tests cover all six InTime languages (Italian, English, French,
German, Spanish and Chinese), an offset that crosses midnight, missing and
ambiguous anchors,
elapsed offsets, night behavior, and immediate reminder creation. This draft
handles an offset mentioned separately from the event's time, with an explicit
reminder request. Linking different appointments and lead times in a single
note remains outside this rule. If extraction returns multiple reminders for
such a note, they go to review.
