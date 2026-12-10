// Open Transcribe contract (org.opentranscribe.api), version 5, as published in Scrib's CONTRACT.md.
// Fields and methods may only be appended, never reordered: see that document.
package org.opentranscribe.api;

parcelable TranscriberCapabilities {
    int contractVersion;
    @nullable String engineId;
    @nullable String engineVersion;
    @nullable String[] supportedLanguages;
    boolean autoDetectLanguage;
    boolean cancellable;
    boolean modelReady;
    boolean streaming;
}
