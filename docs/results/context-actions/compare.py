# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""Compare model responses after parsing and filtering them with the app.

Run after :app:compileDebugKotlin. Supply a JSON-java jar for When, plus
one or more response files. The model-only time calculation uses a fixed
recording time and omits the app's single-reminder InTime override.
"""
import argparse
import base64
import collections
import json
import os
from pathlib import Path
import runpy
import subprocess

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]


def rows(path):
    return [json.loads(line) for line in path.read_text().splitlines()]


def read_actions(records, json_jar):
    classes = ROOT / "app/build/intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes"
    cache = Path(os.environ["GRADLE_USER_HOME"]) / "caches/modules-2/files-2.1/org.jetbrains.kotlin/kotlin-stdlib"
    stdlib = next(cache.glob("2.4.21/*/*.jar"))

    def encode(text):
        return base64.b64encode(text.encode()).decode()

    payload = "".join(
        encode(r["sent"].split("\n", 1)[-1]) + "\t" + encode(r["answer"]) + "\n" for r in records
    )
    lines = subprocess.check_output(
        ["java", "-cp", os.pathsep.join(map(str, [classes, stdlib, json_jar])), str(HERE / "ReadActions.java")],
        input=payload, text=True,
    ).splitlines()
    return {(r["id"], r["tag"]): json.loads(line) for r, line in zip(records, lines, strict=True)}


def group(actions):
    if not actions:
        return "N"
    if len(actions) > 1:
        return "A"
    return "R" if actions[0]["kind"] == "REMIND" else "T"


def times(actions):
    return collections.Counter(
        (a["at"], a["check"]) for a in actions if a["kind"] == "REMIND"
    )


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("json_jar", type=Path)
    parser.add_argument("responses", type=Path, nargs="+")
    parser.add_argument("--out", type=Path, default=Path("parsed.json"))
    args = parser.parse_args()
    records = [row for path in args.responses for row in rows(path)]
    results = read_actions(records, args.json_jar)
    broad = runpy.run_path(str(ROOT / "docs/results/lists/new68/cases.py"))["CASES"]
    baseline = {i for i, _, _, target in broad if group(results.get((i, "app"), [])) == target}
    for tag in dict.fromkeys(r["tag"] for r in records):
        cases = [(i, target) for i, _, _, target in broad if (i, tag) in results]
        if not cases:
            continue
        good = {i for i, target in cases if group(results[i, tag]) == target}
        altered = [i for i, _ in cases if times(results[i, tag]) != times(results[i, "app"])]
        print(tag, f"{len(good)}/{len(cases)}", "gains", sorted(good - baseline),
              "losses", sorted((baseline & {i for i, _ in cases}) - good), "time changes", altered)
    serializable = [{"id": i, "tag": tag, "actions": actions} for (i, tag), actions in results.items()]
    args.out.write_text(json.dumps(serializable, ensure_ascii=False, indent=2) + "\n")


if __name__ == "__main__":
    main()
