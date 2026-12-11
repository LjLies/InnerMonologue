# Plan

What's next, in the order proposed (2026-12-10). Each part says what's known, the design, the
risks, and roughly what it costs to build. Findings go to research.md as they're made; decisions
to design.md.

Progress (2026-12-11): **A, B, C and D are built**, and from A the word search for whole sentences. At LjL's
request, A's model answers and keyword retrieval come last, after C and D, since search by meaning
already copes with sentences. Also done meanwhile, asked by LjL: the app opens to the notes
(recording on open is off by default), speech apps suggested with F-Droid links, export/import.

## A. Asking your notes

**Can you type or say "find me that note where I talked about the dentist"?** Mostly yes,
already. The search model embeds the whole sentence, and the topic dominates the filler: in the
test (research.md §2) "what did I say about my mum's pills?" and "cosa volevo fare con il gatto
dal veterinario?" found their notes first; "che cosa avevo detto sulla macchina?" came third. Word
search, on the other hand, needs every word to match, so a whole sentence finds nothing by words.

Design:
- **Questions get an answer.** When the query is a sentence or a question (several words, "?",
  "find", "cosa", "quando"…), Gemma is asked, after the results are shown: the 5 best notes
  (hybrid search) and the question go in, an answer comes out, citing the notes it used
  (labelled format like the tidy prompt, or JSON with LiteRT-LM's `ResponseFormat`). Shown as a
  card above the results; the cited notes open with a tap. "When is the dentist?" → "Next
  Tuesday (note of 9 Dec)".
- **Better retrieval for sentences**: Gemma could also turn the question into keywords for the
  word search ("dentist", "dentista"); try it, keep it only if it helps on a test set.
  *Tried (research.md §7): it doubles what word search finds, but adds nothing to search by
  meaning; kept only for choosing the notes to answer from when there's no search model.*
- *Built 2026-12-11: answers as designed, plus an "Ask your notes" launcher shortcut that asks by
  voice and answers at once.*
- *Done:* word search stops requiring every word when the query has 3+ words: notes with some of
  them follow, each word weighted by how rare it is, filler words and words most notes have left
  out (`NoteStore.searchSome`).

Cost: Gemma loads in 0.3 s with its cache; reading 5 notes (~1500 tokens) and answering takes
seconds on a phone CPU: the results show at once, the answer streams in. Build: small/medium.

## B. To-dos, reminders, crossing off

*Built 2026-12-11; what changed from this design is in design.md (Decisions) and research.md §6:
labelled lines rather than JSON, no "event day", open items numbered for the model rather than
matched by vectors first.*

Design:
- **Understanding what a voice note is.** After transcription, Gemma classifies it and extracts
  actions, as JSON constrained by a schema (LiteRT-LM `ResponseFormat.json`; to check that
  constrained decoding works with Gemma 4 E2B on Android): a plain note; a **to-do list** (items);
  a **reminder** (what, when); **done** ("I've done that thing about the books, cross it off");
  or a mix.
- **Dates computed by the app, not the model.** Small models are unreliable at date arithmetic,
  so the model only says what was said, in a fixed form: day (today / tomorrow / +N days /
  weekday / date), time ("11:00", "morning"), and what the event's day is relative to. "Remind me
  tomorrow at eleven that I have to go to the dentist the next day" → reminder: tomorrow 11:00;
  text: "Dentist" + event day: reminder day + 1 → the app writes "Dentist, Friday 12 December".
  The prompt carries today's date, weekday and time. Rules for gaps: "eleven" → 11:00; a time
  already past → the next one; no time → 9:00.
- **Never silently wrong**: the note shows what was understood ("Reminder: Thu 11 Dec, 11:00 —
  Dentist on Fri 12") with Change and Cancel, right after the note is tidied.
- **Reminders**: AlarmManager exact alarms (`USE_EXACT_ALARM`: reminders are the app's core
  function; re-scheduled after reboot and time changes); a notification with Done, Snooze, Open.
- **To-dos**: a note's items become checkable; a "To do" filter lists open items of every note.
- **Crossing off by voice**: the "done" description is matched against open to-dos (search
  model vectors of each item, then Gemma picks); if one clearly matches, it's crossed off with
  Undo (snackbar and notification); if several could, the app asks which. The voice command is
  kept, marked as a command, out of the main list.
- Data: `todos` (note, text, done time, vector), `reminders` (note or to-do, time, state).

Risks: classification mistakes (a note taken as a command): the confirmation card and Undo cover
them; test on real Italian and English phrasing. Build: the largest part.

## C. CPU or GPU, decided by the app

*Built 2026-12-11, as designed (design.md, Decisions). Not run on a phone yet: how big the GPU's
own cache is, and whether the frame check catches Knotwork's freeze, are to see on the Pixel 7a
and the OnePlus 8T.*

Design:
- After the model is installed, and from Settings ("Test speed"), a benchmark runs **in a separate
  process** (a `:bench` service), so a GPU that crashes or hangs in native code takes down only
  that process: load, a fixed 512-token prompt, 64 tokens of answer, first on the CPU, then on
  the GPU.
- **Screen freeze check**: while the GPU runs, the app's UI (showing the test's progress) times
  its frames (`Choreographer`); gaps over half a second mean the GPU starves the screen
  (Knotwork's known problem): GPU rejected.
- The GPU is chosen if it works, doesn't freeze the screen, and is clearly faster (≥ 1.3×);
  stored per model and LiteRT-LM version. Settings: Automatic (the result) / CPU / GPU.
- The GPU has its own program cache: it counts against the free-space rule too.

Build: medium.

## D. Following the recording: tap a word, see what's being said

*Built 2026-12-11, the approximate version as designed (design.md, Decisions). To see on the
phone: how far estimated timings drift on long notes, and whether Google's recognizer sends word
timings. Still for later: forced alignment or our own recognition for exact words, and proposing
a word-timing callback for Open Transcribe.*

What engines give (research.md §1):
- **Open Transcribe** (Scrib): a timing per sentence (`onTranscriptionSegment`). Scrib has word
  timings internally but the contract doesn't carry them.
- **Android speech services**, Android 14+: per-word timings exist in the API
  (`EXTRA_REQUEST_WORD_TIMING` → `RECOGNITION_PARTS`, `RecognitionPart.getTimestampMillis`), but
  they're optional; Marmalade doesn't send them; Google's: to check.
- **Live Android sessions**: when each sentence arrives, the app knows how far the recording was:
  a rough sentence timing, for any service.

Design (no speech recognition of our own):
- Always keep timed sentences: exact where the engine gives them, estimated otherwise (marked as
  such). Ask for word timings where the API allows them, and use them when they come.
- "What you said" shows the sentences; **tap a word → playback jumps** to its sentence (or its
  word, with word timings). **While playing**, the current sentence is highlighted, and within it
  the word estimated by its position (by characters; usually within a word or two).

Exact words for any engine, later: forced alignment of the transcript to the audio with a small
CTC model (wav2vec2/MMS family: licences and sizes to check), or our own optional speech
recognition (whisper.cpp or sherpa-onnx, both give word timings). Also worth proposing upstream:
a word-timing callback in the Open Transcribe contract, since Scrib already has the timings.

Build: medium for the approximate version.

## E. Next, from testing on the phone (2026-12-11)

- **A small model made for times.** `When` reads times with English and Italian patterns, and
  the reminder check looks for "remind", "ricord"… in six languages: neither scales to more
  languages, and Gemma 4 E2B is unreliable both at rewriting times and at date arithmetic
  (research.md §6). Look for a small model fine-tuned to find and normalise time expressions
  (TIMEX3/TimeML-style temporal tagging and normalisation, multilingual, Apache/MIT, runnable on
  a phone), which would replace both `When` and the second-guessing of Gemma's reminders. A
  rule-based fallback with many languages to compare against: Duckling (BSD-3, Haskell; would
  need porting or a server, so only a reference).
- **Done 2026-12-11: read the fixed instructions once** (prefix caching; `NoteModel`, keyed by the
  instructions' text, so instructions edited in the settings get their own). Was: Each note now starts a new conversation,
  so the model reads the whole instructions every time (the to-do prompt is ~620 tokens). In
  LiteRT-LM 0.20.1 the lower-level `Session` has `runPrefill` and `clone()` (Kotlin and Python),
  and `Conversation.renderPrefaceIntoString()` gives the instructions in the model's chat
  format: prefill them once per prompt, clone for each note. On the x86 test VM a note took
  ~1.9 s fresh and ~0.8 s from a clone (research.md §6); on a phone's CPU prefill is slower, so
  the saving should be larger. `Conversation.clone()` also exists but only after a first
  exchange, which then stays in the context, so it's the `Session` way.
- **Done 2026-12-11: a Timings screen** (Settings → Timings) for the next point.
- **How long does a note take in all?** A note can now cost up to three model calls (to-dos,
  tidying, keywords when asking). Measure on the Pixel 7a and OnePlus 8T before adding more
  steps.
- **Prompts in the note's language.** Naming the language ("Voice note, in Italian") left 1 of 5
  Italian test notes with an English title; the tidy prompt translated into Italian, none
  (research.md §2). Decided with LjL: one set of English prompts, the language named, rather than
  translations to keep in step and test for every language. If English titles still show up,
  next try naming the language in the instructions too; translation only as a last resort.
- **Reminder times as JSON fields, counted by code** (`tools/time_test.py --json`): Gemma 4 E2B
  35 of 40 in five languages (1.4 s), E4B 40 of 40, against 21 for E2B with today's way and
  28/38 with a real tool. **Done (2026-12-11):** a second, narrow request for each reminder
  (`WhenPrompt`: the note, the "when" and the "what" in, the JSON fields out), the sums in
  `When` as in `resolve()`, in place of its English/Italian patterns. A time it can't read
  waits in "Check the time". To try on the phones: how long the extra request takes (Timings,
  "Reading a reminder's time"). Open, from the phone: the second request follows the first
  one's wrong rewording ("tre quarti d'ora" → "in 30 minutes"; research.md §6); "tomorrow" is
  written when no day was said; an empty tidy answer; a "Which one did you do?" that nothing
  asked for. The Timings screen now keeps what each request sent and got back, and shares it.
- The reminder check ("only if the note asks for one") stays as it is: in the tests Gemma adds
  reminders nobody asked for ("Mia sorella deve andare dal medico martedì") more often than it
  misses ones that were asked for.

## Estimate

A + C + D (approximate) + B together: about 170-200k tokens of work with tests, screenshots and
docs, B being half of it. That fits a 200k budget only without surprises, so: compact first, then
build in the order A, B, C, D, committing after each.

## F. Next, from the shared Timings (2026-12-11; research.md §6, not started)

1. **Find why the model isn't kept loaded** (ProcessingService's 10-minute wait). Reloading on the
   CPU takes ~0.5 s because the file stays in the phone's memory cache (and XNNPACK's cache); the
   real cost is reading the instructions again (2–3 s for each kind of request).
2. **The speed test** (Settings) doesn't match real use: test once with loading and once with the
   model already loaded, including reading the instructions, as the Timings show.
3. **A slow debug mode** that runs the same requests on both CPU and GPU and flags (log + dialog)
   any answer that differs. Small differences in the arithmetic can tip greedy decoding where two
   words are nearly tied.
4. **Translate the time phrase into English with a separate model** before the time request (LjL's
   idea: English came out better). Open: which model (a small Marian/Opus-MT pair per language,
   or another), its size and load time, and whether it renders "tre quarti d'ora" right. To be
   tested offline first, against simply using Gemma 4 E4B.
5. **"Immediately" and other empty answers** get the fallback, tomorrow 09:00, in "Check the
   time". A better starting time for the dialog: now, or the next quarter hour.
6. `DONE: 10?` is the model being unsure (the "?" marks it), hence "Which one did you do?". The
   unwanted part is that it answered at all for a note that asked for nothing.
7. **The open to-dos sent with every note** (up to `MAX_OPEN` = 30) are there so the model can say
   which are done. It won't scale and slows every note: send only the ones the note could be
   about, picked with the embeddings model (EmbeddingGemma, already used for search), and only
   when the note sounds like it reports something done. Also: reminders' text keeps "ricordami
   che" / "remind me that" (cosmetic).

Follow-ups with LjL (same day):
- 1: the GPU load stays 2.6–2.9 s on the Pixel 7a even with LiteRT-LM's GPU cache in use (the
  app passes a cache folder for both). Presumably the weights still have to be copied to the GPU
  each time; not verified.
- 4: E4B is too slow for this; fast translation models such as those of Firefox's offline
  translation (Bergamot/Marian, also used by Offline Translator on F-Droid) may be good enough for
  short time phrases. The shared Pixel 7a Timings contain no E4B entries (all "Gemma 4 E2B"):
  those runs were older than the 100 kept, or not recorded.
- 5: "now" is no default. "Immediately" is a clear time the model should give as
  `minutes_later: 0`. But `When.at` today treats 0 as nothing said (it only counts minutes/hours
  later when they're above 0), so an explicit 0 must be read as "now".
- 6: LjL's reading of `DONE: 10?`: with many earlier "check again" notes in the list, "check
  again" may well suggest the previous check is done. Not an unreasonable guess.
- 7: which 30 are sent: the first 30 of `store.openItems()` (order to check). A further model
  call to tell whether a note reports something done would cost time: to measure.
- Later (not now): **sorting the notes list**, with a sort button next to the settings cogwheel.
- **Before changing what the time request reads:** build a larger battery of realistic whole
  notes (not one template sentence) and score every way on it: the first request's "when" only,
  the note only, both, and the first request giving the JSON fields itself (one pass, untested).
  The evidence so far is thin and mixed (bare phrases 35/40; template notes 36 vs 32; LjL's three
  "tre quarti" notes 0/3 vs 3/3), so no switch on it alone.
- **Done (0.1.0-alpha5):** Settings → "Reminder times (test)" picks B, C, D or E (research.md
  §6, `ActionPrompt.TimeMethod`), for LjL to compare on real notes; untranslated, test only.
  A (an algorithmic parser) stays in mind if a suitable multi-language library turns up: it
  would replace the second request, or double-check the model's answer and mark it unsure.
- **Seen on the OnePlus (2026-12-11, 23:51):** "tomorrow at half past 6 in the afternoon" →
  request 1 "tomorrow 18:30" (right) → request 2 `{"days_later": 1, "clock": "6", "part_of_day":
  "afternoon"}` → 18:00: the half hour dropped, although its instructions give "half past four"
  as 4:30. The opposite of "tre quarti" (there request 1 was wrong and request 2 followed it).
  A cheap check for B/C/D: when request 1 wrote a clock time (HH:MM) and the fields disagree,
  mark the reminder "Check the time". The same tidy request turned "heidel time" into "the meeting
  time": the tidy prompt changed what was said.
- **The Done button** (from other testers: not obvious that a note needs "Done", since asking a
  question with an end-of-utterance engine doesn't): keep Done, but make it glow when the
  recognizer has given no new words for a few seconds (the simplest of the signals; silence
  detection or the engine's end-of-utterance would come later).
- **HeidelTime** (A, LjL via ChatGPT; GPL-3.0, Java, rules in editable resource files, English and
  Italian): extracts and normalises time expressions (TIMEX3) but doesn't combine them ("three
  hours" + "from now" come out separately), so a small layer of our own would combine them.
  "Half past six", "tre quarti d'ora" may need added rules. To check before relying on it:
  whether it runs without a part-of-speech tagger (its usual pipeline uses TreeTagger, whose
  licence isn't free), and whether its UIMA framework works on Android and how big it is.
