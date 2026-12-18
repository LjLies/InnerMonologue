# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""Prepare the older ACTIONS and list cases for a fixed recording clock."""
import json
from datetime import datetime, timedelta
from pathlib import Path
import runpy

RESULTS = Path(__file__).resolve().parents[2]


def labels(text):
    return [[part.split("/") for part in group.split("+")] for group in text.split(";") if group]


def record(key, lang, note, todos="", reminders=(), ambiguous=False):
    row = dict(id=key, lang=lang, note=note, todos=labels(todos), reminders=[
        dict(contains=labels(label)[0], at=f"2026-12-{when}" if when else None)
        for label, when in reminders
    ])
    if ambiguous:
        row["ambiguous"] = True
    return row


SINGLE = [
    ("dentist", "10T08:00"), ("bread", "09T15:40"), ("Marco+photo", "11T09:00"),
    ("tomat", "09T19:00"), ("milk+egg+bread", "09T18:00"), ("car", "10T09:00"),
    ("spazzatur/rifiut", "10T07:00"), ("forno", "09T15:50"), ("affitto", "14T09:00"),
    ("partita", "09T21:00"), ("pane+latte+uov", "12T09:00"), ("nonna", "09T16:20"),
]
TODO = [
    "bank+card", "library+book", "Anna+present/gift", "stamps", "car+service",
    "commercialista", "lampadin", "palestra", "crocchett", "trapano+Luigi",
]
MIXED = [
    ("", (("Anna", "10T09:00"), ("parcel/package", "10T12:00"))),
    ("paint;brush;masking tape", ()),
    ("cat food", (("vet", "10T10:00"),)),
    ("plumber;landlord;kids/children", ()),
    ("apples;coffee;toilet paper;dish soap", ()),
    ("", (("rent", "14T09:00"), ("insurance", "16T09:00"))),
    ("finish+report;send+report+Clara", ()),
    ("screws;drill bit;wood glue", ()),
    ("hotel;train", (("pack", "09T19:00"),)),
    ("", (("Marta", "10T15:00"), ("posta", "09T17:00"))),
    ("detersivo;carta da forno;caffè", ()),
    ("banca;meccanico", ()),
    ("terriccio", (("piant", "09T19:00"),)),
    ("pomodor;basilic;mozzarella;pane", ()),
    ("carta d'identità;dentista;bollo", ()),
    ("", (("gommista", "10T09:00"), ("ritir+macchin/auto", "11T09:00"))),
    ("viti;tassell;punta", ()),
    ("pesce;vino;limon", ()),
]
LEGACY = {
    0: ("en", "", (("dentist", "10T11:00"),)),
    2: ("it", "", (("mamma", "11T17:00"),)),
    3: ("it", "latte;pane", ()),
    4: ("it", "", ()),
    6: ("en", "", (("pizza", "09T15:40"),)),
    7: ("en", "prepar+slides", (("print+slides", "09T19:00"),)),
    9: ("it", "", ()),
    11: ("it", "", (("bolletta", "15T09:00"),)),
    12: ("it", "", (("meccanico", "11T09:00"),)),
    13: ("en", "Name of the Rose;Dune;Zadie Smith", ()),
    15: ("en", "", (("plants", "09T19:00"),)),
    16: ("it", "", (("riunione", "10T08:30"),)),
    17: ("it", "", ()),
}
TIMES = {
    "en": (0, 3, 5, 6, 8, 12, 14, 24),
    "it": (0, 3, 5, 8, 9, 12, 16, 23),
}
TIME_LABELS = {
    "en": ("plumber/boiler", "photo+Marta", "pill", "notes/slides"),
    "it": ("idraulico/caldai", "foto+Marta", "pastigli/medicine", "appunti/slide"),
}
CONTEXT = {
    "he1": ("cancel+membership;refund+membership", ()),
    "he2": ("get/collect/retrieve+stove;check+stove", ()),
    "he3": ("mark+floorboard;Vicky+floorboard", ()),
    "he4": ("", (("collect/pick up+keyboard", "11T09:00"), ("plug+keyboard", "11T13:00"))),
    "he5": ("pencil;rubber/eraser;ruler", ()),
    "he6": ("", ()),
    "hi1": ("disdic/annull/disdet+abbonament;rimbors+abbonament", ()),
    "hi2": ("riprend/ritir+fornell;controll/verific+fornell", ()),
    "hi3": ("segn+asse/paviment;Vicky+asse/paviment", ()),
    "hi4": ("", (("ritir+tastier", "11T09:00"), ("colleg+tastier", "11T13:00"))),
    "hi5": ("matita;gomma;righello", ()),
    "hi6": ("", ()),
}
G8 = {
    "multi-0": ("", (("Anna", "09T17:00"), ("medicine", "09T19:00")), True),
    "multi-1": ("stamps", (("bank", "10T09:00"), ("rent", "11T09:00")), True),
    "multi-2": ("", (("riunione", "10T07:30"), ("camicia", "09T19:00")), True),
    "multi2-0": ("", (("banca", "10T09:00"), ("dentista", "10T11:00"), ("pane", "10T19:00")), True),
    "multi2-2": ("", (("camicia", "09T19:00"), ("meccanico", "11T09:00")), False),
    "multi2-4": ("", (("forno", "09T15:50"), ("bucato", "09T16:20")), False),
    "multi2-6": ("", (("pill", "09T19:00"), ("mum/mom/mother", "10T12:00"), ("kids/children", "09T18:00")), True),
    "multi2-8": ("", (("invoice", "14T09:00"), ("payment", "16T09:00")), True),
    "multi2-11": ("", (("car+service", "11T10:00"), ("market", "12T09:00"), ("sister", "13T12:00")), True),
    "multi2-18": ("", (("gir+arrosto", "09T15:30"), ("togli+arrosto", "09T15:40"), ("Luca", "09T21:00")), False),
}


def extra_cases():
    time = runpy.run_path(RESULTS / "time/battery/battery.py")
    for lang, indices in TIMES.items():
        templates = time["NOTES"][lang]
        for i in indices:
            expression, (target,) = time["EXPR"][lang][i]
            note = templates[i % len(templates)].format(e=expression)
            at = datetime.fromisoformat(target) - timedelta(days=1)
            yield record(f"time-{lang}-{i}", lang, note[0].upper() + note[1:],
                         reminders=((TIME_LABELS[lang][i % len(templates)], at.strftime("%dT%H:%M")),))
    for line in Path(__file__).with_name("context-sources.jsonl").read_text(encoding="utf-8").splitlines():
        row = json.loads(line)
        todos, reminders = CONTEXT[row["id"]]
        yield record("context-" + row["id"], row["lang"], row["note"], todos, reminders,
                     row["id"] in {"he4", "hi4"})
    with (RESULTS / "g8/out.jsonl").open(encoding="utf-8") as source:
        for line in source:
            row = json.loads(line)
            if row["variant"] == "base" and row["id"] in G8:
                todos, reminders, ambiguous = G8[row["id"]]
                yield record("g8-" + row["id"], {"English": "en", "Italian": "it"}[row["lang"]],
                             row["note"], todos, reminders, ambiguous)


def main():
    for key, lang, note, category in runpy.run_path(RESULTS / "lists/new68/cases.py")["CASES"]:
        index = int(key[1:]) - 1
        todos, reminders = {
            "N": lambda: ("", ()),
            "R": lambda: ("", (SINGLE[index],)),
            "T": lambda: (TODO[index], ()),
            "A": lambda: MIXED[index],
        }[category]()
        row = record("lists-" + key, lang, note, todos, reminders,
                     key in {"r1", "r5", "r6", "r7", "a1", "a3", "a6", "a10"})
        print(json.dumps(row, ensure_ascii=False))
    notes = runpy.run_path(RESULTS / "actions/cases.py")["CASES"]
    for i, (lang, todos, reminders) in LEGACY.items():
        print(json.dumps(record(f"actions-{i}", lang, notes[i][0], todos, reminders,
                                i in {0, 2, 16}), ensure_ascii=False))
    for row in extra_cases():
        print(json.dumps(row, ensure_ascii=False))


if __name__ == "__main__":
    main()
