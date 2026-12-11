import sys, time, litert_lm
sys.path.insert(0, "c"); from cases import CASES
calls=[]
def remind_at(day: str = "today", time: str = "", minutes_from_now: int = 0) -> str:
    """Sets when a reminder rings.

    Args:
        day: today, tomorrow, after tomorrow, a weekday such as friday, next friday, in 3 days, next week, or a date as DD/MM.
        time: the time of day as HH:MM in 24 hours, or "same" for the same time as now, or empty.
        minutes_from_now: for "in 20 minutes" or "in 2 hours" (120): the minutes from now; otherwise 0.
    """
    calls.append(dict(day=day, time=time, minutes_from_now=minutes_from_now)); return "ok"
SYSTEM = "A voice note, in English or Italian, asks for a reminder. Call remind_at with when the reminder should ring, as the speaker said it."
eng = litert_lm.Engine("/tmp/claude-0/s/454307661184/scratchpad/gemma-lit/gemma-4-E2B-it.litertlm", backend=litert_lm.Backend.CPU(), max_num_tokens=4096, cache_dir="/tmp/claude-0/s/454307661184/scratchpad/gemma-cache")
mode = sys.argv[1] if len(sys.argv) > 1 else "required"
for note, _ in CASES:
    calls.clear()
    conv = eng.create_conversation(system_message=SYSTEM, tools=[remind_at], sampler_config=litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0), max_output_tokens=60)
    t=time.time()
    try: conv.send_message(note, tool_choice=mode)
    except Exception as e: calls.append(f"ERR {str(e)[:80]}")
    print(f"{str(calls[:1]):75} <- {note[:70]} ({time.time()-t:.1f}s)", flush=True)
    conv.close()
