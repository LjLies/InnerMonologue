# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""Replay saved replies with both phrase checks and summarize the older notes."""
import argparse
from collections import Counter
from datetime import datetime
from pathlib import Path
import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from followup_score import HERE, OUTCOMES, summary, table, write_jsonl
from run import jvm, read
from score import score_case


def replay(rows, jar):
    phrases = [r for r in rows if r["route"].startswith("phrase") and r["route"] != "phrase-source"]
    inputs = [dict(row, gate=gate) for gate in ("pieces", "open") for row in phrases]
    outputs = jvm(inputs, jar)
    return [r for r in rows if not r["route"].startswith("phrase")] + [
        dict(r, route=f"{r['route']}-{r['gate']}") for r in outputs
    ]


def replay_three_fields(rows, jar):
    dual = [r for r in rows if r["route"] in ("spoken-json", "json-spoken")]
    policies = (
        ("review-disagreement", {}),
        ("prefer-intime", dict(trust_in_time=True)),
        ("auto-backup", dict(trust_in_time=True, arm_json_backup=True)),
    )
    return [
        dict(r, route=f"{r['route']}-open-{policy}")
        for policy, flags in policies
        for r in jvm([dict(row, gate="open", **flags) for row in dual], jar)
    ]


def scores(cases, rows):
    results = summary(cases, rows)
    by_id = {r["id"]: r for r in cases}
    for row in rows:
        reminders = score_case(by_id[row["id"]], row)["reminders"]
        missing = Counter(datetime.fromisoformat(r["expected"]["at"]) for r in reminders
                          if r["outcome"] == "missed" and r["expected"]["at"])
        extra = Counter(datetime.fromisoformat(r["actual"]["at"]) for r in reminders
                        if r["outcome"] == "extra_alarm")
        results[row["route"]]["extra_at_expected_time"] += sum((missing & extra).values())
    return results


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--scratch", type=Path, required=True)
    parser.add_argument("--json-jar", type=Path, required=True)
    args = parser.parse_args()
    base = args.scratch
    dest = HERE / "regression"
    cases = read(dest / "cases.jsonl")
    by_id = {r["id"]: r for r in cases}
    older = [dict(r, **by_id[r["id"]])
             for name in ("older", "extra", "g8") for r in read(base / name / "results.jsonl")
             if r["route"] != "phrase-source"]
    assert len({(r["id"], r["route"]) for r in older}) == 5 * len(cases) == len(older)
    older = replay(older, args.json_jar)
    original = replay(read(base / "original/results.jsonl"), args.json_jar)
    previous = read(HERE / "followup/results.jsonl")
    original.extend(replay([r for r in previous if r["route"] == "phrase-label"], args.json_jar))
    original.extend(r for r in previous if r["route"] in (
        "json", "old-phrase-pieces", "old-phrase-open", "ids-clean"
    ))
    dual = replay_three_fields(previous, args.json_jar)
    dentist = replay(read(base / "dentist/results.jsonl"), args.json_jar)
    write_jsonl(dest / "older-results.jsonl", older)
    write_jsonl(dest / "join-original-results.jsonl", [r for r in original if r["route"].startswith("phrase-join")])
    write_jsonl(dest / "dentist-results.jsonl", dentist)
    write_jsonl(dest / "open-three-field-results.jsonl", dual)

    original_cases = read(HERE / "cases.jsonl")
    timed_columns = tuple((k, v) for k, v in OUTCOMES if k in {
        "notes", "correct_alarm", "wrong_alarm", "extra_alarm", "expected_review",
        "unnecessary_review", "missed", "extra_review"
    }) + (("extra_at_expected_time", "Extra alarms matching a missed time"),)
    todos = (("matched_todos", "Correct to-dos"), ("missed_todos", "Missed to-dos"), ("extra_todos", "Extra to-dos"))
    multi = {r["id"] for r in cases if len(r["reminders"]) >= 2}
    explicit = {r["id"] for r in cases if not r.get("ambiguous")}
    none = {r["id"] for r in cases if not r["reminders"] and not r["todos"]}
    no_action = {}
    for row in older:
        if row["id"] in none:
            route = no_action.setdefault(row["route"], Counter())
            route["notes"] += 1
            route["kept_empty"] += not row["actions"]
    blocks = [
        "# Wider reminder regression results",
        "An extra alarm can have the correct time and still fail the action-text match. "
        "The separate column counts extra alarms sharing a time with a missed expected reminder. "
        "Read the actual label to assess whether it would help the person who dictated it.",
        "## Older notes",
        table(scores(cases, older), timed_columns + todos),
        "## Older notes without ambiguous times",
        table(scores(cases, [r for r in older if r["id"] in explicit]), timed_columns + todos),
        "## Older notes with two or more expected reminders",
        table(scores(cases, [r for r in older if r["id"] in multi]), timed_columns),
        "## Older notes that should produce no actions",
        table(no_action, (("notes", "Notes"), ("kept_empty", "Notes with no actions added"))),
        "## The original 46 notes, including the new wording",
        table(scores(original_cases, original), timed_columns + todos),
        "## Three-field replies without the transcript check",
        table(scores(original_cases, dual), timed_columns),
    ]
    (dest / "summary.md").write_text("\n\n".join(blocks) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
