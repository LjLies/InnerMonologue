# Research notes

What was checked before and while building Inner Speech, with sources, so decisions can be
revisited without redoing the work. Dated entries; newest findings are added at the end of each
section. Measurements are ours unless a source is named.

## 1. Transcribing with a speech engine already on the phone

The app records audio and must turn it into text without shipping its own speech model.

### Android's own API: `SpeechRecognizer` + `EXTRA_AUDIO_SOURCE` (Android 13+)

*2026-12-10*

- Since API 33 a caller can hand a `RecognitionService` audio instead of the microphone:
  `RecognizerIntent.EXTRA_AUDIO_SOURCE` (a `ParcelFileDescriptor`), with
  `EXTRA_AUDIO_SOURCE_ENCODING`, `_SAMPLING_RATE`, `_CHANNEL_COUNT`. The audio is **raw PCM**:
  the caller decodes its own files.
- Permission check (read in AOSP `core/java/android/speech/RecognitionService.java`, the
  android13-release, android14-release and main branches): with the extra, the *preflight*
  `RECORD_AUDIO` check is skipped, but `checkPermissionAndStartDataDelivery()` still checks the
  caller's `RECORD_AUDIO` unless the service created an attribution context for the caller
  (`createContext(ContextParams…setNextAttributionSource(…))`) during `onStartListening`.
  Marmalade does that; others may not. Inner Speech holds `RECORD_AUDIO` anyway, and only
  transcribes while it is in the foreground or running its microphone foreground service.
- **There is no capability flag.** A service that ignores the extra opens the microphone instead
  and transcribes the room. Transcribro has this open as soupslurpr/Transcribro#107. Whether
  Google's own recognizer honours the extra: no reliable evidence either way (searched
  2026-12-10); must be tested on a device.
- Detecting a service that ignores the extra: `AudioManager.getActiveRecordingConfigurations()`
  lists other apps' recordings to any app, anonymised (AOSP
  `RecordingActivityMonitor.anonymizeForPublicConsumption` keeps every entry, only strips the
  client). If a new recording appears while a test clip is being fed to the service, the service
  opened the microphone. Inner Speech's engine test does this.
- **Marmalade STT** (app.marmalade.stt, MIT, read at 1.2.3): honours the extra
  (`MarmaladeRecognitionService`, `StreamCapture`): 8/16/24/32-bit integer or float PCM, 1-8
  channels, 8-192 kHz, at most 1 h of audio; a regular file is read unpaced to its end; a pipe is
  read as written. With `EXTRA_SEGMENTED_SESSION = EXTRA_AUDIO_SOURCE` the session runs until the
  stream closes (`OneShotEnd.AudioEnd`), sending `onSegmentResults` per utterance. A stream that
  delivers nothing for 10 s ends the request (`IDLE_TIMEOUT_MS`). No timestamps.
- Phones of interest: Pixel 7a (Android 13+ from the start) and OnePlus 8T (got OxygenOS 13,
  i.e. API 33, in November 2022), so both have the API.

### Open Transcribe (`org.opentranscribe.api`)

*2026-12-10*

- A small AIDL contract (Scrib's `CONTRACT.md`, contract version 5): `transcribe(pfd, request,
  callback)` takes an **encoded** file (any container the provider can decode), optional time
  range; `openStream(request, callback)` + `write(pcm, len)` (blocking backpressure) +
  `endOfStream()` for live 16-bit PCM. Callbacks: cumulative progress, timed segments
  (start/end ms), one terminal result or error. No dangerous permission needed. Clients must let
  the user choose the provider (don't auto-bind) and gate `openStream` on
  `getCapabilities().streaming`.
- Implementations found (GitHub code search and web search, 2026-12-10):
  - **Scrib** (`org.scrib.transcriber`, F-Droid, GPL-3.0), **Scrib Max** and **Scrib Remote**
    (GitHub releases): contract v5, streaming with per-utterance progress and timestamps.
  - **Transcriber** (bradlinder fork of Scrib): same package name as Scrib, so it replaces it.
  - **Anti-Vocale** (`com.antivocale.app`, F-Droid, Apache-2.0): provider ships **disabled**
    (user turns it on in its settings); reports contract v3; `openStream` is "buffered" (text
    only at the end); ignores v4's segment duration and v5's ranges.
  - Clients: Forkgram, Forkgram Classic, DevGram.
- Scrib's CONTRACT.md says "no FOSS recognizer honours" `EXTRA_AUDIO_SOURCE`: out of date,
  Marmalade does.

### Recording while transcribing

Most apps either record and transcribe later, or transcribe live and keep no audio. Doing both:
the app owns the microphone (`AudioRecord`, in a microphone foreground service), writes each
buffer to the audio file and also queues it for the transcriber (never blocking the capture
thread). Android route: a pipe as `EXTRA_AUDIO_SOURCE` with a segmented session. Open Transcribe
route: `openStream`/`write`. Because the audio is kept, a note can be transcribed again later from
the file (another engine, or after a live session that ended early).

### Which speech model the engine should run

*2026-12-14. Rechecked monthly; later checks are added below with their date.*

Inner Speech ships no speech model: the engine app picks it. Criteria: open weights under a
licence compatible with GPL-3.0, English and Italian, runs on a phone through a runtime an
Android engine can use. Licence confidence: Apache-2.0 and MIT, certain; CC-BY-4.0, high (the FSF
lists CC BY 4.0 as GPLv3-compatible, and the weights are a separate download in the engine app
anyway); OpenMDW-1.1, permissive but less settled. Non-commercial or NVIDIA evaluation licences
are out.

What the engines run (their READMEs and F-Droid pages, 2026-12-14):

- **Anti-Vocale** 1.18.2: Parakeet TDT 0.6B **v3**, int8, on sherpa-onnx (~640 MB, 25 European
  languages; a SmoothQuant variant ~862 MB). Also Nemotron 3.5 streaming, Qwen3-ASR 0.6B (its
  own README: "poor Italian accuracy"), Whisper.
- **Marmalade STT** 1.2.3: default **Parakeet Ultra** (Moondream's post-training of v3, 671 MB),
  ONNX Runtime; Whisper Large v3 Turbo and Qwen3-ASR for other languages.
- **Scrib** 0.38: Parakeet, Canary, Moonshine, Qwen3-ASR, Nemotron, Voxtral, Whisper… through
  transcribe.cpp (ggml); the variant isn't named.

Candidates, Italian WER (lower is better). "Leaderboard" is the Open ASR Leaderboard's Italian
column as mirrored by paperswithcode.co on 2026-12-14 (the leaderboard's own data is not public);
FLEURS figures are from the model cards (self-reported).

| Model | Params, licence | Leaderboard IT | FLEURS IT / EN | Phone runtimes |
|---|---|---|---|---|
| Parakeet TDT 0.6B v3 (NVIDIA) | 0.6B, CC-BY-4.0 | 4.61 | 2.61 / 4.25 | sherpa-onnx int8, transcribe.cpp |
| Parakeet Ultra (Moondream, Sep 2026) | 0.6B, CC-BY-4.0 | not listed | 2.00 / 3.55 | ONNX (Marmalade), GGUF |
| Fluid Speech Pro (FluidVoice, Nov 2026) | 0.6B, CC-BY-4.0 | 4.16 | not given | ONNX full/int8 (sherpa-onnx), GGUF |
| **Cohere Transcribe 2 Nano** (Dec 2026) | 0.45B, Apache-2.0 | not listed yet | **1.73 / 3.95** | GGUF q8 504 MB (transcribe.cpp), community ONNX |
| Cohere Transcribe 2 | 2B, Apache-2.0 | **2.56** (1st) | | too big for a phone |
| Canary 1B v2 (NVIDIA) | 1B, CC-BY-4.0 | 4.80 | | sherpa-onnx |
| TranscribePsy-250M-EU-sub (Tether, Oct 2026) | 0.25B, Apache-2.0 | 5.14 | 3.76 | GGUF (qvac speech.cpp) |
| Rumble-2-Flash (Reson8, Nov 2026) | 0.5B, Apache-2.0 | 5.09 | | none for Android yet |
| Whisper Large v3 Turbo | 0.8B, MIT | 5.43 | | whisper.cpp; slow on phones |
| Qwen3-ASR 0.6B | 0.6B, Apache-2.0 | 9.10 | | sherpa-onnx |
| Nemotron 3.5 streaming 0.6B | 0.6B, OpenMDW-1.1 | 8.78 | 4.25–5.23 | sherpa-onnx (Anti-Vocale), GGUF |

Bigger models above Parakeet on the Italian leaderboard (Voxtral Small 24B, omniASR LLM 7B,
Nemotron 3.5 Transcribe 30B, Whisper Large v3) don't fit a phone.

Conclusion:

- Parakeet v3 itself is **no longer the best choice**: two drop-in post-trainings of it (same
  size, architecture, runtimes and licence) are more accurate: Parakeet Ultra (FLEURS Italian
  2.61 → 2.00, English 4.25 → 3.55) and Fluid Speech Pro (leaderboard Italian 4.61 → 4.16; ~20%
  fewer errors than v3 in the non-English languages, by its makers). Using either in the engine
  is a free improvement; Marmalade's default already is Parakeet Ultra.
- **Cohere Transcribe 2 Nano** is the strongest candidate on paper: smaller (0.45B), Apache-2.0,
  FLEURS Italian 1.73 and English 3.95, near-zero output on silence (0.61% of HushBench clips).
  Not yet proven for this use: its Italian figure is self-reported (not on the leaderboard yet,
  a week after release); it is offline only (no native streaming: live text needs chunking at
  pauses, as Parakeet engines already do); language detection is unreliable on clips under ~4 s
  (pass the language); and no F-Droid engine offers it yet. On a OnePlus 10T, int8 through a
  stripped transcribe.cpp did 49 s of speech in 4.1 s with ~1 GB of RAM (icemunk/cohere-nano-android);
  that page measured Parakeet v2 on sherpa-onnx at 6.5 s for 47.7 s, conditions not stated.
- Recommendation: Parakeet Ultra or Fluid Speech Pro in the engine now; switch to Cohere
  Transcribe 2 Nano once an engine app offers it and it does better on our own Italian notes
  (re-transcribing saved recordings with both engines compares them directly).

Sources: [Open ASR Leaderboard, Italian (mirror)](https://paperswithcode.co/benchmark/open-asr-leaderboard-italian),
[Parakeet Ultra](https://huggingface.co/moondream/parakeet-ultra),
[Fluid Speech Pro](https://fluidvoice.com/fluid/blog/fluidspeech-pro),
[Cohere Transcribe 2 Nano](https://huggingface.co/CohereLabs/cohere-transcribe-2.0-nano),
[Cohere docs](https://docs.cohere.com/docs/transcribe),
[cohere-nano-android](https://github.com/icemunk/cohere-nano-android),
[transcribe.cpp](https://github.com/handy-computer/transcribe.cpp),
[TranscribePsy paper](https://arxiv.org/html/2612.01891),
[Nemotron 3.5 streaming](https://huggingface.co/nvidia/nemotron-3.5-asr-streaming-0.6b),
[Rumble-2-Flash](https://www.reson8.dev/blog/rumble-2-flash),
engine READMEs: [Anti-Vocale](https://github.com/RisorseArtificiali/anti-vocale),
[Marmalade](https://github.com/maxwhipw/marmalade-stt-android), [Scrib](https://github.com/23rd/Scrib).

### Names the recogniser mishears

*2026-12-22. LjL's log: "Ayuta Me" and "iotomy" (AiutaMi), "LGL droid" (LjL-Droid), "Cloud"
(Claude), "Valitudo" (Valetudo), "para keet" (Parakeet). Two ways: hint words for the recogniser, or
Gemma correcting the transcript from a glossary. Both tried. Data: `docs/results/glossary/`.*

**What the engines accept** (source code of the F-Droid releases, read 2026-12-22):

| Engine | Hint words with Parakeet | From our app |
|---|---|---|
| Anti-Vocale 1.18.2 | Yes: Settings, "Personal dictionary", strength 1.5 (default) to 5; applies when the model next loads | No, only its own list; it also covers requests that come through Open Transcribe |
| Marmalade 1.2.3 | No; a "Replacement dictionary" (exact text in, text out), applied to what it returns to other apps | No |
| Scrib 0.40 | No; its library (transcribe.cpp) takes a vocabulary for Whisper, Qwen3-ASR and others, not Parakeet, and Scrib doesn't use it | No |

- Android has `EXTRA_BIASING_STRINGS` (API 33) for passing hint words, but none of the three reads it.
  Open Transcribe v5 has no field for them; its rules allow appending one in a new version.
- "Question mark" written as "?": **not Parakeet**. Plain Parakeet v3 kept the words "question mark"
  in 3 of 3 synthetic voices. Marmalade has a switch that does it (Text cleanup, Voice commands,
  "Punctuation words", English only, off by default). Not known: which engine and settings LjL had.

**Hint words on Parakeet v3** (int8, sherpa-onnx 2.0.4; 16 hint words; 82 short synthetic clips with
99 names; "wrong" is a listed name written where another word was said):

| Strength | Names right | Wrong names |
|---|---|---|
| no hint words | 27 | 0 |
| 1.5 (Anti-Vocale's default) | 34 | 0 |
| 2.5 | 38 | 0 |
| 4 (`length_reward` 0.5) | 46 | 3 |
| 5 | 55 | 10 |
| 6 (`length_reward` 0.5) | 64 | 18 |

- Strong hint words **drop whole sentences** in longer audio: of 8 clips of 30–46 s, 0 lost any at 1.5,
  1 at 3, 2 at 5. sherpa-onnx's `length_reward` (0.5, advised for Parakeet) left 1 of the 2, plus a
  few words lost in another clip. VocaPhone saw the same and keeps v3 without hint words
  ([PR 494](https://github.com/VocaHQ/vocaphone/pull/494), before trying `length_reward`).
- AiutaMi was rarely fixed: the hint works on spelling, and an Italian name said in an English
  sentence is heard as quite different letters.
- It needs a slower search (`modified_beam_search`): 1.3 to 1.6 times the decoding time here,
  about 3 times by Anti-Vocale's notes.
- sherpa-onnx before 2.0.2 lost speech with this search ([PR 4084](https://github.com/k2-fsa/sherpa-onnx/pull/4084)).

**A glossary with Gemma 4 E2B** (desktop CPU; 10 notes with 16 names, 12 of them misheard, and 10 notes
of ordinary words chosen to sound like a name, such as "clouds", "habits", "aiutami"):

| Where the glossary goes | Names right (of 16) | Wrong names |
|---|---|---|
| none | 4 | 0 |
| B. a line in the tidy request | 5 | 0 |
| C. the same, with a rule in the instructions | 5 | 0 |
| D. a request of its own: "answer *heard => name*, or NONE" | 10 | 5 |
| E. D with two examples | 13 | 5 |
| F. E, with what each name is and how it was misheard before | 14 | 6 |

- In the tidying instructions a glossary is **ignored**. As a request of its own it works, and
  the answer is safer: the app replaces only words that are in the transcript with names that are in the
  list, and can show or undo each one.
- A second question for each correction (the two versions, "which did the speaker mean?") kept all
  the right ones of F and refused 3 of its 6 wrong ones. Left: "iotomy" as Claude, "parrot" as Parakeet, "aiutami" (help me) as
  AiutaMi.
- On Parakeet's output for the 82 synthetic clips, E took the names right from 27 to **57** of 99, with
  10 wrong (5 of them "habits" as "Loop Habits" in one sentence, 5 "Claude").
- 2 to 3 s for the request and 1 to 2 s for each second question on the desktop; the phone wasn't measured.

**Training our own Parakeet** on these names: not worth it now. The reports found
([Canadian English](https://huggingface.co/luvette/parakeet-tdt-0.6b-v3-ca),
[impaired speech](https://huggingface.co/dys-asr/parakeet-tdt-0.6b-syn), from their summaries) say
synthetic speech didn't improve results on real speech, so it would take recordings of the speaker, and
every new name would mean training again. An engine of our own could take the glossary as
hint words at a low strength and leave the rest to Gemma.

**Limits.** Synthetic voices, the accented ones hard to understand even for ordinary words; none is
LjL's. The 10 ordinary notes are traps, so real notes should see fewer wrong names. The wording
of E and F was chosen on the same 20 notes it is scored on.

**Conclusion:** the glossary belongs in our app, as a request to Gemma before tidying: it works with any
engine and did better than safe hint words. Its corrections must be visible and easy to undo. Hint words
in the engine are a small extra (plan.md J12).

## 2. Tidying, titling and classifying: the language model

Task: turn a stream-of-consciousness transcript into a written note (fillers and false starts
removed, self-corrections applied, bullets where there are lists), with a title and a category,
in the speaker's language (Italian and English at least). Must be GPL-3.0-compatible
(Apache-2.0, MIT).

### Licences (Hugging Face model metadata, 2026-12-10)

| Model | Licence | Usable |
|---|---|---|
| Qwen3.5 0.8B / 2B / 4B, Qwen3 1.7B / 4B | Apache-2.0 | yes |
| Gemma 4 E2B / E4B | Apache-2.0 (new with Gemma 4) | yes |
| SmolLM3-3B, Granite 4.0 1B | Apache-2.0 | yes |
| Phi-4-mini | MIT | yes |
| Gemma 3 / 3n, EmbeddingGemma (1) | Gemma terms | no |
| Llama 3.2 | Llama community licence | no |
| LFM2.5 | LFM Open License 1.0 | no |

### Rewrite test (ours, 2026-12-10)

llama.cpp (commit cb25b1e) on a 4-vCPU x86 cloud VM, Q4 GGUF files, same system prompt, two
invented rambling notes with self-corrections (English: a Lisbon trip, "ninety euros, no wait, a
hundred and twenty"; Italian: a vegetable garden, "dieci metri, anzi quindici"). Speeds are only
comparable with each other, not with phones.

| Model | File | Prompt / output tok/s | Result |
|---|---|---|---|
| Qwen3.5-0.8B Q4_K_M | 0.53 GB | ~335 / 26 | No title; inverted facts ("no need for ID card", "10-12 metri"), dropped a name. Unusable. |
| Qwen3.5-2B Q4_K_M | 1.28 GB | ~150 / 12 | Facts mostly right; sloppy format ("**Titolato**:", duplicated list); looped once at temperature 0.3 |
| Gemma 4 E2B Q4_0 | 2.84 GB | ~250-366 / 11-17 | Good; kept "10 o 15 metri" (correction not applied), dropped "signora Rossi" |
| Qwen3.5-4B Q4_K_M | 2.74 GB | ~50-60 / 5-6 | Best: all corrections applied, names kept, clean titles |

Peak memory under llama.cpp (4096-token context): Gemma 4 E2B **4.3 GB**, Qwen3.5-4B 5.5 GB,
Qwen3.5-2B 2.6 GB.

Dictation-cleanup fine-tunes (all Apache-2.0, mostly English-only, "keep the speaker's wording",
no titles or restructuring), tested on the same notes:
- `spokenly/cleanup-1` (Qwen3-0.6B base; en de es fr zh ru ja): English dropped "euros";
  Italian (untrained) applied the correction.
- `Muesli-HQ/qwen35-0.8b-muesli-cleanup-v12` (English only): English good; Italian left almost
  as is and introduced "troppo acqua".
- Cleanup first, then Qwen3.5-0.8B to restructure: still no title, still invented meaning.

### Phone figures (from LiteRT model cards, read 2026-12-10)

| Model, runtime | Device, backend | Prefill / decode tok/s | Memory |
|---|---|---|---|
| Gemma 4 E2B, LiteRT-LM (Google) | Galaxy S26 Ultra CPU | 557 / 46.9 | 1.7 GB |
| | Galaxy S26 Ultra GPU | 3808 / 52.1 | 0.7 GB |
| | "Arm 2.3 & 2.8 GHz" CPU | 260 / 35 | 1.6 GB |
| | Raspberry Pi 5 CPU | 133 / 7.6 | 1.5 GB |
| Qwen3.5-4B, LiteRT-LM (community) | Pixel 8a CPU | 22 / 6.3 | 4.4 GB |
| | Galaxy S26 CPU | 179 / 8.9 | 5.5 GB |
| Qwen3.5-2B, LiteRT-LM (community) | Galaxy S26 CPU | 567 / 22.9 | 3.2 GB |
| | Galaxy S26 GPU (OpenCL) | 308 / 19.2 (93 s init) | 4.2 GB |

No published figures for Tensor G2 (Pixel 7a) or Snapdragon 865 (OnePlus 8T).

**Decision (2026-12-10): Gemma 4 E2B as the default model, on LiteRT-LM.** Close to Qwen3.5-4B
in quality on our test, several times faster, about a third of the memory. Qwen3.5-4B is a
possible "careful" option for 12 GB phones.

*2026-12-10, prompt split.* The prompt was split into a fixed part (answer format, language,
categories) and the user-editable writing rules (`NotePrompt.system`). Re-tested on Gemma 4 E2B
(llama.cpp, greedy): both notes keep the format and reuse the existing categories ("Travel",
"Casa"); the Italian one now keeps "signora Rossi" but still writes "dieci o quindici metri".

*2026-12-10, the model cache.* LiteRT-LM writes a cache on the first load (CPU: XNNPACK's
repacked weights, `<model>_<mtime>_<size>.xnnpack_cache`). Measured with the LiteRT-LM 0.20.1
Python package on x86, Gemma 4 E2B: **788 MB** of cache; first load 4.5 s, later loads 0.3 s,
peak memory 1.3 GB; with `cacheDir = ":nocache"`: 11 s and **3.5 GB** (the weights are repacked
in RAM instead of read from the file). EmbeddingGemma 2: 71 MB of cache; Vela-1.0: 442 MB. On
LjL's phone the first version filled the disk while writing the cache (0 bytes left, app closed).
Now (`ai/Model.kt`): the cache is made only if it leaves 300 MB free, is marked complete after a
successful load, incomplete caches are deleted at start, and downloads need room for the model,
its cache and the 300 MB.

*2026-12-25, LiteRT-LM 0.21.0 with LiteRT 2.5.0* (was 0.20.1 with 2.4.1). Python packages, x86
CPU (a cloud machine with 4 cores), Gemma 4 E2B, greedy: the speed test's sample note with a
one-line request, 121 chunks of answer. Six rounds with the order of the three changed each time;
the other machines on the host took at most 0.5% of the time. Medians (range):

| | First word | Chunks a second | Peak memory |
|---|---|---|---|
| 0.20.1 | 1.25 s (1.15-1.39) | 20.8 (14.2-22.6) | 1.56-1.57 GB |
| 0.21.0, default (XNNPACK) | 1.37 s (1.31-1.45) | 21.5 (20.4-22.3) | 1.54-1.55 GB |
| 0.21.0, YNNPACK | 1.96 s (1.40-2.02) | 17.3 (16.5-18.4) | 2.32-2.36 GB |

(Left out: the first round's 0.21.0 runs, reading the model from disk. XNNPACK's timed out after
60 s, so it has five runs; YNNPACK's first word took 36 s.)

- 0.21.0 is about as fast as 0.20.1. Answers differ slightly, so the wording can change with the
  version. Phones (ARM, and the GPU) can behave differently: to be measured before and after.
- **Each version rebuilds XNNPACK's cache made by the other**, under the same name (788 MB):
  loading took 3.5-5.6 s after a change of version, 0.3-0.4 s after the same one. So the first
  load after an upgrade is slow, though the LOAD entry says "cache used".
- YNNPACK is experimental. It loaded in 0.4 s but kept no weights in its cache (a 160-byte file,
  every time), and given XNNPACK's cache it took as much memory. LiteRT-LM leaves it off for this
  model on x86; the app says which engine it wants (`NoteModel.cpuEngine`), since the default on
  phones wasn't checked. On phones it's the faster one (below).
- `litertlm-android` now depends on `litert-ynnpack` and `litert-gpu` 2.5.0. Neither they nor
  `litert-api` depend on Google Play any more, so the exclusions are gone from the build.
- The [release notes](https://github.com/google-ai-edge/LiteRT-LM/releases/tag/v0.21.0) promise less GPU memory
  and a faster GPU start, and fix a deadlock when an answer is cancelled while it's written and
  crashes in `Session` callbacks (the app uses both).

*2026-12-25, 0.20.1 against 0.21.0 on a OnePlus 8T* (Gemma 4 E2B; the second speed test on each
version, YNNPACK last; then the same six notes tidied and searched for to-dos again on each):

| | Loading | Answer just after | Again, loaded | In all |
|---|---|---|---|---|
| CPU, 0.20.1 | 0.7 s | 10.4 s | 8.9 s | 20.1 s |
| CPU, 0.21.0 | 4.1 s | 9.2 s | 9.1 s | 22.3 s |
| GPU, 0.20.1 | 6.2 s | 9.3 s | 6.1 s | 21.6 s |
| GPU, 0.21.0 | 4.6 s | 6.4 s | 5.9 s | 16.9 s |
| CPU with YNNPACK, 0.21.0 | 0.8 s | 8.6 s | 7.4 s | 16.8 s |

- **YNNPACK is faster than XNNPACK here** (about 19% once loaded), the opposite of x86. Memory
  with the model loaded: 1.13 GB of its own against XNNPACK's 1.09 GB, plus 1.30 GB of files
  against 0.86 GB, which Android can take back.
- **GPU: 12% faster on real requests, with the same answers** (13 of 13, word for word). It still
  froze the screen for 1.6 s while loading, so Automatic keeps the CPU.
- **CPU: no faster on real requests, and slower to load**: 4.0-4.9 s all three times, against
  0.7-0.9 s, though LOAD said "cache used". On x86 only the first load after a change of version
  is slow. A later run (4.1 and 5.4 s) showed that the cache's files are not written again, so
  it isn't that; the cause isn't known.
- **CPU answers changed**: 5 of 6 tidied notes (tags, a sentence split in two; one note became
  bullets on a single line) and 1 of 7 to-do answers (a reminder nobody asked for). It's the version, not chance: a second run on
  0.21.0 gave the same answers word for word, and a Pixel on 0.20.1 the same as the OnePlus (13 of 13).
- CPU against GPU on 0.21.0: the GPU gave times that weren't said to two notes and dropped a to-do
  that the CPU kept.

*2026-12-25, real notes on a OnePlus 8T and a Pixel* (Gemma 4 E2B, 0.21.0; seven notes, each
tidied and searched for to-dos on every processor). "After a break" is loading the model, reading
both sets of instructions and the first note; "in a row" the average of the notes after it (the
Pixel's leave out one note, on which YNNPACK stalled for 30 s instead of about 4; the phone's
screen may have gone off then, and it didn't happen on the OnePlus):

| | OnePlus, after a break | in a row | Pixel, after a break | in a row |
|---|---|---|---|---|
| XNNPACK | 18.5 s | 8.0 s | 16.6 s | 8.0 s |
| YNNPACK | 13.6 s | 6.7 s | 12.5 s | 7.1 s |
| GPU | 15.4 s | 13.1 s | 11.8 s | 11.7 s |
| XNNPACK on 0.20.1 | ~15.3 s | 8.1 s | ~13.5 s | 7.7 s |

(OnePlus in a row: the four notes measured everywhere. 0.20.1 after a break is estimated: the
0.21.0 figure with 0.20.1's loading time.)

- **YNNPACK is the best choice on both phones**, and what makes 0.21.0 worth having: with
  XNNPACK alone it would be a step back, for its loading (4-5 s on the Pixel too, which has
  plenty of free space, against about 1 s on 0.20.1).
- The GPU takes about as long either way: it reads the instructions fast, so it gains little from
  having read them. It's good after a break and the slowest in a row.
- **The speed test had it wrong**: on the Pixel it found the GPU 1.9× faster than YNNPACK. It read
  the instructions again for each note, used a longer note and left out the to-dos. It also wrote
  at 11 tokens a second on the Pixel's CPU, where real notes got about 18 (on the OnePlus the
  two agree): Android gave its separate process fewer of the fast cores. The reworked test, which
  asks for the same importance as the app, writes at 17-18.
- **Answers**: XNNPACK and YNNPACK each gave the same 14 answers on both phones, word for word; the
  GPU only 2 of 14. Against XNNPACK's, YNNPACK's to-dos were the same for 6 of 7 notes and its tidied notes for
  1 of 7, mostly in titles and tags. Where they differ YNNPACK's are at least as good (no reminder
  nobody asked for, no bullets run together), but for a dictated poem filed under "Dreams".

*The reworked speed test on the same two phones* (2026-12-25; 91-106 s in all). It picks YNNPACK on
both, as real notes do:

| | Loading | Instructions | The note | The next | In all |
|---|---|---|---|---|---|
| OnePlus, XNNPACK | 6.1 s | 14.1 s | 9.9 s | 7.9 s | 38.1 s |
| OnePlus, YNNPACK | 0.8 s | 11.0 s | 8.7 s | 7.0 s | 27.5 s |
| OnePlus, GPU (froze the screen for 1.6 s) | 5.5 s | 4.4 s | 16.3 s | 13.4 s | 39.6 s |
| Pixel, XNNPACK | 4.5 s | 8.8 s | 8.9 s | 7.5 s | 29.8 s |
| Pixel, YNNPACK | 0.6 s | 9.3 s | 8.4 s | 7.1 s | 25.4 s |
| Pixel, GPU | 4.2 s | 3.5 s | 14.6 s | 11.9 s | 34.2 s |

Reading the instructions is now the biggest part of a note after a break. **LiteRT-LM 0.21.0 still
can't save what it has read to a file**, on any engine: the state's `Serialize()` and `Load()`
exist in the source (`runtime/executor/litert/state.h`) but only answer "Not implemented", and
the Kotlin API has just `Session.clone()`, in memory.

*Reading them while a note is dictated* (2026-12-25 and 26, Marmalade STT). At nice 9 on
all cores, on one of the two phones, three notes of 37-43 s:

| | Longest wait for more live text | Loading and reading |
|---|---|---|
| Model not loaded | 7.8 s | 24.7 s |
| Model loaded, instructions read | 2.1 s | nothing to do |
| Model not loaded, app restarted | 15.0 s | 24.1 s |

- No sound was lost, the speech engine was done 0.03 s after the end of each note, and the tidying
  started at once. But the live text stopping for that long isn't acceptable (LjL).
- The 11 threads had the low priority, inherited from the thread that loaded the model. Why it
  didn't help isn't known: a nice value only counts within a scheduling group, and Android may
  well keep the two apps in different ones; or they compete for memory rather than cores.
- **On the slow cores only** (the same day, same phone; loading on all cores, then 9 threads moved
  to the 4 slow ones), two notes of 28 and 37 s after restarting the app: the longest wait for more
  live text was 3.6 and 6.4 s, against 1.8-2.8 s in three notes with the model ready. Reading the
  tidying instructions took 24-26 s instead of about 6. Both notes ended while the to-do instructions
  were being read, and waited 5 and 3 s for that before the tidying began; without reading ahead it
  would have been 8-10 s. Afterwards the model was as fast as ever (first words after 0.9 s), so
  its threads did return to all cores.
- **Only the tidying instructions ahead, on the slow cores** (notes of 40 and 10 s, mostly counting
  aloud, one of each):

  | | Longest wait for more live text | Engine done after the end | Title starts after the end |
  |---|---|---|---|
  | OnePlus 8T, 40 s | 3.6 s | 1.0 s | ~2.5 s |
  | OnePlus 8T, 10 s | 2.2 s | 1.1 s | ~6 s |
  | Pixel, 40 s | 19.7 s | 6.9 s | ~8.5 s |
  | Pixel, 10 s | 7.2 s | 2.4 s | ~6 s |
  | Pixel, 40 s, nothing read ahead | 14.1 s | 2.8 s | ~10.5 s |

  So on the Pixel most of the waiting is Marmalade's own, but reading ahead seems to add to it.
- **Idle priority** (`SCHED_IDLE`): the kernel lets any normal thread that wakes up take the core of
  an idle one, before it looks at groups (`check_preempt_wakeup` in Linux 5.15's `fair.c`). Android's
  toybox has `chrt` (and `taskset`) at least since Android 11. Both phones allow it, and the 9 threads had it:

  | | Longest wait for more live text | Engine done after the end | Reading took | Title starts after the end |
  |---|---|---|---|---|
  | OnePlus 8T, 42 s | 2.6 s | 0.4 s | 13.5 s | ~2 s |
  | OnePlus 8T, 11 s | 1.0 s | 0.3 s | 9.9 s | ~3 s |
  | Pixel, 17 s, engine restarted | 10.4 s | 3.6 s | 7.3 s | ~4.5 s |
  | Pixel, 30 s | 5.1 s | 1.2 s | 8.6 s | ~2 s |
  | Pixel, 42 s, nothing read ahead (1.4 GB of memory free) | 7.9 s | 3.4 s | | ~11.5 s |
  | Pixel, 37 s, model already loaded | 10.2 s | 0.03 s | | ~1 s |

  Better than the slow cores on every count on the OnePlus. On the Pixel, Marmalade's live text
  stops as long with nothing else running, so that isn't from reading ahead. One note each.
- Since Android 13 `Process.setThreadPriority` only sets the nice value; up to 12, 10 or more also
  moved the thread to the background group (AOSP, `libutils/Threads.cpp`).
- Marmalade keeps 4 to 6 threads busy on a OnePlus 8T, 5 or 6 in continuous speech (`top -H`). The
  phone has 4 fast cores and 4 slow ones, so it likely uses one or two of the slow ones too. ONNX
  Runtime's default is a thread per physical core (its threading documentation).

### Runtime: LiteRT-LM or llama.cpp

| | LiteRT-LM | llama.cpp |
|---|---|---|
| Licence | Apache-2.0; GPU engine ML Drift public (google-ai-edge/ml-drift, Apache-2.0, ~770 C++ files) | MIT |
| Android artifact | `com.google.ai.edge.litertlm:litertlm-android` on Google Maven (0.20.1: one 10.8 MB JNI library per ABI, minSdk 24) | built from source with the NDK |
| ABIs | arm64-v8a, x86_64 only | also armeabi-v7a |
| Third-party licences in the AAR | Apache, MIT, BSD, zlib, MPL-2.0 (Eigen), Boost, Unicode: all GPLv3-compatible | |
| Models | `.litertlm` conversions only (Gemma, Qwen3/3.5, Phi-4-mini, SmolLM, Granite, LFM2 exist) | nearly every open model, many quantisations |
| Gemma 4 E2B memory | ~1.6 GB (Google) | 4.3 GB (ours) |
| GPU | OpenCL/WebGPU via ML Drift; big gains on recent Adreno; may freeze the UI on some phones (Knotwork); NPU needs chip-specific files | OpenCL backend officially Adreno 750+; on older Adreno often slower than CPU |
| On F-Droid | Knotwork, Anti-Vocale (prebuilt Maven AAR accepted) | Diktafon, NekoChat |

The source repo also carries prebuilt `libwebgpu_dawn.so` and `libGemmaModelConstraintProvider.so`
(not in the AAR). Decision: **LiteRT-LM**, CPU backend by default, GPU as an option with CPU
fallback.

**To reconsider (2026-12-11):** llama.cpp can save a context's state (the instructions already
read) to a file and load it back (`llama_state_save_file` / `llama_state_load_file`); LiteRT-LM
0.20.1 can't, so the app reads its instructions again every time it loads the model (3–5 s for
each kind of request on a OnePlus 8T). If that cost stays large, compare the two on phones,
or offer a choice of engines.

### Fine-tuned `.litertlm` models (Hugging Face search, 2026-12-10)

- `alexc09/Qwen3.5-0.8B-Tags-Gist-Summary-LiteRT` (Apache-2.0, 0.89 GB int8, 4k context): picks
  0-5 tags from a list of existing tags (may suggest new ones) and a ≤45-character gist, as JSON;
  also key points and overviews for long recordings. Languages: en zh es fr ja ko, **not
  Italian**; the author warns summaries "sometimes mix up facts". Its training data and pipeline
  are public (`alexc09/Qwen3.5-0.8B-Tags-Gist-Summary`, `pipeline/`): a starting point for a
  fine-tune of our own.
- `Muesli-HQ/gemma4-e2b-muesli-cleanup-v12-litert` (Apache-2.0, 2.9 GB): dictation cleanup,
  English only.
- `alya84/noteflow-qwen3.5-0.8b-litertlm` (Apache-2.0): RAG answers over notes, English/Malay.
- A bundleable (≤ 0.5 GB) multilingual note tidier would most likely need our own fine-tune:
  LoRA on Qwen3.5-0.8B with ~10^5 synthetic pairs is what the cleanup projects above did.

### Embeddings (search by meaning)

*2026-12-10.* Candidates under Apache/MIT: multilingual-e5-small (MIT), Qwen3-Embedding-0.6B,
paraphrase-multilingual-MiniLM-L12-v2, granite-embedding-107m-multilingual, nomic-embed-text-v2,
snowflake-arctic-embed-m-v2.0 (Apache), bge-m3 (MIT). Already in LiteRT-LM format (so they run
on the app's runtime, through its `EmbeddingEngine`):

- **EmbeddingGemma 2, text 270M** (`litert-community/embeddinggemma-2-text-270m-litert-lm`):
  **Apache-2.0**, ungated, unlike EmbeddingGemma 1's Gemma terms (Google AI docs, ai.google.dev/gemma/docs/embeddinggemma;
  mixed-news.com and others on the October 2026 release). 165 MB (int4), 768-d (Matryoshka down to
  128), up to 8192 tokens. Google's figures: 27 ms per text on a Galaxy S26 Ultra CPU, ~330 MB.
- **Vela-1.0 Encoder 307M** (`litert-community/Vela-1.0-Encoder-307M-Embedding-LiteRT`,
  Apache-2.0): ModernBERT, 624 MB (fp16). Card languages: en ar es ja zh (no Italian listed).
  Card's figures: 473 ms per 128-token text on a Pixel 8a CPU.

Our test (LiteRT-LM 0.20.1 Python package, the same `.litertlm` files, x86 CPU): 24 invented
notes (12 Italian, 12 English) and 36 queries that paraphrase a note without its key words, 8 of
them across languages (`tools/embedding_test.py`; queries such as "visita odontoiatrica" → the dentist
note, "pet injections" → the cat's vaccination, "viaggio a Lisbona" → the English Lisbon note).

| | Right note first | In the top 3 | Time per note here |
|---|---|---|---|
| Keyword search (FTS4, words as prefixes) | 1/36 | 1/36 | — |
| EmbeddingGemma 2, plain text | **34/36** | 35/36 | 42 ms |
| EmbeddingGemma 2, with task prefixes ("task: search result \| query:", "title: … \| text:") | 34/36 | 34/36 | 43 ms |
| Vela-1.0 | 35/36 | 36/36 | 72 ms |

(The keyword row is low by design: the queries avoid the notes' words.) EmbeddingGemma 2 missed
"che cosa avevo detto sulla macchina?" (rank 3) and "gomma bucata" (rank 11) for the English tyre
note; Vela missed "condo meeting". Scores are compressed: right notes 0.68-0.83, the best wrong
one 0.62-0.75, every wrong one 0.62 median; a nonsense query ("zzz qwerty") reaches 0.67, and
single words ("pane", "febbraio") don't find their note by meaning.

**Decision: EmbeddingGemma 2, plain text, hybrid search**: notes containing the words first, then
up to 5 by meaning with a score ≥ 0.68 and within 0.08 of the best (`data/Search.kt`). Vela ties
within the noise of 36 queries at 4× the size and an order of magnitude slower on phones. The
thresholds need tuning on real notes.

### Bullets (ours, 2026-12-11)

`tools/note_test.py`, LiteRT-LM Python package, greedy decoding: 10 voice notes, 7 that are
prose (a chat with a friend, a baking mistake, a story idea, a landlord meeting, a mood, a
password hint, and a real note of LjL's whose recogniser put full stops where LjL only paused)
and 3 lists (shopping, books, steps). Right = bullets for the lists only.

| Wording of the bullet line | Right |
|---|---|
| "Use bullet points for lists, steps, tasks or several separate items; otherwise short paragraphs" (before) | 3 of 9: every prose note bulleted, a sentence per bullet |
| "Write ordinary sentences… bullet points only when the speaker lists several things of the same kind…; a story, a thought… is not a list" | 7 of 10 |
| The same plus "don't put each sentence on its own bullet" | 4 of 10: all bulleted again |
| "Most voice notes are a few connected sentences…" | 7 of 10: no bullets at all |
| Prose first, lists second, plus one example each way (chosen) | 8 of 10: prose all right; the shopping list and the shelf steps came out as one sentence each, the book list as bullets |

The model is very sensitive to word order here: naming lists early made it bullet everything.
Telling it that the recogniser's full stops and capitals can be wrong ("a full stop may only
mean the speaker paused") joined LjL's broken sentences back up. With English category names
offered, Italian notes sometimes got English titles or were even written in English; with
categories in the note's language they didn't (in the app the categories are the user's own).


*2026-12-11, the language* (LjL: an Italian note "improved" into English). Five Italian notes
with English category names offered (the worst case): told "the same language as the voice
note", Gemma wrote 3 of the 5 titles in English (the notes themselves stayed Italian); with the
language named ("Voice note, in Italian:", and "even when the existing categories are in
another language"), 1 of 5 (and it applied a self-correction the other way missed); with the
whole prompt translated into Italian, 0 of 5, but one self-correction was left in ("il pane
integrale. No, aspetta, il pane normale"). The app now names the language (`Language`: common
words of the transcript, else the speech language set); translated prompts are in plan.md E.

*2026-12-21, telling the note's language* (LjL's ci499 log: short Italian notes sent as
"in English", with English titles and items back). The common-word list above was never weighed
against anything; LjL asked for a real identifier instead (and a rule against such word-list
tricks, in AGENTS.md).
- **The speech engine doesn't say.** Open Transcribe (v5) results carry only text and timings;
  Android's `SpeechRecognizer` can report a detected language since Android 14
  (`EXTRA_ENABLE_LANGUAGE_DETECTION`), but the engine must support it, and passing a language
  could be taken as binding by some engines; Parakeet v3 picks a language internally and prints
  only text ([model card](https://huggingface.co/nvidia/parakeet-tdt-0.6b-v3)).
- **Candidates**, for Kotlin on Android with a GPL-compatible licence:
  MediaPipe's language detector (Google, Apache-2.0, 111 languages, 0.3 MB; a CLD3-like network:
  hashed character 1–4-grams, three dense layers);
  [Lingua](https://github.com/pemistahl/lingua) (Apache-2.0, Kotlin, n-gram statistics, not
  neural; an 80 MB jar, >1 GB of memory with all languages; LjL's Brainstorm bot uses it);
  GlotLID v4 (fastText, Apache-2.0, 781 MB, or 131 MB "small", weaker on short text);
  fastText lid.176 (CC-BY-SA-3.0, not GPL-compatible); transformer classifiers such as
  Horizon-Labs/language-detection-small (141M parameters): too big next to Gemma.
  MediaPipe's own Android library (`tasks-text` 7 MB + `tasks-core` 19 MB) depends on Google's
  `datatransport` telemetry and its own LiteRT-LM, so the app runs the network itself
  (`LanguageId.kt`, weights converted by `tools/language_model.py`); its answers match MediaPipe's
  Python package to 1e-6.
- **Measured** (`tools/language_test.py`, `docs/results/language/`) on 279 labelled notes from
  earlier batteries (Italian and English), the time test's 40 phrases in five languages, and the
  first 5 and first 3 words of every note:

  | | Full notes | Phrases | First 5 words | First 3 words |
  |---|---|---|---|---|
  | Word list (main) | 255 right, 24 unsure | 5, 35 unsure | 177, 94 unsure | 107, 172 unsure |
  | Word list (#76) | 263, 16 unsure | 9, 31 unsure | 205, 66 unsure | 157, 122 unsure |
  | Lingua, all languages | 278, 1 wrong | 39, 1 wrong | 265, 6 wrong | 238, 41 wrong |
  | Lingua, Parakeet's 25 | 279 | 39, 1 wrong | 268, 3 wrong | 251, 28 wrong |
  | MediaPipe | 279 | 40 | 270, 1 wrong | 252, 21 wrong, 6 unsure |
  | MediaPipe, ≥0.7, en+it at 1, others 0.1 | 279 | 36, 4 unsure | 271 | 256, 3 wrong, 20 unsure |
  | App: MediaPipe, ≥0.6, en+it half each, others 0.02 | 279 | 36, 1 wrong, 3 unsure | 271 | 271, 4 wrong, 4 unsure |

  On three words alone the identifier sees Romanian, Latin or Spanish in Italian and English
  ("Devo finire il" ro 0.72, "The dentist is" la 0.70). A first try weighed the languages the
  person uses at 1 and the rest at 0.1; LjL's ci528 log showed its flaw: after one Spanish test
  note, Spanish counted as fully as Italian, and "Comprare del pane." (it 0.39, es 0.27, ro 0.18)
  went to Gemma as English (unsure, so the fallback) and "Non mi olvide de ver il doctor, al
  massimo tra una settimana." (es 0.71, it 0.24) as Spanish. So each language now weighs as much
  as the person uses it: its share of their last 30 notes the identifier is sure of on its own,
  with the speech setting and each phone language counting as one note; a language never used
  weighs 0.02. Named at 0.6 or more after weighing; otherwise the usual fallbacks. With en+it at
  half each, a clear note in another language still wins, but not always on a few words: of the
  15 German, French and Spanish phrases, "demain à midi" became Italian (0.73), 3 were unsure.
  0.4 ms a note on the session's CPU.

## 3. Related apps

- **Anti-Vocale** (Apache-2.0): transcription app with Gemma 4 E2B/E4B on LiteRT-LM for
  "text transformation and enrichment" (recap, action items, minutes, custom prompt) and even
  for transcription (Gemma 4 takes audio). Its "tight fit" RAM warning is a heuristic
  (`DeviceCompatibility`: budget = max(2.5 × file size, 1.2 GB); tight if RAM < 1.25 × budget),
  so every 8 GB phone is "tight" for Gemma 4 E2B. Lessons in its `LlmManager`: a fresh
  conversation per job (a shared one ran out of state entries), greedy sampling for deterministic
  output, careful native cancellation, a repetition-loop guard.
- **Knotwork** (Apache-2.0): LiteRT-LM 0.19 with GPU; GPU decode ~5× CPU on a Galaxy S25 Ultra;
  dropped the NPU option (it ran on CPU 3× slower); GPU can freeze the screen on some phones.
- **Diktafon** (MIT): whisper.cpp + llama.cpp, Qwen3 1.7B Q8 default, 4B on 6 GB+ phones;
  summaries and titles per "cassette".
- **Notely Voice** (GPL-3.0): downloads Whisper models; its "summary" is extractive TF-IDF, no LLM.
- **Polished Recognition**: voice keyboard that tidies text with remote models the user
  configures.

## 4. Distribution

- LjL-Droid publishes the GitHub release APK; GitHub release assets may be up to 2 GiB.
- F-Droid ships APKs up to ~1.5 GB, and accepted ~0.5 GB APKs with bundled models
  (OpenPlants; Mobile Maia, whose recipe runs `git lfs pull` and checks the model's hash) without
  an anti-feature. No partial updates: a bundled model is downloaded again on every update.
- Apps that download models from Hugging Face get the NonFreeNet anti-feature (Diktafon,
  NekoChat, Knotwork); accepted for Inner Speech.

## 5. On a device

*2026-12-10, first try by LjL:* a list of books to buy, spoken in a rambling way ("uhm, let's
see, I need to find the notes, so okay, here they are…"), came out as a neat bulleted list.
Recording, transcription and tidying work end to end on the phone. The "Discard" label wrapped
at a large font size (fixed: labels shrink to one line).

Still to measure:

- Gemma 4 E2B on LiteRT-LM, CPU and GPU, on the Pixel 7a and the OnePlus 8T: speed, memory,
  whether the GPU path works at all (OpenCL availability on Tensor/Mali).
- Which recognition services honour `EXTRA_AUDIO_SOURCE` (Google's, Marmalade, others), via the
  in-app engine test.
- Quality of tidying in Italian on real voice notes; prompt adjustments.

## 6. To-dos, reminders and crossing off: what Gemma 4 E2B can do

*2026-12-10, `tools/action_test.py`, LiteRT-LM 0.20.1 Python package, x86 CPU, greedy decoding.*
18 invented voice notes (English and Italian): reminders with relative days and times, to-do
lists, "I've done that, cross it off", ambiguous crossings, and notes that ask for nothing
(ideas, facts, someone else's errands); a list of 6 open to-dos, or none. 1.2-2.8 s per note.

- **Format**: one line per action, `TODO: …`, `REMIND: when | what`, `DONE: n`, or `NONE`.
  Labelled lines worked for the tidy prompt and work here; constrained JSON
  (`ResponseFormat.json`) needs the LL_GUIDANCE decoding config and wasn't needed.
- **Without examples** (forms and rules only), the model filled every form ("DONE: 0"), and when
  the note asked for nothing it copied the open to-dos as new to-dos. Putting the to-do list
  after the note made it worse (a TODO for nearly every note). **Three short examples** in the
  system prompt (a mixed note, a fact → NONE, an idea and someone else's errand → NONE) fixed
  most of it.
- With the final prompt: every reminder right (day and time copied as said, 24-hour times:
  "alle cinque" → 17:00, "at 7 tonight" → 19:00, "8 e mezza" → 08:30); crossings right,
  including two at once ("milk and the eggs" → DONE 3, DONE 4, once told "one line for each");
  to-do lists right (the rambling book list → three items; "le uova no, quelle ce le ho" left
  out). The "when" is sometimes kept in Italian ("venerdì 17:00", "dopodomani mattina", "15
  dicembre"), so the app reads both languages.
- What it still gets wrong: "Mia sorella deve andare dal medico martedì" (someone else's errand)
  becomes a to-do repeating the whole sentence, or a copy of an open to-do; with no open to-dos,
  "Idea per il libro: …" became a to-do repeating the note; "fatto quella cosa che dovevo
  comprare" gave all six to-dos as candidates. The app drops a to-do that is an open one, repeats
  a reminder, or repeats the whole note (85% of its words, notes of 5+ words); and a reminder is
  kept only if the note asks for one ("remind", "ricord", "avvis"… in six languages).
- "the next day" in "remind me tomorrow… that I have to go to the dentist the next day" is kept
  in the reminder's words rather than turned into a date: the plan's "event day" field would
  have asked the model for date reasoning again.

*2026-12-11, times said in other ways* (LjL: "Remember to check again this thing same time
tomorrow" became a to-do with no time). Two causes: the app keeps a reminder only if the note
asks for one, and "remember to" wasn't among the words; and Gemma wrote "tomorrow", leaving
"same time" out (or in the reminder's text: "richiamare Paolo alla stessa ora").

- **Telling Gemma the date and time** ("Voice note, said on Thursday 10 December 2026 at
  15:20:"): "same time tomorrow" became "tomorrow 15:20" in both languages, but it began working
  dates out, wrongly: "dopodomani mattina" said on a Thursday → "Friday 10:00", "domani alle 8 e
  mezza" → 16:30, and twice it went back to copying the open to-dos. As a separate "Said at:"
  line before the to-dos, the copying was worse. **The time only** ("said at 15:20"): no
  mistakes, but it didn't use it either ("tomorrow same time").
- **A time calculator as a tool** (LiteRT-LM tool calling, `when_is(minutes, hours, days, weeks,
  weekday, clock)`): with the to-do prompt, Gemma never called it in 22 reminders and did the sums
  itself: "fra un quarto d'ora" → 15:30, "a couple of hours" → 15:22, "dopodomani mattina" →
  Saturday 15:20. In a bare chat it did call it, with wrong arguments ("morning" as `hours: 9`, or
  as the weekday).
- **Copying the words as said** (kept): 10 more ways of saying a time; Gemma rewrote most into
  the forms listed ("ten minutes from now" → "in 10 minutes", "fra un quarto d'ora" → "in 15
  minutes", "stasera verso le nove e un quarto" → "tonight 21:15"), but "tra tre quarti d'ora"
  → "in 30 minutes", and "an hour before midnight" → "midnight". `When` didn't read "two days
  later", "this time next week", "half past four" (now does, with "a quarter of an hour", "un
  paio di", "N minutes from now"; and "next week same time" no longer means tomorrow).
- **Two steps** (LjL's idea: the to-do prompt picks out the time, a second narrow prompt
  normalises it; about 0.7-1 s more per reminder). Normalising an exact phrase alone is good:
  25 phrases, wrong only "an hour before midnight" → "tomorrow midnight", "this time next week"
  → "next week", "sabato prossimo alle dieci di mattina" → "next saturday morning"; it got "tra
  tre quarti d'ora" → 45 minutes, which the one-prompt way gets wrong. But the first step won't
  copy the phrase as said without breaking other cases: without the list of English forms in
  the rule, the rambling book list became copies of the open to-dos and an English note got an
  Italian to-do, in three wordings. A second step reading the whole note instead ("which words
  say when? rewrite them") fixed "same time" in both languages, but gave "tre quarti" → 30
  minutes and "half past four" → "tomorrow afternoon". Neither beat one prompt plus `When`;
  not adopted.
- Asked for the date itself (now given as "Thursday 2026-12-10 15:20"), the narrow prompt got 17
  of 25: wrong weekdays ("on Wednesday evening" → the day before, "next Saturday" → a Monday),
  "fra un quarto d'ora" → 15:50. Date arithmetic is what this model can't do.
- **A forced, simpler tool** (`tool_choice="required"`, `remind_at(day, time, minutes_from_now)`,
  a one-line instruction; 1.3-3.5 s per call): always called, and right on "same time" in both
  languages, "half past four", "stasera verso le nove e un quarto" → 21:15; but "tra tre quarti
  d'ora" → 90 and, in another note, 150 minutes, "venerdì alle cinque" → 05:00, "il 15 dicembre"
  → 00:00, "this time next week" → time "any time", "an hour before midnight" → 00:00. About as
  many mistakes as one prompt plus `When`, different ones; not adopted.
- **Reading the instructions once** (prefix caching): a fresh conversation with the to-do
  prompt (626 tokens) took 1.9-2.6 s per note; a clone of one that had already read it, 0.8-1.0
  s (x86 VM, CPU); answers not compared. `Conversation.clone()` only works after a first exchange, which
  stays in the context; `Session.runPrefill` + `clone()` is the clean way (plan.md E).
- **Reading the instructions once, done properly**: a `Session` given only the rendered
  instructions (`run_prefill`), then a `clone()` per note given the rest of the rendered request:
  the same answer as a fresh conversation in 18 of 18 to-do cases, 0.86 s a note instead of 2.10
  s; reading the instructions once took 1.6 s.
- **Letting the model say it's unsure** ("end the 'when' with a question mark", 2026-12-11):
  no change on the 18 to-do cases, and no "?" on any of 32 reminders, including the ones it got
  wrong ("tra tre quarti d'ora" → "in 30 minutes", "an hour before midnight" → "midnight"). It
  doesn't know when it's wrong; the check (design.md) is triggered mostly by words `When` can't
  read.
- **Other models working out the date themselves** (`tools/time_test.py`, 40 phrases in five
  languages, now Thursday 2026-12-10 15:20; right / with a calendar of the coming days / time
  per phrase, x86 CPU): Gemma 4 E2B 21 / 24 / 0.9-1.2 s; Ministral 3 3B 12 / 21 / 4.5-5.5 s;
  SmolLM3 3B 11 / 12 / 8 s; Phi-4-mini 12 / 10 / 4 s; Qwen3 1.7B 8 / 13 / 2-2.5 s; Qwen2.5 1.5B
  6 / 9 / 1.6-3.5 s. Qwen3-4B-Instruct-2507's own chat template drops the message in LiteRT-LM
  0.20.1 (it answers "your message seems incomplete"); a plain ChatML template
  (`tools/chatml.jinja`) fixes it. Gemma 4 E2B with the calculator tool (`--tool`: one field for
  each thing said, code does the sums): 22 of 40 with bare field descriptions, **28** with an
  example in each; what's left: "evening" added unasked, the hour put in `hours_later`,
  "tre quarti" → 15 minutes. With the tool: Qwen2.5 1.5B 18 (4.4 s), Qwen3 1.7B 11 (33 s: it
  thinks); Ministral 3, Phi-4-mini and SmolLM3: 0, their `.litertlm` chat templates carry no
  tools, so the model never learns of it (`--json` asks for the same fields in the answer
  instead). **Gemma 4 E4B: 33 alone, 36 with the calendar, 38 with the tool** (2.1 / 3.0 / 6.0 s
  each): the best by far, added to the app as a second writing model to try (`Model.WRITER_LARGE`,
  3.7 GB, cache 2.1 GB). The tool isn't in the app yet: reminders still go through `When`.
- **The calculator's fields as a JSON answer** (`--json`: the same fields and examples in the
  instructions, the answer one JSON object; code does the sums): **Gemma 4 E4B 40 of 40 (3.3 s),
  Gemma 4 E2B 35 (1.4 s)**, Ministral 3 3B 35 (8.8 s), Phi-4-mini 34 (5.6 s), Qwen2.5 1.5B 18
  (2.7 s), Qwen3 1.7B 20 (3.9 s), SmolLM3 3B 9 (9.3 s), Qwen3 4B Instruct 2507 (with
  `chatml.jinja`) 37 (8.2 s). Better than the real tool for every model that has one (E2B 28, E4B 38), and it works
  with models whose chat template has no tools. Qwen3 4B Instruct 2507 with `chatml.jinja`: 14
  alone, 19 with the calendar, 0 with the tool. **This is the way to build reminder times**
  (plan.md E), with E2B already good enough to replace `When`'s patterns.
- **What to give the second request** (ours, 2026-12-11, Gemma 4 E2B, the 40 phrases each put
  in a one-sentence note, `docs/results/time/json-context.log`): the note plus the phrase as
  written: 35 of 40, as the phrase alone; the note alone, without the phrase: 30. With real
  notes, where the actions request had dropped "same time" ("tomorrow"), the note alone read
  "same time tomorrow" once in two; the app keeps adding "same time" back to the phrase
  (`When.withSameTime`) and gives both. Built that way.
- **On LjL's phone (2026-12-11, the build of PR #5):** three "Ricordami di … fra/tra tre quarti
  d'ora" notes rang after 30, 30 and 15 minutes. The first request had written "in 30 minutes"
  (or "in 15 minutes") as the "when", and the second request follows that line over the note.
  Here, with the same three notes: given that "When" line, 30 each time; without it (note and
  reminder only), 45 each time. My earlier test had passed the phrase as said, not the first
  request's rewording, so it didn't show this. Not changed yet: to decide with LjL.
- **Where "tre quarti d'ora" goes wrong** (ours, 2026-12-11, Gemma 4 E2B, the app's two
  requests in a row; `docs/results/time/chain*.log`): it's the **first** request, and not because
  of translating. Asked to write the time "in English, such as: in 20 minutes", it turns LjL's
  three notes into "in 30 minutes", and the English "Remind me to check the model in three
  quarters of an hour" too; "fra 45 minuti" comes out right. Asked instead to copy the time as
  said, in the note's language (`actions-said.txt`), the English is copied right ("in three
  quarters of an hour") but the Italian becomes "tra un quarto d'ora", wrong again. The second
  request, given the note alone, reads all three as 45. Over the 41 phrases, each in a short
  note, through both requests: today's prompts 36 (when the second request is also given the
  first one's "when") or 32 (note alone; counting the unquoted `8:30` the app reads); copying as
  said 33 and 32. Each way fails on different phrases, and how it fails depends on the rest of
  the sentence: in the 41-phrase notes, "tra tre quarti d'ora" came out right. Nothing changed
  in the app.
- **Shared Timings from the phones** (2026-12-11, `docs/results/phone/`; Pixel 7a on CalyxOS
  with 0.1.0-alpha3, CPU and GPU; OnePlus 8T with the builds of PR #5 and #6):
  - **The model is not kept loaded:** on both phones every note still starts with LOAD and every
    request says "instructions read now", even with notes a minute apart in the build that should
    keep it loaded 10 minutes (PR #6). To find out why (a bug in ProcessingService's wait).
  - **GPU vs CPU on the Pixel 7a, per note with one reminder:** LOAD 2.6–2.9 s on GPU vs 0.45 s
    on CPU (with the cache); reading instructions ~1.9 s vs 2.4–3.4 s; the actions request 3.0 s
    (first words 2.1–2.4 s) vs 1.6–2.5 s (0.7–1.7 s); the time request ~1.0 vs 1.2 s; tidying
    ~3.0 vs 3.1 s. About 14 s against 15 s in all: the GPU's setup eats most of what it gains, as
    LjL noticed, whatever the speed test says. Worth more only once the model stays loaded.
  - **CPU and GPU can answer differently:** "Tomorrow, same time as it is now today" gave
    `{"days_later": 1}` on CPU (rings at 9:00) and `{"days_later": 1, "same_time": true}` on GPU.
    "Domani, alla stessa ora di adesso" → first request "tomorrow same time" → `{"days_later": 1}`:
    same_time dropped even with "same time" in the When line.
  - "Fra/tra mezz'ora" → 30 minutes, right every time. English "in three quarters of an hour" was
    copied as said by the first request and read as 45 by the second: right.
  - "Immediately" → the time request returned every field, zero or null → read as empty → "Check
    the time", tomorrow 09:00 (an odd default for "immediately").
  - The "Which one did you do?" with nothing asked: the actions request answered "TODO: Check again
    this thing" (a copy of open to-do 8) and "DONE: 10?" for a note that asked for nothing; the
    copy check didn't catch it.
  - The reminders' "what" often keeps "ricordami che" / "remind me that", and repeated test notes
    fill the open list with near-duplicates that are all sent to the actions request.
- **Gemma 4 E4B on the Pixel 7a** (`docs/results/phone/timings-pixel7a-e4b.txt`): per note with
  one reminder ~42 s on GPU (LOAD 7.6–8.3 s) and ~46 s on CPU (LOAD 0.75–1.2 s, reading
  instructions 7–9 s): again about even, though the speed test rated the GPU much faster. Still
  reloaded for every note. "Fra tre quarti d'ora" → "in 15 minutes" from the first request, on GPU
  and on CPU, and the second request followed it; the tidy request even titled one note "Ricordami
  tra 15 minuti". So E4B's 40/40 on bare phrases doesn't carry over to the first request.
- **"Looking for to-dos and reminders" vs "Tidying"** (both phones): the first is the actions
  request plus one time request per reminder, each with its own instructions to read; with one
  reminder it takes ~1.5–2× as long as tidying (E2B GPU ~6 s vs ~5 s, CPU ~9 vs ~6; E4B GPU ~19 vs
  ~14, CPU ~28 vs ~17). Most of it is reading instructions (gone once the model stays loaded) and
  the actions request's long input (the open to-dos: first words after ~6 s on E4B).
- "Immediately" (OnePlus log): the time request did answer, with every field 0, null or false;
  the app reads all-zero as nothing said, hence "Check the time".
- **The speed test vs real use (E4B, Pixel 7a):** the test said CPU 32.6 s (first words after
  21.8 s) and GPU 14.6 s (7.6 s), yet real notes took about as long on both. The test leaves out
  loading (8 s on GPU, ~1 s on CPU) and, for the CPU, its first run likely pays for things real
  use doesn't (unverified: reading the file cold, building XNNPACK's cache). To redo with and
  without loading (plan.md F).
- **Why the bare-phrase test didn't predict the app:** the first request doesn't cut the time
  out of the note, it rewrites it in its own words ("in 30 minutes"); the bare-phrase test gave
  the second request the words as said ("fra tre quarti d'ora"). The rewriting is where the
  errors come in, so giving the second request the note (which holds the words as said) fixed
  "tre quarti" but, over the 41-phrase battery, lost others (32 vs 36): no clear winner yet.
- The open to-dos (up to 30) go only to the actions request, not to the time request; they are
  most of its input, and so of its time before the first words.
- **One pass, the time fields in the actions request itself** (ours, 2026-12-11, Gemma 4 E2B,
  `actions-json.txt`, `docs/results/time/one-pass-json.log`): `REMIND: {JSON fields} | what`.
  44 cases (the 41-phrase battery plus LjL's three "tre quarti" notes): **36 of 44**, the same as
  today's two passes on the same cases (36 + 0 of 3), with one model call fewer. It got all three
  "tre quarti" notes and the English "three quarters" right; it missed "a couple of hours" (2
  minutes), "an hour before midnight", same time (twice), "next Saturday" (days_later 1),
  "après-demain" and "vendredi" (French weekday name; the app could accept that). Not yet checked:
  whether the to-dos and crossings-off get worse with the longer instructions (no open to-dos
  were given here).
- **The model wasn't kept loaded because of a bug:** the wake-up that started the service stayed
  queued, so the 10-minute wait ended at once. Fixed in 0.1.0-alpha4.
- **Instruction caching didn't help on the phone:** every request said "instructions read now".
  The app unloaded the model after each note, so the instructions read (3–5 s for each kind of
  request) were thrown away before the next note could reuse them. LiteRT-LM 0.20.1 has no way to
  save a session's state to a file. Now the model stays loaded 10 minutes after the last note.
- Decoding is greedy (top-k 1, temperature 0) here and in the app, so answers are repeatable;
  the jumps between wordings are the model's sensitivity, not chance.
- Asking it to write to-dos "tidily, with normal capitals and misheard words put right" broke
  other cases (the book list became copies of the open to-dos; "milk and eggs" became unsure) and
  didn't fix "Comprare le Batterie"; left out.

### Phone log, 12 December (LjL, alpha5, method E, Gemma 4 E2B)

*2026-12-12: LjL's shared Timings from 00:29 to 16:17, 22 to-do requests, 25 tidyings, 2
questions; the notes were mostly LjL's own ideas for the app. Kept as
`docs/results/phone/timings-2026-12-12.txt`. Replayed on the desktop (x86 CPU, same
instructions and requests): `docs/results/phone/replay-2026-12-12.txt`.*

- **Kept loaded: works** (alpha4's fix). Notes less than 10 minutes apart reuse the read
  instructions. Asking a question unloads the note model (the asking has its own copy), so the
  next note loads and reads both instructions again.
- **What a note costs.** Warm: to-dos 3–7 s, tidying 3–7 s, search vector ~1 s, about 9 s in
  all. After a pause, add:
  - loading: 0.5–1.4 s, or 6.6–7.5 s in the morning, when the file had left the phone's memory;
  - reading the to-do instructions (E's, with the field list): 7–9 s;
  - reading the tidy instructions: 3.2–4.2 s.

  That makes 25–35 s. The to-do request's first words come 1.7 s after the request when warm,
  but 4–5.4 s right after a load.
- **Copying the open to-do list.** 6 of 22 answers were the open to-dos all over again (11–12
  TODO/REMIND lines, 17–25 s). Every time the note asked for nothing (musings, a list of
  colours) and the list had 14–16 long items; it never happened with 11 or fewer.
  - `check()` dropped exact copies, and the reminders, since those notes didn't ask for one.
  - A copy with one word changed became a new to-do.
  - A REMIND copied with its time (`{"minutes_later": 30}`) would have rung again in a note with
    "remind" in it.
  - On the desktop the same requests copied in 5 of the 6, so it can be tested off the phone.
  - Two prompt changes, tried on the desktop on all 22 requests, didn't help:
    - an extra example (three open to-dos, a musing, answered NONE): still 5 of 6 copied;
    - the voice note before the open list: still 5 of 6 copied, and one more note got a copied
      reminder.

    What would help is fewer or no open to-dos in the request (plan.md G1).
- **Times, method E:**
  - right: "today at noon", "at 6 pm today", "today at 1 pm … again at 6 pm" (two reminders),
    "tra tre quarti d'ora" (45), "in 30 minutes";
  - "Tomorrow at 6 PM/p.m." became `hours_later: 6` twice and `hours_later: 1` once, ringing
    at 06:33, 06:52 and 01:37;
  - "tomorrow" was never `days_later: 1` (0 of 7, "domani" too): it was dropped, or written as
    `"weekday": "tomorrow"`, which `When` ignores.

  All of these were said after midnight, meaning that same date, so dropping "tomorrow" gave
  the time LjL meant, by luck. The model doesn't know the time.

  On the desktop the same "tomorrow at 6 PM" notes gave yet other fields (`clock: "6"` with
  evening, `weekday: "tomorrow"`, `hours_later: 1`), never `days_later`. Only 5 of 22 answers
  were identical to the phone's: small numeric differences tip greedy decoding.
- **A false crossing:** "I hit done now, and you will see what it does" → `DONE: 2`, crossing
  off an unrelated open to-do. `DONE: 0` (4 times) is ignored by the parser.
- **Reminder text:** "remind me about this in 30 minutes" (meaningless when it rings); "remind
  me that…"/"ricordami che…" left in; a sentence split by the recogniser cut the "what" short.
- **Tidying:**
  - nearly every note filed as "Personal Planning", technical ones included;
  - "remind me" became "remind the question answerer";
  - "che è quello rossiccio" was dropped once;
  - spoken edits ("make it a bulleted list") were followed once in 4;
  - recogniser errors no prompt can know about ("Froid" for F-Droid, "Transport Amy" for
    TrasportaMi, "down/dump button" for Done button);
  - one answer had no NOTE line; re-tidying fixed it.
- **Asking:** "which notes have reminders that ring at night?" → "none": the model isn't given
  the reminders' times.

### After the log: changes tried on the desktop (2026-12-12)

*Gemma 4 E2B, LiteRT-LM 0.20.1, x86 CPU, greedy. Raw outputs in `docs/results/actions/`
(`no-list-*.log`), `docs/results/time/in-or-day.log`, `docs/results/tidy/` (`requests-*.log`,
`addition.log`).*

- **The to-do request without the open list** (`tools/action_test.py`, 20 notes; LjL decided
  notes stop crossing off, plan.md G1):
  - nothing copied: the old request with the list copied open to-dos into 3 of the 20 answers
    with E's fields (and 1 with B's);
  - reminders came out as before;
  - "I've done that thing about the books, cross it off" became the to-do "Cross off the thing
    about the books", and "Ho chiamato l'idraulico" the to-do "Fatto". Adding "or something
    already done is not a TODO" to the rule fixed both;
  - left: "Fatto quella cosa che dovevo comprare" → "Compra quella cosa"; "Find the notes" taken
    as a to-do; an idea and the sister's appointment taken as to-dos, which `check()` drops as
    copies of the whole note.
- **"In" or a day, for reminder times** (LjL's "relative or absolute"; `in-or-day.log`; 72
  notes: the 41 template notes and 3 "tre quarti" notes, 16 made-up whole notes, 12 of LjL's
  log notes with their own times):

  | Fields | Template (44) | Made-up (16) | LjL's log (12) | All (72) |
  |---|---|---|---|---|
  | E: minutes_later, hours_later, days_later, weekday… | 37 | 12 | 5 | 54 |
  | F: "in" {hours, minutes}, "day": tomorrow / friday / 15/12… | 39 | 14 | 11 | 64 |

  - With E, a note starting "Tomorrow at…" or "Domani alle…" lost "tomorrow" 10 times in 12.
  - F's misses:
    - weekdays left untranslated ("venerdì", "vendredi") and "tonight" as a part of the day:
      both now read by the app;
    - "tre quarti d'ora" once as `{"hours": 45}`;
    - "the plumber is coming on Monday" taken as the reminder's day;
    - "an hour before midnight" and "this time next week".

  Built as method F, the default (alpha6).
  - Days counted from now, asked afterwards (`in-days.log`, 10 phrases): Gemma wrote "in 3
    days" as `{"day": "in 3 days"}` or `{"in": {"days": 3}}` about equally often, and "in two
    weeks" as `{"in": {"weeks": 2}}`. The app now reads days and weeks inside "in" too; all 10
    then come out right ("in a day or two" as tomorrow).
- **A battery of 82 ways of saying when** (`docs/results/time/battery/`; 2026-12-12). It covers
  English and Italian (26 each) and German, French and Spanish (10 each): "a couple of hours",
  "due o tre ore", "half past ten", "ten to six", "nove meno un quarto", "twelve hundred",
  "domattina", "um halb sieben", "dans une heure et quart", "pasado mañana a las diez"…
  - Each expression is set in a rambling note, with "now" Thursday 15:20.
  - Every fair reading counts as right ("half past ten": 22:30 or tomorrow 10:30).

  | Fields | Right (of 82) |
  |---|---|
  | E (minutes_later, days_later, weekday…) | 66 |
  | F ("in" or "day") | 73; **75** with the midnight fix |
  | G (LjL's explicit `"relative": true/false`, then numbers or day and clock) | 60 |
  | F, with "to" times as "9-15" | 70 |

  - G put numbers in the wrong unit: "a couple of hours" as 2 minutes, "in a week" as 1 day,
    "dopodomani alle dieci" as relative 1 day and 10 hours.
  - The minus form wasn't used for "ten to six" (clock 6), and German got worse.
  - F's misses with the midnight fix:
    - "to" times: "ten to six" → 6, "a quarter to nine" → 9:15, "nove meno un quarto" → 9:45,
      "nueve menos cuarto" → 9:45, "sei meno dieci" → 5:10. German "Viertel vor neun" and
      French "neuf heures moins le quart" came out right;
    - minutes dropped: "half past ten" → 10, "um halb sieben" → 6, "Viertel nach acht" → 8;
      "five past seven" → 7:30;
    - "a couple of hours", "un par de horas", "ein paar Stunden" → 2 minutes, 30 minutes, 1 hour.
  - **The app's own bug**: midnight written as clock "0" or "00" was taken as an afternoon
    hour (12:00), and "midnight" as the clock wasn't read. Fixed in alpha6.
- **Relative times without "in"** (`battery_no_in.py`, `no-in.log`; 2026-12-13): 22 phrasings
  like "30 minutes from now", "da qui a due ore", "d'ici une heure", "zwei Stunden ab jetzt",
  "de aquí a una hora". F 21 of 22, E 20. Both missed only "una settimana da oggi" (tomorrow).
- **A wider battery of 140** (`battery_wide.py`, `wide.log`; 2026-12-13), with "now" the same
  Thursday at 15:20:
  - it covers:
    - "three hours hence", "give it forty-five minutes", "two hours later", "in twenty";
    - "a week from tomorrow", "a fortnight from now", "two weeks from Monday", British
      "Monday week";
    - "this time tomorrow", "same time next week", "domani a quest'ora", "morgen um diese
      Zeit";
    - "first thing tomorrow", "after lunch", "before bed", "end of the day";
    - "half seven", "dreiviertel acht", "fünf vor halb neun", "cinque meno un quarto del
      pomeriggio", "ocho menos veinte";
    - "tra otto giorni", "fra quindici giorni", "dans huit jours", "dentro de quince días"
      (7 or 8 days, 14 or 15 days: either counts);
    - "domani l'altro", "Christmas Eve", "la vigilia di Natale", "on Saturday the 12th at 5";
    - digits as speech recognition writes them: "6 30 this evening", "oh nine hundred",
      "alle 18 e 30".
  - **F 115 of 140, E 109.** F by language: English 36/47, Italian 29/37, German 16/20,
    French 17/18, Spanish 17/18.
  - 8 of F's misses were the app's: When didn't read what the model wrote:
    - dates in words: "december 20th", "20 dicembre", "20 décembre";
    - holidays: "christmas eve", "vigilia di Natale";
    - "this time" written as the clock ("quest'ora", "this time");
    - "this time tomorrow" said, but only "tomorrow" given. B and D already added "same time"
      from the transcript; E and F didn't.

    All fixed (alpha6 branch). That makes F **123 of 140**.
  - F's remaining 17 misses:
    - counted from another day: "a week from tomorrow" (the day after tomorrow, at midnight),
      "two weeks from Monday" and "Monday week" (both just Monday), "tra otto giorni" ("eight
      days from now", unreadable);
    - "to" times again: "ten minutes before six" (6:00), "a quarter to midnight" (00:45),
      "sette meno dieci" (7:50), "ocho menos veinte" (8:40), "fünf vor halb neun" (8:45);
    - minutes lost or misread:
      - "twenty past five" as in 25 minutes;
      - "3:45 pm" as 15;
      - "fra 2 ore e un quarto" as 2 hours and 1 minute;
      - "dreiviertel acht" as in 3 h 45 min;
      - "morgen um zehn nach drei" as 10 in the morning;
    - dates:
      - "on the 15th" as the 15th at midnight;
      - "il 15 alle dieci" as today;
      - "domani l'altro" as tomorrow.
  - Handled well:
    - "in twenty", "hence", "first thing", "before bed";
    - "half seven" as 7:30, though tomorrow morning rather than tonight, and "um halb acht";
    - every "quindici/otto giorni" form, and "oh nine hundred";
    - Spanish and French almost entirely.
- **Asking the model whether it's sure** (LjL's idea; `run_sure.py`, `sure.log`; 2026-12-13).
  After F's answer, the same conversation was asked either "Are you sure? If so, repeat the
  same answer exactly; otherwise give a corrected one." or "Repeat your answer if you are sure
  of it, or else give a different one." Over the 222 cases of both batteries, each wording:
  190 right and 32 wrong first answers, **every one repeated unchanged**, even "fra tre quarti
  d'ora" as 45 hours. The second turn is cheap (1.4 s on the desktop, the first exchange
  cached) but tells nothing.
- **Reading the time back to a fresh conversation** (`run_judge.py`, `judge.log`). The note,
  "Recorded: Thursday 10 December at 15:20" and "Reminder set for: Saturday 12 December at
  12:20", then "YES or NO". It says NO to nearly everything:

  | | YES | NO |
  |---|---|---|
  | right times | 44 | 77 |
  | wrong times | 2 | 18 |

  The run stopped at 141 cases on an unreadable time; the pattern was already plain. As a
  check it would ask about most good reminders.
- **E and F disagreeing** (`ef_agree.py`, from `efg.log` and `wide.log`). Run both prompts and
  ask the person when their times differ:

  | | E agrees | E differs |
  |---|---|---|
  | F right | 161 | 27 |
  | F wrong | 15 | 19 |

  - It would catch 19 of F's 34 wrong times.
  - It would ask about 27 of 188 right ones: one reminder in five asked about in all.
  - It costs a second full request per note with a reminder.
  - The 15 it misses are mostly the "to" times and dropped minutes, where both prompts make the
    same mistake.
  - (Counted before today's When fixes, which turn some of the wrong ones right.)
- **F2: F with one example each of what it got wrong** (`F2.txt`, `f2.log`, `ef2_compare.py`;
  2026-12-13). Added to F's fields:
  - "ten to six" 5:50, "alle sette meno dieci" 6:50, "a quarter to nine" 8:45;
  - "il 20 dicembre" 20/12, "Christmas Eve" 24/12;
  - "domani a quest'ora" as {"day": "tomorrow", "same_time": true}.

  Results:
  - **On the 210 cases that aren't the examples themselves: F 185, F2 181.**
  - Even the phrases given as examples mostly came out wrong:
    - "Christmas Eve" stayed "Christmas Eve", "December 20th" stayed as written;
    - "domani a quest'ora" still put "quest'ora" in the clock;
    - "ten to six" became 18;
    - only "il 20 dicembre" (20/12) and "sette meno dieci" (6:50) were right.
  - F2 gained "five past seven", "tre quarti d'ora", "this time tomorrow", "le 20 décembre" (as
    20/12), "tra otto giorni", and "a week from tomorrow". For that one it wrote
    {"day": "tomorrow", "in": {"weeks": 1}} unprompted: the shape LjL proposed for an anchor.
  - It lost "a couple of hours" and "fra un paio d'ore" (2 minutes), "a quarter to nine"
    (9:15), "sei meno dieci" (5:10), "in zwei Wochen", "dans huit jours" (8 hours), and "before
    bed" (same time).
  - Examples move answers around more than they fix them. Not adopted. This is what led to
    trying a parser instead (plan.md).
- **Titles in the note's language, and stray bullets** (`docs/results/tidy/title-language/`;
  2026-12-13). Setup:
  - 27 notes: LjL's from the 13 December log, 8 new short ones (Italian, French, German) and
    `note_test.py`'s 10.
  - Sent as the app sends them: English existing categories, "Voice note, in Italian:".
  - On the phone, Italian notes got English titles ("Reminder for another test"), and some
    bodies got one bullet, or "- One. - Two." on one line.

  | Tidy prompt | Titles not in the note's language (of 20) | Bullets wrong (of 27) |
  |---|---|---|
  | A: as it was | 7 | 2 |
  | B: "TITLE: a short title in the language of the voice note" | 1 | 6 |
  | C: B, plus "for a voice note in Italian, the title and the note are in Italian. Only the labels are in English." | **0** | 3 |
  | D: B, plus the language named again in the request | 1 | 5 |

  - The extra bullet errors of B to D are single bullets, like the phone's. The app now writes
    a lone bullet as plain text, and splits bullets run together on one line (`cleanBody`).
    With that, C's bullet errors are A's two: the shopping list and the shelf steps written as
    sentences.
  - **C adopted** (alpha6).
- **InTime, the rule-based time library from a separate session** (LjLies/InTime, branch
  `claude/ecstatic-fermi-o81953`, commit 349cfdc; `docs/results/time/intime/`; 2026-12-13). It is
  pure Kotlin, has no dependencies, is about 200 KB, takes about 1 ms a note, and is GPL-3.0.
  - It never saw our batteries: they are in this repository, which its instructions put off
    limits, and its tests share none of our note templates.
  - On our 244 cases, as whole notes (the 82, the 140, and the 22 without "in"): **242**,
    against F's 75, 123 (with the When fixes) and 21. Every "to" time, every dropped minute,
    "Monday week", "a week from tomorrow", "domani l'altro", the holidays and "this time
    tomorrow" all came out right.
  - Its two misses: "before bed tonight" gave 19:00 (we accepted 21 to 23), and "on the 15th"
    gave nothing.
  - On LjL's real notes from the logs: "alle 7 meno 10" gave 18:50, and "Tomorrow at 6 pm,
    remind me…" was right. Notes with no time gave {}, except "ho letto due libri in tre
    giorni", which gave in 3 days. That one doesn't matter if the parser only runs on what
    the model marked as a reminder.
  - Its own held-out first run, on its subagents' final batteries, was 95.1%. Our 99.2%
    suggests our batteries are easier than its batteries, not that it fitted ours.
- **InTime on whole notes: false positives** (LjL's alpha7 log and a trap battery, 2026-12-13;
  LjLies/InTime#1, `tests/traps/` there).
  - From the log: "il 25 dicembre facciamo un pranzo" gave 13:00 ("un" read as one o'clock) and
    "You said" showed "il 25 dicembre facciamo un"; "il 25 dicembre è Natale" read "è" as "e".
  - Its batteries were time phrases: almost every case had a time, so reading one where there
    was none was never penalised. Its 99% measured recall, not precision.
  - Traps (amounts, past events, ordinals, durations, names, times next to other words), scored
    on the time and on the words said: the original library got **61 of 105** and, on a set
    written before any fix and scored once after them, **49 of 98**.
  - With general rules for each kind (in the InTime PR): 96 of 105, and 81 of 98 held out on
    the first run (86 after adding past phrases it showed missing). Its other batteries are
    unchanged (1938 of 1952) and our 244 cases went from 242 to 243.
  - Still wrong: time words that are names or titles ("chiamare Natale", "Domenico", "Otto e
    mezzo"), idioms ("24/7"), addresses, working hours stated as a fact. The model marking a
    note as a reminder doesn't help with these inside a reminder.
  - A time said as today but already over, and a duration alone ("per mezz'ora"), are returned
    by InTime as said; the app decides. It treats a time more than an hour before the note as not
    found, so the reminder waits to be checked, and a duration alone as no time. (A first version
    dropped lone durations in InTime itself; LjL pointed out that "for the next ten minutes" is
    worth keeping parseable, so that decision moved to the app.)
- **InTime: "about two" before a counted thing** (LjL's log of 2026-12-22; LjLies/InTime#6,
  `tests/traps/traps_about` there). "Merge about two changes into Euclido" ("Valetudo", misheard)
  gave 14:00.
  - "About" counted the same as "at", so any bare number up to 24 after it was a clock time; so
    were numbers after "like", "maybe", "circa", "etwa", "environ" and similar, in all six languages.
  - Now such a number is an amount when a word that could be the thing counted follows. "Call Bea
    about two" and "around six if it rains" stay times. On 58 phrases written for it: 32 right
    before, 58 after; with ten more added later, 68 of 68. The 2,155 older cases give the same
    output. The phrases were used to make the rule, so they are not held out.
  - Also found: a note ending on "about", "circa" and the like with no full stop made InTime throw.
    The app caught it, so the note silently got no to-dos or reminders. Fixed.
  - Italian and Spanish times need their article ("circa alle due"), as LjL pointed out, so there a
    bare "circa due" is never a time (LjLies/InTime#7).
  - About 5 million generated notes in the six languages then found two rarer ways to make InTime
    throw: the eve of Mardi Gras when it is on 29 February (2028), and numbers of more than about
    ten digits joined to another by ":", ".", "/" or "-". Fixed (LjLies/InTime#8); none throws now.
  - Still wrong: "call mum around six cook dinner", said with nothing in between, loses its time.
    Italian "dai acqua alle due piante" is still read as two o'clock.
- **One request per note (G8)** (2026-12-13; `docs/results/g8/`). Gemma 4 E2B on the desktop,
  greedy. Today a note takes two requests: the tidy request, then the to-do request (TODO and
  REMIND lines, with each time as JSON). The question was whether the tidy request alone can say
  what the note asks for, without the tidying getting worse.
  - Asked for after the note (a yes/no, a count, or the full TODO/REMIND lines under ACTIONS), the
    model often wrote the note and stopped: the answer was missing in 36, 16 and 15 of 53 notes,
    13, 3 and 4 of them notes with a reminder. The full lines also made the tidying worse
    ("translate this" not followed, a meeting note split into bullets). Asked for before the note,
    between TAGS and NOTE, it was never missing, and tidying was as good as today's.
  - Counting reminders: "how many reminders the speaker asks for" took "ricordami alle 5 di
    chiamare Anna, e alle 7 di prendere le medicine" as 1 (one "ricordami"); counting "how many
    different times the speaker asks to be reminded at" got 69 of 73 notes right, and 20 of the 23
    with several reminders. LjL's point: a list at one time ("remind me tomorrow to buy milk, call
    Anna and pay the bill") is one time, and its items are to-dos.
  - Reminders and to-dos (as the buckets the app acts on: 0, 1, 2 or more), on 83 notes:

    | asked | requests | right | a single item where there's none |
    |---|---|---|---|
    | today's to-do request (its TODO and REMIND lines) | 2 | 56 | 6 |
    | `THINGS:` before the note | 1 | 63 | 7 |
    | `ITEMS:` before the note, lists that only inform excluded | 1 | 68 | 9 |
    | **`REMINDERS:` (by time) and `TODOS:` before the note** | 1 | **73** | **2** |

    The two counts apart also got the reminders right in 78 of 83 notes, against 75 for today's
    request, kept 118 of 125 facts (today 117) and bullets right in 82 (today 79). One request
    counted a recipe as 6 things and the steps for a shelf as 5: lists that only inform. Counted
    apart, those came to 0, except the shelf (4). The two single items where there was none were
    requests about the note ("translate this", "metti un titolo più breve"), H4's job.
  - The text of a single item: asking for it as a third line (`ITEM:`) before the note made the
    model stop there, with no note, in 57 of 83 answers. So a single reminder or to-do takes the
    note's title; the titles are fair ("Lampadina per il bagno", "Fix Bike Tyre") but some carry
    the request ("Update Habits Reminder"), for G4's idle-time trimming.
  - In LjL's 21 real notes of the set, the counts give nothing for 5, one reminder for 10, one
    to-do for 1 and several for 5: about three notes in four would need one request.
  - Comparing InTime with the model's own reading was considered and rejected: the model is
    wrong too often to referee, and G8 aims to drop that model run.
- **Lists that only inform, and requests about the note** (2026-12-13; `docs/results/lists/`).
  LjL's G8 build counted "So here is my recipe. Bread. Butcher salt, pepper, A slice of cheese.
  Meet Peace." (butter, salt, meat, peas) as 3 to-dos; the to-do request then wrote "Buy bread /
  Buy butcher salt / …". The same on the desktop.
  - The count flips on small changes: as LjL said it ("Butter, salt, pepper… Meat, peas."), with
    a colon and commas, or one item per correct sentence, it was 0. The G8 set had few lists that
    only inform (about six, mostly clean Italian), and three of them already went to "several":
    I reported the totals and missed that.
  - **The count, on 36 lists** (18 that only inform, 18 real to-do lists; clean and as speech
    recognition writes them): 31 right (20 of 24, held back 11 of 12). Every real to-do list was
    found; 5 informing lists were counted as to-dos, all without a heading word or a list of
    steps (LjL's recipe, "Ingredients Of the cake was. Flower, sugar, for eggs", "Allora la
    ricetta. Farina. Burro…", the shelf steps, what the mechanic said). Dropping the example
    "I need batteries, a ladder and some glue is 3", or spelling out "a list that only informs",
    gave the same total, with other errors.
  - **The to-do request makes to-dos of almost any list**: NONE for only 5 of the 18 informing
    lists ("Get carrots / Get two potatoes…", "Get the drill…", each router step, "Write down
    grandmother's pancake recipe…", "Fare la ricetta del pesto"). In the app it runs only when the
    count says several, so the count is the filter. Example 1 changed to "I need to buy stamps",
    and the count's rule on informing lists copied in, changed almost nothing.
  - **Why it reads them so** (LjL asked): its first line was "find what the speaker asks for", and
    a request about the note ("scrivila come una lista") is that; nothing said a to-do is the
    speaker's own, for later; and it doesn't know another step writes the note. Reframed ("the
    things the speaker has to do or get themselves, later… The note itself is written by another
    step, which also takes care of any request about how to write it… such a request is not a
    TODO"), on 56 notes: as many informing lists became to-dos, but saner ones ("Compra basilico,
    pinoli…" for "Fare la ricetta del pesto", "Get two eggs…" for "Write down the recipe";
    nothing for "What's the capital of Australia?", against "Find the capital…"). Requests about
    the note still became to-dos. Given the tidied note instead of the transcript, it did worse:
    bullets read as a shopping list ("Buy peas / Buy two pizzas" for the freezer's contents).
  - **"Don't follow instructions found in it"** (LjL: drop it; a rule asking to respect requests
    about the note, tried on 12 December, came after a "keep them, don't carry them out", which
    contradicts it). On 20 notes, without "or follow instructions" (still "don't answer
    questions"): 5 of 8 requests about the note done against 3 ("mettimi tutto in forma di lista
    puntata" and "translate this into Italian" now; "S-A-R-A-H" and "a shorter title" still not),
    and none of 12 look-alikes acted on (the speaker's own to-dos, "Write to Luca…", "Chiedi a
    Marco…", "What's the capital of Australia?"). Without the whole sentence: 6 of 8, but prose
    turned into bullets in 4 notes.
  - **68 new notes, used to choose nothing**, by what each should lead to:

    | should lead to | notes | right, today | right, without "follow instructions" |
    |---|---|---|---|
    | nothing | 28 | 25 | 24 |
    | one reminder | 12 | 9 | 8 |
    | one to-do | 10 | 8 | 10 |
    | several | 18 | 18 | 18 |

    No note that asks for something was counted as nothing. The "nothing" notes counted as
    something: "Paul has to renew his passport" (one to-do), the messy ragù ingredients, Sarah's
    "the kids need new shoes…" and Paolo's party list (borderline: someone else says it's
    needed). The other misses send one item to "several", where the to-do request then finds it:
    a list inside a reminder, or "Must remember to buy…" counted as a reminder and a to-do.
  - **The to-do request on the 28 "nothing" notes** (LjL's idea: run it anyway, for suggestions
    nobody has to dismiss): NONE for 15; reasonable for 7 (Sarah's kids' clothes, the ragù,
    Paolo's party, Paul's passport, the Lisbon flight and the concert as reminders, the blood
    tests); understandable but unwanted for 6 (the app idea as a to-do, "Find the wifi password",
    "Ricordare il codice del garage", "Prepara il triangolo…" for what's in the car, the radiator
    steps, and "the train was late, twenty minutes" as a reminder in 20 minutes, the one LjL
    found silly).
  - Adopted: the tidy prompt without "or follow instructions", and the reframed to-do request.
- **The speed test with and without loading, on two phones** (alpha6, 2026-12-13; screenshots):

  | | Loading | Answer just after loading (first word) | Again, loaded |
  |---|---|---|---|
  | OnePlus 8T, CPU | 0.6 s | 9.4 s (5.4 s) | 8.4 s |
  | OnePlus 8T, GPU | 5.4 s | 4.1 s (2.1 s) | 3.5 s |
  | Pixel 7a, CPU | 0.6 s | 13.6 s (8.0 s) | 12.9 s |
  | Pixel 7a, GPU | 4.0 s | 5.9 s (2.1 s) | 5.4 s |

  - On the CPU, loading takes 0.6 s: the file is already in memory from the app's own use.
  - The second answer is barely faster than the first: loading costs little beyond its own time.
  - On the OnePlus the GPU would win by 1.4×, but the screen froze. LjL saw it stutter, perhaps
    more than once. Automatic chose the CPU, though several notes in a row would favour the GPU.
    On the Pixel the GPU won clearly.
  - The whole test took about 40 s.
- **The Pixel 7a log, 13 December** (alpha6, GPU):
  - The model wrote Christmas Eve as "Christmas Eve", "christmas" (wrong) and "vigilia di
    Natale", each with "evening" added. InTime reads all three phrasings right.
  - In "devo preparare il pranzo grosso. Ricordamelo la vigilia di Natale, poi dopo bisognerà
    pulire", the reminder went to "Pulire" and the lunch became a to-do: the reminder's
    "what" is still the model's job.
  - Tidying dropped "La vigilia di Natale," from "La vigilia di Natale, ricordami di preparare il
    pranzo di Natale": a lost fact (G6, "never drop what was said").
  - Categories came out in English ("Reminder", "Task") for Italian notes, on a phone without
    the title-language fix.
- **Requests about the note inside the note** (`requests-*.log`; 10 made-up notes and 3 of
  LjL's, plus the 10 notes of `tools/note_test.py`):
  - Followed without any change: "correggi: non Rossi, Russo", "put it as a numbered list",
    "joint, not joined" (the word fixed, the sentence kept).
  - Never followed, with the rule in two wordings: "mettimi tutto in forma di lista puntata",
    "D-O-N-E, correct that", "S-A-R-A-H with an h", "metti un titolo più breve", "translate
    this into Italian".
  - The first wording also translated "Traduci la lettera per la nonna in inglese", the
    speaker's own to-do, into English; the second, with an example, didn't, but put "Scrivila
    come una lista" in as a bullet.
  - Not adopted.
- **An addition to a finished note** (plan.md H4; `addition.log`). A separate request gets the
  note and "the addition", told the addition may be content, a correction or a request about
  the writing, and answers with the whole note. 6 of 8 right:
  - right: "mettimi tutto in forma di lista puntata"; "the button is called Done, D-O-N-E, not
    down or dump" (both places); "Sarah, with an h" (the title too); "un titolo più breve, tipo
    Commercialista"; "Dune ce l'ho già, toglilo. Aggiungi Piranesi"; a fact added (kept as
    "Also, …");
  - wrong: "translate it into Italian" (ignored); "TransportAmi, one word" (added as text).
- **Tags**: written for every note, shown under it, and in the word-search index (FTS column
  `tags`); not part of the text the search model embeds (`Note.searchText` is title and body),
  and not tappable. How much they help word search isn't measured.
- **Google Play libraries in LiteRT-LM 0.20.1**:
  - `litertlm-android` 0.20 depends on LiteRT 2.4.1 (0.19.0, which Knotwork uses, didn't).
    LiteRT's `litert-api` brings `com.google.android.play:ai-delivery`, `asset-delivery`,
    `core-common`, `play-services-basement` and `-tasks`, and WorkManager with them.
  - Only `com.google.ai.edge.litert.deployment.AiPackModelProvider` uses them (models delivered
    through the Play Store). No class of `litertlm-android` refers to Play, Google services or
    LiteRT's Kotlin API.
  - Gone in LiteRT 2.5.0 (§2, 2026-12-25). Until then excluded in `app/build.gradle.kts`: the release build passes R8, and its APK has no Play,
    Google services or WorkManager classes.
  - Not yet run on a phone without them (CPU and GPU).
  - Gemma 4 E2B is 2.58 GB as `.litertlm` and 2.84 GB as llama.cpp's Q4_0 GGUF (§2): not smaller.

### Phone log, 19 December: "processed twice" and slower notes (LjL, mixed test build)

*2026-12-19: LjL's Timings from 07:36 and 20:26–20:45, and a screen recording, from a test build
mixing Codex's branches (#47 pinned actions among them).*

- **No note was processed twice.** The second TIDY/TIME/ACTIONS at 20:45:34 was a second note
  with the same words: the TIME entries count "tra dieci minuti" from 20:44:16.7 and 20:45:15.5,
  and the time is counted from the note's own creation (`Understand.saidAt`). The recording
  shows that second note, created at 20:45, being written for the first time: the title comes
  in, then the body streams over the transcript ("retyping itself"), then the card. The late
  change of the reminder's text is #47's rename after ACTIONS.
- **LOAD: 17.9 and 18.0 s**, against 0.5–1.4 s, or 6.6–7.5 s when the file had left memory, on
  12 December, and 6.5 s that morning. Two loads 17 minutes apart both took 18 s, so it isn't
  the file being cold. Likeliest: no XNNPACK cache, so the weights are repacked in RAM on every
  load (§2: 2.5× as long and 3.5 GB on the desktop). The cache is in `context.cacheDir`, which
  Android clears first from apps far over their cache quota (788 MB is), and it is only made
  again with 1.09 GB free. A GPU that fails and falls back to the CPU would also add time without
  showing. The log couldn't tell these apart; PR #53 makes LOAD say which. Not yet confirmed.
- **Reading the tidy instructions: 8.0–8.4 s**, against 3.2–4.2 s on 12 December. The
  instructions grew from about 2,100 to 3,650 characters (G8's counts, then #49's categories);
  the time grew with them.
- **A second PRIME and ACTIONS for every note** (5.7–8.4 s + 2–3 s after a load, ~2 s when warm),
  also for the 07:36 note counted 0 and 0 (answer: NONE). That is G9 (#47) by design: the
  to-do request runs after zero or one counted item, for suggestions and the better wording. On
  main a note counted 0/0 or 1 skips it. It runs after the note is shown, so it delays the card
  and the next note in the queue, not the note.
- The 07:36 note in English got a Spanish title ("Sueños y memoria"); followed up in the
  English battery for #49.

### Codex's PRs on the wide battery (2026-12-19)

*2026-12-19: Gemma 4 E2B (the app's file, sha256 181938…a63c), LiteRT-LM 0.21.0 Python
package, x86 CPU, greedy. "Now" is 2026-12-09 15:20. Raw outputs and scripts in
`docs/results/codex-review/`.*

**ACTIONS, on the 183 labelled notes** (the 18 "remember to…" probes, the 46 multi-reminder
trials, the 119 older cases), scored as the app reads them (times approximate):

| Prompt | Exact | To-dos | Reminders | Times | Extra actions | `{"what to remind": …}` lines |
|---|---|---|---|---|---|---|
| P0, main | 156 | 90/107 | 146/151 | 101/145 | 29 | 2 |
| P0, before #51's parser | 154 | | | | | |
| P1, label reworded | 153 | 88/107 | 145/151 | 102/145 | 29 | 1 |
| P2, #35 | 160 | 99/107 | 147/151 | 105/145 | 36 | 3 |

- **The JSON reminder** comes from the format line `REMIND: {when as JSON} | what to remind`:
  for a reminder with no time, Gemma sometimes writes the whole line as one object with the
  label as its key (e19 "Remind me when the replacement filter arrives to fit it", and its
  Italian version; on the phone "Ricordami quando arriva il filtro di montarlo" and "remind me
  that I also want to inquire…"). #51 reads it; the reword (P1: `| reminder text`) still made one,
  changed 71 of 183 answers and broke times ("in a couple of hours" → 2 minutes, 5:45 → 14:45).
  So the parser takes the quirk and the prompt stays.
- **#35** against P0: 12 notes better, 10 worse (an invented conference reminder, radiator steps
  as to-dos, "Mi serve una lampadina" echoed, "Fare la spesa" added, "Ricordamelo mezz'ora
  prima"). Inside the noise of a two-word change.
- **The pendulum:** small prompt changes reshuffle about 40% of the answers, so ±3–4 on 68 or
  183 notes says nothing. Compare prompts on the 183, by clear margins only.

**The late rename (#47).** On the 24 Italian notes TIDY counted one item for and ACTIONS
answered one: ACTIONS' wording was better than TIDY's title about 16 times ("Lampadina per il
bagno" → "comprare una lampadina per il bagno", "Avviso meccanico dopodomani mattina" →
"Portare la macchina dal meccanico", "Inizio convegno venerdì mattina" → "Stampare il
programma"), the same 3 times, a tie otherwise. Kept; it cross-fades now (#56). Its one habit,
copying the request ("Ricordami di controllare il pin"), is cut by the parser (#56).

**TIDY's language, main (T0) against #49 (T1)**, with English categories: 96 Italian notes and
91 English ones, each with the language named. Every title and note stayed in the note's
language with both prompts. Categories: T0 invented "Reminders" 10 times, "To Do" once and the
Italian "Eventi" twice; T1 none of these.

**Mixed-language categories** (LjL's case: notes in English and Italian, one set of categories):
the categories were the phone's, with Giardinaggio, Cucina and Casa among the English ones,
and T2 is T1 plus "even when the categories are in another language" (raw results in
`docs/results/codex-review/`).

| TIDY prompt | English notes with an Italian title or note (of 91) | Both counts right (of 175) |
|---|---|---|
| T1 (#49), language named | 7 | 139 |
| T2, language named | 2 | 140 |
| T1, no language named | about 45 | 74 of 91 |
| T2, no language named | about 46 | 72 of 91 |

Italian notes didn't drift with either prompt; reminder counts were the same (169 and 170).
So the Italian categories do pull English notes, a little when the language is named (T2
mostly fixes that) and half of them when it isn't. That's why a note must always be sent with a
language: when its words don't tell, the usual language of the latest notes, then the phone's
(PR #60). "Personal Planning" still takes a third of the notes.

**On the phone (LjL, ci351, 21:36–21:51):** #49's starter topics, offered while the library had
fewer than 8 categories and in the note's language, made "Giardinaggio" from "the filter
arrives" (in English the starter would have been "Gardening"). The next note, "My recipe
includes bread, butter, salt…", had too few common words for its language to be told, went to
Gemma as "Voice note:" and came back in Italian, filed under Giardinaggio. Fixed on top of #49:
starter topics only for an empty library, in the app's language; a note whose words don't
say takes the language of most other notes, then the phone's.

### Suggestions and looking again (2026-12-20)

*Gemma 4 E2B (the app's file), LiteRT-LM 0.21.0 Python package, x86 CPU, greedy, "now"
2026-12-09 15:20. Raw outputs and scripts in `docs/results/suggest/`.*

**The case (LjL's logs, 20 December):** "I must go to the dentist tomorrow at 15 hours" and "Have
an appointment to morrow with a dentist at 15" got no reminder. TIDY counted 0 and 0, so the card
was an unpinned suggestion; ACTIONS made a to-do the first time, and the second time answered a
reminder that `check` dropped, because the note doesn't say "remind me". A suggestion can't ring
until it is pinned, so dropping it there protected nothing.

**The battery:** the 165 labelled notes of the wide battery (`trials46`, `older119`; the 18
probes have no labels in the repository) and 36 new ones (`extra.jsonl`): appointments only
mentioned, in English and Italian, with the suggested reminder labelled, and notes that should
give nothing (past events, other people's appointments, opening hours, the statements and the
musing of LjL's 19 and 20 December logs). TIDY with counts, then ACTIONS as the app runs it.
61 notes were counted 0 and 0; 38 were counted more items than ACTIONS found ("look again").
The ordinary request (every other note) is unchanged, so those answers don't move.

**Counted nothing (61 notes):**

| Request | Appointment reminders (of 14) | Times right (of 12) | Extra items | Notes that should give nothing but did | Exact |
|---|---|---|---|---|---|
| main (reminders dropped) | 0 | 0 | 28 | 9 | 38 |
| main, reminders kept | 9 | 7 | 37 | 17 | 39 |
| S1: appointments and clear to-dos, at most 2 | 12 | 6 | 17 | 14 | 44 |
| S2: appointments only | 13 | 9 | 13 | 12 | 48 |
| S3: S2 plus "not someone else's, not opening hours" | 12 | 6 | 13 | 11 | 48 |
| S4: S2 plus implied to-dos, with a recipe example (LjL; adopted) | 12 | 7 | 27 | 15 | 44 |

- S2 clears the statements made into to-dos (J9): "I am about to try CI358", "I want to see
  the light theme", the note text "thinner and smaller", and the timings musing that gave 7
  to-dos (10 s on the phone) all answer NONE. Shopping lists that only inform (ragù
  ingredients, what's in the car) no longer become to-dos either; "Paolo says we need glasses,
  napkins and ice" still gives one.
- What it still gets wrong: other people's appointments (Marco's interview, "my sister has to
  see the doctor on Tuesday"), opening hours ("the shop opens at nine on Sundays"), "the
  museum closes early on Friday at noon", and "the train was twenty minutes late" as a reminder
  in 20 minutes. S3 named exactly these and fixed none of them. They stay unpinned suggestions.
- Times: a single reminder takes its time from InTime, so the model's time matters little. In
  LjL's log ACTIONS read "at 15" as `"clock": "3"` after TIDY wrote "3 PM"; S2 wrote 15.
- About 0.25 s more per 0-and-0 note on the desktop (2.3 → 2.55 s) for the longer request; the
  answers are shorter where it says NONE instead of a list.

**Looking again (38 notes):**

| Request | Exact | To-dos (of 27) | Reminders (of 39) | Times (of 38) | Extra items |
|---|---|---|---|---|---|
| main, first answer | 29 | 19 | 35 | 25 | 3 |
| E0: "N items are expected" (before) | 25 | 26 | 31 | 21 | 20 |
| E1: reminders and to-dos counted apart | 30 | 27 | 35 | 25 | 14 |
| E2: E1 plus implied to-dos, with a recipe example (LjL; adopted) | 32 | 27 | 35 | 27 | 13 |

S4 (LjL's idea: "You can also suggest to-dos the voice note implies, when they seem relevant to
it: for example, a recipe can give its ingredients to buy, such as 'TODO: Buy guanciale',
'TODO: Buy pecorino'. Ideas, opinions and things already done are not to-dos.") makes the ragù
and carbonara notes into shopping lists, which is what it is for, and most of its extra items
are those. It also brings back one statement ("make the note text thinner") and adds "see Anna
tomorrow at 15" from "yesterday at 15 I saw Anna", and an evening reminder for the carbonara.
LjL chose S4 (2026-12-20): the shopping lists are wanted, and the mistakes stay unpinned
suggestions.

E1 finds what E0 found and loses fewer reminders: "don't let me forget to move the car before
nine tomorrow" becomes a reminder, the two bin reminders both come back, and "finish the notes,
and the slides too" stays one reminder instead of two to-dos and two reminders. Both still keep
"Mi servono" as the verb of each split item, and both make the steps of "how to bleed the
radiators" into to-dos, because TIDY counted them as 3: the count was wrong, not the prompt.
E2 adds the implied to-dos sentence to E1: a little better (32 exact), "I need to take the
pills, remind me at 18" no longer gives a to-do beside the reminder, and a shopping list asked
for at a time becomes one reminder per item.

**One to-do with a time (LjL's ci486 log, 20 December).** "I need to buy shoes tomorrow" and
"Domani devo andare a comprare delle scarpe" were counted as one to-do, so the to-do was made at
once; ACTIONS' answer only rewords it, and on the Italian note it answered a to-do and a
reminder. Tried on 20 new notes (`timed.jsonl`: 10 meant as reminders, 10 to-dos with a deadline
or a past time) with and without the line "This voice note mentions a time to come. If the
speaker means to do this at that time, answer it as a REMIND with that time; if the time is only
a deadline or a detail, keep it a TODO." (`out5.jsonl`), and on the battery's 20 one-to-do notes:

| Request | Reminders answered (of 10 meant) | To-dos given a reminder too (of 8 with a time to come) |
|---|---|---|
| without the line | 2 | 3 |
| with the line (adopted) | 5 | 2 |

With the line the dentist in both languages, "Lunedì mattina devo chiamare la banca" and
"Venerdì alle sei devo passare a prendere Luca" give a reminder; "I need to buy shoes
tomorrow", "call the bank on Monday morning", "this weekend" still don't. The to-dos it adds a
reminder to: "Mi serve il latte per domani", "Anna's birthday is on Saturday", and "the
conference starts Friday at 9, I need to print the programme". On the 20 battery notes without
a time it adds no reminder (the app sends the line only when InTime finds a time to come).

**Deadlines are reminders too (LjL, 21 December).** "Devo davvero andare dal medico tra una
settimana al massimo" stayed a to-do because the line said to keep deadlines as to-dos; LjL:
a deadline is very much what a reminder is about. New line (T3, adopted): "This voice note
mentions a time to come. Answer what the speaker has to do by then as a REMIND with that time,
also when the time is a deadline ("for tomorrow", "by Friday", "within a week"). Keep it a TODO
only when the time isn't when it is due, such as something that already happened." T4 dropped
the deadline examples ("…has to do then, or by then…"). On the 20 notes of `timed.jsonl` with a
time to come plus the doctor note in both languages (all now meant as reminders; the two with a
past time don't get the line, since InTime finds no time to come), and the 10 of `multi.json`
(`mk_t3.py`, `out7.jsonl`):

| Request | Single notes with a reminder (of 20) | Several items: right number of reminders, deadlines counted (of 10) |
|---|---|---|
| without the line | 5 | 4 |
| T1 (before) | 7 | 5 |
| T3 (adopted) | 15 | 8 |
| T4 | 15 | 7 |

T3 still misses "I need to buy shoes tomorrow", "this weekend" (both languages) and "finish
the report by Friday" (alone; with printer paper beside it, it gives one). It often answers the
to-do and the reminder both ("TODO: Get milk", "REMIND: tomorrow | Get milk"): a single to-do
becomes the reminder; with several, the to-do a reminder repeats is dropped. "Tonight I need to
water the plants and take out the bins" lost its reminder (T1 had one). A reminder ahead of a
deadline (a day before "within a week") is left for later: it would need ACTIONS to mark
deadlines.

**A day of the month alone (LjL's ci542 log, 21 December).** "On the first day of the month I
need to go to the doctor…" gave two to-dos with the days in their text; looking again gave
{"day": "today"}, and InTime reads no day of the month. The time format already takes "15/12"
or "15" (the next 15th). Adding to it "or a day of the month alone as its number ("on the 1st",
"the first day of the month", "il primo del mese" are 1)" (`jobs8.jsonl`, `out8.jsonl`,
`dom.py`): of 8 day-of-month notes it fixed 2 ("first of the month" → 1) and still left the
doctor/dentist note as to-dos; on the 199 battery notes exact went 162 → 151, with 89 answers
changed. Rejected. Better places: InTime reading "the first of the month", "il primo del mese",
and the app reading "first of the month" or "1st" when Gemma writes them.
On the same battery, always dropping a to-do that a reminder of the same answer repeats
(`twins.py`) changes one answer and no exact score; 16 of the 61 suggestion answers have a
reminder nobody asked for, about 6 of them plainly wrong (`spur.py`).

**LjL's ci499 test (GPU, 21 December).** Replaying the log's TIDY and ACTIONS requests on the
desktop CPU (`ci499/`): 2 of 11 TIDY and 3 of 11 ACTIONS answers came out the same (both TIDY
ones and one ACTIONS from the two requests the phone still ran on its CPU); the rest
differ in wording and sometimes in substance (TIDY counted 2 reminders for "Dopo domani alle 14
devo andare dal dentista…" on the CPU, 2 to-dos on the phone). The English items on Italian notes
are not the GPU's: those notes went as "in English" (a language-detection miss, PR #76), and on
the CPU they came back in English too.

- **Several to-dos with times** ("Alle 14 devo andare dal dentista e alle 15 dal parrucchiere",
  counted 0 reminders and 2 to-dos): the time line went only with one to-do. Sent for several
  too, on 10 new notes (`multi.json`): 7 right against 5 without it (both appointments of that
  note become reminders, "tomorrow at nine… at eleven" too); a wording for several items
  ("something at a time they gave") gave the same answers. Those reminders wait to be checked.
- **"Dent is tomorrow at five"**: TIDY wrote "Dentist", ACTIONS kept "Dent". A rule saying that
  speech recognition splits or mishears words (`actions_asr.txt`) fixed that one of 10 misheard
  notes (`asr.json`) and none of the others ("plum her", "but her", "denti sta"), and on the 201
  notes it changed 100 answers and lost 11 exact (165 → 154). Not adopted.
- **"Have a dentist tomorrow at 5"** got `REMIND: {"day": "tomorrow", "clock": "5", …}` with no
  text, which was dropped; it is now kept with the note's title.

### CPU against GPU on LjL's phone (2026-12-21, ci542, compare mode)

LjL's Timings log with the comparison debug mode (design.md, "Comparing the processors"); the
app ran on the CPU and 16 notes were sent again on the GPU in one batch (31 requests).

- **Speed: the CPU is faster here.** LOAD: CPU 1.2–1.4 s, GPU 6.2 s (both with their cache).
  With the instructions already read, median TIDY CPU 4.5 s against GPU 7.8 s, ACTIONS CPU
  1.2 s against GPU 4.2 s. A GPU ACTIONS answering only NONE still took 4.2 s, against 0.85 s
  on the CPU: about 3.3 s per request on the GPU that isn't the answer. Reading the
  instructions isn't it (the first request of each kind, which read them, took no longer than
  the rest), so the likely cost is copying the read session for each request on the GPU
  (`Session.clone`); to check with first-word times on COMPARE entries. The GPU entries time
  the whole request, so they match the CPU's.
- **Same answers:** ACTIONS 15 of 16, TIDY 2 of 15. Most TIDY differences are wording (titles,
  tags, "- " bullets). Where the meaning differs, the GPU was worse: 0 reminders counted
  where the CPU counted 2 ("on the first day of the month… on the second day…"), 1 to-do
  where the CPU counted 2 (doctor, then dentist), "devon" (a misheard "devo") read as Devon,
  German tags translated to English.
- **Both** read "on the first day of the month" as `{"day": "today"}` when asked again for the
  missing reminder (18:17:40); not a processor difference.

### Models made for times (ChatGPT's survey for LjL; checked 2026-12-12)

- **hindsight-ai/hs-date-1** (MIT on Hugging Face): 4.8 M parameters, 16 languages, dates only.
  "Yesterday at 3pm" gives yesterday, without the time.
- **Jay-Lab/ChronoNano1.0-10M** (Apache-2.0 on Hugging Face):
  - 10.7 M parameters, a byte-level encoder–decoder, English and Polish;
  - input up to 256 bytes, a time phrase rather than a note;
  - it outputs 40 fixed slots plus pointers to the numbers in the text, and a resolver does the
    arithmetic: the same split as our fields and `When`;
  - its data generators are in the repository.
- **SemplificaAI/t5-temporal-normalizer** (ByT5-small, ~300 M; int8 ONNX ~300 MB; six
  languages including Italian):
  - no licence tag on Hugging Face (checked via its API), so the weights' licence is unclear;
  - per ChatGPT's reading of its data generator: no "in N minutes/hours", no spoken clock
    idioms;
  - it also carries a pickled `training_args.bin`, which isn't needed and shouldn't be loaded.
- **A Gemma 2B LoRA for TIMEX3 normalisation**: Gemma 2 is under Gemma terms, and those terms
  also cover models trained on its outputs, so it's out.
- **LiteRT-LM can apply LoRA weights**: 0.20.1's Python API has `LoraConfig(lora_path=…)` per
  conversation and `lora_rank` in the engine settings. So a fine-tune of Gemma 4 E2B (Apache-2.0)
  could ship as a small extra file. Still to check: the Kotlin API, and how an adapter is
  converted.

## 7. Asking the notes, and search for sentences

*2026-12-11, `tools/ask_test.py`, the notes and queries of `tools/embedding_test.py`, Gemma 4
E2B and EmbeddingGemma 2 on LiteRT-LM 0.20.1, x86 CPU.*

- **Answers**: the 5 notes found and the question; 10 questions in English and Italian, the right
  note among the 5 or not. All answered right from the notes (1.2-2.4 s each), in the
  question's language, except one English question answered half in Italian (the note was
  Italian). "What's my sister's address?" → NOT FOUND. Asking to cite notes "in square brackets:
  [2] or [1, 3]" made every answer cite that way; an example in the prompt mentioning "note of 9
  December" had made it write "(note of 1)" half the time. Asking it to resolve relative days
  ("next Tuesday") against the note's day didn't work and was dropped: the answer shows the
  note's day instead.
- **Search for sentences**: with word search alone, the query's own words (some of them, rarer
  ones weighted more) find the right note first for 8 of 36 queries; adding Gemma's keywords
  (6-10 words, Italian and English, synonyms) finds 17 (in the first 3: 9 → 21). With the search
  model, meaning alone gets 34 of 36 and the keywords add nothing (34). Notes with only some of
  the words put **before** the meaning results pushed the right note down (31 of 36); after them,
  no harm (34). So the app shows: every word, then meaning, then some of the words; and uses
  Gemma's keywords only to pick the notes to answer from when there's no search model.

### Questions about which notes are about something

*2026-12-19, LjL's log of that day; `tools/ask_topic_test.py` (PR #65): 30 notes like LjL's
(most of them App coding, some made up), 24 topic questions and the 10 above, Gemma 4 E2B and
EmbeddingGemma 2 on LiteRT-LM 0.20.1, x86 CPU, greedy. Output in
`docs/results/ask/topic-2026-12-19.txt`.*

- **What went wrong.** "Which notes are about Android applications?" and "…talk about computer
  coding?" got NOT FOUND although the five notes sent were app notes: none says "Android" or
  "coding", and the model never saw their category. "What's the next coding project I need to
  do?" got short Italian test reminders: the search sent them.
- **The search was half the fault.** The question as asked ("which notes are about X") is
  closest in meaning to notes *about notes*, which most of LjL's are, since the app is a notes
  app; short notes such as "Ricordami di fare la cosa A" sit close to any question. The search
  model never saw the category either (the word index did, but "coding" is in more than half of
  LjL's notes, so `searchSome` drops it as a common word). Right notes among the five sent, of
  24: 15.6 as before; 17.9 with the category in the note's vector; 18.0 with the question's
  frame left out (question words, `STOPWORDS`, "are", "about", "my"…); **21.9 with both**.
  EmbeddingGemma's task prefixes did worse than leaving out the frame (17.4–18.3). On the 36
  queries of `embedding_test.py` (with categories made up for them) nothing changed for the right
  note first (34), and one fell out of the first three (35 → 34: "macchina" alone, for an English
  note about a tyre).
- **The prompt was the other half.** With the earlier prompt, on the log's very notes, both app
  questions stay NOT FOUND; adding only the category doesn't fix it (19 of 37, more numbers in the
  sentence). Saying that a question about which notes are about something asks for the notes on
  that subject even in other words fixes them. Answers right, of 37: **29 → 33**; the 10 old
  questions stay 10 of 10.
- **Numbers inside the sentence** (LjL's earlier log: "found in notes 1, 2, 3…" read badly once
  the numbers are taken out): the earlier prompt wrote them inside 13 times of 37 ("The notes
  about cooking are [3] and [4]." → "The notes about cooking are and."). Asking for a few words on
  what the notes are about, "without listing them", and the numbers "only at the very end" leaves
  1. The parser now also takes "[1], [2] and [3]" out with its "and". Wordings that said only
  "don't mention note numbers in the sentence" left 5–6.
- **The earlier battery** (`tools/ask_test.py`, its notes without categories), before and after
  (`docs/results/ask/ask_test-before-2026-12-20.txt`, `ask_test-2026-12-20.txt`): the 10 answers
  stay right (sister's address still NOT FOUND); the app's search order stays first 34/36, in the
  first 3 34/36; the order with Gemma's keywords after meaning, which the app doesn't use with a
  search model, 34 → 33. TIDY and ACTIONS prompts are untouched, so the 183-note battery doesn't
  apply.
- **10 notes instead of 5** (LjL, 20 December; `topic-5-notes-2026-12-20.txt`,
  `topic-10-notes-2026-12-20.txt`): right notes sent, scored against up to 10, 21.9 of 24 → 22.5;
  answers right 33 of 37 either way; the prompt about 1.5 times as long (1144 → 1683 characters
  on these short notes; up to 10 × 800 characters on long ones), 2.4 → 2.6 s each on the x86 CPU.
  With 10, Gemma sometimes cites all of them for a broad question, or only two; with 5 it
  misses right notes it was never sent. Adopted to try on the phone, where the longer prompt
  costs more (roughly 1 s per 150 tokens of prefill).
- **Rounds instead of 10 at once** (LjL, 20 December: 10 was slower on the phone;
  `topic-rounds-2026-12-20.txt`): 5 notes, then 10, then 20 only while the answer cites every
  note it was given. On the 25 topic questions that took 27 rounds: 2 questions went on to a
  second one. Answers right 34 of 39 (35 counting "There are no notes about gardening. [NOT
  FOUND]", which the app now reads as not found).
- **Answers that end on "are:"** read aloud as "The notes about your dentist are", with the notes
  only on screen (LjL). Seven wordings of the topic instruction on the 39 questions
  (`docs/results/ask/prompts/`, c0 the one before): "begin with 'Here are the notes about…'" (c2)
  answered every question that way, even "when is the dentist?", and in English; "makes sense
  read aloud" (c1, c3) gave more Italian questions English answers; **"in a sentence that is
  complete without the note numbers" (c5)** left no answer ending on "are:" and none with
  numbers inside (c0: 2 and 1), right answers 34 against 35. Adopted. When one still ends on a
  colon, the app reads the titles of its notes after it.
- **Left over:** one Italian question ("Quali note parlano dell'app?") answered in Spanish, with
  either prompt. A topic question can have more right notes than the five sent; the answer then
  names only those.

### Questions about a time range

*2026-12-24, `tools/ask_range_test.py`: 16 invented notes with their reminders, 28 questions
naming a time (English and Italian; the first and second are LjL's of 20 December), then 19 written after
the wording was settled (also German, French, Spanish). Gemma 4 E2B on LiteRT-LM 0.20.1, x86
CPU, greedy. Output in `docs/results/ask/range-before-2026-12-24.txt` and
`range-2026-12-24.txt`.*

- **Before**: the five notes the search finds, each with its day, no reminders. Right 5 of 28,
  and 8 of 19. The search can't find notes by their day, and Gemma gets the dates wrong.
- **LjL's design**: InTime reads the range (`InTime.range`, new), the app lists the reminders due
  and the notes written in it under two headings with the dates, and Gemma decides which list was
  asked about. Right **25 of 28 and 17 of 19**, at 5.4–6.3 s each against 4.0–4.4.
- **What moved it**, one run each on the 28, so differences of one or two mean little: the two
  lists and three other notes found, 20; without the other notes, which Gemma cited although they were
  outside the range, 24; reminders first, under "Appointments and reminders due", with each
  note's own reminders after its text ("the dentist is on Thursday" is about the 24th) and "in
  the past" on the earlier of two readings, 26. An instruction that spelled the choice out at more length did
  worse (21). 26 became 25 when a NOT FOUND began to be followed by the ordinary question (below).
- **Two readings**: "on Monday" can be the last or the next. InTime returns both, and both are
  given.
- **Past or still to come** (LjL's idea, that Gemma may tell the past from the future): the
  request already began with the current date and time, and with "in the past" on the last Friday
  "do I have any appointments on Friday?" was still answered with it. On 23 questions about a day that can be the
  last or the next (11 of those above and 12 new, `range-two-readings-2026-12-24.txt`): "in the
  past" on one, 17 right; "already past" and **"still to come"** on the two, 18; "in the past" and "in the
  future", 17. One question is no difference, but with the second the wrong answer says "You had an
  appointment on Friday…, but it is already past". Adopted. Left over: Gemma offers the past day when there is
  nothing on the next, in either language.
- **Not found in the range**: the ordinary question follows, since the time may be about
  something else ("what did I say about the trip next week?"). It costs a second request, and once
  gave a wrong yes ("did I write about cooking last month?", answered with a note of December).
- **Ordinary questions** get the same request as before. Of the 71 questions and searches of the
  other batteries InTime reads a time in two: "What do I have to do tomorrow morning?" and "fare
  passeggiate all'alba" (a search, not a question).
- **Left over**: "do I have any appointments on Friday?" was answered with last Friday's; the
  dentist mentioned in last week's notes sometimes counts as an appointment had last week; a long list can lose an
  item; some Italian and French questions are answered in English.

**Phone log, 24 December** (LjL): every time in the questions was read as the right dates, in
English and Italian. With the instructions already read, the first words came after 1.6–3.4 s
when up to 10 reminders were given and nothing else, and after 5.5–11.6 s with 10 reminders and
8–10 notes. Weak answers:

- "Which reminders do I have for the day after tomorrow?": nothing was due that day, so the
  ordinary question followed and the answer was about other days.
- "Cosa dovevo fare settimana scorsa?": 10 of 39 reminders, all from the week's last day, and an
  answer in English from the notes, not the reminders.
- "What do I have to do between last week and next week?": 2 items named of the many given.

**A date read a month off** (LjL's phone, 24 December): "Which notes do I have for 3 November?" gave
3 November 2027 and 3 *December* 2026. The question was read as Italian ("I" is an article,
"November" is close to "novembre"), and InTime missed that a month was said, so the date came
back every month. Fixed in InTime, with dates that say their year. The app had also left InTime to guess the language;
it now tells it the identifier's answer (section 2), as for notes. With the fix, the two ways
read all of 214 test questions the same; with English and Italian used equally, the identifier was
unsure of 2, which InTime still guesses.

**Nothing in the range** (`tools/ask_range_test.py`, "empty" and "empty-held-out": half the
questions ask what there is at a time with nothing in it, half name the time for something else,
"what could I cook this weekend?"). On the 13 tried questions, the ordinary request alone got 7
right; a line saying that the range is empty, before the notes, 9, and 10 with what to do about
it; just before the question, 8 to 12 with three wordings. The best got 11 of the 13 held out (9
without). Left over: "Which reminders do I have for the day after tomorrow?" in the test still
gives tonight's reminder. Output in `docs/results/ask/empty-before-2026-12-24.txt` and
`empty-2026-12-24.txt`.

**Nothing in one of the two dates** (LjL: "why is it told about both?"): Gemma was given the last
and the next date also when one had nothing ("already past: none"). On the 11 questions where that
one is now left out (5 from the sets above, 6 new, 3 of them asking of one date in the
other's tense), the answers were right or wrong on the same questions, 7 of 11, either
way, so it's left out of the request too.

**Too many in the range** (`tools/ask_crowded_test.py`, 39 reminders last week, four questions;
`crowded-2026-12-24.txt`): given the 10 reminders nearest to now, one answer was from the
reminders, all of one day; given 10 from across the week, three were, from all seven days. "What
did I have to do last week?" is answered from the notes either way. Not adopted (LjL): for what's
to come, the closest reminders are the safe choice, and the card says that there are more.

## 8. Being the phone's assistant

*2026-12-14, AOSP source (`PermissionController` `roles.xml` and `AssistantRoleBehavior`,
SystemUI `AssistManager`), Android's `RoleManager` reference, and T. Künneth's "On building a
digital assistant for the rest of us, part 3" (dev.to).*

- The assistant is the role `android.app.role.ASSISTANT` (Android 10+). An app qualifies with a
  `VoiceInteractionService` (with `supportsAssist`, a session service and a recognition service
  in its metadata), **or** with an activity handling `android.intent.action.ASSIST` in the
  `DEFAULT` category (`AssistantRoleBehavior` queries both).
- The role is `requestable="false"` in `roles.xml`: `RoleManager.createRequestRoleIntent`
  shows nothing for it. The app sends the user to `Settings.ACTION_VOICE_INPUT_SETTINGS` (the
  page holding "Digital assistant app") and checks `isRoleHeld` afterwards.
- When the holder is an activity, SystemUI simply starts it with `FLAG_ACTIVITY_NEW_TASK`
  (`AssistManager.startAssistActivity`). On the lock screen it shows over it only if it says
  `showWhenLocked`; otherwise the phone asks to be unlocked first.
- F-Droid text-to-speech engines: SherpaTTS (Next-gen Kaldi, voices downloaded after install),
  RHVoice, eSpeak NG (many languages, robotic). Which have Italian voices: to check on a phone.
  Source: F-Droid's "Hearing your device speak" (TWIF, 2025-02-06).


## 9. Understanding the screen ("remind me about what's on the screen")

*2026-12-14, feasibility only. Sources: the `.litertlm` file's header (first 64 KB of
`gemma-4-E2B-it.litertlm` at the revision `Model.WRITER` pins, read by range request); the
`litertlm-android` 0.20.1 AAR's classes (`javap`); the model card of
litert-community/gemma-4-E2B-it-litert-lm; Google's Gemma "Vision understanding" page; AOSP
`frameworks/base` main (`AssistManager`, `SearchManager.getAssistIntent`,
`ActivityTaskManagerService`, `VoiceInteractionSessionConnection`, `AssistDataRequester`);
LiteRT-LM issues #2056, #2094, #4211; ggml-org/gemma-4-E2B-it-GGUF; llama.cpp
`docs/multimodal.md`.*

**The model can see.** Gemma 4 E2B takes images, and the file the app already downloads holds
the vision encoder: its sections are the text model (818 MB), the per-layer embedder (1.28 GB,
memory-mapped), the embedder (104 MB), the MTP drafter (44 MB), **a vision encoder (224 MB) and
adapter (4.7 MB)**, and an audio encoder (94 MB) and adapter. The model card says the vision and
audio parts are loaded only when used, so text-only use costs nothing extra. No second download.

**LiteRT-LM on Android takes images.** 0.20.1 has `EngineConfig(visionBackend = …, maxNumImages
= …)` and `Content.ImageBytes(bytes)` / `Content.ImageFile(path)` in a `Conversation` message
(`InputData.Image` for `Session`). `NoteModel` builds `EngineConfig` without `visionBackend`
today, so the engine would need loading with it (a second engine config, or always set it).
Known trouble: with `visionBackend = CPU`, Gemma 4 E4B crashed on the second image turn in 0.10.x
(#2056); a maintainer could not reproduce it on 0.19.1. A screen question is one image in a
fresh conversation, which worked even then.

**Cost (estimate, to measure).** Gemma 4 sizes an image by a token budget of 70, 140, 280, 560
or 1120 tokens (9 patches of 16×16 px per token): 280 tokens is about 540×1190 px for a phone
screen, 1120 about full resolution. Small text likely needs 560 or more. No published phone
figure for the encoder alone was found (#4211 says it is "a large part of the response time" on
a weak GPU; #2094 measured 243 tokens/s for image+text prefill of E4B on a Snapdragon 8 Elite
GPU). Our guess for a OnePlus 8T on CPU: the encoder some seconds, plus the image tokens at
the ~100–250 tokens/s prefill we see, so roughly **5–15 s before the answer starts**, and about
0.25 GB more memory while the encoder is loaded. Has to be measured on a phone before promising
anything.

**Getting the screen: the assistant must become a `VoiceInteractionService`.**
- Today the app is the assistant through an `ACTION_ASSIST` activity (§8). SystemUI starts it
  with `SearchManager.getAssistIntent(structureEnabled)`, which adds only
  `ASSIST_CONTEXT_BASIC` extras: the foreground package and uid, and the bundle the app fills in
  `onProvideAssistData` (rarely anything). **No screenshot and no screen text.**
- Both come only to a `VoiceInteractionSession`: `onHandleAssist(AssistState)` with the
  foreground activity's `AssistStructure` (its view tree with texts) and `AssistContent` (e.g.
  the web page's URL), and `onHandleScreenshot(Bitmap)`, when the session is shown with
  `SHOW_WITH_ASSIST` / `SHOW_WITH_SCREENSHOT`. The system gates them by the two switches under
  Settings › Digital assistant app, "Use text from screen" (`ASSIST_STRUCTURE_ENABLED`) and "Use
  screenshot" (`ASSIST_SCREENSHOT_ENABLED`), both on by default, and by
  `isAssistDataAllowed()` (no data over the lock screen or when a device policy forbids screen
  capture). Secure windows (`FLAG_SECURE`, e.g. banking apps) give no usable screenshot. No
  runtime permission is needed: holding the assistant role is the permission.
- To be a `VoiceInteractionService` assistant the app declares the service (with
  `BIND_VOICE_INTERACTION`), a `VoiceInteractionSessionService`, and in its metadata
  `supportsAssist="true"` and a `recognitionService` (a `RecognitionService` of its own:
  `AssistantRoleBehavior` requires one). The session's UI is a system window, not an activity;
  it can start our existing assistant activity with `startAssistantActivity()` and hand it the
  text and the bitmap. This replaces the `ACTION_ASSIST` activity as the way in, so it is a
  rework of PR #28's entry point, not of the listening screen.
- Alternatives, worse: `MediaProjection` (asks consent every time, shows a cast icon), or an
  `AccessibilityService` with `takeScreenshot` (Android 11+; broad access that F-Droid flags and
  users rightly distrust).

**Is the screen text enough without vision?** Often, and it is far cheaper: the
`AssistStructure` text goes through the text path we already have (no encoder, no extra memory)
and reads small print exactly, where a downscaled screenshot may not. It covers ordinary
View-based apps and web pages (Chrome and WebView fill it with the page's text). It gives little
or nothing for images, maps, video, games, canvas-drawn apps, and some Compose or Flutter
screens (whether these fill the structure: to check on a phone). Plan: use the text first, and
the screenshot when the text is thin or the question is about what something looks like. The
text can be long; it needs trimming to what is visible (the structure has each view's position
and visibility) to fit `MAX_TOKENS`.

**F-Droid.** No new dependency: images go through the same `litertlm-android` AAR, and the
screen comes from platform APIs. No Play services.

**llama.cpp (mtmd) for comparison.** llama.cpp lists Gemma 4 E2B among its multimodal models
(`docs/multimodal.md`), and ggml-org publishes `mmproj-gemma-4-E2B-it-Q8_0.gguf` (557 MB, vision
and audio projector) beside the Q4_0 model (2.84 GB): a separate, larger download than the
LiteRT file's built-in encoder. On Android it would be built from source with the NDK, image
input through `libmtmd` on CPU (its GPU backends help little on older Adreno, see §2). It could
save the image's tokens with the rest of the context state, but nothing suggests it would be
faster than LiteRT-LM here. Nothing in this feature needs llama.cpp; the design above (screen
text first, screenshot as an image part of the request) works with either engine.

## 10. Generated tags and categories (2026-12-17)

The app stores Gemma's tags on the note, includes them in backups, and displays them as plain
hashtag text. The category editor and note-list filters use the category field. SQLite indexes
the tags alongside the title, body, transcript, and category. The word search can match a word
that appears only in a tag, including for partial matches and the word-based fallback in Ask.
The query splits into word prefixes, so typing `#plumbing` has the same effect as typing
`plumbing`. [NoteStore indexing](../app/src/main/java/io/github/ljlies/innerspeech/data/NoteStore.kt#L331),
[note detail](../app/src/main/java/io/github/ljlies/innerspeech/ui/NoteScreen.kt#L148),
[category filtering](../app/src/main/java/io/github/ljlies/innerspeech/ui/NotesScreen.kt#L121),
[backup](../app/src/main/java/io/github/ljlies/innerspeech/data/Backup.kt#L125).

EmbeddingGemma 2 receives the display title and text, with transcript fallbacks. An indexed
tag can still change which notes Ask sees because exact word matches rank above semantic matches.
Ask takes up to five notes and supplies their titles and bodies to the writer.
[Embedding input](../app/src/main/java/io/github/ljlies/innerspeech/data/Note.kt#L71),
[search order](../app/src/main/java/io/github/ljlies/innerspeech/data/Search.kt#L46),
[Ask retrieval](../app/src/main/java/io/github/ljlies/innerspeech/ai/Asker.kt#L82),
[Ask prompt](../app/src/main/java/io/github/ljlies/innerspeech/ai/AskPrompt.kt#L35).

### Cloud comparison

Gemma 4 E2B took the app's counted tidy prompt and three alternatives on 27 notes chosen from
the lists and time batteries. The alternatives asked for a topic instead of classifying a note
by its reminder or to-do wording. They differed in whether Gemma could return one category,
up to two categories, or one category and up to two specific tags. The experiment replayed
eight of the notes with only Personal Planning and Technical Discussion in the category list,
and tried the one- and two-category versions on eight more two-subject notes from G8.
Each inference started from the same prompt and category inventory for its variant. The replay
used LiteRT-LM 0.20.1 on CPU, the app's greedy sampling, its default writing style, and short
transcripts. The baseline system prompt was checked against the compiled app's prompt.
[Lists notes](results/lists/new68/cases.py), [time battery](results/time/battery/battery.py),
[G8 notes](results/g8/README.md).

With 16 existing categories, each note was checked against one or more expected categories
chosen before inference. A match means at least one of those categories could filter to the
note. The two-category variant was scored using its first two labels.

| Prompt | Expected category present (27 notes) | Personal Planning (21 action notes) |
|---|---:|---:|
| Current | 12 | 10 |
| One topic, without tags | 22 | 2 |
| Up to two topics, without tags | 22 | 9 |
| One topic with specific tags | 20 | 3 |

The specific-tag prompt returned 49 parsed tags across 27 notes. Only “hotel” and “tomatoes”
occurred on multiple notes after folding case and accents. Four outputs gave more than two
tags. Free-form tags can be good search terms even when they rarely form reusable filters.

The sparse list changed the result. Every variant assigned Personal Planning to all seven
action notes in the eight-note subset. The one-category topic prompt found an expected
category on 1/8 notes with the sparse list and 6/8 on those same notes with 16 categories.
A topic-first prompt needs usable starter topics when the library is new or has few categories.

The counted action route from the two numbers alone matched the battery label on 25/27
baseline notes, 26/27 with one topic, and 25/27 with either two topics or specific tags.
The app also consults InTime and can run a second action request. This check covers the
numbers Gemma emitted, and the transcripts used here were short enough to fit in one chunk.

In the SQLite FTS4 replay, the 27 baseline notes were indexed twice, with only the tags column
emptied for the second pass. All 15 spoken-word queries still found their intended note. Tags
added three hits among 15 topic or synonym queries. They supplied “plumbing” for a leaking tap,
“baking” for taking bread out of the oven, and “manutenzione” for taking the car to the tyre shop
when the query was “manutenzione auto”.

A second replay used the app's pinned EmbeddingGemma 2 model, title and body input, similarity
cutoffs, and exact/semantic/partial ordering. The same 30 queries and 10 longer questions found
the intended note first in 35/40 cases with tags and 34/40 without. Both put the intended note
in the first five 39/40 times. The only ranking change was “baking”, which moved the intended
note from second to first. This checks initial retrieval on a small batch. Ask's keyword
expansion and generated answers were outside the replay.

Allowing two categories let Gemma use at least one of the expected category filters on 7/8 of
the deliberately two-subject G8 notes, up from 2/8 with one category. It supplied both expected
categories on 3/8. It also suggested a second category for 23/24 single-subject notes in the
main set and included Personal Planning on 9/21 action notes, compared with 2/21 for the
single-category topic prompt.

A separate 14-note probe supplied six existing tags and allowed Gemma to pick up to two.
It picked the intended tag on 9/10 eligible notes, including “Plumbing” for boiler reminders
in German, French, and Spanish. On four notes without a candidate tag, it correctly left two
blank, incorrectly assigned “Tax returns” to a rent reminder, and emitted “Travel” outside the
allowed tag list. A filter backed by existing tags needs validation against the stored choices
and a way for the user to correct a match.

### Follow-up on automatic category count, starter topics, and projects (2026-12-17)

The original two-category prompt said “Use a second category only when there are two distinct
substantial subjects. One subject needs one category.” The follow-up replayed the same 35
battery notes and same 16-category inventory with two prompts that leave the count to Gemma
without a numeric limit. One simply asks for enough categories to cover the distinct subjects.
The other says one is usual, requires a separate substantial part that someone browsing
the extra category would want to find, and illustrates one, two, and three subjects. Both
produce their category list within the counted tidy response. The replay uses the same
Gemma 4 E2B and greedy LiteRT-LM settings as the first comparison.

A separate cold-start test kept Personal Planning and Technical Discussion as the existing
categories and offered 14 localized starter topics on a separate line in the prompt.
Across 11 short notes in English, Italian, German, French, and Spanish, the one-category
prompt selected an expected topic on 8/11 with starter topics versus 1/11 with only the
existing categories. Personal Planning went from 10/11 to 0/11. For example, Italian
groceries became “Spesa”, and boiler reminders got “Haushalt” in German and “Hogar” in
Spanish. The French boiler reminder instead got “Administratif”. The test supplied the
fixture language, which isolates the category suggestion from production language detection.
The app already attempts to infer the transcript language and then falls back to the
configured speech language. Short or mixed-language notes can lack a reliable signal.
[Language detection](../app/src/main/java/io/github/ljlies/innerspeech/data/Language.kt#L14),
[tidying call](../app/src/main/java/io/github/ljlies/innerspeech/work/ProcessingService.kt#L197).

| Category instruction | Extra labels on 24 single-subject notes | Both expected subjects on 10 two-subject notes | Personal Planning on 29 action notes |
|---|---:|---:|---:|
| One topic | 0 | 0 | 7 |
| One or two, second only if distinct | 23 | 3 | 11 |
| Let Gemma choose the count | 15 | 3 | 15 |
| Let Gemma choose, with a stricter browsing rule | 7 | 2 | 5 |

The count-free prompt produced three labels on four of the 35 battery notes. The stricter
prompt produced three on three notes. On a separate challenge of three three-topic notes
from G8 and an invented four-topic note, both prompts could emit three or four labels.
Neither recovered the full set of expected topics on any of the four challenge notes.
The stricter prompt improved restraint, but its secondary labels still covered both
expected topics in only two of ten cases. The counted action routes matched the battery
labels on 34/35 with one topic, 33/35 with up to two, and 31/35 for each uncapped prompt.
[Lists cases](results/lists/new68/cases.py), [G8 cases](results/g8/README.md).

The project probe gave Gemma four project names, descriptions and IDs under Coding
projects. On 14 invented transcripts, it got the expected parent on 11 and the expected
parent and exact project output on six. It returned the expected IDs on 5/8 eligible notes
and correctly left the field empty on 2/6 ineligible notes. It sometimes emitted a name
instead of an ID and guessed InnerMonologue (this app's name then) for generic or unrelated
app work. A separate project field with a known catalog would make the hierarchy easy to present and validate
syntactically. Automatic assignment still needs a reliable rule for ambiguous mentions.

The implementation replay held the original keyword-tag field in the proposed one-topic
prompt. With the fuller list, it found an expected category on 21/27 notes compared with
12/27 for the current app prompt. Personal Planning went from 10/21 to 2/21 for action
notes. Both prompts matched the counted action route on 25/27 notes. With localized
starters and a sparse list, the implemented prompt matched 8/11 categories and used
Personal Planning on 0/10 action notes. All 38 generated answers included tags. The
requests were checked against the compiled app's prompt builder.
[Counted prompt fixture](../app/src/test/resources/topic-tested-prompt.txt).

### Standalone action wording (#35, closed 2026-12-20)

Codex's #35 tried to make each to-do understandable on its own ("Do something about it" →
"Do something about my AI addiction"), by a selection of prompts for notes whose items share
context. Its own results, kept in [results/standalone](results/standalone/README.md) and
[results/context-actions](results/context-actions/README.md):

- On its 24 development and 12 holdout notes, complete usable actions went from 6/24 and 2/12
  to 15/24 and 6/12; action grouping on the 68-note battery from 55 to 58.
- The screenshot's "it" stayed unresolved with the chosen prompt; the two of 16 prompts that
  resolved it (C, J) lost other cases.
- More examples moved errors around rather than removing them ("Hang the frames and prints"
  became "Hang them").

On the wide 183-note battery ("Codex's PRs on the wide battery" above) it was +12/−10 against
main, within the noise of any rewording, so the code was not merged. The idea stays open: a
pronoun that only makes sense with the rest of the note is still a real failure, to retry with
a prompt judged on the wide battery.
