# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""Replay completed replies and report separately on the available references."""
import argparse
from collections import Counter, defaultdict
from datetime import datetime
import hashlib
import json
from pathlib import Path
import random
import re
import sys
import unicodedata

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from followup_score import HERE, OUTCOMES, summary, table, write_jsonl
from run import jvm, read, user
from score import alarm_is_armed, score_case

ROUTES = ("json", "phrase", "phrase-join", "phrase-label", "ids-clean", "json-spoken")
POLICIES = {
    "json": (("", {}), ("-field-merge", {"merge_fields": True})),
    **{route: (("-pieces", {"gate": "pieces"}), ("-open", {"gate": "open"}))
       for route in ("phrase", "phrase-join", "phrase-label")},
    "ids-clean": (("", {}),),
    "json-spoken": (
        ("-open", {"gate": "open", "trust_in_time": True}),
        ("-field-merge", {"gate": "open", "trust_in_time": True, "merge_fields": True}),
    ),
}
EXPLICIT = {
    "en": r"\b(remind(?: me)?|alert me|notify me|wake me)\b",
    "it": r"\b(ricordami|ricordamelo|avvisami|avvertimi|svegliami)\b",
    "de": r"\b(erinnere mich|erinner mich|weck mich|wecker)\b",
    "fr": r"\b(rappelle[- ]moi|préviens[- ]moi|réveille[- ]moi)\b",
    "es": r"\b(recu[eé]rdame|av[ií]same|despi[eé]rtame)\b",
    "zh": r"提醒我|叫我",
}


def snapshot(path):
    # The generation process can be writing its final line while the snapshot is read.
    text = path.read_text(encoding="utf-8")
    return [json.loads(line) for line in text.split("\n")[:-1] if line]


def policies(records, jar):
    replay = []
    for route, variants in POLICIES.items():
        subset = [r for r in records if r["route"] == route]
        for suffix, flags in variants:
            replay.extend(dict(record, evaluation_route=route + suffix, **flags) for record in subset)
    if replay:
        for row in jvm(replay, jar):
            row.pop("prompt", None)
            row["route"] = row.pop("evaluation_route")
            yield row


def score_parser_references(scored, notes):
    totals = defaultdict(Counter)
    for record in scored:
        fixture = notes[record["id"]]
        pattern = EXPLICIT.get(fixture["lang"])
        if not pattern or not re.search(pattern, fixture["note"], re.I):
            continue
        matches = [r for r in fixture.get("parser_cases", ())
                   if r["now"] == fixture["now"] and r.get("readings")]
        # InTime's fixtures describe a single reference moment. They do not label action text.
        if not matches or len(re.findall(pattern, fixture["note"], re.I)) != 1:
            continue
        wanted = {datetime.fromisoformat(t) for r in matches for t in r["readings"]}
        alarms = [a for a in record["actions"] if a["kind"] == "REMIND" and alarm_is_armed(a)]
        count = totals[record["route"]]
        count["notes"] += 1
        count["reference_time_present"] += any(datetime.fromisoformat(a["at"]) in wanted for a in alarms)
        count["other_times"] += sum(datetime.fromisoformat(a["at"]) not in wanted for a in alarms)
        count["no_alarm"] += not alarms
    return totals


def date_only_fixture(note):
    refs = [r["expected"] for r in note.get("parser_cases", ())
            if r["now"] == note["now"] and r.get("readings") and r.get("expected")]
    if not refs:
        return False
    return all(set(fields) == {"day"} for fields in refs)


def note_key(text):
    return " ".join(unicodedata.normalize("NFKC", text).casefold().replace("’", "'").split())


def historical_time_replay(records, known_ids, jar):
    reference_file = HERE.parent / "time" / "intime" / "ours.jsonl"
    reference = {note_key(r["text"]): r for r in read(reference_file)}
    original = {
        row["id"]: dict(id=row["id"], note=row["note"], lang=row["lang"],
                        now=reference[note_key(row["note"])]["now"],
                        parser_cases=[reference[note_key(row["note"])]])
        for row in records if row["id"] not in known_ids and note_key(row["note"]) in reference
    }
    if not original:
        return [], original
    dated = {r["id"]: r for r in jvm(list(original.values()), jar)}
    excluded = {
        row["id"] for row in records if row["id"] in dated and row["sent"] != user(dated[row["id"]], row["route"])
    }
    eligible = [dict(row, **dated[row["id"]]) for row in records
                if row["id"] in dated and row["id"] not in excluded]
    return list(policies(eligible, jar)), original


def diagnostics(scored):
    totals = defaultdict(Counter)
    for row in scored:
        count = totals[row["route"]]
        count["notes"] += 1
        for action in row["actions"]:
            count[action["kind"]] += 1
            if action["kind"] == "REMIND":
                count["armed"] += alarm_is_armed(action)
                count["review"] += not alarm_is_armed(action)
                count["paired"] += "merged_parts" in action
                count["added"] += "merged_parts" in action and action["merged_parts"] != action["in_time_parts"]
                count["moved"] += "in_time_at" in action and action["at"] != action["in_time_at"]
    return totals


def added_fields(scored):
    totals = defaultdict(Counter)
    for row in scored:
        if not row["route"].endswith("-field-merge"):
            continue
        count = totals[row["route"]]
        for action in row["actions"]:
            before, after = action.get("in_time_parts"), action.get("merged_parts")
            if before is None or after is None:
                continue
            for key in after.keys() - before.keys():
                count[key] += 1
                if action["at"] != action["in_time_at"]:
                    count[key + "_moved"] += 1
                    if action["check"]:
                        count[key + "_review"] += 1
    columns = []
    for key, title in (("day", "Day"), ("clock", "Clock"), ("part_of_day", "Part of day")):
        columns.extend(((key, title + " added"), (key + "_moved", title + " changed time"),
                        (key + "_review", title + " changed time and needs review")))
    return table(totals, columns)


def uncertainty(gold, scored):
    def failures(row):
        counts = score_case(gold[row["id"]], row)["counts"]
        return counts.get("wrong_alarm", 0) + counts.get("extra_alarm", 0)

    by_route = defaultdict(dict)
    for row in scored:
        by_route[row["route"]][row["id"]] = failures(row)
    baseline = by_route["json"]
    lines = ["| Route | Paired notes | Additional wrong or extra alarms | 95% resampling interval |",
             "| --- | --- | --- | --- |"]
    for route, results in by_route.items():
        if route == "json":
            continue
        delta = [results[key] - baseline[key] for key in sorted(results.keys() & baseline.keys())]
        if not delta:
            continue
        rng = random.Random(42)
        draws = sorted(sum(rng.choices(delta, k=len(delta))) for _ in range(20_000))
        lines.append(f"| `{route}` | {len(delta)} | {sum(delta)} | {draws[500]} to {draws[19_499]} |")
    return "\n".join(lines)


def merge_transitions(gold, scored):
    results = defaultdict(dict)
    for row in scored:
        results[row["route"]][row["id"]] = score_case(gold[row["id"]], row)["reminders"]
    totals = {}
    for base, merged in (("json", "json-field-merge"), ("json-spoken-open", "json-spoken-field-merge")):
        count = totals[merged] = Counter()
        for key in results[base].keys() & results[merged].keys():
            for before, after in zip(results[base][key], results[merged][key], strict=True):
                old, new = before["actual"], after["actual"]
                if old is None or new is None:
                    continue
                if (old.get("at"), old.get("check")) == (new.get("at"), new.get("check")):
                    continue
                count["changed"] += 1
                a, b = before["outcome"], after["outcome"]
                if a == "correct_alarm" and b != a:
                    count["lost_correct"] += 1
                if b == "correct_alarm" and a != b:
                    count["gained_correct"] += 1
                if b in ("expected_review", "unnecessary_review", "extra_review") and alarm_is_armed(old):
                    count["alarm_to_review"] += 1
        totals[merged] = count
    return table(totals, (
        ("changed", "Reminder times or review decisions changed"),
        ("lost_correct", "Correct alarms lost"), ("gained_correct", "Correct alarms gained"),
        ("alarm_to_review", "Armed alarms moved into review"),
    ))


TIME_REFERENCES = (
    ("notes", "Notes"), ("reference_time_present", "Reference time present"),
    ("other_times", "Other armed times"), ("no_alarm", "No alarm"),
)
APP_OUTCOMES = OUTCOMES + (
    ("matched_todos", "Correct to-dos"), ("missed_todos", "Missed to-dos"), ("extra_todos", "Extra to-dos"),
)


def timing_by_language(scored, notes):
    totals = {}
    for lang in sorted(EXPLICIT):
        subset = [row for row in scored if notes[row["id"]]["lang"] == lang]
        for route, count in score_parser_references(subset, notes).items():
            if route in ("json", "json-field-merge", "phrase-open"):
                totals[f"{lang} · {route}"] = count
    return table(totals, TIME_REFERENCES)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--scratch", type=Path, required=True)
    parser.add_argument("--json-jar", type=Path, required=True)
    parser.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    base = args.scratch
    notes = {row["id"]: row for name in ("inner", "intime-battery") for row in read(base / (name + ".jsonl"))}
    raw = [r for source in ("inner", "intime") for r in snapshot(base / source / "raw.jsonl")]
    seen = defaultdict(set)
    for row in raw:
        seen[row["id"]].add(row["route"])
    all_routes = set(ROUTES)
    completed = {key for key, routes in seen.items() if routes == all_routes}
    progress = Counter(r["route"] for r in raw)
    blocks = [
        "# Full reminder battery",
        f"Frozen inputs: {len(notes)}. Complete across all prompts: {len(completed)}.",
        table({route: {"notes": progress[route]} for route in ROUTES}, (("notes", "Gemma replies"),)),
    ]
    args.out.mkdir(parents=True, exist_ok=True)
    if completed:
        paired = [r for r in raw if r["id"] in completed]
        scored = list(policies(paired, args.json_jar))
        gold = read(base / "gold-inner.jsonl")
        gold_by_id = {r["id"]: r for r in gold}
        cases = [r for r in scored if r["id"] in gold_by_id]
        original_ids = {hashlib.sha256(note_key(r["note"]).encode()).hexdigest()[:20]
                        for r in read(HERE / "cases.jsonl")}
        outside_original = [r for r in cases if r["id"] not in original_ids]
        historical, time_cases = historical_time_replay(paired, gold_by_id.keys(), args.json_jar)
        blocks.extend([
            "## App notes with expected actions and times",
            table(summary(gold, cases), APP_OUTCOMES),
            "## App notes outside the original 46",
            table(summary(gold, outside_original), APP_OUTCOMES),
            "## App notes with expected actions, excluding ambiguous time wording",
            table(summary(gold, [r for r in cases if not gold_by_id[r["id"]].get("ambiguous")]), APP_OUTCOMES),
            "## App notes with multiple expected reminders",
            table(summary(gold, [r for r in cases if len(gold_by_id[r["id"]]["reminders"]) > 1]), OUTCOMES),
            "## Paired uncertainty on labelled app notes",
            "Resampling keeps every reminder from one note together. These intervals describe this "
            "benchmark. Related fixtures and a selected corpus limit generalization to real users.",
            uncertainty(gold_by_id, cases),
            "## Paired uncertainty outside the original 46",
            uncertainty(gold_by_id, outside_original),
            "## Effect of field merging on the same Gemma replies",
            merge_transitions(gold_by_id, cases),
            "## InTime note fixtures with one explicit reminder request and reference readings",
            "Counts show whether the expected time appeared. These fixtures have no expected action labels.",
            table(score_parser_references(scored, notes), TIME_REFERENCES),
            "### InTime fixtures with a date but no stated time of day",
            "Their reference readings use a default time. A different hour can be an unjustified "
            "addition even when the day is right.",
            table(score_parser_references([r for r in scored if date_only_fixture(notes[r["id"]])], notes),
                  TIME_REFERENCES),
            "### Reference timing by language",
            "The app's existing reminder filter still applies. A language with few or no armed reminders "
            "can reflect action detection rather than date parsing.",
            timing_by_language(scored, notes),
            "## Additional app timing notes at their historical recording clock",
            "These notes have reference times only. The replay uses the original clock and excludes "
            "any note whose model input would change for any prompt, including its list of candidate IDs.",
            table(score_parser_references(historical, time_cases), TIME_REFERENCES),
            "## All completed notes",
            "Raw counts describe output volume and field changes. Unlabelled notes do not contribute to accuracy.",
            table(diagnostics(scored), (
                ("notes", "Notes"), ("TODO", "To-dos"), ("armed", "Armed reminders"),
                ("review", "Review reminders"), ("paired", "Merged"),
                ("added", "Fields added"), ("moved", "Times changed from InTime"),
            )),
            "## Fields filled from Gemma",
            "A reminder can count under more than one field when several missing fields are filled together.",
            added_fields(scored),
        ])
        write_jsonl(args.out / "replay.jsonl", scored)
    (args.out / "progress.md").write_text("\n\n".join(blocks) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
