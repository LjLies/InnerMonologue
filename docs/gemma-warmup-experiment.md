# Deferred experiment for warming Gemma during recording

Goal: reduce the wait from stopping a note to its first visible tidy text or
action card while preserving recording and speech recognition quality.

The writing model already stays resident for ten minutes after use and the
assistant can request a background load. Ordinary note processing currently
loads Gemma when needed after speech recognition. LOAD opens the writing
model. PRIME reads and caches the shared instructions for a specific system
message. Loading early and priming early are separate experiments.

1. Establish a cold and warm baseline on phones with different RAM capacities,
   using both local speech recognition and platform or external recognizers.
   Repeat with CPU and GPU Gemma where supported, and with short and long
   recordings. Measure the recognizer in isolation first.
2. Test early LOAD alone. Wait until audio capture and speech recognition are
   stable. Skip warming if the writing model is unavailable, an instance is
   already loaded or loading, Android reports low memory, or the measured
   headroom for the recognizer and Gemma is insufficient. Use Android's
   available-memory and memory-pressure signals alongside measured peak
   memory under both workloads. The model file size alone cannot predict
   native, GPU or separate-process allocations.
3. Give speech recognition priority. Use a background worker for warm-up and
   measure contention, since a lower-priority initiating thread cannot
   guarantee the priority of native workers or GPU work. Cancel pending warm-up
   on recording cancellation or memory pressure where possible. If a native
   load cannot be interrupted, release its idle result once it returns. Use
   the existing shared model lock so a note cannot start a second copy.
4. Only after LOAD shows a useful gain, test PRIME for one likely system
   message. Try TIDY first, using the current writing instructions. The
   count-enabled TIDY prompt and the plain prompt have different cache keys,
   and the eventual route can depend on the final transcript. Measure wasted
   prefill or eviction before considering priming both TIDY and ACTIONS.
5. Compare time from stop to first tidy text, first action card, and completed
   processing. Also record LOAD and PRIME durations, speech startup and
   partial-result latency, audio gaps or dropped frames, transcription
   accuracy, memory pressure or model eviction, and thermal or battery
   impact for repeated recordings. A faster card is useful only if recording
   and transcription remain reliable.

Defer implementation until the phone measurements can guide the eligibility
rules and the fallback under pressure.
