// Open Transcribe contract (org.opentranscribe.api), version 5, as published in Scrib's CONTRACT.md.
// Fields and methods may only be appended, never reordered: see that document.
package org.opentranscribe.api;

parcelable TranscriptionRequest {
    @nullable String fileName;
    @nullable String mimeType;
    @nullable String languageHint;
    long startMs;
    long endMs;
}
