#!/usr/bin/env python3
# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""
Can a model work out when a reminder rings by itself, in any language? Gives it a time
expression as said, and when it was said, and asks for the date and time (YYYY-MM-DD HH:MM);
scored against answers worked out by hand (docs/research.md section 6).

    python tools/time_test.py MODEL.litertlm [--calendar | --tool | --json] [--template CHAT_TEMPLATE.jinja]

--calendar adds the dates of the coming days, with their weekdays, so the model needn't count.
--tool instead makes the model call remind_at (amounts, weekday, date, clock as said...), which this script
turns into a date as the app would: the model only says what was meant, the counting is code.
--json asks for the same fields as a JSON object in the answer, described in the instructions:
for models whose .litertlm chat template has no tools (Ministral 3 shows none).
--template replaces the model's own chat template: the one in Qwen3-4B-Instruct-2507's
.litertlm leaves the message out with LiteRT-LM 0.20.1 (docs/research.md section 6).
"""
import datetime as dt
import json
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

TOOL_SYSTEM = ("A voice note, in any language, asks for a reminder. Call remind_at with the parts of "
               "when it should ring, copied as the speaker said them: the app does the counting.")

WEEKDAYS = ["monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday"]
PARTS = {"morning": "09:00", "afternoon": "15:00", "evening": "19:00", "night": "21:00", "noon": "12:00", "midnight": "00:00"}
calls = []


def remind_at(
    minutes_later: int = 0,
    hours_later: int = 0,
    days_later: int = 0,
    weeks_later: int = 0,
    weekday: str = "",
    date: str = "",
    clock: str = "",
    part_of_day: str = "",
    same_time: bool = False,
) -> str:
    """Sets when a reminder rings. Copy only what the speaker said; the app does the counting.

    Args:
        minutes_later: only for a time counted from now: "in 20 minutes" is 20, "in a quarter of an hour" 15, "in three quarters of an hour" 45, "in an hour and a half" 30 (with hours_later 1).
        hours_later: only for a time counted from now: "in 2 hours" is 2. Never for a time of day: "at seven" is clock 7.
        days_later: 1 for tomorrow, 2 for the day after tomorrow, 3 for "in 3 days". 0 when a weekday is said.
        weeks_later: 1 for "next week" or "in a week". 0 when a weekday is said.
        weekday: the day of the week said, in English, such as friday; "next monday" is monday.
        date: a date said, as DD/MM.
        clock: the time of day said, as H or H:MM: "at seven" is 7, "half past four" is 4:30, "a quarter past nine" 9:15, "alle otto e mezza" 8:30, "um halb neun" 8:30, "17h" 17.
        part_of_day: morning, afternoon, evening, night, noon or midnight, if said; "tonight" is evening.
        same_time: true for "same time" or "this time".
    """
    calls.append({k: v for k, v in dict(minutes_later=minutes_later, hours_later=hours_later, days_later=days_later,
                                        weeks_later=weeks_later, weekday=weekday, date=date, clock=clock,
                                        part_of_day=part_of_day, same_time=same_time).items() if v})
    return "ok"


def resolve(call, now=dt.datetime(2026, 12, 10, 15, 20)):
    """The moment a remind_at call means: what the app's code would work out."""
    def num(k):
        try:
            return float(call.get(k) or 0)
        except (TypeError, ValueError):
            return 0
    later = dt.timedelta(minutes=num("minutes_later"), hours=num("hours_later"))
    if later and not (call.get("clock") or call.get("weekday") or call.get("date") or num("days_later")):
        return (now + later).strftime("%Y-%m-%d %H:%M")
    date = now.date() + dt.timedelta(days=int(num("days_later") + 7 * num("weeks_later")))
    m = re.match(r"(\d{1,2})/(\d{1,2})", str(call.get("date") or ""))
    if m:
        date = dt.date(2026, int(m.group(2)), int(m.group(1)))
    wd = str(call.get("weekday") or "").lower()
    i = next((i for i, w in enumerate(WEEKDAYS) if w[:3] in wd), None) if wd else None
    if i is not None:
        date = now.date() + dt.timedelta(days=(i - now.weekday()) % 7 or 7)
    part = str(call.get("part_of_day") or "").lower()
    clock = str(call.get("clock") or "").strip()
    if str(call.get("same_time")).lower() == "true" or call.get("same_time") is True:
        t = now.time()
    elif clock:
        mm = re.match(r"(\d{1,2})(?:[:.h](\d{2}))?", clock)
        if not mm:
            return f"? clock {clock!r}"
        h, mi = int(mm.group(1)), int(mm.group(2) or 0)
        if h < 12 and (part in ("afternoon", "evening", "night") or (h <= 6 and part != "morning")):
            h += 12
        t = dt.time(h % 24, mi)
    else:
        t = dt.time.fromisoformat(PARTS.get(part, "09:00"))
    at = dt.datetime.combine(date, t)
    if at <= now and date == now.date() and not later:
        at += dt.timedelta(days=1)
    return at.strftime("%Y-%m-%d %H:%M")


def json_system():
    """The instructions for --json: remind_at's fields, as its docstring describes them."""
    doc = remind_at.__doc__.split("Args:")[1]
    fields = "\n".join("- " + line.strip() for line in doc.strip().splitlines())
    return ("A voice note, in any language, asks for a reminder. Answer with one JSON object, and nothing "
            "else, with the parts of when it should ring, copied as the speaker said them; leave out the "
            "fields that weren't said. The app does the counting. The fields:\n" + fields +
            '\nExample: "venerdì alle cinque di pomeriggio" -> {"weekday": "friday", "clock": "5", "part_of_day": "afternoon"}')


def main():
    model = sys.argv[1]
    calendar = "--calendar" in sys.argv
    tool = "--tool" in sys.argv
    as_json = "--json" in sys.argv
    template = open(sys.argv[sys.argv.index("--template") + 1]).read() if "--template" in sys.argv else None
    engine = litert_lm.Engine(model, backend=litert_lm.Backend.CPU(), max_num_tokens=2048)
    right = 0
    start_all = time.time()
    for expr, want in CASES:
        calls.clear()
        conv = engine.create_conversation(
            system_message=TOOL_SYSTEM if tool else json_system() if as_json else SYSTEM,
            tools=[remind_at] if tool else None,
            sampler_config=litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0),
            max_output_tokens=40,
            extra_context={"enable_thinking": False},
            **({"chat_template": template} if template else {}),
        )
        user = f"Now: {NOW}\n" + (CALENDAR + "\n" if calendar else "") + f"Expression: {expr}"
        if tool:
            try:
                conv.send_message(f"Expression: {expr}", tool_choice="required")
            except Exception as e:
                # The runtime couldn't read the call (Gemma writes clock:9:15 unquoted): read it here,
                # as the app would
                m = re.search(r"call:remind_at\{(.*?)\}", str(e))
                if not m:
                    print(f"ERROR {str(e)[:200]}")
                    conv.close()
                    continue
                calls.append(dict(re.findall(r"(\w+):(?:<\|\"\|>)?([^,<]*)", m.group(1))))
            got = resolve(calls[0]) if calls else "no call"
            got += f"  {calls[0] if calls else ''}" if got != want else ""
            ok = got == want
            right += ok
            print(f"{'ok   ' if ok else 'WRONG'} {expr!r:42} -> {got} {'' if ok else '(' + want + ')'}", flush=True)
            conv.close()
            continue
        if as_json:
            answer = conv.send_message(f"Expression: {expr}")
            text = "".join(c.get("text", "") for c in answer["content"])
            text = re.sub(r"<think>.*?</think>", "", text, flags=re.S).strip()
            m = re.search(r"\{.*\}", text, flags=re.S)
            try:
                call = json.loads(m.group(0)) if m else None
            except ValueError:
                call = None
            got = resolve(call) if isinstance(call, dict) else "not JSON: " + text[:60]
            got += f"  {call}" if got != want and isinstance(call, dict) else ""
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
