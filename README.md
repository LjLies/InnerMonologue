# Inner Monologue

Voice notes for a memory that needs help: summon the app, speak at once, and it keeps the
recording, writes down what you said, gives it a title and a category, and tidies it into a
readable note you can search for later. Everything runs on the phone (Android, English and
Italian).

<p>
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" alt="The notes, with search and categories" width="200">
  &nbsp;<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" alt="A tidied note" width="200">
  &nbsp;<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" alt="To-dos and reminders from the notes" width="200">
  &nbsp;<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" alt="A question answered from the notes" width="200">
</p>

## How it works

1. **Speak at once.** The "New note" launcher shortcut and the Quick Settings tile start
   recording straight away (opening the app can too, with a setting); opening the app normally
   shows the notes. Audio is queued
   from the first moment, so nothing is lost while the speech engine gets ready.
2. **Recorded and written down together.** The recording is saved (WAV, crash-proof) while a
   speech app on the phone transcribes it live, through Android's speech recognition API
   (`EXTRA_AUDIO_SOURCE`, Android 13+) or the Open Transcribe interface. If the live transcription
   falls short, or no engine is set up yet, the recording is transcribed from its file later.
3. **Tidied.** A language model on the phone (Gemma 4 E2B, through Google's LiteRT-LM) gives the
   note a title, a category (reusing yours) and tags, and turns the transcript into tidy text:
   fillers and false starts gone, self-corrections applied, bullets for lists. The transcript and
   the recording stay with the note: tap a word to play from it, and see the words being said
   as it plays.
4. **To-dos and reminders.** The same model picks out things to do and reminders ("remind me
   tomorrow at eleven…", rung with exact alarms; the app works out the date from the words).
   What it understood shows on the note, with Undo. To-dos are crossed off by tapping them.
5. **Found again.** By words (full-text, accents ignored) and by meaning (EmbeddingGemma 2 on
   the phone: "pet injections" finds the note about the cat's vaccination, across Italian and
   English too), typed or spoken; filters by category. A question ("when is the dentist?") is
   answered from the notes found, citing them; the "Ask your notes" shortcut asks by voice.
   Notes can be exported to a zip and imported back.

## What it needs

- A speech app that works offline and takes recordings:
  - on Android 13+, a **speech recognition service** that honours `EXTRA_AUDIO_SOURCE`, such as
    [Marmalade STT](https://f-droid.org/packages/app.marmalade.stt/), the best fit: it corrects
    earlier words as it goes, and can also be the voice input for asking by voice. Many services
    don't take recordings (they listen to the microphone instead): **Settings → Test the speech
    engine** checks;
  - or an **Open Transcribe** app: [Scrib](https://f-droid.org/packages/org.scrib.transcriber/), or
    [Anti-Vocale](https://f-droid.org/packages/com.antivocale.app/) with its Open Transcribe option
    turned on.
- For tidying: the Gemma 4 E2B model, 2.6 GB, downloaded on request from Hugging Face (pinned
  revision, SHA-256 checked); about 1.6 GB of memory while it works. The instructions it follows
  can be changed in Settings.
- For search by meaning: EmbeddingGemma 2 (165 MB), downloaded the same way.
- A 64-bit phone (arm64 or x86_64; LiteRT-LM has no 32-bit build), Android 8+.

## Installing

Releases are **pre-releases** for now.

- **F-Droid:** from the [LjL-Droid](https://github.com/LjLies/LjL-Droid) repository, with "unstable
  updates" on (once the app has been added there).
- **APK:** from the [releases](https://github.com/LjLies/InnerMonologue/releases), or a debug build
  from the latest run under Actions.

## Status

Early. First tried on a phone on 2026-12-10: recording, transcription and tidying work end to
end. Still to measure on real phones, and what's planned:
[docs/research.md §5](docs/research.md#5-on-a-device), [docs/design.md](docs/design.md#next).

## Documentation

- [docs/research.md](docs/research.md): what was checked before building it (speech APIs, Open
  Transcribe implementations, models and their licences, LiteRT-LM vs llama.cpp, measurements).
- [docs/design.md](docs/design.md): how the app is put together, and what's next.

## Building

```bash
./gradlew assembleDebug
```

Unit tests: `./gradlew testDebugUnitTest`. Screens rendered to PNGs (Robolectric):
`./gradlew testDebugUnitTest --tests '*ScreenshotTest*' -Pscreenshots=DIR`.

## Licence

GPL-3.0-or-later; see [NOTICE.md](NOTICE.md) for the parts from elsewhere.
