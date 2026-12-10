# InnerMonologue

Voice notes for a memory that needs help: summon the app, speak at once, and it keeps the
recording, writes down what you said, gives it a title and a category, and tidies it into a
readable note you can search for later. Everything runs on the phone (Android, English and
Italian).

<p>
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" alt="The notes, with search and categories" width="200">
  &nbsp;<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" alt="Recording, with the words appearing as you speak" width="200">
  &nbsp;<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" alt="A tidied note" width="200">
</p>

## How it works

1. **Speak at once.** Opening the app from the launcher starts recording (a setting turns that
   off), and so do the "New note" launcher shortcut and the Quick Settings tile. Audio is queued
   from the first moment, so nothing is lost while the speech engine gets ready.
2. **Recorded and written down together.** The recording is saved (WAV, crash-proof) while a
   speech app on the phone transcribes it live, through Android's speech recognition API
   (`EXTRA_AUDIO_SOURCE`, Android 13+) or the Open Transcribe interface. If the live transcription
   falls short, or no engine is set up yet, the recording is transcribed from its file later.
3. **Tidied.** A language model on the phone (Gemma 4 E2B, through Google's LiteRT-LM) gives the
   note a title, a category (reusing yours) and tags, and turns the transcript into tidy text:
   fillers and false starts gone, self-corrections applied, bullets for lists. The transcript and
   the recording stay with the note.
4. **Found again.** Full-text search over titles, text, transcripts and categories (accents
   ignored), by typing or by voice; filters by category.

## What it needs

- A speech app that works offline and takes recordings:
  - an **Open Transcribe** app: [Scrib](https://f-droid.org/packages/org.scrib.transcriber/), or
    [Anti-Vocale](https://f-droid.org/packages/com.antivocale.app/) with its Open Transcribe option
    turned on;
  - or, on Android 13+, a **speech recognition service** that honours `EXTRA_AUDIO_SOURCE`, such
    as [Marmalade STT](https://f-droid.org/packages/app.marmalade.stt/). Many don't (they listen to
    the microphone instead): **Settings → Test the speech engine** checks.
- For tidying: the Gemma 4 E2B model, 2.6 GB, downloaded on request from Hugging Face (pinned
  revision, SHA-256 checked); about 1.6 GB of memory while it works.
- A 64-bit phone (arm64 or x86_64; LiteRT-LM has no 32-bit build), Android 8+.

## Installing

Releases are **pre-releases** for now.

- **F-Droid:** from the [LjL-Droid](https://github.com/LjLies/LjL-Droid) repository, with "unstable
  updates" on (once the app has been added there).
- **APK:** from the [releases](https://github.com/LjLies/InnerMonologue/releases), or a debug build
  from the latest run under Actions.

## Status

First version, not yet tried on a phone: everything builds, the unit tests pass, the screens are
rendered in tests. What still has to be measured on real phones is in
[docs/research.md §5](docs/research.md#5-to-measure-on-a-device); what's planned is in
[docs/design.md](docs/design.md#next).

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
