# Licences and sources

## Code

Inner Speech is free software: you can redistribute it and/or modify it under the terms of the
GNU General Public License as published by the Free Software Foundation, either version 3 of the
License, or (at your option) any later version. See [LICENSE](LICENSE).

The Gradle wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/`) is part of Gradle, under the
Apache License 2.0.

The Open Transcribe interface (`app/src/main/aidl/org/opentranscribe/api/`) is the contract
published by [Scrib](https://github.com/23rd/Scrib) in its `CONTRACT.md`, under the GNU General
Public License 3.0 or later; Inner Speech uses it to talk to the transcription apps that
implement it.

The app's libraries (AndroidX, Jetpack Compose, Material components and icons, Kotlin) and Google
AI Edge LiteRT-LM (`com.google.ai.edge.litertlm:litertlm-android`, which bundles its own
third-party notices) are under the Apache License 2.0 and are fetched at build time, not included
here.

The app shows these licences, with the notices of the software inside LiteRT-LM and LiteRT, in
Settings → About → Licences.

The microphone icons are drawn after Material Icons (Apache License 2.0).

## The models

The language identifier (`app/src/main/assets/language_id.bin`) holds the weights of Google's
MediaPipe language detector model (Apache License 2.0), published at
[MediaPipe's Language Detector](https://ai.google.dev/edge/mediapipe/solutions/text/language_detector)
and converted by `tools/language_model.py`; `LanguageId.kt` runs it, after MediaPipe's own
operators (Apache License 2.0).

Gemma 4 E2B and EmbeddingGemma 2 text 270M (Google DeepMind, Apache License 2.0), in the
LiteRT-LM format published by Google at
[litert-community/gemma-4-E2B-it-litert-lm](https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm)
and [litert-community/embeddinggemma-2-text-270m-litert-lm](https://huggingface.co/litert-community/embeddinggemma-2-text-270m-litert-lm),
are downloaded by the app at the user's request. They are neither in this repository nor in the app.
