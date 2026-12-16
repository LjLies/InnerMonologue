# Deferred design for matching reminders to their times

This is an experiment plan. It does not change the app.

## Cloud testing before phone trials

Every proposed route must run through an extensive test battery in the cloud
environment before the user is asked to try it on a phone. Compare both
workflows and the current JSON-based baseline on the same inputs. Apply this
requirement to each proposed variant as well, including any later experiment
with fallback JSON or inferred reminders. The six exploratory notes below
are a starting point for the battery.

Reuse the existing timing and action regression cases and add unseen,
representative notes. Verify the app's final action-to-time pairs and whether
it would arm an alarm or ask for review. Record the exact prompts, model,
inputs, outputs, and failures for each route. Include wrong-but-valid IDs,
missed or extra actions, and regressions on single reminders and ordinary
to-dos. For routes that include suggested alarms, test that they stay
unarmed and that confirming or dismissing one preserves the rest of the card.
Review the cloud results before proposing a phone trial.

## Agreed constraints for the first experiment

- Use the existing TIDY and ACTIONS calls. Do not add WHEN, another model
  call to verify pairings, or a retry for an invalid ID. Earlier experiments
  with models cross-checking each other did not perform well.
- For the InTime-first variant, ACTIONS returns a candidate ID or an
  unresolved marker. Leave fallback JSON out of the first test. Revisit
  it only if the IDs-only results justify testing more complexity.
- ACTIONS may reword the action label to make it understandable on its
  own. The app should validate the ID and the candidate time, without
  trying to infer the association from similarity between the generated
  label and the transcript or from how close words appear in the transcript.
  Measure wrong-but-valid IDs in the test battery. Put unresolved or
  unusable results into review, without guessing a pairing.
- Inferred alarms appear as subdued rows with an X in place of the alarm
  icon. Tap the row to review and confirm the time, in a time dialog if
  needed. The X dismisses just that suggestion and leaves the other items
  in place. Keep the row compact without separate Confirm or Dismiss
  button rows. Give the X an accessible dismissal label. Swipe remains a
  whole-card gesture. The card's pin alone does not arm an inferred alarm.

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
4. Ask ACTIONS to return each action with its candidate ID or UNRESOLVED.
   Use that output format in the first experiment.
5. The app checks that the ID refers to a supplied candidate and that the
   candidate has a usable time. A valid ID can still be assigned to the
   wrong action. Evaluate that failure in testing, without adding app-side
   proximity guesses or another model call.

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

An illustrative IDs-only response is below. SUGGEST remains one possible
format to compare with a single REMIND label under a relaxed ACTIONS rule.

    REMIND: T1 | Call Anna
    REMIND: T2 | Feed the cat
    REMIND: T3 | Send the parcel
    REMIND: UNRESOLVED | Check the boiler after lunch
    TODO: Buy stamps
    SUGGEST: T4 | Renew the insurance

An unresolved explicit reminder needs time review. A deadline alone does
not establish that the speaker wanted an alarm. The subdued suggestion
row opens time confirmation when tapped and can be dismissed with its X.
These are design choices, not behavior implemented in the app.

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
  emitted JSON where the reminder label should go? Start with IDs plus
  an unresolved marker against the original JSON-only baseline. Defer
  testing a separate fallback field until the ID results are promising.
  A failed match can go to review.
- **Wrong but valid ID.** How can the app recognize this without a further
  LLM call? ID existence and a usable time don't prove that the model
  attached the time to the right action. Benchmark wrong action–time pairs
  separately from review cases, without text or proximity matching. Include adversarial cases with shared days, nearby distractors,
  repeated clocks and actions expressed in different order.

## Follow-up idea for the phrase-first route

Ask ACTIONS to return three fields in a fixed order on every reminder row,
for example `REMIND: <verbatim time phrase> | <time JSON> | <reminder text>`.
Gemma copies the time words, writes its structured interpretation, and
labels the action in one response. The app tries InTime on the phrase and
keeps Gemma's interpretation as a tentative backup if InTime cannot use
the phrase. A tentative backup can populate time review, particularly
when the two readings disagree or the time is underspecified.

This proposal was raised after the first cloud trial. It has no candidate
IDs and requires no third call or model decision about which time format
to return. The [follow-up comparison](results/multi-reminder-trials/followup/README.md)
tested both field orders. Carry forward the original phrase prompt with the
two-piece transcript check. Both three-field orders had more missed items
and unnecessary reviews, including when InTime's reading took priority
over JSON on disagreement.

The [wider regression run](results/multi-reminder-trials/regression/README.md)
found more wrong or extra alarms for the phrase routes than for the current
JSON behavior. Keep the current behavior in production while using the phrase
routes for further research.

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
