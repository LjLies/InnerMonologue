# The battery (battery.py) on Gemma 4 E2B with E, F and G's instructions; times worked out as the
# app's When does (ported here, with F's "in"/"day" and G's "relative").
import sys, re, json, datetime as dt
import litert_lm, importlib, os
battery = importlib.import_module(os.environ.get("BATTERY", "battery"))
D = "/tmp/claude-0/s/454307661184/scratchpad/"
eng = litert_lm.Engine(D + "gemma-lit/gemma-4-E2B-it.litertlm", backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
SC = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
NOW = dt.datetime(2026, 12, 10, 15, 20)
WD = ["mon", "tue", "wed", "thu", "fri", "sat", "sun"]
WDN = [["lunedi", "lunedì", "lundi", "lunes", "montag"], ["martedi", "martedì", "mardi", "martes", "dienstag"],
       ["mercoledi", "mercoledì", "mercredi", "miercoles", "miércoles", "mittwoch"], ["giovedi", "giovedì", "jeudi", "jueves", "donnerstag"],
       ["venerdi", "venerdì", "vendredi", "viernes", "freitag"], ["sabato", "samedi", "sabado", "sábado", "samstag"],
       ["domenica", "dimanche", "domingo", "sonntag"]]
PARTS = {"morning": (9, 0), "afternoon": (15, 0), "evening": (19, 0), "night": (21, 0), "noon": (12, 0), "midnight": (0, 0)}
def weekday(s):
    t = s.lower()
    for i, w in enumerate(WD):
        if w in t: return i
    for i, ns in enumerate(WDN):
        if any(t.startswith(n) or " " + n in t for n in ns): return i
    return None
def num(o, k):
    try: return float(o.get(k) or 0)
    except (TypeError, ValueError): return 0.0
def fields(o):
    f = dict(mins=num(o, "minutes_later"), hours=num(o, "hours_later"), days=int(num(o, "days_later")), weeks=int(num(o, "weeks_later")),
             weekday=str(o.get("weekday") or ""), date=str(o.get("date") or ""), clock=str(o.get("clock") or "").strip(),
             part=str(o.get("part_of_day") or "").lower(), same=str(o.get("same_time")).lower() == "true")
    if f["part"] == "tonight": f["part"] = "evening"
    rel = o.get("in") if isinstance(o.get("in"), dict) else ({k: o[k] for k in ("days", "hours", "minutes", "weeks") if k in o} if o.get("relative") is True else None)
    if rel:
        f["mins"] += num(rel, "minutes") + num(rel, "minute"); f["hours"] += num(rel, "hours") + num(rel, "hour")
        f["days"] += int(num(rel, "days") + num(rel, "day")); f["weeks"] += int(num(rel, "weeks") + num(rel, "week"))
    day = str(o.get("day") or "").strip().lower() if not isinstance(o.get("day"), (int, float)) else ""
    if day:
        m = re.search(r"(\d{1,2})/(\d{1,2})", day); m2 = re.search(r"in (\d+) days?", day)
        if m: f["date"] = m.group(0)
        elif m2: f["days"] += int(m2.group(1))
        elif day in ("today", "tonight", "this evening", "this morning"): pass
        elif "after tomorrow" in day: f["days"] += 2
        elif day == "tomorrow" or day.startswith("tomorrow "): f["days"] += 1
        elif day == "next week": f["weeks"] += 1
        elif weekday(day) is not None: f["weekday"] = WD[weekday(day)]
    return f
def at(f, now=NOW):
    later = dt.timedelta(minutes=f["mins"], hours=f["hours"])
    wd = weekday(f["weekday"]) if f["weekday"] else None
    dm = re.search(r"(\d{1,2})/(\d{1,2})", f["date"])
    if later and not f["clock"] and wd is None and not dm and not f["days"]:
        return (now + later).strftime("%Y-%m-%d %H:%M")
    day = now.date() + dt.timedelta(days=f["days"] + 7 * f["weeks"])
    if dm:
        day = dt.date(now.year, int(dm.group(2)), int(dm.group(1)))
        if day < now.date(): day = day.replace(year=day.year + 1)
    if wd is not None:
        day = now.date() + dt.timedelta(days=(wd - now.weekday()) % 7 or 7)
    if f["same"]: t = now.time().replace(second=0, microsecond=0)
    elif f["clock"]:
        mm = re.match(r"(\d{1,2})\s*-\s*(\d{1,2})$", f["clock"].strip())
        m = re.match(r"(\d{1,2})(?:[:.h](\d{2}))?", f["clock"])
        if f["clock"].lower() in PARTS: m = None; h, mi = PARTS[f["clock"].lower()]
        elif mm: h, mi = int(mm.group(1)) - 1, 60 - int(mm.group(2))
        elif not m: return "? clock"
        else: h, mi = int(m.group(1)), int(m.group(2) or 0)
        if h == -1: h = 23
        if 1 <= h <= 11 and (f["part"] in ("afternoon", "evening", "night") or (h <= 6 and f["part"] != "morning")): h += 12
        if h == 12 and f["part"] == "midnight": h = 0
        t = dt.time(h % 24, min(mi, 59))
    else:
        t = dt.time(*PARTS.get(f["part"], (9, 0)))
    a = dt.datetime.combine(day, t)
    if a <= now and day == now.date() and not later: a += dt.timedelta(days=1)
    return a.strftime("%Y-%m-%d %H:%M")
def read(text):
    s = text.find("{")
    if s < 0: return None
    d = 0
    for i in range(s, len(text)):
        if text[i] == "{": d += 1
        if text[i] == "}":
            d -= 1
            if d == 0:
                try: return json.loads(re.sub(r':\s*(\d{1,2}[:.]\d{2})\s*([,}])', r': "\1"\2', text[s:i + 1]))
                except Exception: return None
    return None
# Self-check (2026-12-13): after the answer, the same conversation is asked whether it is sure.
# If the second answer means a different time, the app would ask the user.
import time
ASK = {"sure": "Are you sure? If so, repeat the same answer exactly; otherwise give a corrected one.",
       "repeat": "Repeat your answer if you are sure of it, or else give a different one."}
def when(a):
    m = re.search(r"REMIND:\s*(.*)", a); o = read(m.group(1)) if m else None
    return (at(fields(o)) if isinstance(o, dict) and o else "none"), o
system = open("F.txt").read()
for key in sys.argv[1:]:
    tally = {"kept right": 0, "lost right": 0, "caught wrong": 0, "kept wrong": 0}; extra = 0.0; n = 0
    for mod in ("battery", "battery_wide"):
        for note, lang, want, e in importlib.import_module(mod).cases():
            c = eng.create_conversation(system_message=system, sampler_config=SC, max_output_tokens=200)
            a1 = "".join(x.get("text", "") for x in c.send_message(f"Voice note, in {lang}:\n{note}")["content"]).strip()
            t = time.time()
            a2 = "".join(x.get("text", "") for x in c.send_message(ASK[key])["content"]).strip(); c.close()
            extra += time.time() - t; n += 1
            (g1, o1), (g2, o2) = when(a1), when(a2)
            ok = g1 in want; same = g1 == g2
            k = ("kept " if same else ("lost " if ok else "caught ")) + ("right" if ok else "wrong")
            tally[k] += 1
            print(f"{k:12} {lang[:2]} {e!r:40} {g1} -> {g2}  {json.dumps(o2, ensure_ascii=False) if o2 else a2[:60]}", flush=True)
    print(key, tally, f"second turn {extra / n:.2f} s on average", flush=True)
