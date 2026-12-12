# Plan

What's next, in order. Rewritten 2026-12-12 from LjL's Timings log of 11–12 December (alpha5,
reminder times by method E). The findings are in research.md §6 ("Phone log, 12 December"), the
decisions in design.md. Finished work is listed briefly at the end, with a pointer to where it's
described.

## G. Now: what the 12 December log showed

In order of harm. Each item says what went wrong, then what to do.

1. **The to-do request copies the open to-do list.** In 6 of 22 requests, the answer was the open
   to-dos, all of them again, as TODO and REMIND lines. Every time, the note asked for nothing,
   and the list had 14–16 long items. Those answers took 17–25 s instead of 2–7. `check()` dropped
   the exact copies and the reminders, since the note asked for none. A slightly reworded copy
   slipped through as a new to-do, and a copied `REMIND: {"minutes_later": 30}` would have rung
   again had the note contained "remind".
   - **LjL's question (2026-12-12): should a note cross off to-dos at all?** Crossing off is an
     action, not a note, and it's the only reason every note carries the open list. Without the
     list, the to-do request is short (fast to read), can't copy anything, and can't cross off
     the wrong thing. Crossing off would happen where you mean it:
     - tapping, in the To do view or on the reminder's notification (Done exists already);
     - by voice, as a command rather than a note: the "Ask your notes" shortcut becomes "ask or
       tell". "I called Anna" there finds the likely to-dos with EmbeddingGemma (a handful, not
       30), and the model picks one, with Undo.
     - The cost: "uhm I called Anna, and remind me…" in an ordinary note no longer crosses off
       Anna. I'd accept that. **My recommendation; LjL to decide** (question 1).
   - If notes keep crossing off: send only the to-dos the note could be about (EmbeddingGemma),
     and drop the whole answer when it repeats several open to-dos (folded text or nearly the
     same words), stopping the answer at the first copied line so it doesn't run on for 20 s.
   - Tried on the desktop with this log's requests, and no use: an example of a note that asks
     for nothing with several open to-dos (→ NONE), and putting the note before the list. The
     copying stayed at 5 of 6 (research.md §6).
2. **Reminder times, method E.** It read "tre quarti d'ora" right (45). But "tomorrow at 6 PM"
   came out three ways:
   - `hours_later: 6`, giving 06:33;
   - `hours_later: 1`, giving 01:37;
   - `weekday: "tomorrow"`.

   "Tomorrow" was never given as `days_later: 1` (0 of 7, including "domani"). The app works on
   the fields that came out, so these notes rang at night, or today by luck.
   - **Fields closer to what the model writes:** say "in" (counted from now) or "at" (a day and
     a time) explicitly, as LjL suggested ("relative or absolute"); accept "today"/"tomorrow"
     as the day; one `time` "18:30" instead of `clock` + `part_of_day`. Test against B, C, D and
     E on the battery (next point) before changing the app.
   - **A larger battery of realistic notes:** whole notes in several languages, including this
     log's, the earlier phone tests, "tomorrow at 6 PM" said after midnight, "immediately" (→
     `minutes_later: 0`, which `When` must read as now), and two reminders in one note. It's
     needed to compare anything here, including the time models in H1.
   - **A cross-check:** when B, C or D's first request wrote HH:MM and the fields disagree, put
     the reminder in "Check the time". With E there's nothing to cross-check against.
3. **Night hours** (LjL's idea). A setting for when night is, by default 23:00–07:00.
   - A reminder that would ring at night goes to "Check the time", never straight to an alarm.
   - If the time was an hour without "morning"/"evening", the 12-hour flip (06:00 → 18:00) is
     offered as the suggestion.
   - An explicit night time ("at 3 am", "alle 2 di notte") and a short "in N minutes" are kept:
     those are meant.
   - The same setting answers "tomorrow" said after midnight: before the night ends, "tomorrow"
     is the day that starts after you've slept, i.e. today's date (confirmed by LjL: the log's
     "tomorrow" notes after midnight all meant the same date, and came out right only because
     the model dropped "tomorrow").
4. **Crossing off by mistake.** "I hit done now" crossed off open to-do 2, "Correct the button
   name to D-O-N-E". The undo notification was the only trace. This goes away if notes stop
   crossing off (G1). Otherwise, ideas, cheapest first:
   - ignore a DONE when the note also asks for a reminder or a to-do about the same thing;
   - put crossings in a "Check" state like unsure times: crossed only when confirmed. This is
     slower, but it can't lose a to-do;
   - require a done-word near the item's own words.

   `DONE: 0` (4 times) is ignored already.
5. **Reminder text that makes no sense when it rings:**
   - "Remind me about this in 30 minutes" should say what the note is about. When the "what" is
     just "this"/"questo", use the note's title instead.
   - "Remind me that…" and "Ricordami che…" are left at the start; cut them in code.
   - "Remind me that I also need to have Claude" lost the rest of the sentence, which the
     recogniser had split.
6. **Asking the notes:**
   - **Reminder times in the notes given to the model** (LjL): "which reminders ring during the
     night?" was answered "none" because the model never sees the times. Give each note its
     reminders and to-dos with their state ("Reminder: Sat 12 Dec 18:00, pending").
   - **A second round when not found** (LjL): today the model gets the 5 best notes (by words
     and meaning). If it answers NOT FOUND, ask it for keywords, search again, answer once more.
     This costs two more requests (~5–8 s), but only when the first answer failed.
   - **Spoken answers** (LjL): Android's TextToSpeech, already used by the engine test. Speak
     only when the question was asked by voice (the launcher shortcut), or always?
7. **Tidying:**
   - **Category by subject:** almost every note went to "Personal Planning", technical ones
     too, while "Technical Discussion" existed. The model files a reminder as planning. Tell it
     to file by what the note is about, not by whether it asks for a reminder.
   - **Never drop or change what was said:** "che è quello rossiccio" was dropped once; "remind
     me" became "remind the question answerer".
   - **A glossary** for names the recogniser mangles ("Froid" → F-Droid, "Transport Amy" →
     TransportAmi, "down"/"dump button" → Done button). A list in Settings, given to the tidy
     request as "words the speaker uses".
   - **Spoken instructions about the note itself** ("correct that", "make it a bulleted list",
     "translate this into Italian"): followed 1 time in 4 for the list, and that time the title
     came out wrong. See question 4.
   - The tidy answer with no NOTE (00:43) kept the transcript; re-tidying fixed it. Fine.
8. **Keep the model loaded across a question.** Asking a question unloads the note model, so the
   next note reloads and re-reads both instructions: ~11–14 s. Share one engine between the
   asking and the processing.
9. **Speed:**
   - E's to-do instructions take 7–9 s to read once per load, against 3–4 s for tidying. A
     shorter field list would help. Reading both instructions at load, rather than one after
     the other, would hide some of it.
   - After a load, the first words of the to-do request take 4–5 s, against 1.7 s once warm. To
     measure: is that the to-do list, or the phone's CPU waking up?

## H. Next

1. **A model made for times** (ChatGPT's survey, LjL 2026-12-12; research.md §6):
   - *Semplifica T5 temporal normaliser* (ByT5-small, 300 MB as int8 ONNX, six languages
     including Italian): it reads one time phrase, not a whole note. Its training data has no
     "in N minutes/hours" and no spoken idioms ("half past six", "tre quarti d'ora"). The
     Hugging Face copy declares no licence (checked: no license tag); ask the author.
   - *ChronoNano 1.0* (10.7 M, Apache-2.0, ONNX): English and Polish only. Its design is ours:
     the model reads the phrase, code does the sums. Its data generators are published, so it
     could be retrained with Italian.
   - *hs-date-1* (4.8 M, MIT): dates only, no times. Not enough on its own.
   - Each needs the time phrase cut out of the note first: Gemma's "when" as said (method D),
     which once turned "tre quarti" into "un quarto".
   - Test them on the battery (G2) on the desktop, with the phrase as Gemma cut it and as it
     really was. Only then think about phones (ONNX Runtime for Android is ~10 MB more).
   - **Fine-tuning Gemma 4 E2B with LoRA** (Gemma 4 is Apache-2.0):
     - LiteRT-LM 0.20.1 can load LoRA weights per conversation (`LoraConfig`, in its Python API;
       Kotlin and the adapter's file format to check), so a fine-tune could be a small extra
       file used only by the to-do request.
     - Train it for the whole to-do request, not times only, since most of this log's errors
       weren't time phrases (copying, false crossings, "at" vs "in").
     - Labels written by code from generated notes, plus real notes checked by hand.
     - Training on a rented or free cloud GPU (QLoRA E2B ~7 GB). LjL has no GPU; I'd write the
       notebook.
     - Never train on outputs of Gemma 2 or 3 models (their terms cover models trained on their
       outputs).
2. **Compress recordings** (LjL): WAV is ~1.9 MB a minute. Opus in Ogg (Android 10+) is about 10×
   smaller; AAC (.m4a) works from Android 8, the app's minimum. Compress once the note is
   transcribed, keeping the WAV until then (it's the crash-proof format). Re-transcribing would
   then decode first. Question 5.
3. **The Done button glows** after a few seconds without new words, as planned. LjL's addition:
   when the words so far look like a question (a "?" from the engine, or a question word first),
   press Done sooner, by itself. Question 3: should Done also press itself for plain notes?
4. **Adding to or correcting a note by voice** (LjL). Question 2.
5. **Tags or several categories** (LjL). Question 6.

## Later (parked)

- The speed test with and without loading, including reading the instructions, as the Timings
  show.
- A slow debug mode running each request on both CPU and GPU, flagging answers that differ.
- A translation model for time phrases (Bergamot/Marian). Probably superseded by H1; drop if H1
  works.
- More downloadable models (Ministral 3 3B, Phi-4-mini): per-model entries and checksums, and
  Settings made general (~40–60k tokens of work).
- Sorting the notes list: a sort button next to the settings cogwheel.
- Release build: `-dontobfuscate` for reproducible F-Droid builds; check whether Play's
  `ai-delivery`, pulled in by LiteRT-LM, gets the app flagged on F-Droid.
- Following the recording, exactly: forced alignment with a small CTC model, our own optional
  recognition, or proposing a word-timing callback for Open Transcribe (from D).
- An algorithmic time parser (method A) if a suitable multi-language library turns up.
  HeidelTime was looked at and dropped: it needs TreeTagger, whose licence isn't free, and UIMA.

## Questions for LjL

1. Should ordinary notes stop crossing off to-dos, leaving that to tapping and to a spoken
   "ask or tell" command (G1)? I recommend yes.
2. "Corrections for notes already input": should it be a button on a note ("Add to this note":
   dictate more, merged and re-tidied), or a voice note that says which note to correct and the
   app finds it? The first is much simpler.
3. Done pressing itself: only for questions (Ask), or for notes too, after a longer silence?
4. "LLM, take this as a direct instruction": should a spoken keyword turn the rest of a note
   into an instruction for the model about that note (make a list, translate, fix a word),
   rather than content? And what keyword: "LLM", "istruzione", something configurable?
5. Compressed recordings: replace the WAV once transcribed, or keep both for a while (an
   option)?
6. Tags vs categories: tags today are only shown under the note and searchable as words; the
   category chips filter the list. Should tags become tappable filters (several per note), with
   the category kept as the one main topic? Or should the category go?

## Done

- ~~A. Asking your notes~~: answers from the 5 best notes, keywords when there's no search
  model, the "Ask your notes" shortcut, word search for sentences (design.md, research.md §7).
- ~~B. To-dos, reminders, crossing off~~ (design.md; research.md §6).
- ~~C. CPU or GPU, decided by a test~~ (design.md). Seen on the phones: the test flatters the GPU,
  because it leaves out loading (2.6–2.9 s on the GPU against 0.5 s on the CPU).
- ~~D. Following the recording~~, the approximate version (design.md).
- ~~E. Reading the instructions once~~ (prefix caching); ~~the Timings screen~~, now with the
  model's name, what was sent and answered, and sharing; ~~prompts in the note's language~~
  (English prompts, the language named); ~~reminder times as JSON fields counted by code~~
  (`When`, `WhenPrompt`).
- ~~F1. The model kept loaded 10 minutes~~ (0.1.0-alpha4): confirmed by the 12 December log, where
  notes within 10 minutes reuse the instructions.
- ~~The release build crashing at launch~~ (WorkManager's database renamed by R8; alpha3).
- ~~Settings → "Reminder times (test)"~~ to pick B, C, D or E (alpha5).
