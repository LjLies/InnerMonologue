// Open Transcribe contract (org.opentranscribe.api), version 5, as published in Scrib's CONTRACT.md.
// Fields and methods may only be appended, never reordered: see that document.
package org.opentranscribe.api;

interface ITranscriptionStream {
    void write(in byte[] pcm, int length);
    oneway void endOfStream();
    oneway void cancel();
}
