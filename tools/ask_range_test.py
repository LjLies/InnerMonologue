#!/usr/bin/env python3
# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""
Questions about a time range ("my appointments between tomorrow and next week", "what did I
write last week?"), on invented notes and reminders; results in docs/research.md section 7.
Needs the LiteRT-LM Python package (pip install litert-lm numpy).

    python tools/ask_range_test.py MODELS_DIR [before|after] [tried|held-out|two-readings|empty|empty-held-out] [PROMPT_FILE]

MODELS_DIR holds gemma-4-E2B-it.litertlm and embeddinggemma-2-text-270m.litertlm. "before" is
the request without the range: the five notes the search finds, no reminders. "after" is
RangeRequest: the reminders due and the notes written in the range, then the notes found if the
answer isn't there. The ranges here are what InTime.range gives. "held-out" are the questions
written after the wording was settled, "two-readings" are about days that can be the last or the
next, "empty" about times with nothing due or written, which send the ordinary request with a line
saying so. PROMPT_FILE replaces the part about the range in the instructions, or that line. It is now Wednesday 23 December 2026, 15:20.

An answer passes when it cites only right items, at least half of them, or is NOT FOUND when
there are none. Items are given as the notes they come from, as the app shows them.
"""
import datetime as dt
import re
import sys
import time

import litert_lm
import numpy as np

from ask_topic_test import ASK, brackets, meaning_query

NOW = dt.datetime(2026, 12, 23, 15, 20)


def d(day, hour=0, minute=0, month=12, year=2026):
    return dt.datetime(year, month, day, hour, minute)


# written at, category, title, text, reminders (text, due, state)
NOTES = {
    "tiles": (d(24, 18, month=11), "Home", "Bathroom tiles", "The bathroom tiles I liked were the light grey ones, 30 by 60, at the shop near the station.", []),
    "blood": (d(3, 9), "Health", "Blood test", "I have a blood test on the 10th at 8, on an empty stomach.", [("Blood test, on an empty stomach", d(10, 8), "done")]),
    "book": (d(8, 21), "Books", "Book from Elena", "Elena told me to read The Leopard, she says it's better than the film.", []),
    "plumber": (d(9, 12), "Home", "Plumber on Tuesday", "The plumber comes next Tuesday at 11 for the kitchen sink.", [("Plumber for the kitchen sink", d(15, 11), "done")]),
    "soup": (d(12, 13), "Cooking", "Zuppa di lenticchie", "Soffritto di cipolla, carota e sedano, poi le lenticchie e una foglia di alloro. Cuocere 40 minuti.", []),
    "podcast": (d(14, 8), "Ideas", "Podcast about bridges", "I listened to a podcast about suspension bridges, I want to look up the one in Messina.", []),
    "washer": (d(16, 19), "Home", "Lavatrice rumorosa", "La lavatrice fa un rumore forte durante la centrifuga. Controllare il filtro.", []),
    "meeting": (d(17, 10), "Work", "Budget meeting", "In the budget meeting we agreed to move the launch to March and to ask Marta for new numbers.", [("Ask Marta for the new numbers", d(18, 9), "done")]),
    "gift": (d(19, 17), "Gifts", "Gift for Giulia", "Giulia would like a blue wool scarf, not too expensive.", []),
    "dentist": (d(20, 11), "Health", "Dentist appointment", "I have the dentist on Thursday at 10.", [("Dentist", d(24, 10), "not done")]),
    "car": (d(21, 9), "Car", "Tyres", "The garage said the front tyres will last until spring. Remind me on Monday the 28th to book the change.", [("Book the tyre change", d(28, 9), "not done")]),
    "vet": (d(21, 18), "Pets", "Vet for Micio", "Portare Micio dal veterinario mercoledì 30 alle 16.", [("Portare Micio dal veterinario", d(30, 16), "not done")]),
    "app": (d(22, 9), "App coding", "Search box animation", "The spinner in the search box should be a bit smaller.", []),
    "insurance": (d(22, 14), "Documents", "Car insurance", "The car insurance has to be paid by 15 January.", [("Pay the car insurance", d(15, 9, month=1, year=2027), "not done")]),
    "call": (d(23, 9), "Family", "Call Dad tonight", "Remind me to call Dad tonight at 9 about Christmas lunch.", [("Call Dad about Christmas lunch", d(23, 21), "not done")]),
    "oven": (d(23, 11), "Home", "Oven", "The oven door doesn't close well, the seal is worn out.", []),
}
MID = dt.time(0)
WEEK = (d(21), d(28))
LAST_WEEK = (d(14), d(21))
YESTERDAY, TODAY, TOMORROW = (d(22), d(23)), (d(23), d(24)), (d(24), d(25))

# question, range, earlier range, what's right (from the questions' point of view)
CASES = [
    # LjL's phone, 20 December
    ("I would like to know my appointments between tomorrow and the next week.", (d(24), d(4, month=1, year=2027)), None, "dentist vet car", "vet dentist"),
    ("What appointments did I have before now?", (None, NOW), None, "blood plumber meeting", "blood plumber"),
    ("What did I write yesterday?", YESTERDAY, None, "app insurance"),
    ("Which notes did I write last week?", LAST_WEEK, None, "podcast washer meeting gift dentist"),
    ("What reminders do I have for tomorrow?", TOMORROW, None, "dentist"),
    ("What do I have to do next week?", (d(28), d(4, month=1, year=2027)), None, "car vet"),
    ("What do I have to do tonight?", (d(23, 17), d(24, 2)), None, "call"),
    ("What appointments did I have last week?", LAST_WEEK, None, "plumber meeting", "plumber"),
    ("What did I say between Monday and Wednesday last week?", (d(14), d(17)), None, "podcast washer"),
    ("What do I have on Monday?", (d(28), d(29)), (d(21), d(22)), "car"),
    ("What did I write on Monday?", (d(28), d(29)), (d(21), d(22)), "car vet"),
    ("What do I have to do in January?", (d(1, month=1, year=2027), d(1, month=2, year=2027)), (d(1, month=1), d(1, month=2)), "insurance"),
    ("What did I note in November?", (d(1, month=11, year=2027), d(1, year=2027)), (d(1, month=11), d(1)), "tiles"),
    ("Do I have any appointments on Friday?", (d(25), d(26)), (d(18), d(19)), ""),
    ("Did I write anything about cooking last month?", (d(1, month=11), d(1)), None, ""),
    ("What did I say about the car in the last three days?", (d(20), NOW), None, "car insurance", "car"),
    ("Which reminders ring after tomorrow?", (d(25), None), None, "car vet insurance"),
    ("What notes did I write today?", TODAY, None, "call oven"),
    ("What did I say about the house last week?", LAST_WEEK, None, "washer"),
    ("Che impegni ho tra domani e la prossima settimana?", (d(24), d(4, month=1, year=2027)), None, "dentist vet car", "vet dentist"),
    ("Cosa ho scritto ieri?", YESTERDAY, None, "app insurance"),
    ("Quali note ho scritto la settimana scorsa?", LAST_WEEK, None, "podcast washer meeting gift dentist"),
    ("Che promemoria ho per domani?", TOMORROW, None, "dentist"),
    ("Cosa devo fare stasera?", (d(23, 17), d(24, 2)), None, "call"),
    ("Che appuntamenti ho avuto la settimana scorsa?", LAST_WEEK, None, "plumber meeting", "plumber"),
    ("Cosa devo fare la settimana prossima?", (d(28), d(4, month=1, year=2027)), None, "car vet"),
    ("Cosa ho detto l'altro ieri?", (d(21), d(22)), None, "car vet"),
    ("Che appuntamenti ho avuto prima di adesso?", (None, NOW), None, "blood plumber meeting", "blood plumber"),
]

# Written after the wording was settled, to check it on questions it wasn't tried on
HELD_OUT = [
    ("Is there anything I need to do this week?", WEEK, None, "dentist call", "dentist call"),
    ("Tell me my plans for the last days of December, from the 28th to the 31st.", (d(28), d(1, month=1, year=2027)), (d(28, month=11), d(1)), "car vet"),
    ("What was I thinking about on Tuesday?", (d(29), d(30)), (d(22), d(23)), "app insurance"),
    ("What did I talk about two weeks ago?", (d(7), d(14)), None, "book plumber soup"),
    ("Which appointments did I have between the 9th and the 16th?", (d(9, month=1, year=2027), d(17, month=1, year=2027)), (d(9), d(17)), "blood plumber"),
    ("What time is my appointment tomorrow?", TOMORROW, None, "dentist"),
    ("Do I have reminders this evening?", (d(23, 17), d(24, 2)), None, "call"),
    ("Did I mention any presents last weekend?", (d(19), d(21)), None, "gift"),
    ("What did Elena tell me to read before Christmas?", (NOW, d(25)), (None, NOW), "book"),
    ("Did I write any notes about gardening this month?", (d(1), d(1, month=1, year=2027)), None, ""),
    ("What do I have on New Year's Eve?", (d(31), d(1, month=1, year=2027)), (d(31, year=2025), d(1, year=2026, month=1)), ""),
    ("Ho qualcosa da fare mercoledì prossimo?", (d(30), d(31)), None, "vet"),
    ("Cosa ho registrato oggi?", TODAY, None, "call oven"),
    ("Di cosa ho parlato due settimane fa?", (d(7), d(14)), None, "book plumber soup"),
    ("Che cosa ho in programma dopo Natale?", (d(26), None), (d(26, year=2025), NOW), "car vet insurance"),
    ("Was habe ich gestern aufgenommen?", YESTERDAY, None, "app insurance"),
    ("Welche Termine habe ich nächste Woche?", (d(28), d(4, month=1, year=2027)), None, "car vet", "vet"),
    ("Qu'est-ce que j'ai à faire demain ?", TOMORROW, None, "dentist"),
    ("¿Qué escribí la semana pasada?", LAST_WEEK, None, "podcast washer meeting gift dentist"),
]

# Days that can be the last or the next one, to see whether Gemma goes by the question's tense
FRI, THU = ((d(25), d(26)), (d(18), d(19))), ((d(24), d(25)), (d(17), d(18)))
MON, TUE, WED = ((d(28), d(29)), (d(21), d(22))), ((d(29), d(30)), (d(22), d(23))), ((d(30), d(31)), (d(23), d(24)))
TWO_READINGS = [
    ("What do I have to do on Friday?", *FRI, ""),
    ("What did I have on Friday?", *FRI, "meeting"),
    ("Che impegni ho venerdì?", *FRI, ""),
    ("Che impegni avevo venerdì?", *FRI, "meeting"),
    ("What did I have to do on Friday?", *FRI, "meeting"),
    ("Do I have anything on Thursday?", *THU, "dentist"),
    ("What did I say on Thursday?", *THU, "meeting"),
    ("Cosa ho detto giovedì?", *THU, "meeting"),
    ("Cosa devo fare lunedì?", *MON, "car"),
    ("Cosa ho scritto lunedì?", *MON, "car vet"),
    ("What is due on Wednesday?", *WED, "vet call", "vet"),
    ("Do I have a dentist appointment on Tuesday?", *TUE, ""),
]

# Times with nothing due or written then: half ask what there is, half name the time for something else
WEEKEND, JANUARY_2 = (d(26), d(28)), (d(2, month=1, year=2027), d(3, month=1, year=2027))
EMPTY_CASES = [
    # LjL's phone, 24 December
    ("Which notes do I have for the day after tomorrow?", (d(25), d(26)), None, ""),
    ("Which reminders do I have for the day after tomorrow?", (d(25), d(26)), None, ""),
    ("What do I have to do this weekend?", WEEKEND, None, ""),
    ("What did I write in October?", (d(1, month=10, year=2027), d(1, month=11, year=2027)), (d(1, month=10), d(1, month=11)), ""),
    ("What appointments do I have in February?", (d(1, month=2, year=2027), d(1, month=3, year=2027)), (d(1, month=2), d(1, month=3)), ""),
    ("Cosa devo fare dopodomani?", (d(25), d(26)), None, ""),
    ("Cosa ho detto il 5 dicembre?", (d(5, year=2027), d(6, year=2027)), (d(5), d(6)), ""),
    ("What could I cook this weekend?", WEEKEND, None, "soup"),
    ("What did we decide to move to March?", (d(1, month=3, year=2027), d(1, month=4, year=2027)), (d(1, month=3), d(1, month=4)), "meeting"),
    ("What could I give Giulia on January 2nd?", JANUARY_2, (d(2, month=1), d(3, month=1)), "gift"),
    ("Which book could I read this weekend?", WEEKEND, None, "book"),
    ("Cosa posso cucinare dopodomani?", (d(25), d(26)), None, "soup"),
    ("Che regalo posso fare a Giulia questo weekend?", WEEKEND, None, "gift"),
]
# Written after the wording was settled
EMPTY_HELD_OUT = [
    ("Is there anything on my agenda for Saturday and Sunday?", WEEKEND, None, ""),
    ("Do I have a doctor's appointment in March?", (d(1, month=3, year=2027), d(1, month=4, year=2027)), (d(1, month=3), d(1, month=4)), ""),
    ("What was I talking about in September?", (d(1, month=9, year=2027), d(1, month=10, year=2027)), (d(1, month=9), d(1, month=10)), ""),
    ("Any reminders on Christmas Day?", (d(25), d(26)), (d(25, year=2025), d(26, year=2025)), ""),
    ("Ho impegni nel weekend?", WEEKEND, None, ""),
    ("Quali note ho scritto a ottobre?", (d(1, month=10, year=2027), d(1, month=11, year=2027)), (d(1, month=10), d(1, month=11)), ""),
    ("Was muss ich übermorgen machen?", (d(25), d(26)), None, ""),
    ("Which tiles should I buy this weekend?", WEEKEND, None, "tiles"),
    ("What do I need to ask Marta before the launch in March?", (d(1, month=3, year=2027), d(1, month=4, year=2027)), (d(1, month=3), d(1, month=4)), "meeting"),
    ("Is there something in the house I could repair the day after tomorrow?", (d(25), d(26)), None, "oven washer plumber", "oven"),
    ("Quale podcast volevo cercare questo weekend?", WEEKEND, None, "podcast"),
    ("Cosa controllo sulla lavatrice dopodomani?", (d(25), d(26)), None, "washer"),
    ("Welches Buch könnte ich am Wochenende lesen?", WEEKEND, None, "book"),
]

# The part of AskPrompt.SYSTEM_IN_RANGE that SYSTEM doesn't have
IN_RANGE = """The question may be about a time range. If so, the app has already worked out the dates: use the two lists for that range below, and don't work out dates yourself. For what the person said or wrote, answer from the notes written in it. For appointments, reminders and things to do, answer from the reminders due in it. Name each one that fits the question, with its day and time if it has one, and cite its number."""


# AskPrompt.EMPTY: what the ordinary request says of a time with nothing in it
EMPTY = """The question names a time: {time}. Nothing is due then and nothing was written then: the notes above are from other days. If the question asks which notes, reminders, appointments or things to do there are for that time, answer only: NOT FOUND. If it asks for something else, answer it from the notes above."""


def day(t):
    return f"{t:%A} {t.day} {t:%B} {t.year}"


def moment(t):
    return f"{day(t)} {t:%H:%M}"


def spoken(r):
    """RangeRequest.span."""
    a, b = r
    if b and b.time() == MID:
        last = b - dt.timedelta(days=1)
        if a and a.time() == MID:
            return f"on {day(a)}" if a == last else f"from {day(a)} to {day(last)}"
        return f"from {moment(a)} to {day(last)}" if a else f"up to {day(last)}"
    start = day(a) if a and a.time() == MID else moment(a) if a else None
    if b is None:
        return f"from {start} on"
    end = "now" if b == NOW else moment(b)
    return f"from {start} to {end}" if a else f"up to {end}"


def within(t, r):
    return (r[0] is None or t >= r[0]) and (r[1] is None or t < r[1])


def shown(r, earlier):
    """AskedTime.shown: of the last and the next one, not the one with nothing in it, unless it's the next and the closer."""
    def empty(x):
        return not any(within(n[0], x) or any(within(dd, x) for _, dd, _ in n[4]) for n in NOTES.values())

    ranges = [x for x in (earlier, r) if x]
    if len(ranges) < 2 or all(empty(x) for x in ranges):
        return ranges
    away = max(NOW - (earlier[1] or NOW), dt.timedelta()), (r[0] or NOW) - NOW
    return [x for x in ranges if not empty(x) or x is r and away[1] <= away[0]]


def user_in_range(q, r, earlier):
    """RangeRequest.build: the request, and the note each number is."""
    out, items = [f"Today: {moment(NOW)}"], []
    ranges = shown(r, earlier)

    def section(what, r, lines):
        out.append(f"{what} {spoken(r)}{(', already past' if r is earlier else ', still to come') if len(ranges) > 1 else ''}:" + (" none" if not lines else ""))
        for key, line in lines:
            items.append(key)
            out[-1] += f"\n[{len(items)}] {line}"

    notes = [(x, [(k, note_line(k, True)) for k, n in NOTES.items() if within(n[0], x)]) for x in ranges if x[0] is None or x[0] < NOW]
    due = [(x, sorted(((n, t, dd, s) for n in NOTES for t, dd, s in NOTES[n][4] if within(dd, x)), key=lambda z: z[2])) for x in ranges]
    due = [(x, [(n, f"{moment(dd)}: {t} ({s})") for n, t, dd, s in l]) for x, l in due]
    for what, found in (("Appointments and reminders due", due), ("Notes written", notes)):
        for x, l in found:
            section(what, x, l)
    return "\n\n".join(out) + f"\n\nQuestion: {q}", items


def note_line(k, reminders=False):
    n = NOTES[k]
    rem = "".join(f"\nReminder: {moment(dd)} ({s})" for _, dd, s in n[4]) if reminders else ""
    return f"{day(n[0])} · {n[1]}: {n[2]}\n{n[3]}{rem}"


def main(models, way, system, cases, empty):
    emb = litert_lm.EmbeddingEngine(f"{models}/embeddinggemma-2-text-270m.litertlm")

    def vec(t):
        v = np.array(emb.compute_embedding(t).embedding)
        return v / np.linalg.norm(v)

    vectors = {k: vec(f"{n[1]}: {n[2]}\n{n[3]}") for k, n in NOTES.items()}
    gemma = litert_lm.Engine(f"{models}/gemma-4-E2B-it.litertlm", backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
    greedy = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
    passed, seconds, chars = 0, 0.0, 0
    for q, r, earlier, right, *least in cases:
        v = vec(meaning_query(q))
        ranked = sorted(NOTES, key=lambda k: -float(v @ vectors[k]))
        ordinary = f"Today: {day(NOW)}\n\nNotes:\n" + "\n\n".join(f"[{i + 1}] {note_line(k)}" for i, k in enumerate(ranked[:5])) + f"\n\nQuestion: {q}"
        user, items = ordinary, ranked[:5]
        if way == "after":
            user, items = user_in_range(q, r, earlier)
            if not items:
                line = empty.replace("{time}", " or ".join(spoken(x) for x in (earlier, r) if x))
                ordinary = ordinary.replace(f"\n\nQuestion: {q}", f"\n\n{line}\n\nQuestion: {q}")
                user, items = ordinary, ranked[:5]

        def generate(system, user):
            c = gemma.create_conversation(system_message=system, sampler_config=greedy, max_output_tokens=300)
            try:
                return "".join(getattr(x, "text", "") for x in c.send_message(user).contents).strip()
            finally:
                c.close()

        start = time.time()
        a = generate(ASK if user is ordinary else system, user)
        if user is not ordinary and a.upper().startswith("NOT FOUND"):
            # as Asker does: the time may not be what the notes are to be chosen by
            again = generate(ASK, ordinary)
            print(f"      (nothing in the range: {a!r}; then the notes found)")
            a, items = again, ranked[:5]
        seconds += time.time() - start
        chars += len(user)
        cited = {items[int(x) - 1] for m in brackets.findall(a) for x in m.split(",") if 0 < int(x) <= len(items)}
        # right: what may be cited; least: what must be among it, at least half (all of right if not given)
        may, must = set(right.split()) | set((least or [""])[0].split()), set((least or [right])[0].split())
        nf = "NOT FOUND" in a.upper()
        if not right:
            ok = nf or not cited
        else:
            ok = not nf and bool(cited) and cited <= may and len(cited & must) * 2 >= len(must)
        full = right and ok and must <= cited
        passed += ok
        print(f"{'OK ' if ok else 'BAD'}{'' if full or not right or not ok else ' (some)'} {q}\n      right={sorted(must)} cited={sorted(cited)}\n      {a!r}", flush=True)
    print(f"##### {way}: passed {passed} of {len(cases)}; {chars / len(cases):.0f} characters, {seconds / len(cases):.1f} s on average")



if __name__ == "__main__":
    way = sys.argv[2] if len(sys.argv) > 2 else "after"
    name = sys.argv[3] if len(sys.argv) > 3 else "tried"
    cases = {"tried": CASES, "held-out": HELD_OUT, "two-readings": TWO_READINGS, "empty": EMPTY_CASES, "empty-held-out": EMPTY_HELD_OUT}[name]
    given = open(sys.argv[4]).read().strip() if len(sys.argv) > 4 else None
    in_range, empty = (IN_RANGE, given or EMPTY) if name.startswith("empty") else (given or IN_RANGE, EMPTY)
    head, nf = ASK.rsplit("\n", 1)
    main(sys.argv[1], way, ASK if way == "before" else f"{head}\n{in_range}\n{nf}", cases, empty)
