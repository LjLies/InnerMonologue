# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""Run the frozen notes through Gemma, then replay timing with the JVM app classes."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess

import litert_lm
import followup_prompts

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
FIRST_ROUTES = ("json", "phrase", "ids", "ids-shuffled", "ids-context")
ROUTES = (*FIRST_ROUTES, *followup_prompts.ROUTES)


def read(path):
    return [json.loads(line) for line in path.read_text().splitlines()]


def jvm(records, json_jar):
    classes = ROOT / "app/build/intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes"
    intime = ROOT / "InTime/intime/build/libs/intime-0.1.0.jar"
    cache = Path(os.environ["GRADLE_USER_HOME"]) / "caches/modules-2/files-2.1/org.jetbrains.kotlin/kotlin-stdlib"
    kotlin = next(cache.glob("2.4.21/*/*.jar"))
    cp = os.pathsep.join(map(str, (classes, intime, kotlin, json_jar)))
    payload = "".join(json.dumps(r, ensure_ascii=False) + "\n" for r in records)
    result = subprocess.check_output(
        ["java", "-cp", cp, str(HERE / "Replay.java")], input=payload, text=True,
    )
    return [json.loads(line) for line in result.splitlines()]


def get_prompts():
    baseline = (ROOT / "app/src/test/resources/todo-tested-prompt.txt").read_text().strip()
    start = baseline.index('For "when", write one JSON')
    end = baseline.index('For "what to remind",', start)
    template = baseline[:start] + "{time_rule} " + baseline[end:]
    template = template.replace("{when as JSON}", "{time_output}").replace(
        '{"day": "saturday", "clock": "10"}', "{example_time}",
    )
    phrase = template.replace("{time_output}", "spoken time").replace(
        "{time_rule}", 'For "when", copy the exact spoken words that say when this action should ring, '
        "in the language of the voice note. Include any day shared by the reminders if you can copy it "
        "with the time. Never translate or compute the date. If you cannot find a time, write UNRESOLVED.",
    ).replace("{example_time}", "on Saturday at ten")
    ids = template.replace("{time_output}", "candidate ID or UNRESOLVED").replace(
        "{time_rule}", 'For "when", copy the ID of the time candidate that belongs to this reminder. '
        "Use the voice note to match each reminder to its time; the candidates may be listed in any "
        "order and some may be unrelated. If no candidate fits or you cannot tell which is right, "
        "write UNRESOLVED. Do not write JSON, dates, or time words in the ID field.",
    ).replace("{example_time}", "T1").replace(
        "oh and I need stamps\nAnswer:", "oh and I need stamps\n\nTime candidates:\n"
        "T1: on Saturday at ten\n\nAnswer:",
    )
    context = ids.replace(
        'Use the voice note to match each reminder to its time;',
        'The words inside brackets are the time candidate, with words from the note around it. '
        'Use the voice note to match each reminder to its time;',
    ).replace("T1: on Saturday at ten", "T1: remind me [on Saturday at ten] to call the plumber")
    return dict(json=baseline, phrase=phrase, ids=ids,
                **{"ids-shuffled": ids, "ids-context": context, "phrase-source": phrase},
                **followup_prompts.build(baseline, phrase, ids))


def source_excerpt(note, candidate):
    # InTime reports Java string offsets in UTF-16 code units.
    encoded = note.encode("utf-16-le")
    start, end = 2 * candidate["start"], 2 * candidate["end"]
    before = encoded[:start].decode("utf-16-le").split()
    after = encoded[end:].decode("utf-16-le").split()
    return " ".join([*before[-5:], f"[{candidate['words']}]", *after[:5]])


def user(case, route):
    language = {"en": "English", "it": "Italian", "de": "German", "fr": "French",
                "es": "Spanish", "zh": "Chinese"}.get(case["lang"])
    heading = f"Voice note, in {language}:" if language else "Voice note:"
    result = f"{heading}\n{case['note']}"
    if route.startswith("ids"):
        candidates = case["candidates"]
        if route == "ids-shuffled":
            candidates = list(reversed(candidates))
        entries = "\n".join(
            f"{c['id']}: " + (source_excerpt(case["note"], c) if route == "ids-context" else c["words"])
            for c in candidates
        )
        result += "\n\nTime candidates:\n" + (entries or "(none)")
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--model", type=Path, required=True)
    parser.add_argument("--json-jar", type=Path, required=True)
    parser.add_argument("--cache", type=Path, required=True)
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--cases", type=Path, default=HERE / "cases.jsonl")
    parser.add_argument("--routes", nargs="+", choices=ROUTES, default=FIRST_ROUTES)
    parser.add_argument("--ids", nargs="+")
    parser.add_argument("--cycle-size", type=int, help="Run every prompt on this many notes before moving on.")
    args = parser.parse_args()
    args.out.mkdir(parents=True, exist_ok=True)
    raw = args.out / "raw.jsonl"
    record_path = args.out / "run.json"
    cases = read(args.cases)
    if args.ids:
        cases = [c for c in cases if c["id"] in args.ids]
    cases = jvm(cases, args.json_jar)
    prompts = get_prompts()
    keys = [(case["id"], route) for route in args.routes for case in cases]
    if len(set(keys)) != len(keys):
        raise ValueError("Duplicate case or route")
    existing = {(r["id"], r["route"]): r for r in read(raw)} if raw.exists() else {}
    for case in cases:
        for route in args.routes:
            r = existing.get((case["id"], route))
            if r is not None and (r["prompt"] != prompts[route] or r["sent"] != user(case, route)):
                raise ValueError(f"Different prompt or input for existing result {case['id']}, {route}")
    with args.model.open("rb") as model:
        sha256 = hashlib.file_digest(model, "sha256").hexdigest()
    info = dict(model=args.model.name, sha256=sha256, runtime="LiteRT-LM 0.20.1",
                backend="CPU", top_k=1, temperature=0, context_tokens=4096,
                output_tokens=300, recording_time="2026-12-09T15:20")
    if record_path.exists() and json.loads(record_path.read_text()) != info:
        raise ValueError("Output directory was used with different run settings")
    record_path.write_text(json.dumps(info, indent=2) + "\n")
    (args.out / "prompts.json").write_text(json.dumps(prompts, ensure_ascii=False, indent=2) + "\n")
    args.cache.mkdir(parents=True, exist_ok=True)
    if set(keys) - existing.keys():
        engine = litert_lm.Engine(
            str(args.model.resolve()), backend=litert_lm.Backend.CPU(),
            max_num_tokens=4096, cache_dir=str(args.cache.resolve()),
        )
        sampler = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
        try:
            batch_size = args.cycle_size or max(1, len(cases))
            batches = (
                (route, cases[start:start + batch_size])
                for start in range(0, len(cases), batch_size)
                for route in args.routes
            )
            for route, batch in batches:
                if all((c["id"], route) in existing for c in batch):
                    continue
                with engine.create_conversation(system_message=prompts[route], sampler_config=sampler) as conversation:
                    def render(content):
                        return conversation.render_message_to_string({"role": "user", "content": content})

                    prefix = os.path.commonprefix([render("A"), render("B")])
                    with engine.create_session(sampler_config=sampler, max_output_tokens=300) as cached:
                        cached.run_prefill([prefix])
                        for case in batch:
                            key = (case["id"], route)
                            if key in existing:
                                continue
                            sent = user(case, route)
                            rendered = render(sent)
                            assert rendered.startswith(prefix)
                            with cached.clone() as session:
                                session.run_prefill([rendered[len(prefix):]])
                                answer = "".join(session.run_decode().texts).strip()
                            record = dict(case, route=route, sent=sent, prompt=prompts[route], answer=answer)
                            with raw.open("a") as out:
                                print(json.dumps(record, ensure_ascii=False), file=out)
                            existing[key] = record
                            print(case["id"], route, repr(answer), flush=True)
        finally:
            engine.close()
    generations = [existing[k] for k in keys]
    generations = [dict(record, gate="pieces") if record["route"] in (*followup_prompts.SPOKEN, "phrase-label", "phrase-join")
                   else record for record in generations]
    source_replays = [dict(record, route="phrase-source") for record in generations
                      if record["route"] == "phrase"]
    with (args.out / "results.jsonl").open("w") as out:
        for result in jvm(generations + source_replays, args.json_jar):
            result.pop("prompt")  # already archived by route
            print(json.dumps(result, ensure_ascii=False), file=out)


if __name__ == "__main__":
    main()
