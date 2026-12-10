// Open Transcribe contract (org.opentranscribe.api), version 5, as published in Scrib's CONTRACT.md.
// Fields and methods may only be appended, never reordered: see that document.
package org.opentranscribe.api;

import org.opentranscribe.api.ErrorType;

parcelable TranscriptionError {
    ErrorType type;
    @nullable String language;
    @nullable String message;
}
