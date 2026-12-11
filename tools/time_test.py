#!/usr/bin/env python3
# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""
Can a model work out when a reminder rings by itself, in any language? Gives it a time
expression as said, and when it was said, and asks for the date and time (YYYY-MM-DD HH:MM);
scored against answers worked out by hand (docs/research.md section 6).

    python tools/time_test.py MODEL.litertlm [--calendar | --tool]

--calendar adds the dates of the coming days, with their weekdays, so the model needn't count.
--tool instead makes the model call remind_at(day, time, minutes_from_now), which this script
turns into a date as the app would: the model only says what was meant, the counting is code.
"""
import datetime as dt
import re
import sys
import time

import litert_lm

NOW = "Thursday 2026-12-10 15:20"
CALENDAR = ("Calendar: Wed 2026-12-09 (yesterday), Thu 2026-12-10 (today), Fri 2026-12-11 (tomorrow), "
            "Sat 2026-12-12, Sun 2026-12-13, Mon 2026-12-14, Tue 2026-12-15, Wed 2026-12-16, Thu 2026-12-17, "
            "Fri 2026-12-18, Sat 2026-12-19, Sun 2026-12-20")
# (expression as said, the moment meant). Conventions as in the prompt: no time of day is 09:00,
# morning 09:00, afternoon 15:00, evening 19:00; "next <weekday>" is the first one after today.
CASES = [
    ("tomorrow at eleven o'clock", "2026-12-11 11:00"), ("venerdì alle cinque", "2026-12-11 17:00"),
    ("in twenty minutes", "2026-12-10 15:40"), ("on Wednesday evening", "2026-12-16 19:00"),
    ("il 15 dicembre", "2026-12-15 09:00"), ("dopodomani mattina", "2026-12-12 09:00"),
    ("lunedì prossimo alle nove", "2026-12-14 09:00"), ("at 7 tonight", "2026-12-10 19:00"),
    ("domani alle 8 e mezza", "2026-12-11 08:30"), ("in 10 minutes", "2026-12-10 15:30"),
    ("ten minutes from now", "2026-12-10 15:30"), ("fra un quarto d'ora", "2026-12-10 15:35"),
    ("in a couple of hours", "2026-12-10 17:20"), ("tra tre quarti d'ora", "2026-12-10 16:05"),
    ("an hour before midnight", "2026-12-10 23:00"), ("tra due giorni", "2026-12-12 09:00"),
    ("this time next week", "2026-12-17 15:20"), ("stasera verso le nove e un quarto", "2026-12-10 21:15"),
    ("at half past four", "2026-12-10 16:30"), ("same time tomorrow", "2026-12-11 15:20"),
    ("domani alla stessa ora", "2026-12-11 15:20"), ("next Saturday at noon", "2026-12-12 12:00"),
    ("tra un'ora e mezza", "2026-12-10 16:50"), ("the day after tomorrow in the afternoon", "2026-12-12 15:00"),
    ("sabato prossimo alle dieci di mattina", "2026-12-12 10:00"),
    # German, French, Spanish
    ("morgen um halb neun", "2026-12-11 08:30"), ("in einer Viertelstunde", "2026-12-10 15:35"),
    ("übermorgen früh", "2026-12-12 09:00"), ("nächsten Montag um zehn", "2026-12-14 10:00"),
    ("heute Abend um sieben", "2026-12-10 19:00"),
    ("demain à midi", "2026-12-11 12:00"), ("dans trois quarts d'heure", "2026-12-10 16:05"),
    ("après-demain matin", "2026-12-12 09:00"), ("vendredi à 17h", "2026-12-11 17:00"),
    ("dans deux heures", "2026-12-10 17:20"),
    ("mañana a las nueve y cuarto", "2026-12-11 09:15"), ("dentro de media hora", "2026-12-10 15:50"),
    ("pasado mañana por la tarde", "2026-12-12 15:00"), ("el sábado a las diez", "2026-12-12 10:00"),
    ("esta noche a las once", "2026-12-10 23:00"),
]
SYSTEM = ("You work out the date and time an expression of time means, said in any language. "
          "Answer with YYYY-MM-DD HH:MM only. When no time of day is said, use 09:00; morning is 09:00, "
          "afternoon 15:00, evening 19:00.")

TOOL_SYSTEM = ("A voice note, in any language, asks for a reminder. Call remind_at with when the reminder "
               "should ring, as the speaker said it.")

WEEKDAYS = ["monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday"]
PARTS = {"morning": "09:00", "afternoon": "15:00", "evening": "19:00", "night": "21:00", "noon": "12:00", "midnight": "00:00"}
calls = []


def remind_at(day: str = "today", time: str = "", minutes_from_now: int = 0) -> str:
    """Sets when a reminder rings.

    Args:
        day: today, tomorrow, after tomorrow, a weekday such as friday, next friday, in 3 days, next week, or a date as DD/MM.
        time: the time of day as HH:MM in 24 hours, or "same" for the same time as now, or morning, afternoon, evening, or empty.
        minutes_from_now: for "in 20 minutes" or "in 2 hours" (120): the minutes from now; otherwise 0.
    """
    calls.append({"day": day, "time": time, "minutes_from_now": minutes_from_now})
    return "ok"


def resolve(call, now=dt.datetime(2026, 12, 10, 15, 20)):
    """The moment a remind_at call means: what the app's code would work out."""
    minutes = int(call.get("minutes_from_now") or 0)
    if minutes:
        return (now + dt.timedelta(minutes=minutes)).strftime("%Y-%m-%d %H:%M")
    d = str(call.get("day") or "today").strip().lower()
    t = str(call.get("time") or "").strip().lower()
    date = now.date()
    m = re.match(r"(\d{1,2})/(\d{1,2})", d)
    n = re.search(r"in (\d+) days?", d)
    if d in ("today", "tonight"):
        pass
    elif d == "tomorrow":
        date += dt.timedelta(days=1)
    elif d in ("after tomorrow", "the day after tomorrow", "day after tomorrow"):
        date += dt.timedelta(days=2)
    elif d == "next week":
        date += dt.timedelta(days=7)
    elif n:
        date += dt.timedelta(days=int(n.group(1)))
    elif m:
        date = dt.date(2026, int(m.group(2)), int(m.group(1)))
    else:
        wd = next((i for i, w in enumerate(WEEKDAYS) if w in d), None)
        if wd is None:
            return f"? day {d!r}"
        date += dt.timedelta(days=(wd - date.weekday()) % 7 or 7)
    if t in ("same", "now", "same time"):
        t = now.strftime("%H:%M")
    t = PARTS.get(t, t) or "09:00"
    mm = re.match(r"(\d{1,2}):(\d{2})", t)
    if not mm:
        return f"? time {t!r}"
    return f"{date} {int(mm.group(1)):02d}:{mm.group(2)}"


def main():
    model = sys.argv[1]
    calendar = "--calendar" in sys.argv
    tool = "--tool" in sys.argv
    engine = litert_lm.Engine(model, backend=litert_lm.Backend.CPU(), max_num_tokens=2048)
    right = 0
    start_all = time.time()
    for expr, want in CASES:
        calls.clear()
        conv = engine.create_conversation(
            system_message=TOOL_SYSTEM if tool else SYSTEM,
            tools=[remind_at] if tool else None,
            sampler_config=litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0),
            max_output_tokens=40,
            extra_context={"enable_thinking": False},
        )
        user = f"Now: {NOW}\n" + (CALENDAR + "\n" if calendar else "") + f"Expression: {expr}"
        if tool:
            try:
                conv.send_message(f"Expression: {expr}", tool_choice="required")
            except Exception as e:  # a model whose chat format has no tools
                print(f"ERROR {e}")
                return
            got = resolve(calls[0]) if calls else "no call"
            got += f"  {calls[0] if calls else ''}" if got != want else ""
            ok = got == want
            right += ok
            print(f"{'ok   ' if ok else 'WRONG'} {expr!r:42} -> {got} {'' if ok else '(' + want + ')'}", flush=True)
            conv.close()
            continue
        answer = conv.send_message(user)
        text = "".join(c.get("text", "") for c in answer["content"])
        text = re.sub(r"<think>.*?</think>", "", text, flags=re.S).strip()
        m = re.search(r"\d{4}-\d{2}-\d{2} \d{1,2}:\d{2}", text)
        got = m.group(0) if m else text
        ok = got == want
        right += ok
        print(f"{'ok   ' if ok else 'WRONG'} {expr!r:42} -> {got!r:22} {'' if ok else '(' + want + ')'}", flush=True)
        conv.close()
    print(f"{right} of {len(CASES)} right, {(time.time() - start_all) / len(CASES):.1f} s each")


if __name__ == "__main__":
    main()
