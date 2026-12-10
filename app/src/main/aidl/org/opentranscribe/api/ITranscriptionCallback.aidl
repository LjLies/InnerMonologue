// Open Transcribe contract (org.opentranscribe.api), version 5, as published in Scrib's CONTRACT.md.
// Fields and methods may only be appended, never reordered: see that document.
package org.opentranscribe.api;

import org.opentranscribe.api.TranscriptionError;

oneway interface ITranscriptionCallback {
    void onTranscriptionProgress(String text);
    void onTranscriptionResult(String text);
    void onTranscriptionSegment(long startMs, long endMs, String text);
    void onTranscriptionError(in TranscriptionError error);
}
