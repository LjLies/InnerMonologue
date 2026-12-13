# Plan

What's next, in order. Rewritten 2026-12-12 from LjL's Timings log of 11–12 December (alpha5,
reminder times by method E) and LjL's answers the same day. The findings are in research.md §6
("Phone log, 12 December" and after), the decisions in design.md. Finished work is listed
briefly at the end.

## G. Now: from the 12 December log

1. **~~Notes cross off to-dos~~ — decided and built (alpha6).** With 14 or more open to-dos sent
   along with every note, the model copied them all back in 6 of 22 notes (17–25 s each), and "I
   hit done now" crossed off an unrelated to-do. Prompt changes didn't help (research.md §6).
   LjL: crossing off is an action, not a note. The to-do request now gets the note alone: nothing
   to copy, nothing to cross off by mistake, and less to read. Crossing off is by tapping (To do
   view, reminder notification) for now.
   - **Later: crossing off as an "assist" in search** (LjL). Search already gathers notes, and
     the search model can pick the few open to-dos a sentence could be about. "I called Anna"
     typed or said in search would offer to cross off "Call Anna". Open:
     - how to tell what the user wants (today the model is only asked when the search looks like
       a question);
     - how to show what can be done from there;
     - a way to tick every candidate at once ("All of these"): the old "Which one did you do?"
       list made LjL tick each one.
2. **Reminder times: "tomorrow" and "at 6" vs "in 6 hours".** In the log, "tomorrow at 6 PM"
   became `hours_later: 6` or `1` (ringing at night), and "tomorrow" was never `days_later: 1`.
   **Tried, and built as method F (alpha6, now the default):** LjL's "relative or absolute" idea,
   as `"in": {"hours", "minutes"}` for a time counted from now and `"day": "tomorrow"` (today, a
   weekday, a date…) for a day. On the desktop, 72 notes: **64 right against 54** with E's
   fields; LjL's log notes **11 of 12 against 5** (every "Tomorrow at 6 PM" right). Still wrong:
   "tre quarti d'ora" once as `{"hours": 45}`, and a "Monday" from the note's content taken as
   the day (research.md §6). "tonight" as a part of the day and weekdays left in Italian or
   French ("venerdì") are now read by the app.
   - **A larger battery of realistic notes:** still needed to choose for good. It should have
     whole notes in several languages, including this log's notes, the earlier phone tests,
     "immediately" (`minutes_later: 0`, which `When` must read as now), and two reminders in one
     note.
   - **A cross-check:** when B, C or D's first request wrote HH:MM and the fields disagree, put
     the reminder in "Check the time".
3. **Night hours** (LjL). A setting for when night is, by default 23:00–07:00.
   - A reminder that would ring at night goes to "Check the time", never straight to an alarm.
   - If the time was an hour without "morning"/"evening", the 12-hour flip (06:00 → 18:00) is
     offered as the suggestion.
   - An explicit night time ("at 3 am", "alle 2 di notte") and a short "in N minutes" are kept:
     those are meant.
   - The same setting decides "tomorrow" said after midnight: before the night ends, "tomorrow"
     is the day that starts after you've slept, i.e. today's date. Confirmed by LjL: the log's
     "tomorrow" notes after midnight all meant that, and came out right only because the model
     dropped "tomorrow".
4. **~~Reminder text that makes no sense when it rings~~ — built (alpha7):** "remind me that…"
   is cut; "this" takes the note's title once the note has one.
   - "Remind me about this in 30 minutes" should say what the note is about. When the "what" is
     just "this"/"questo", use the note's title instead.
   - "Remind me that…" and "Ricordami che…" are left at the start; cut them in code.
5. **Asking the notes:**
   - **Reminder times in the notes given to the model** (LjL): "which reminders ring during the
     night?" was answered "none" because the model never sees the times. Give each note its
     reminders and to-dos with their state ("Reminder: Sat 12 Dec 18:00, pending").
   - **A second round when not found** (LjL): if the model answers NOT FOUND, ask it for keywords,
     search again, answer once more. Two more requests (~5–8 s), only when the first failed.
   - **Spoken answers** (LjL): Android's TextToSpeech, already used by the engine test.
6. **Tidying:**
   - **Category by subject.** Almost every note went to "Personal Planning". LjL: a reminder *is*
     personal planning, so it's not wrong as such; the question is whether a note should have
     more than one category (H5).
   - **Never drop or change what was said:** "che è quello rossiccio" was dropped once; "remind
     me" became "remind the question answerer".
   - **Requests about the note itself, inside the note** ("make it a list", "it's spelled
     S-A-R-A-H", "correggi: non Rossi, Russo"): LjL wants them respected. Tried on the desktop
     (research.md §6): a rule saying so, worded twice, changed almost nothing. "correggi: non
     Rossi, Russo" and "put it as a numbered list" were followed already; "make it a bulleted
     list", "D-O-N-E, correct that", "S-A-R-A-H with an h", "a shorter title" were not, with or
     without the rule. The first wording even had "Traduci la lettera per la nonna" (the
     speaker's own to-do) translated. So, with Gemma 4 E2B, not by instructions in the note: the
     way is H4's box, where the model is told that what it gets is an addition, a correction or a
     request about the note. Tried too: 6 of 8 right (below).
   - **A glossary** for names the recogniser mangles ("Froid" → F-Droid, "Transport Amy" →
     TrasportaMi), given to the tidy request as "words the speaker uses". LjL: it could fill
     itself from the corrections made with H4.
7. **~~Keep the model loaded across a question~~ — built (alpha6).** Notes and questions share one
   loaded model (`LoadedModel`), kept 10 minutes after its last use; a question waits only for
   the note being processed.
8. **Speed:**
   - E's to-do instructions take 7–9 s to read once per load, against 3–4 s for tidying. A
     shorter field list would help. Reading both instructions at load, rather than one after
     the other, would hide some of it.
   - **Caching the note rather than the instructions** (LjL's question). A model can only reuse
     a beginning it has already read, so the note would have to come first and the
     instructions after it. The note (50–300 tokens) is read twice per note, once for the
     to-dos and once for tidying: sharing it would save one reading, under a second on the
     phone. Each set of instructions (600–900 tokens) is read once per load and then reused for
     every note in the next 10 minutes: 3–9 s saved per note. With the note first, the
     instructions after it could never be reused, and would be read again for every note. So
     instructions first is better in every case; llama.cpp, which can keep the read instructions
     across loads (H6), would only widen the gap.
     Merging to-dos and tidying into one request would read the note once and answer once:
     worth a test later, against quality.
9. **One request per note instead of two** (LjL, 2026-12-13). Today the to-do request finds the
   to-dos and reminders, with what each is about ("REMIND: … | what") and a time. The tidy
   request writes the title, category, tags and note. With InTime reading the times, the to-do
   request only has to say what is a to-do or a reminder, and what it's about. The tidy answer
   could carry those lines too ("TODO: …", "REMIND: what").
   - Saves a request per note, about 3–5 s on the GPU and the reading of a second set of
     instructions.
   - To test on the desktop first: the tidy cases (`note_test.py`, the title-language cases) and
     the to-do cases (`action_test.py`) with one merged prompt, against today's two. Gemma 4 E2B
     may do worse at two tasks at once. The writing instructions can also be changed by the
     user, and must not break the to-do lines.
   - The model's time JSON stays for languages InTime doesn't read, so the merged prompt would
     still ask for it.

## H. Next

1. **~~A model made for times~~ — InTime adopted (alpha7).** A rule-based library written by a
   separate session (LjLies/InTime, a git submodule) read 242 of our 244 cases (research.md §6).
   - A note's one reminder takes InTime's time, and "You said" shows the words it came from.
   - The model's JSON is still used for a note with several reminders, and for languages
     InTime doesn't read (it reads Italian, English, German, French, Spanish and Chinese).
     InTime's languages can grow; LjL wants as many as possible.
   - Each reading is in Timings (TIME).
   - Next: the model's time fields could leave the prompt for InTime's languages (see G9).

   The survey that led here, kept for reference:
   - *Semplifica T5 temporal normaliser* (ByT5-small, 300 MB as int8 ONNX, six languages
     including Italian): it reads one time phrase, not a whole note. Its training data has no
     "in N minutes/hours" and no spoken idioms. The Hugging Face copy declares no licence; ask
     the author.
   - *ChronoNano 1.0* (10.7 M, Apache-2.0, ONNX): English and Polish only. Its design is ours:
     the model reads the phrase, code does the sums. Its data generators are published, so it
     could be retrained with Italian.
   - *hs-date-1* (4.8 M, MIT): dates only, no times.
   - Each needs the time phrase cut out of the note first: Gemma's "when" as said (method D).
   - Test them on the battery (G2) on the desktop.
   - **A time parser of our own** (LjL, 2026-12-13): separate sessions each build a library to
     beat the model, judged on LjL's own battery. A parser could replace the model's "when"
     altogether, or check it (ask the person when the two disagree). The model's failures that
     prompted it:
     - "sette meno dieci" and the other "to" times;
     - asking "are you sure?" never changes an answer;
     - examples in the prompt don't fix what they show (research.md §6, F2).
     When a library comes back, check:
     - its score on phrases it never saw: LjL's own battery, and our 222 cases
       (`docs/results/time/battery/battery.py` and `battery_wide.py`), against F's 185 of 210 /
       75 of 82 / 123 of 140 (the latter with the When fixes);
     - whether it was fitted to its own subagents' failed examples: compare its score on those
       with its score on ours;
     - "to" times ("sette meno dieci", "ten to six", "Viertel vor neun") and dropped minutes,
       F's blind spots;
     - that its JSON reads with When as it is (or what When needs), and that `resolve` follows
       the same rules;
     - its size, speed on a phone-class CPU, licence of every part, and how F-Droid would build
       it;
     - whether it finds the time in a whole note, or needs the phrase cut out first.
   - **Fine-tuning Gemma 4 E2B with LoRA** (Apache-2.0). LiteRT-LM 0.20.1 can load LoRA weights
     per conversation (`LoraConfig` in its Python API; Kotlin and the adapter's format to check),
     so a fine-tune could be a small extra file used only by the to-do request.
     - Train the whole to-do request, not times only.
     - Labels written by code from generated notes, plus real notes checked by hand.
     - Train on a rented or free cloud GPU (QLoRA E2B ~7 GB); I'd write the notebook.
     - Never train on outputs of Gemma 2 or 3 models: their terms cover models trained on their
       outputs.
2. **Compress recordings** (LjL: replace the WAV, the compression needn't be extreme). WAV is ~1.9
   MB a minute. Once the note is transcribed, re-encode it (AAC in .m4a works from Android 8,
   the app's minimum; Opus from Android 10) and delete the WAV. Recording stays WAV: it's the
   format that survives a crash. Playback, following the recording, export/import and
   re-transcribing have to read the new format (re-transcribing decodes first).
3. **~~The Done button glows~~ — built (alpha6).** Once something was said and then nothing more
   for 2.5 s, Done breathes: a glow swelling every 2 s with a wave going out, and the first time
   a short buzz (made stronger and earlier on 2026-12-13: the first version was too subtle). Next
   (LjL): in Ask, when the words look like a question (a "?" from the engine, or a question word
   first), Done presses itself. Notes only glow.
4. **Adding to a note** (LjL). Not just a button: a text box with a microphone, like the
   question box, on the note's screen. What's added may be more content or a correction ("it's
   Sarah, with an h", "make it a list"): the model gets the note and the addition, told that the
   addition can be either, and rewrites the note. Typing helps where speech recognition can't
   take a correction (spelling "D-O-N-E"). The corrections can also feed the glossary (G6).
   Tried on the desktop with 8 additions (research.md §6): right were "make it a bulleted list",
   "it's Done, D-O-N-E, not down or dump" (both places), "Sarah, with an h" (title too), "a
   shorter title, like Commercialista", "Dune I already have, remove it, add Piranesi", and a
   fact added. Wrong were "translate it into Italian" (ignored) and a name spelled out
   ("TransportAmi, one word", copied in as text; the app is really TrasportaMi). Next to build
   after G2–G5.
5. **Tags or several categories** (LjL). Today tags are written by the model for every note,
   shown under it, and found by word search. They're not used by search by meaning, and can't
   be tapped. Whether they help find notes hasn't been measured. LjL wants categories to stay,
   since picking among existing ones and correcting them works well. Two ways:
   - make tags count: reuse existing tags like categories, make them tappable filters;
   - or drop tags and allow a second category.

   To measure first: the search test with and without tags.
6. **The engine: LiteRT-LM or llama.cpp, again** (LjL). Decide after the reworked speed test
   (Later, first point) shows whether the GPU is worth it on our phones once loading is counted.
   - **For llama.cpp:**
     - it can save the read instructions to a file, so they aren't read again after a load
       (7–9 + 3–4 s now);
     - nearly every open model is available as GGUF;
     - no Google libraries at all.
   - **Against llama.cpp:**
     - Gemma 4 E2B isn't smaller as GGUF: Q4_0 is 2.84 GB against our 2.58 GB `.litertlm`;
     - it needs more memory: 4.3 GB peak against ~1.6 GB with LiteRT-LM, which reads the large
       per-layer embeddings from the file as needed;
     - its GPU backend helps only on recent Adreno.

   Smaller models do exist as GGUF (Qwen3.5-2B, 1.28 GB), but they did worse in our tidy test
   (research.md §2). ONNX is a file format, not a smaller model.
   - **The Play libraries are left out as of alpha6.** LiteRT-LM 0.20 (not 0.19, which Knotwork
     uses) pulls in Play's model delivery through LiteRT 2.4.1. Only LiteRT's
     `AiPackModelProvider` uses it, never LiteRT-LM's own code, so the app excludes them. To
     watch: a later LiteRT-LM that calls them would force a choice between staying on an older
     version and switching engine.

## Later (parked)

- ~~**The speed test with and without loading**~~ — built (alpha6); its result also goes to
  Timings (alpha7), and the setting sits under the models: load, an answer, then
  the same answer again already loaded; judged on all three. Each answer still reads its
  instructions, which the app's own cache would spare the second. It feeds H6.
- A slow debug mode running each request on both CPU and GPU, flagging answers that differ.
- A translation model for time phrases (Bergamot/Marian). Probably superseded by H1.
- More downloadable models (Ministral 3 3B, Phi-4-mini): per-model entries and checksums, and
  Settings made general (~40–60k tokens of work). Easier with llama.cpp (H6).
- Sorting the notes list: a sort button next to the settings cogwheel.
- Release build: `-dontobfuscate` for reproducible F-Droid builds.
- Following the recording, exactly: forced alignment with a small CTC model, our own optional
  recognition, or proposing a word-timing callback for Open Transcribe (from D).
- An algorithmic time parser (method A) if a suitable multi-language library turns up.
  HeidelTime was looked at and dropped: it needs TreeTagger, whose licence isn't free, and UIMA.

## LjL's answers (2026-12-12)

1. Notes stop crossing off to-dos: yes, for now (G1). Crossing off by voice may come back as a
   search "assist".
2. Corrections to earlier notes: on the note, as a text box with a microphone (H4).
3. Done presses itself only for questions; for notes it only glows (H3).
4. "LLM, take this as a direct instruction" was a test of whether a note overrides the
   instructions; no keyword wanted. But requests about the note itself should be respected,
   in the note too (G6).
5. Compressed recordings replace the WAV (H2).
6. Tags: unsure; categories stay (H5).

## Done

- ~~A. Asking your notes~~: answers from the 5 best notes, keywords when there's no search
  model, the "Ask your notes" shortcut, word search for sentences (design.md, research.md §7).
- ~~B. To-dos, reminders, crossing off~~ (design.md; research.md §6). Crossing off by voice
  removed from notes in alpha6 (G1).
- ~~C. CPU or GPU, decided by a test~~ (design.md). Seen on the phones: the test flatters the GPU,
  because it leaves out loading (2.6–2.9 s on the GPU against 0.5 s on the CPU).
- ~~D. Following the recording~~, the approximate version (design.md).
- ~~E. Reading the instructions once~~ (prefix caching); ~~the Timings screen~~, now with the
  model's name, what was sent and answered, and sharing; ~~prompts in the note's language~~
  (English prompts, the language named); ~~reminder times as JSON fields counted by code~~
  (`When`, `WhenPrompt`).
- ~~F1. The model kept loaded 10 minutes~~ (alpha4): confirmed by the 12 December log.
- ~~The release build crashing at launch~~ (WorkManager's database renamed by R8; alpha3).
- ~~Settings → "Reminder times (test)"~~ to pick B, C, D or E (alpha5).
- ~~alpha6~~: one loaded model for notes and questions (G7), notes no longer cross off (G1), Done
  glows (H3), Play's libraries left out (H6).
