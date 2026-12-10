// Open Transcribe contract (org.opentranscribe.api), version 5, as published in Scrib's CONTRACT.md.
// Fields and methods may only be appended, never reordered: see that document.
package org.opentranscribe.api;

parcelable StreamRequest {
    @nullable String languageHint;
    int sampleRate;
    int channels;
    int maxSegmentDurationMs;
}
