import sys, time, datetime as dt, litert_lm, json
sys.path.insert(0, sys.argv[1]); from cases import CASES, TODOS
SYSTEM = open(sys.argv[2]).read()
NOW = dt.datetime(2026,12,10,15,20)
calls=[]
DAYS=["monday","tuesday","wednesday","thursday","friday","saturday","sunday"]
def when_is(minutes: int = 0, hours: int = 0, days: int = 0, weeks: int = 0, weekday: str = "", clock: str = "") -> str:
    """Works out the date and time of a reminder, counting from when the voice note was said.

    Args:
        minutes: minutes to add to the time now, as in "in 10 minutes".
        hours: hours to add to the time now, as in "in 2 hours".
        days: days to add to today, as in "tomorrow" (1) or "the day after tomorrow" (2).
        weeks: weeks to add to today, as in "next week" (1).
        weekday: a day of the week in English, as in "friday", or empty.
        clock: the time of day as HH:MM in 24 hours, "now" for the same time as now, or empty.
    """
    calls.append(dict(minutes=minutes,hours=hours,days=days,weeks=weeks,weekday=weekday,clock=clock))
    t = NOW + dt.timedelta(minutes=int(minutes or 0), hours=int(hours or 0))
    d = t.date() + dt.timedelta(days=int(days or 0)+7*int(weeks or 0))
    if weekday and weekday.lower()[:3] in [x[:3] for x in DAYS]:
        wd=[x[:3] for x in DAYS].index(weekday.lower()[:3]); ahead=(wd-d.weekday())%7 or 7
        d = d + dt.timedelta(days=ahead)
    c = (clock or "").strip().lower()
    if c in ("now","same"): tm=NOW.time()
    elif c:
        try: h,m=(c.split(":")+["0"])[:2]; tm=dt.time(int(h)%24,int(m))
        except Exception: tm=dt.time(9,0)
    elif minutes or hours: tm=t.time()
    else: tm=dt.time(9,0)
    r = dt.datetime.combine(d, tm)
    return r.strftime("%A %d %B %Y, %H:%M")
model = "/tmp/claude-0/s/454307661184/scratchpad/gemma-lit/gemma-4-E2B-it.litertlm"
eng = litert_lm.Engine(model, backend=litert_lm.Backend.CPU(), max_num_tokens=4096, cache_dir="/tmp/claude-0/s/454307661184/scratchpad/gemma-cache")
todos = "\n".join(f"{n+1}. {x}" for n,x in enumerate(TODOS))
for i,(t,exp) in enumerate(CASES):
    calls.clear()
    conv = eng.create_conversation(system_message=SYSTEM, tools=[when_is], sampler_config=litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0), max_output_tokens=300)
    t0=time.time()
    try:
        r = conv.send_message(f"Open to-dos:\n{todos}\n\nVoice note, said on Thursday 10 December 2026 at 15:20:\n{t}")
        text = "".join(c.get("text","") for c in r["content"]) if isinstance(r, dict) else "".join(getattr(c,"text","") for c in r.contents)
    except Exception as e: text=f"ERROR {e}"
    print(f"--- [{i}] {t}  ({time.time()-t0:.1f}s)\n    calls: {calls}\n" + "\n".join("    "+l for l in text.strip().splitlines()), flush=True)
    conv.close()
