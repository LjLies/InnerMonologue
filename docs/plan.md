# Plan

Rewritten 2026-12-12 from LjL's Timings log of 11–12 December (alpha5, reminder times by method E)
and LjL's answers the same day; reviewed with LjL on 2026-12-13. The findings are in research.md
§6 ("Phone log, 12 December" and after), the decisions in design.md. Items done or decided are
crossed out but kept for reference; finished work is also listed briefly at the end.

## The order now (LjL's review, 2026-12-13)

Mechanical things first, which need little tweaking, and tests that take time but few tokens.

1. ~~**One request per note** (G8)~~: tested and built (PR on `claude/g8`, stacked on night
   hours).
   Then the prompts fixed for lists that only inform and requests about the note (PR on
   `claude/lists-prompts`, stacked on G8).
2. ~~**Night hours** (G3)~~: built (PR on `claude/night-hours`, stacked on alpha7).
3. **Only method F** (G2): remove B–E, `WhenPrompt` and the "Reminder times (test)" setting.
4. **Spoken answers** (G5): every answer read aloud, not the notes it cites.
5. **Compressed recordings** (H2).
6. ~~**The slow CPU-against-GPU debug mode** (Later)~~: built (design.md, "Comparing the
   processors"); LjL to turn it on and share a Timings log.

Then the things that need a design first:
- asking for a time (G10);
- **the search "assist"** (G1): crossing off, and acting on what a search finds;
- adding to a note (H4, a mockup first);
- asking about times (G5);
- tags or several categories (H5);
- the engine (H6);
- **the assistant** (I, LjL 2026-12-14): designed, being built.

## G. Now: from the 12 December log

1. **~~Notes cross off to-dos~~ — decided and built (alpha6).** With 14 or more open to-dos sent
   along with every note, the model copied them all back in 6 of 22 notes (17–25 s each), and "I
   hit done now" crossed off an unrelated to-do. Prompt changes didn't help (research.md §6).
   LjL: crossing off is an action, not a note. The to-do request now gets the note alone: nothing
   to copy, nothing to cross off by mistake, and less to read. Crossing off is by tapping (To do
   view, reminder notification) for now.
   - **Embeddings before the model** (LjL's recurring point). **Built for asking since 11
     December** (A): the model gets the 5 best notes of the search, by meaning (EmbeddingGemma) and
     by words, not just on screen. With no search model installed, it asks the model for keywords
     instead. `AskPrompt.MAX_NOTES` = 5. LjL: 5 may be few. Each note is ~100–300 tokens, so 8–10
     would cost a few seconds more of reading on the GPU; to try.
     - What was never built is the other list: the open to-dos sent with every note, so that a
       note could cross them off. That was the first 30 (`MAX_OPEN` = 30, not chosen by
       embeddings), and it didn't scale. LjL proposed choosing them with embeddings (11 December,
       F7). It went away with G1, as notes no longer cross off.
     - Crossing off through search would choose by embeddings (below), and so would G5's
       questions about times.
     - **Note for Claude:** when LjL asks for "embeddings before the model", say plainly that
       asking already does it, and what is still missing (crossing off, questions about times).
       LjL asked this several times without being told (2026-12-13).
   - **Next to design: crossing off as an "assist" in search** (LjL; the way crossing off comes
     back). Its candidates are the open to-dos and reminders, chosen by embeddings: short lines,
     so 20–30 of them cost the model little to read, unlike whole notes (G1's old list was 30). Search already gathers notes, and
     the search model can pick the few open to-dos a sentence could be about. "I called Anna"
     typed or said in search would offer to cross off "Call Anna". Open:
     - how to tell what the user wants (today the model is only asked when the search looks like
       a question);
     - how to show what can be done from there;
     - a way to tick every candidate at once ("All of these"): the old "Which one did you do?"
       list made LjL tick each one.
2. **~~Reminder times: "tomorrow" and "at 6" vs "in 6 hours"~~ — decided: method F, then InTime
   (alpha7).** F's `"in"` or `"day"` fields beat E's (research.md §6). The large battery was
   done: 244 cases (our 82 and 140 and 22), and InTime's own 1,952. InTime reads 242 of our 244,
   F 219.
   - **Next (LjL):** keep only F. Remove methods B–E, `WhenPrompt` and the "Reminder times (test)"
     setting. F's fields stay in the prompt for the languages InTime doesn't read.
   - When the model marks a reminder but InTime finds no time in a language it reads, the
     model's time is used and the reminder always waits in "Check the time" (alpha7).
   - "Immediately", "subito", "right now": InTime gives `{"in": {"minutes": 0}}`, now.
   - Kept for reference: F's misses were "to" times ("sette meno dieci"), dropped minutes, and
     counting from another day ("a week from tomorrow"). Asking it "are you sure?" never changed
     an answer, and examples in the prompt didn't stick.
3. **~~Night hours~~ — built (LjL's rules, 2026-12-13; `claude/night-hours`).** A setting for when
   night is, by default 23:00–07:00 (`data/Night.kt`). A reminder that would ring then:
   - said as a bare hour ("alle 2", "at 6:30"): moved 12 hours, to the day, without asking (LjL:
     "alle 2" should simply be 14:00);
   - said as meant ("alle 2 di notte", "3 am", "alle 23", "this time", or "tra 30 minuti" said
     late): kept, and waits to be checked ("are you sure? that's during your night");
   - on a night longer than 12 hours, where both readings of a bare hour are at night: kept, to
     be checked.
   - "Tomorrow" said after midnight, before the night ends, is today's date (in the app, not in
     InTime). Confirmed by LjL: the log's "tomorrow" notes after midnight all meant that.
   - A reminder waiting to be checked gets a "Confirm <time>" button on the notification of what
     was understood: without one, LjL thought "check" reminders might never be noticed. Asking
     aloud ("2pm?") doesn't fit notes processed in the background.
4. **Reminder text that makes no sense when it rings:** "Remind me about this in 30 minutes"
   rings as "This"; "Ricordami che…" stays at the start.
   - A fix in code was tried and dropped (2026-12-13). Cutting "remind me that" and replacing
     "this" by the note's title is ad hoc: "ricordami di" isn't "ricordami che", and every
     language has its own. LjL: the "this" note was a silly test note anyway.
   - Better: the model writes the reminder's text as something that makes sense alone. Part of
     G8's prompt.
   - LjL's idea for what's left over ("Remind me to", "I have to", "Don't forget to", "Remember I
     must"): a separate, narrow request that only removes such openings from reminder texts. It
     runs later, while the phone is idle and charging. A leftover "Remind me to" is cosmetic,
     not breaking, so it can wait for a moment that costs nothing.
5. **Asking the notes:**
   - ~~**Time ranges**~~ — built (2026-12-24, research.md §7): InTime gives the range and Gemma gets the
     reminders due and the notes written in it. Left: to-dos have no date, so
     they aren't listed; an appointment only mentioned in a note, with no reminder, is found by
     the search alone. From LjL's phone log (24 December):
     - ~~When nothing is due or written in the range, the ordinary question that follows answers
       about other days~~: the model is told that the range is empty (built, to try on the phone).
     - ~~Of many reminders in a past range, the 10 nearest to now all fall on its last day~~:
       kept as it is (LjL, 24 December): the closest in time is the safe choice, above all for
       what's to come, and the card says that there are more.
     - Reading 10 reminders and 10 notes takes most of the wait: fewer would be faster,
       fewer notes above all: a reminder is one line.

     The reasoning that led to it:
   - **Reminder times in the notes given to the model** (LjL): "which reminders ring during the
     night?" was answered "none" because the model never sees the times. Give each note its
     reminders and to-dos with their state ("Reminder: Sat 12 Dec 18:00, pending").
     - The catch (LjL): the notes are chosen by search, by meaning and by words. A question about
       a time ("what's on tonight?") doesn't find notes by their reminders' times.
     - Better: the app matches times itself. InTime reads the time range in the question
       ("stanotte", "next week"), and the app picks the reminders and to-dos due then, more
       reliably than the model would. The model gets those, with their notes, to answer from.
   - **A second round when not found** (LjL): if the model answers NOT FOUND, ask it for keywords,
     search again, answer once more. Two more requests (~5–8 s), only when the first failed.
   - **Spoken answers** (LjL): Android's TextToSpeech, already used by the engine test. Every
     answer, but not the notes it cites. Easy: next in order.
6. **Tidying** (LjL, 2026-12-13: either nearly impossible with a small model, or hard to build;
   kept for reference):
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
7. **Speed:**
   - E's to-do instructions take 7–9 s to read once per load, against 3–4 s for tidying. A
     shorter field list would help. Reading both instructions at load, rather than one after
     the other, would hide some of it.
   - **Loading the model while the note is dictated** (LjL, 2026-12-19; Codex's deferred plan
     on `codex/gemma-warmup-notes`, `docs/gemma-warmup-experiment.md`, not merged, no code). The
     model will be needed, so load it once recording starts, only if memory allows and at low
     priority, so that speech recognition stays fast. Order:
     0. (2026-12-25) YNNPACK makes this easier: it loads in 0.6-1.4 s without a cache, and what is
        left of the wait after a break is mostly the instructions (9-11 s for both sets).
        **Built (2026-12-25), to be tried on both phones** (`Warmup`; design.md): loading and
        reading the instructions start one second into a recording, skipping the steps
        below, since YNNPACK's load is short and LjL can turn it off in the Timings screen to
        compare. A "Finishing the live transcription" entry in the Timings says how the speech
        engine and the microphone did, and how much was read. To look at, with and without: the
        time to finish, the longest wait for text, sound recorded against time passed, and
        whether memory was enough. First try, at nice 9
        on all cores: the wait was gone, but the live text stopped for up to 15 s (research.md §2).
        Second try, on the slow cores only: the live text slows down a
        little, bearably (LjL), and the title comes sooner, but less so when the note is done
        while the to-do instructions are being read. **Now only the tidying's are read ahead; to
        be tested, also with short notes and on the other phone.** Tried
        (research.md §2): good on one phone, doubtful on the other. **Third try, to be tested:
        all cores at idle priority**, with a switch to compare. llama.cpp's saved instructions would do away with
        the wait, but LjL isn't changing runtime now (2026-12-25).
     1. First find out why LOAD now takes 18 s (#53's LOAD line, research.md §6, 19 December).
        With the cache, a load is mostly reading a file (0.5–1.4 s, 7 s cold) and is cheap to
        do early. Without it, it repacks the weights: 18 s of CPU and 3.5 GB, the worst thing to
        run beside a recognizer. So warm only when the cache is complete (`cacheReady`).
     2. Early LOAD alone, through `LoadedModel.warm` (the assistant already uses it): a few
        seconds into a recording, when `ActivityManager.MemoryInfo` isn't `lowMemory` and
        `availMem` leaves room. Measure:
        the live transcript's delay and dropped audio, with and without, on both phones.
     3. Only if that works, early PRIME of the tidy instructions (8 s of prefill, the biggest
        part of the wait after a load). That is real CPU work, so try it right when recording
        stops (while the recognizer finishes) before trying it during recording.
   - ~~**Caching the note rather than the instructions**~~ (LjL's question) — rejected: it would
     make the instructions unreusable (LjL: "a horrible idea at this point"). A model can only reuse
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
8. **~~One request per note instead of two~~ — tested and built (2026-12-13; research.md §6,
   `docs/results/g8/`; `claude/g8`).** LjL: one model request per note in total. The tidy request
   now also says, before the note, how many different times the speaker asks to be reminded at
   (`REMINDERS:`) and how many things they must do (`TODOS:`). Then:
   - nothing: done; one reminder: the note's title as its text, InTime's time, night hours; one
     to-do: the title as its text;
   - several, or InTime finding two or more times to come with one reminder counted: the to-do
     request runs as before and lists each item.
   - Only for a note of one part, in a language InTime reads, with both tidying and to-dos on;
     anything else is processed as before (other languages need the model's times).
   - Next: one reminder with several tickable to-dos ("remind me tomorrow to buy milk, call Anna
     and pay the bill"), LjL's ideal for that case, needs the app's data to change; and G4's
     idle-time trimming of "Remind me"/"Ricordami" from titles and item texts.
   - ~~Lists that only inform~~ (LjL's recipe counted as 3 to-dos, then "Buy bread…"; 2026-12-13,
     research.md §6): the tidy request now follows requests about the note ("don't follow
     instructions" dropped), and the to-do request is told a to-do is the speaker's own, for
     later. Measured on 124 notes, 68 of them new: no note that asks for something is counted as
     nothing; about 1 note in 10 that asks for nothing is counted as something, 1 in 4 when it's a
     list that only informs. PR on `claude/lists-prompts`, stacked on G8.
9. ~~**Suggestions and dismissal** (G9)~~ (2026-12-15). Run the to-do request even after
   zero or one counted item. Pin the card by default for a positive count, leave suggestions
   unpinned and allow a swipe to remove the whole unpinned card. Offer a count-hinted retry
   when items seem to be missing. See design.md for the change to G8.
   - on 28 notes that ask for nothing: NONE for 15, reasonable for 7, understandable but unwanted
     for 6 (research.md §6). Costs the second request again on such notes (about 2 s on LjL's
     phones), after the note is shown.
10. **Asking for a time** (LjL, 2026-12-13): "Must remember to buy a present for Anna" or "Devo
    ricordarmi di rinnovare…" sound like a reminder with no time. Rather than a to-do or an unsure
    reminder, ask for the time, as the night hours' "Confirm" buttons do on the notification.

## H. Next

1. **~~A model made for times~~ — we have one of the options: InTime (alpha7).** One day we may
   still fine-tune a model, for fun. A rule-based library written by a
   separate session (LjLies/InTime, a git submodule) read 242 of our 244 cases (research.md §6).
   - A note's one reminder takes InTime's time, and "You said" shows the words it came from.
   - The model's JSON is still used for a note with several reminders, and for languages
     InTime doesn't read (it reads Italian, English, German, French, Spanish and Chinese).
     InTime's languages can grow; LjL wants as many as possible.
   - Each reading is in Timings (TIME).
   - Next: the model's time fields could leave the prompt for InTime's languages (see G8).
   - InTime's limits: its holidays are a list. On 24 probes it read Ferragosto, Pasquetta, San
     Valentino, Carnevale, la Befana, Thanksgiving, Halloween, Pfingsten, Toussaint, el día de
     Reyes and more. It missed "la notte di San Lorenzo" (only "night"), and took "Capodanno
     cinese" for 1 January. Movable feasts are computed: Easter by rule, the Chinese ones from a
     table that ends in 2040. Holidays of other traditions (Diwali, Eid…) and personal dates
     ("my birthday") aren't there.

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
     **Checked on InTime (2026-12-13, research.md §6):**
     - phrases it never saw: 242 of our 244. LjL's own battery is still LjL's to run;
     - not fitted to its examples: its tests share none of our templates, and its held-out
       first run was 95.1%;
     - "to" times and dropped minutes: all right;
     - its JSON: the app uses InTime's own `resolve`, whose rules are When's;
     - a ~200 KB jar, ~1 ms a note, GPL-3.0, built from source (submodule);
     - it finds the time in a whole note, and says which words.

     The checklist, as written beforehand:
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
2. **Compress recordings** (LjL: replace the WAV, the compression needn't be extreme; an
   unencumbered format, and nothing that hurts transcribing the recording again). Recording
   stays WAV, the format that survives a crash. Once the note is transcribed, the WAV is
   re-encoded and deleted. Playback, following the recording, export/import and re-transcribing
   (which decodes first) then read the new format. WAV is ~1.9 MB a minute. Fifth in order.
   - **Opus in Ogg** (Android 10 and later: `MediaCodec`'s Opus encoder and `MediaMuxer`'s Ogg
     output, API 29). "Ogg" here means Opus in Ogg: Android has no Vorbis encoder.
     - Opus isn't for voice only. It has a speech mode (SILK) and a music mode (CELT), and is
       used for music at 64–128 kbit/s. It is royalty-free (RFC 6716).
     - At 32–48 kbit/s mono, speech sounds the same as the original, at 0.25–0.35 MB a minute.
       Speech recognition is reported to lose accuracy only well below that (around 12 kbit/s and
       less): to confirm on the phone, by transcribing the same note again from WAV and from Opus.
   - **AAC in .m4a**, from Android 8. Every Android has an AAC encoder (a software one,
     `c2.android.aac.encoder`, and often a hardware one), so no encoder of our own is needed.
     The app would ship no codec, only use the phone's. But AAC is a licensed format, not an
     unencumbered one, even if the basic AAC-LC patents are largely expired.
   - **Android 8 and 9:** neither Opus nor Ogg. Choices: keep WAV there, or use AAC there only.
   - Both stay options (LjL, 2026-12-13). Opus is the unencumbered one, if the transcription check
     passes. LjL's doubt was that Opus is meant for voice only and low quality, which it isn't.
   - **Hardware encoders:** phones often encode AAC in hardware, Opus rarely: Android's Opus
     encoder is the software `c2.android.opus.encoder`. For notes this doesn't matter. Encoding
     a minute of speech in software takes well under a second, once, after transcription, so
     hardware AAC is no reason to choose it.
3. **~~The Done button glows~~ — built (alpha6).** Once something was said and then nothing more
   for 2.5 s, Done breathes: a glow swelling every 2 s with a wave going out, and the first time
   a short buzz (made stronger and earlier on 2026-12-13: the first version was too subtle). Next
   (LjL): in Ask, when the words look like a question (a "?" from the engine, or a question word
   first), Done presses itself. Notes only glow.
4. **Adding to a note** (LjL; wanted, but a mockup of the screen first). Not just a button: a
   text box with a microphone, like the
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
   - **By keyboard: built** (2026-12-19, #58): a pencil opens the note in a full-screen editor,
     cursor at the end (design.md, "Editing a note"). That covers typed additions and fixes,
     the title included, with no model.
   - **Still to build: additions and changes by asking** (LjL, 2026-12-19: "we cannot change
     them by directing the model"). The box above, spoken or typed. What it must handle, beyond
     the prompt: an addition by voice keeps its own recording and transcript after the note's
     (segments shifted, or a second recording); only the addition is looked at for to-dos and
     reminders (the note's existing ones aren't found twice); the model may change title,
     category and tags with the text; search by meaning re-reads it as after a keyboard edit;
     and an undo, since the model rewrites the whole note. Each a step of its own.
5. **Categories by topic, tags for word search.** The writer picks one topic in the background
   and gets localized starter suggestions while the library has fewer than eight category
   names. A suggested topic joins the category list when a note uses it. Reusing an existing
   label across languages keeps one filter for that topic. Tapping a tag in a note searches
   the notes for it (#62).

   [Cloud trials](research.md#10-generated-tags-and-categories-2026-12-17) found useful
   keyword matches from tags and unreliable secondary category and project assignments.
   A project catalog with user-maintained names and aliases is a possible way to offer
   finer filters later.
6. **The engine: LiteRT-LM or llama.cpp, again** (LjL). A large task, and less pressing now that
   InTime reads the times and the Play libraries are gone. Decide after the reworked speed test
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

## I. The assistant (LjL, 2026-12-14)

Inner Speech as the phone's optional assistant app: invoked, it takes a spoken note or a
spoken request (search or question) and answers requests aloud. The design is in design.md
("The assistant"), the findings in research.md §8. In order, each a PR LjL tests on the phone
(opened 2026-12-14: #26, #27, #28, to merge in that order):

1. **Spoken answers** (G5): `Speaker` over Android's `TextToSpeech`, the "Read answers aloud"
   setting, answers read in the search bar too.
2. **Note or request** (`RequestDetector`): plain Kotlin rules on the live text, with JVM tests
   of English and Italian openings.
3. **The assistant itself**: `AssistActivity` (disabled until turned on), the guided screen in
   Settings, the listening screen that decides, ends a request on silence, answers it, and
   offers "Save as a note".

Decided (LjL, 2026-12-14): on the lock screen it takes notes; a request asks to unlock before
anything from the notes is shown or read aloud.

Done (2026-12-21): a note saved from the assistant tells its to-dos, reminders and
suggestions in a notification, since the note itself isn't shown (design.md, "One notification
for what a note gave").

Open:
- Follow-up questions without invoking it again: not in the first version.
- Languages beyond English and Italian for the detector's word lists.

## J. After the Codex review (LjL, 2026-12-19)

The review of Codex's PRs (research.md §6 "Codex's PRs on the wide battery") left these:

1. **Merge order** once tested on the phone: #47, #56 (the C3 cards, contains #47), #36, #49,
   then #60 (the language fix, on #49; it will need merging with #47 and main). #35 held.
2. **#36's fallback:** an advance reminder whose anchor has no time falls back to 09:00
   (`When.DEFAULT_TIME`), while #38 puts reminders without a time after the night. Pick one.
3. **"Try splitting" is often offered for nothing:** TIDY counts an item twice (a reminder and a
   to-do for the same thing), so fewer items were found than counted. Offer it only when the note
   reads like a list, or stop counting to-dos inside reminders.
4. **#35:** move its docs to their own PR; the code made no clear difference (+12/−10).
5. **Asking shows a text status** ("answering your question…") while the notes now show work
   with shapes. Give it a graphical one too: a book turning its pages, or an animated icon in the
   search box (where the X is, or on the left). After the card redesign, which sets the look.
6. **Swipe a note away in the list** (LjL). To-dos already have their boxes.
7. **Punctuation in TIDY** for when the app is also a speech engine: quotation marks,
   parentheses, which speech doesn't make obvious. Check whether Gemma places them well first.
8. **Suggestions when TIDY counted nothing:** ~~a prompt experiment~~ done (research.md §6,
   "Suggestions and looking again", 2026-12-20): ACTIONS is asked for appointments of the
   speaker's own and for implied to-dos (a recipe's ingredients), and the reminder it suggests
   is kept. It also suggests other people's appointments and opening hours (fine for LjL).
   A single counted to-do with one time to come becomes a reminder to check when ACTIONS,
   told about the time, answers one (the dentist in both languages does; "I need to buy shoes
   tomorrow" still doesn't); so do several counted to-dos with times (ci499). Short Italian
   notes taken for English: PR #76. A deadline counts as the time to remind at (LjL, 21 December);
   an X beside a time to check turns its reminders into to-dos. To see (28 December): whether wrong suggested times (about 6 in 61 notes) need it on other times too. Later, maybe: remind ahead of
   a deadline (a day before "within a week", an hour before "in 3 hours"), which needs ACTIONS
   to mark deadlines. Open (LjL, ci499): misheard words ACTIONS keeps ("Dent") need another
   idea than a rule in the prompt, which made things worse.
9. **Statements made into to-dos** (LjL's log, 19 December): "I am about to try CI358" →
   "Try CI358", "I must pay more attention", "I want to see the light theme" → "Switch to the
   light theme", "we need note editing, with a keyboard" → "Do note editing", "Get a keyboard".
   TIDY counted none in each. They show as unpinned suggestions, so nothing rings, but they
   clutter the To do view. Prompt experiment: a to-do is something the speaker still has to do
   and would want to tick off; test on the 183 plus these notes. With 8's suggestion request
   (2026-12-20) these notes answer NONE when TIDY counts nothing, which is when they came.
10. **A time counted from another reminder:** "remind me tomorrow morning… and then one hour
    later remind me again" gave the second as "in 1 hour" from now. Needs a way to say "after the
    previous one" (a field such as `"after": "previous"`), read by the app; test first.
11. **Reminders on an event, not a time** ("remind me when the filter arrives"): Gemma wrote
    `{"in": {"minutes": 0}}`, which the app reads as no time, so the reminder waits for a time to
    be checked. Consider saying so on the card ("when the filter arrives") and offering a time.
12. **A glossary of the speaker's words** (LjL): when a word is corrected (Gemma, heard as
    "Jamma", "Jem"), keep it with its spelling, and use it to correct notes through Gemma's
    instructions, or as hint words for the speech recogniser if it accepts any. **Researched
    2026-12-22** (research.md §1, "Names the recogniser mishears"): in the tidying instructions Gemma
    ignores it; as a short request of its own it works. Proposed:
    - a list in the settings: the name, optionally what it is, and how it was misheard before;
    - after transcribing, if the list isn't empty, one request answering "heard => name" lines; the app
      checks both sides, replaces, and tidying and to-dos then get the corrected transcript;
    - the note shows what was replaced, with undo; the original transcript is kept;
    - correcting a name in a note offers to add it to the list.
    To settle first: the time it adds on the phone, and whether to ask Gemma a second time about each
    correction (fewer wrong names, 1–2 s each on the desktop).
13. **An advance reminder whose appointment has no time in the note** ("an hour before the
    dentist tomorrow"): today it waits to be checked, proposed at 9:00 of that day (the app
    can't count back from an unknown time). Idea (LjL, 2026-12-20): look for the appointment in
    other notes ("dentist tomorrow at 15" said earlier) with the search the app already has, and
    offer that time in the check, never set it silently: two dentist notes, or an old one, would
    give a wrong alarm. How (LjL): the embeddings model finds the 2 or 3 closest notes,
    given to ACTIONS as context. **Before it ships, run the full test batteries** (the 183-note
    ACTIONS battery and the TIDY ones), not a handful of notes (LjL): Gemma is likely not to
    treat the other notes as context only. Open to-dos sent with the note were copied back as new
    items (research.md §6), and the same can happen here: items and reminders taken from the
    context notes instead of the note being processed.
14. **Questions about which notes are about something** (LjL's log, 19 December; research.md §7):
    PR #65 gives the search model each note's category and the question without its frame,
    and the prompt the categories. Left: such a question can have more right notes than the five
    sent (now in rounds of 5, 10 and 20 notes while every one is cited: to try on the phone); when it names a category ("which notes are about cooking?") the app could list that
    category's notes itself, as search results, without the model. The answering indicator
    (item 5): a spinner in the search box, in PR #65.
    From LjL's phone test (ci486, 20 December): a round of 20 took 19 s (38 s for all three, on
    "which notes concern app coding?"), so a cap at 10 or a time limit may be better; a later
    round can drop a note an earlier one cited (recipes: [5]); notes that are only a question
    ("A che ora devo andare dal dentista?") get cited as answers. Questions with a time range
    ("between tomorrow and next week", "before now") are the item in G above, now built.

## Later (parked)

- ~~**The speed test with and without loading**~~ — built (alpha6); its result also goes to
  Timings (alpha7), and the setting sits under the models: load, an answer, then
  the same answer again already loaded; judged on all three. Each answer still reads its
  instructions, which the app's own cache would spare the second. It feeds H6.
- ~~A slow debug mode running each request on both CPU and GPU, flagging answers that differ~~ —
  built (2026-12-21): the "Compare CPU and GPU" switch on the Timings screen (design.md).
- ~~A translation model for time phrases (Bergamot/Marian)~~ — not needed now that InTime reads
  the times. It might one day let InTime serve more languages.
- More downloadable models (Ministral 3 3B, Phi-4-mini): per-model entries and checksums, and
  Settings made general (~40–60k tokens of work). Easier with llama.cpp (H6).
- Sorting the notes list: a sort button next to the settings cogwheel.
- Release build: `-dontobfuscate` for reproducible F-Droid builds.
- Following the recording, exactly: forced alignment with a small CTC model, our own optional
  recognition, or proposing a word-timing callback for Open Transcribe (from D).
- ~~An algorithmic time parser (method A)~~ — done: InTime (H1).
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
- ~~alpha6~~: one loaded model for notes and questions, notes no longer cross off (G1), Done
  glows (H3), Play's libraries left out (H6).
