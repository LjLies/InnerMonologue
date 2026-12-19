# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""Reuse replies only when the model, system prompt and complete input match."""
import argparse
import json
from pathlib import Path
import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from analyse import ROUTES, snapshot
from run import HERE, get_prompts, jvm, read, user


def saved_responses(model_sha):
    sources = (
        (HERE / "results.jsonl", HERE / "prompts.json", HERE / "run.json"),
        (HERE / "followup/results.jsonl", HERE / "followup/prompts.json", HERE / "followup/run.json"),
        (HERE / "regression/older-results.jsonl", HERE / "regression/prompts.json", HERE / "followup/run.json"),
        (HERE / "regression/join-original-results.jsonl", HERE / "regression/prompts.json", HERE / "followup/run.json"),
        (HERE / "regression/dentist-results.jsonl", HERE / "regression/prompts.json", HERE / "followup/run.json"),
    )
    cached = {}
    for outputs, prompts_path, settings in sources:
        profile = json.loads(settings.read_text())
        if profile["sha256"] != model_sha or (profile["top_k"], profile["temperature"]) != (1, 0):
            continue
        prompts = json.loads(prompts_path.read_text())
        for row in read(outputs):
            route = row["route"].removesuffix("-pieces").removesuffix("-open")
            if route in ROUTES:
                cached.setdefault((prompts[route], row["sent"]), row["answer"])
    return cached


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--cases", type=Path, required=True)
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--json-jar", type=Path, required=True)
    args = parser.parse_args()
    settings = json.loads((args.out / "run.json").read_text())
    cached = saved_responses(settings["sha256"])
    prompts = get_prompts()
    raw = args.out / "raw.jsonl"
    rows = snapshot(raw)
    existing = {(r["id"], r["route"]) for r in rows}
    initial = len(rows)
    for case in jvm(read(args.cases), args.json_jar):
        for route in ROUTES:
            sent = user(case, route)
            key = prompts[route], sent
            if (case["id"], route) not in existing and key in cached:
                rows.append(dict(case, route=route, sent=sent, prompt=prompts[route], answer=cached[key]))
    draft = raw.with_suffix(".seed")
    with draft.open("w", encoding="utf-8") as target:
        for record in rows:
            print(json.dumps(record, ensure_ascii=False), file=target)
    draft.chmod(0o600)
    draft.replace(raw)
    print(f"Reused {len(rows) - initial} exact replies for {args.out.name}.")


if __name__ == "__main__":
    main()
