#!/usr/bin/env python3
# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""
Questions about a past week with 39 reminders, of which the model is given 10: the ones nearest to
now, as RangeRequest does, or some from across the week, which was not adopted; results in docs/research.md section 7.
Prints which days' reminders each answer cites.

    python tools/ask_crowded_test.py MODELS_DIR
"""
import sys

import litert_lm

import ask_range_test as t
from ask_topic_test import brackets

THINGS = [
    "Call the plumber", "Buy milk", "Pay the gas bill", "Dentist", "Water the plants", "Collect the parcel", "Book the tyre change", "Write to Marta",
    "Change the filter", "Take out the glass", "Blood test", "Renew the library card", "Clean the oven", "Haircut", "Order the cartridge",
]
DUE = sorted((t.d(14 + i % 7, 8 + (i * 5) % 12), THINGS[(i * 7) % len(THINGS)]) for i in range(39))
WAYS = {"nearest": DUE[-10:], "across": [DUE[i * (len(DUE) - 1) // 9] for i in range(10)]}
QUESTIONS = [
    "Cosa dovevo fare settimana scorsa?", "What did I have to do last week?",
    "Which appointments did I have last week?", "Che impegni avevo la settimana scorsa?",
]

if __name__ == "__main__":
    gemma = litert_lm.Engine(f"{sys.argv[1]}/gemma-4-E2B-it.litertlm", backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
    greedy = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
    head, not_found = t.ASK.rsplit("\n", 1)
    week = t.spoken(t.LAST_WEEK)
    notes = [t.note_line(k, True) for k, n in t.NOTES.items() if t.within(n[0], t.LAST_WEEK)]
    for way, due in WAYS.items():
        lines = [f"[{i + 1}] {x}" for i, x in enumerate([f"{t.moment(at)}: {what} (done)" for at, what in due] + notes)]
        for q in QUESTIONS:
            user = (f"Today: {t.moment(t.NOW)}\n\nAppointments and reminders due {week} (10 of {len(DUE)}):\n" + "\n".join(lines[:10])
                    + f"\n\nNotes written {week}:\n" + "\n".join(lines[10:]) + f"\n\nQuestion: {q}")
            c = gemma.create_conversation(system_message=f"{head}\n{t.IN_RANGE}\n{not_found}", sampler_config=greedy, max_output_tokens=300)
            a = "".join(getattr(x, "text", "") for x in c.send_message(user).contents).strip()
            c.close()
            cited = {int(x) for m in brackets.findall(a) for x in m.split(",")}
            days = sorted({due[i - 1][0].day for i in cited if i <= 10})
            print(f"{way}: {q}\n      days of the reminders cited={days} notes cited={len([i for i in cited if i > 10])}\n      {a!r}", flush=True)
