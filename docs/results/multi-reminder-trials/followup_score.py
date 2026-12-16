# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""Replay the first phrase answers under three checks and score the second trial."""

import argparse
from collections import Counter, defaultdict
import json
from pathlib import Path

from run import HERE, jvm
from score import read_jsonl, same_time, score_case


def write_jsonl(path, records):
    with path.open("w", encoding="utf-8") as out:
        for record in records:
            print(json.dumps(record, ensure_ascii=False), file=out)


def replay_controls(jar):
    first = list(read_jsonl(HERE / "results.jsonl"))
    phrase = [row for row in first if row["route"] == "phrase"]
    inputs = [dict(row, gate=gate) for gate in ("strict", "pieces", "open") for row in phrase]
    controls = jvm(inputs, jar)
    for row in controls:
        row["route"] = f"old-phrase-{row['gate']}"
    return [row for row in first if row["route"] in ("json", "ids", "ids-context")] + controls


def summary(cases, records):
    by_id = {row["id"]: row for row in cases}
    totals = defaultdict(Counter)
    for record in records:
        scored = score_case(by_id[record["id"]], record)
        route = totals[record["route"]]
        route.update(scored["counts"])
        route["notes"] += 1
        for row in scored["reminders"]:
            action, expected = row["actual"], row["expected"]
            if action is None:
                continue
            target = expected and expected["at"]
            if expected:
                route["matched_label"] += 1
            if action["check"] and expected:
                if not action["at"]:
                    route["review_blank"] += 1
                elif target and same_time(target, action["at"]):
                    route["review_correct_prefill"] += 1
                else:
                    route["review_wrong_prefill"] += 1
            for field in ("phrase_at", "json_at"):
                if action.get(field):
                    route[field + "_readable"] += 1
                    route[field + "_correct"] += bool(target and same_time(target, action[field]))
            if action.get("phrase_at") and action.get("json_at"):
                route["field_disagree"] += not same_time(action["phrase_at"], action["json_at"])
            if action["source"] == "model JSON (review)":
                route["backup"] += 1
                route["backup_correct"] += bool(target and same_time(target, action["at"]))
    return totals


def table(totals, width):
    keys, names = zip(*width, strict=True)
    lines = ["| Route | " + " | ".join(names) + " |", "| --- |" + " --- |" * len(keys)]
    for name, stats in totals.items():
        lines.append(f"| `{name}` | " + " | ".join(str(stats[k]) for k in keys) + " |")
    return "\n".join(lines)


OUTCOMES = (
    ("notes", "Notes"), ("correct_alarm", "Correct alarms"),
    ("wrong_alarm", "Wrong alarms"), ("extra_alarm", "Extra alarms"),
    ("expected_review", "Expected reviews"), ("unnecessary_review", "Unnecessary reviews"),
    ("missed", "Missed"), ("extra_review", "Extra reviews"),
    ("review_correct_prefill", "Correct review prefill"),
    ("review_wrong_prefill", "Wrong review prefill"), ("review_blank", "Blank review"),
)
FIELDS = (
    ("phrase_at_readable", "Phrase read"), ("phrase_at_correct", "Phrase correct"),
    ("json_at_readable", "JSON read"), ("json_at_correct", "JSON correct"),
    ("field_disagree", "Disagreements"), ("backup", "JSON backups"), ("backup_correct", "Correct backups"),
)


def compare_dual_policies(rows, jar):
    dual = [row for row in rows if row["route"] in ("spoken-json", "json-spoken")]
    policies = [
        ("intime-first", dict(trust_in_time=True)),
        ("auto-json-backup", dict(trust_in_time=True, arm_json_backup=True)),
    ]
    variants = []
    for policy, flags in policies:
        for row in jvm([dict(record, **flags) for record in dual], jar):
            variants.append(dict(row, route=f"{row['route']}-{policy}"))
    return dual + variants


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--json-jar", type=Path, required=True)
    parser.add_argument("--run", type=Path, required=True)
    parser.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    cases = list(read_jsonl(HERE / "cases.jsonl"))
    labels = list(read_jsonl(HERE / "followup" / "labels.jsonl"))
    controls = replay_controls(args.json_jar)
    rows = controls + list(read_jsonl(args.run / "results.jsonl"))
    policy_rows = compare_dual_policies(rows, args.json_jar)
    labels_rows = list(read_jsonl(args.run / "labels" / "results.jsonl"))
    parts = [
        "# Second timing comparison",
        "## Main battery", table(summary(cases, rows), OUTCOMES),
        "## Without ambiguous time wording",
        table(summary(cases, [r for r in rows if not r.get("ambiguous")]), OUTCOMES),
        "## Independent fields and backups",
        "Only reminders evaluated through the new timing path contribute independent field counts.",
        table({k: v for k, v in summary(cases, rows).items() if k in ("spoken-json", "json-spoken", "ids-json")}, FIELDS),
        "## Three-field timing policy replay",
        "The original routes send disagreements to review. The intime-first variants only remove "
        "that review trigger. The auto-json-backup variants also let a future JSON fallback arm "
        "when the phrase is unusable, subject to the remaining review rules.",
        table(summary(cases, policy_rows), OUTCOMES),
        "## Standalone label probes",
        table(summary(labels, labels_rows), (("notes", "Notes"), ("matched_label", "Labels with expected action and referent"))),
    ]
    args.out.mkdir(parents=True, exist_ok=True)
    write_jsonl(args.out / "results.jsonl", rows)
    write_jsonl(args.out / "policy-results.jsonl", policy_rows)
    write_jsonl(args.out / "label-results.jsonl", labels_rows)
    (args.out / "summary.md").write_text("\n\n".join(parts) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
