// Open Transcribe contract (org.opentranscribe.api), version 5, as published in Scrib's CONTRACT.md.
// Fields and methods may only be appended, never reordered: see that document.
package org.opentranscribe.api;

enum ErrorType {
    MODEL_NOT_AVAILABLE,
    DECODE_FAILED,
    UNSUPPORTED_LANGUAGE,
    UNEXPECTED,
    CANCELLED,
}
