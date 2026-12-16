# Deferred design for matching reminders to their times

This is an experiment plan. It does not change the app.

## Starting point

When ACTIONS yields one accepted reminder, InnerMonologue can use InTime's
reading of the original transcript even if the note also contains to-dos.
With multiple reminders the existing app uses the model's time fields.
TIDY's count can help choose a path, but it can miss reminders or count the
content of a reminder again as a to-do.

## Option A — ACTIONS first, then InTime

1. Run TIDY as usual.
2. Send the original transcript to ACTIONS. Ask it to give each reminder
   its time words verbatim alongside the action label.
3. Run InTime on each returned phrase, which already comes paired with an
   action. Verify the phrase against the source before trusting it. A fragment
   such as “at eleven” can omit the shared day. “Ten” can occur more than once.
   Also test looking up a uniquely located fragment against InTime's
   full-transcript candidates to recover the surrounding context.

## Option B — InTime first, then ACTIONS

1. Run TIDY as usual. Preserve the original transcript.
2. Run InTime on the whole transcript with language and recording time.
   Keep the parsed time and source span for each candidate. Exclude unrelated
   past times from the alarm candidates.
3. Send ACTIONS the transcript and a numbered list of source excerpts with
   nearby words. Each candidate gets a mechanical label, such as T1 or T2,
   tied to its source position. Keep InTime's parsed JSON in the app. The
   earlier illustrative handles such as “cat-eleven” were placeholders.
   The app has no way to generate those names without identifying the action.
4. Ask ACTIONS to return each action with its candidate ID or an unresolved
   marker. The previous proposal also allowed fallback time JSON in place
   of the ID. Test that as a separate output format.
5. The app can verify the ID exists, that the selected candidate has a
   usable time, and whether an exact excerpt is unique or lies next to the
   selected span. It cannot reliably verify the meaning of a paraphrased
   action. A valid ID can still be wrong. Treat uncertain associations as
   review cases. A second model judgment would require another call.

### Worked example

Recorded Wednesday, December 9 at 15:20.

> I saw Marco yesterday at ten. Tomorrow at ten, remind me to call Anna, and at eleven remind me to feed the cat. On Friday at ten, remind me to send the parcel. Remind me after lunch to check the boiler. I also need to buy stamps. The insurance renewal is due next Monday.

TIDY receives the note as usual. InTime receives the original transcript,
language and recording time. ACTIONS receives the original transcript under
“Voice note, in English” plus a candidate list like the one below. Whether
InTime reliably carries the day over to “at eleven” needs to be tested.

    T1: “Tomorrow at ten” near “remind me to call Anna”
    T2: “at eleven” near “feed the cat”; shared day words: “Tomorrow”
    T3: “On Friday at ten” near “remind me to send the parcel”
    T4: “next Monday” near “The insurance renewal is due”

The proposed instructions were to extract distinct actions, resolve labels
using the note's context, copy candidate IDs, use a fallback time JSON object
or {} when no candidate fits, and label inferred reminders separately.
The intended response illustrated both format choices:

    REMIND: T1 | Call Anna
    REMIND: T2 | Feed the cat
    REMIND: T3 | Send the parcel
    REMIND: {} | Check the boiler after lunch
    TODO: Buy stamps
    SUGGEST: T4 | Renew the insurance

An unresolved explicit reminder needs time review. A deadline alone does
not establish that the speaker wanted an alarm. The proposal kept inferred
reminders unarmed until the user chose Set reminder. A pinned card could
display a subdued suggestion with a Review action that opens the picker.
The card pin would not activate the suggestion. These are design choices,
not behavior implemented in the app.

## User objections and experiments

- **Readable handles.** How will the app generate meaningful handles without
  Gemma or a third call? Test mechanical IDs against source quotes plus
  context. Reorder candidates to detect pairing by position. Repeat a clock
  hour in different clauses. Semantic handle names are outside the proposed
  no-extra-call flow.
- **Separate SUGGEST label.** Today, when TIDY counts zero and ACTIONS finds
  items, the card starts as a suggestion. Compare explicit SUGGEST rows
  with a single REMIND label under a relaxed ACTIONS rule that permits
  time-linked obligations without an explicit request to be alerted.
  Keep TIDY fixed. Separately decide how inferred items stay unarmed on a
  mixed, pinned card. Include dates merely mentioned, real deadlines,
  explicit alarm requests and notes with zero TIDY counts.
- **Fallback JSON.** Could “ID or JSON” confuse Gemma, which has already
  emitted JSON where the reminder label should go? Compare IDs plus an
  unresolved marker, IDs plus a separate fallback field, and the original
  JSON-only baseline. Validate the output format. A failed match can go to
  review. A targeted model retry would add another call.
- **Wrong but valid ID.** How can the app recognize this without a further
  LLM call? Existence, quote uniqueness, and clause proximity are checks
  the app can do, but none proves that the model attached the time to the
  right action. Benchmark wrong action–time pairs separately from review
  cases. Include adversarial cases with shared days, nearby distractors,
  repeated clocks and actions expressed in different order.

## Prior phrase-copy probe

ACTIONS returned separate rows on five of these six notes. The shared-day
cases reconstructed “tomorrow at eleven” from separate spans. The
repeated-ten case returned just “ten” for the first action. The Italian Marco
case merged two reminders with different times.

- Remind me tomorrow at ten to call Anna and at eleven to feed the cat.
- Domani alle dieci ricordami di chiamare Anna e alle undici di dare da mangiare al gatto.
- I saw Marco yesterday at ten. Remind me Friday at nine to call him and in twenty minutes to send the photo.
- Ieri alle dieci ho visto Marco. Ricordami venerdì alle nove di chiamarlo e tra venti minuti di mandargli la foto.
- Remind me at ten to call Anna and on Friday at ten to send the parcel.
- Ricordami domani alle cinque meno un quarto di chiamare Anna e sabato alle otto e mezza di pagare il bollo.

Compare both workflows against today's JSON times using these notes plus
unseen cases. Measure correct action–time pairs, wrong alarms, missed
actions, and items sent to review. Include relative lead times, past
mentions and an explicit reminder with no usable time.
