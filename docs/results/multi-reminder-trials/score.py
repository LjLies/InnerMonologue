# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""Score reminder actions emitted by run.py against a labelled JSONL corpus.

The input contains one record per (case id, route) with the model's raw
answer and parsed "actions" (kind, text, at, check). Expected labels use
AND groups of OR substrings, such as [["call", "chiama"], ["Anna"]].
A label match never depends on alarm time or the order of the rows.
"""

import argparse
from collections import Counter
from datetime import datetime
from functools import lru_cache
from html import escape
import json
from pathlib import Path
import unicodedata


def read_jsonl(path):
    with path.open(encoding="utf-8") as source:
        for i, line in enumerate(source, 1):
            if line.strip():
                try:
                    yield json.loads(line)
                except json.JSONDecodeError as exc:
                    raise ValueError(f"{path}:{i}: {exc}") from exc


def normalize(text):
    return unicodedata.normalize("NFKC", text).casefold().replace("’", "'")


def match_weight(groups, text):
    word_counts = [
        max((len(option) for option in group if normalize(option) in text), default=0)
        for group in groups
    ]
    if all(word_counts):
        return sum(word_counts)
    return 0


def pair_labels(expected, actions):
    """Maximize matches, then prefer more specific label matches."""
    normalized = [normalize(row["text"]) for row in actions]
    candidates = [
        [(j, weight) for j, text in enumerate(normalized)
         if (weight := match_weight(groups, text))]
        for groups in expected
    ]

    @lru_cache(maxsize=None)
    def visit(i, used):
        if i == len(expected):
            return (0, 0), (), 1
        score, tail, ways = visit(i + 1, used)
        best = score, (None,) + tail, ways
        for j, weight in candidates[i]:
            bit = 1 << j
            if used & bit:
                continue
            (matches, total), tail, ways = visit(i + 1, used | bit)
            score = matches + 1, total + weight
            if score > best[0]:
                best = score, (j,) + tail, ways
            elif score == best[0]:
                best = best[0], best[1], min(2, best[2] + ways)
        return best

    _, choices, ways = visit(0, 0)
    return choices, ways > 1


def same_time(a, b):
    return datetime.fromisoformat(a) == datetime.fromisoformat(b)


def alarm_is_armed(action):
    return bool(action.get("at")) and not action.get("check", False)


def reminder_outcome(expected, action):
    if action is None:
        return "missed"
    at = expected["at"]
    if not alarm_is_armed(action):
        return "expected_review" if at is None else "unnecessary_review"
    if at is not None and same_time(action["at"], at):
        return "correct_alarm"
    return "wrong_alarm"


def score_case(case, record):
    if "actions" not in record:
        raise ValueError(f"{record['id']} ({record['route']}): missing parsed actions")
    actions = record["actions"]
    reminders = [row for row in actions if row["kind"] == "REMIND"]
    expected = case["reminders"]
    choices, ambiguous = pair_labels([r["contains"] for r in expected], reminders)
    counts = Counter(expected_reminders=len(expected))
    candidates = record.get("candidates")
    candidate_coverage = None
    if candidates is not None:
        moments = {r["at"] for r in expected if r["at"] is not None}
        candidate_coverage = []
        for moment in sorted(moments):
            matching = [
                candidate for candidate in candidates
                if candidate.get("at") and same_time(moment, candidate["at"])
            ]
            counts["candidate_times_expected"] += 1
            counts["candidate_times_found"] += bool(matching)
            counts["candidate_times_usable"] += any(alarm_is_armed(c) for c in matching)
            candidate_coverage.append(dict(at=moment, matches=matching))
    rows = []
    used = set()
    for gold, j in zip(expected, choices, strict=True):
        action = None if j is None else reminders[j]
        outcome = reminder_outcome(gold, action)
        counts[outcome] += 1
        rows.append(dict(expected=gold, actual=action, outcome=outcome))
        if j is not None:
            used.add(j)
    for j, action in enumerate(reminders):
        if j in used:
            continue
        outcome = "extra_alarm" if alarm_is_armed(action) else "extra_review"
        counts[outcome] += 1
        rows.append(dict(expected=None, actual=action, outcome=outcome))
    if ambiguous:
        counts["ambiguous_reminder_cases"] += 1
    todo_rows = []
    if "todos" in case:
        todos = [row for row in actions if row["kind"] == "TODO"]
        want = case["todos"]
        todo_choices, todo_ambiguous = pair_labels(want, todos)
        used_todos = set()
        for matcher, j in zip(want, todo_choices, strict=True):
            if j is not None:
                used_todos.add(j)
            outcome = "matched_todos" if j is not None else "missed_todos"
            counts[outcome] += 1
            todo_rows.append(dict(expected=matcher,
                                  actual=None if j is None else todos[j],
                                  outcome=outcome))
        for j, todo in enumerate(todos):
            if j not in used_todos:
                counts["extra_todos"] += 1
                todo_rows.append(dict(expected=None, actual=todo, outcome="extra_todos"))
        counts["todo_controls"] += 1
        if todo_ambiguous:
            counts["ambiguous_todo_cases"] += 1
    return dict(id=case["id"], route=record["route"], lang=case["lang"],
                note=case["note"], ambiguous=case.get("ambiguous", False),
                answer=record.get("answer", ""), counts=dict(counts),
                reminders=rows, todos=todo_rows, candidate_coverage=candidate_coverage)


def cell(value):
    return escape(str(value)).replace("|", "&#124;").replace("\n", "<br>")


def totals(scored, case_count):
    counts_by_route = {}
    for case in scored:
        totals = counts_by_route.setdefault(case["route"], Counter())
        totals["cases"] += 1
        totals.update(case["counts"])
    headers = [
        ("route", "Route"),
        ("cases", "Cases"),
        ("expected_reminders", "Expected reminders"),
        ("correct_alarm", "Correct alarms"),
        ("expected_review", "Expected review"),
        ("unnecessary_review", "Unnecessary review"),
        ("wrong_alarm", "Wrong time armed"),
        ("extra_alarm", "Extra alarm armed"),
        ("extra_review", "Extra review"),
        ("missed", "Missed reminder"),
        ("ambiguous_reminder_cases", "Ambiguous label cases"),
        ("candidate_times_expected", "Distinct expected times"),
        ("candidate_times_found", "InTime candidates found"),
        ("candidate_times_usable", "InTime candidates without review"),
        ("todo_controls", "To-do controls"),
        ("matched_todos", "Correct to-dos"),
        ("missed_todos", "Missed to-dos"),
        ("extra_todos", "Extra to-dos"),
    ]
    lines = ["| " + " | ".join(title for _, title in headers) + " |",
             "|" + "---|" * len(headers)]
    for route, counts in counts_by_route.items():
        fields = [cell(route), f"{counts['cases']}/{case_count}"]
        fields.extend(str(counts[key]) for key, _ in headers[2:])
        lines.append("| " + " | ".join(fields) + " |")
    return "\n".join(lines)


def report(scored, cases):
    parts = [
        "# Reminder timing comparison",
        "Pairs are matched by action text, independent of order and time. A review has no armed "
        "alarm because the time was unavailable or the route marked it for checking. "
        "“Wrong time armed” refers to a matched action with the wrong time, including "
        "an alarm where review was expected. “Extra alarm armed” refers to an armed "
        "action that could not be matched to any expected reminder. A label-only "
        "matcher can miss a good paraphrase or accept a partly wrong label, so "
        "inspect these rows before using them to judge a route. Ties in optimal "
        "label assignments are flagged for manual review. Candidate coverage "
        "counts distinct expected dates and times present in InTime's candidates "
        "before ACTIONS. This checks availability only and does not establish "
        "that a candidate was paired with the right action.",
        totals(scored, len(cases)),
    ]
    if any(row["ambiguous"] for row in scored):
        explicit = [row for row in scored if not row["ambiguous"]]
        parts.extend([
            "## Excluding notes with ambiguous time wording",
            "The main table scores these notes against the recorded primary reading. "
            "This view shows how the comparison changes after excluding them.",
            totals(explicit, sum(not c.get("ambiguous", False) for c in cases.values())),
        ])
    parts.append("## Per-note results")
    by_case = {}
    for row in scored:
        by_case.setdefault(row["id"], []).append(row)
    for case in cases.values():
        if case["id"] not in by_case:
            continue
        suffix = " · ambiguous timing" if case.get("ambiguous", False) else ""
        parts.extend([f"### {cell(case['id'])} ({cell(case['lang'])}){suffix}",
                      cell(case["note"])])
        for route in by_case[case["id"]]:
            parts.append(f"#### {cell(route['route'])}")
            if route["answer"]:
                parts.append(cell(route["answer"]))
            if route["counts"].get("ambiguous_reminder_cases"):
                parts.append("**Manual review.** More than one reminder pairing fit the label matcher equally well.")
            if route["candidate_coverage"] is not None:
                missing = [c["at"] for c in route["candidate_coverage"] if not c["matches"]]
                if missing:
                    parts.append("Expected times absent from InTime's candidates — " + ", ".join(missing))
            rows = ["| Expected label and time | Actual label and time | Outcome |",
                    "| --- | --- | --- |"]
            for row in route["reminders"]:
                gold, action = row["expected"], row["actual"]
                wanted = "—" if gold is None else (
                    " + ".join("/".join(group) for group in gold["contains"]) +
                    " · " + (gold["at"] or "review"))
                actual = "—" if action is None else (
                    action["text"] + " · " + (action.get("at") or "no usable time")
                    + (" (review)" if not alarm_is_armed(action) else ""))
                rows.append("| " + " | ".join(cell(v) for v in (
                    wanted, actual, row["outcome"].replace("_", " "))) + " |")
            for row in route["todos"]:
                wanted = "—" if row["expected"] is None else " + ".join(
                    "/".join(group) for group in row["expected"])
                actual = "—" if row["actual"] is None else row["actual"]["text"]
                rows.append("| " + " | ".join(cell(v) for v in (
                    wanted, actual, row["outcome"].replace("_", " "))) + " |")
            if len(rows) > 2:
                parts.append("\n".join(rows))
    return "\n\n".join(parts) + "\n"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("cases", type=Path)
    parser.add_argument("results", type=Path)
    parser.add_argument("--report", type=Path)
    parser.add_argument("--details", type=Path)
    args = parser.parse_args()
    cases = {}
    for case in read_jsonl(args.cases):
        if case["id"] in cases:
            raise ValueError(f"duplicate case: {case['id']}")
        cases[case["id"]] = case
    seen = set()
    scored = []
    for record in read_jsonl(args.results):
        key = record["id"], record["route"]
        if key in seen:
            raise ValueError(f"duplicate result: {key}")
        seen.add(key)
        scored.append(score_case(cases[record["id"]], record))
    print(totals(scored, len(cases)))
    if args.report:
        args.report.write_text(report(scored, cases), encoding="utf-8")
    if args.details:
        with args.details.open("w", encoding="utf-8") as output:
            for row in scored:
                print(json.dumps(row, ensure_ascii=False), file=output)


if __name__ == "__main__":
    main()
