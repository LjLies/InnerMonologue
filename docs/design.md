# Design

How InnerMonologue is put together, and why. The research behind the choices is in
[research.md](research.md).

## The idea

An app for a memory that needs help: summoned in a moment, listening at once, and then doing as
much as it can by itself (writing down what was said, making it readable, titling and filing it)
so the note can be found and read easily later.

## A note's way

```
speak ──► RecordingService ──► WAV file (audio/note-<time>.wav)
              │   (mic, 16 kHz mono)
              └──► LiveSession ──► speech engine (live text on screen)
Done ──► engine finishes ──► note: TIDYING   (whole recording transcribed)
                          └─► note: TRANSCRIBING (engine stopped early / failed / none chosen)
ProcessingService: TRANSCRIBING ──► file transcription ──► TIDYING ──► Gemma 4 E2B ──► DONE
```

Each note has a `Stage` (`data/Note.kt`): RECORDING, TRANSCRIBING, TIDYING, DONE. Whatever can't
happen now (no engine chosen, model not downloaded, an error) leaves the note waiting, with a
`problem` to show; it moves on when that changes (an engine chosen, the model installed, the app
opened again). The recording is never lost: a note left at RECORDING by a crash is repaired at
start (`App.recoverInterrupted`).

## Parts

| Package | What |
|---|---|
| `audio` | `Recorder` (AudioRecord thread, 100 ms buffers, level), `Wav`/`WavWriter` (header synced every 2 s, repair after a crash) |
| `record` | `RecordingService`: microphone foreground service; tees audio to the file and the live session; finishes the note |
| `transcribe` | `Transcriber` (live + file), `QueuedSession` (queue + writer thread, so the mic never waits), `RecognizerTranscriber` (SpeechRecognizer + `EXTRA_AUDIO_SOURCE`, pipe live / file afterwards, segmented session), `OpenTranscribeTranscriber` (AIDL, `openStream` or `transcribe`), `Engines` (discovery), `EngineTest` (TTS sentence → engine, watching for a microphone opened meanwhile) |
| `ai` | `Model` (the pinned `.litertlm` files: Gemma 4 E2B, EmbeddingGemma 2; SHA-256), `ModelDownloadService` (queued, resumable), `NoteModel` (LiteRT-LM engine; fresh conversation per request, greedy, loop guard, timeout), `NotePrompt` (fixed format + editable writing rules, answer parser, chunking, loop detection), `SearchModel` (LiteRT-LM `EmbeddingEngine`, shared, closed when idle) |
| `work` | `ProcessingService`: transcription from files and tidying, newest note first; then the search vectors of new or edited notes; unloads the models when done |
| `data` | `Note`, `NoteStore` (SQLite + FTS4 unicode61 index + `vectors` table; `notes` StateFlow), `Search` (hybrid ranking) |
| `ui` | Compose, Material 3, the family's look (soft cards, rounded shapes, own palette: teal) |

## Decisions

- **The app owns the microphone**, and the speech engine gets a copy of the audio: that's what
  lets it record and transcribe at once, and keep the recording.
- **WAV, not a compressed format**: nothing to lose if the app is killed mid-note; about 2 MB a
  minute. Compressing old recordings (Opus) is a possible later step.
- **Two transcription routes** (Android's API with an allowlist by test; Open Transcribe), because
  neither alone covers the engines people have (research.md §1).
- **Gemma 4 E2B on LiteRT-LM**, CPU by default, GPU optional with fallback (research.md §2).
  Downloaded, not bundled: 2.6 GB, and F-Droid has no partial updates.
- **The model answers in a fixed labelled format** (TITLE / CATEGORY / TAGS / NOTE), parsed
  leniently (Italian labels, markdown, missing labels). Existing categories are given to the
  model so it reuses them; matching ignores case and accents.
- **Plain SQLite**, no Room: tables for notes and vectors and an FTS4 index, no annotation
  processing.
- **Hybrid search**: words first (what you remember saying), then meaning (what it was about).
  A vector is keyed by its model and the text it was made from, so edits and a future model
  change re-index by themselves. Brute-force cosine over all notes: thousands take milliseconds.
- **Editable writing rules, fixed format**: the user can change how notes are written
  (Settings → How notes are written), not the labelled answer format the app parses.

## Next

The detailed plan for the next parts (asking your notes, to-dos and reminders, CPU/GPU
choice, following the recording) is in [plan.md](plan.md). Other ideas:


- Measure on the Pixel 7a and the OnePlus 8T (research.md §5), and adjust the prompt on real
  Italian notes.
- Tune the search thresholds on real notes; split long notes into several vectors.
- Answers to questions ("when is the dentist?") from the notes, with the writer model.
- Pause and resume while recording (keep feeding silence to the engine, or split sessions).
- A home screen widget that records with one tap; recording from the lock screen.
- Timestamps from Open Transcribe segments: tap a sentence to play it.
- Compress old recordings; export and backup of notes.
- A small fine-tuned multilingual tidying model that could be bundled (research.md §2).
