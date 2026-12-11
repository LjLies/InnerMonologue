#!/usr/bin/env python3
# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""
Can a model work out when a reminder rings by itself, in any language? Gives it a time
expression as said, and when it was said, and asks for the date and time (YYYY-MM-DD HH:MM);
scored against answers worked out by hand (docs/research.md section 6).

    python tools/time_test.py MODEL.litertlm [--calendar]

--calendar adds the dates of the coming days, with their weekdays, so the model needn't count.
"""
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


def main():
    model = sys.argv[1]
    calendar = "--calendar" in sys.argv
    engine = litert_lm.Engine(model, backend=litert_lm.Backend.CPU(), max_num_tokens=2048)
    right = 0
    start_all = time.time()
    for expr, want in CASES:
        conv = engine.create_conversation(
            system_message=SYSTEM,
            sampler_config=litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0),
            max_output_tokens=40,
            extra_context={"enable_thinking": False},
        )
        user = f"Now: {NOW}\n" + (CALENDAR + "\n" if calendar else "") + f"Expression: {expr}"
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
