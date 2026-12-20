# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""Run from a directory containing gemma.litertlm, with LiteRT-LM 0.20.1."""
import argparse
import json
import os
from pathlib import Path
import runpy

import litert_lm

HERE = Path(__file__).resolve().parent
REFERENCE = HERE.parent / "standalone"


def load_trials():
    options = json.loads((HERE / "prompts.json").read_text())
    reference = runpy.run_path(str(REFERENCE / "evaluate.py"))
    variants = reference["variants"]
    for name, spec in options.items():
        prompt = reference["prompt"].replace("Rules:\n", f"Rules:\n- {spec['rule']}\n")
        if "intro" in spec:
            prompt = prompt.replace("Answer with one line per action and nothing else, in these forms:", spec["intro"])
        if "example" in spec:
            prompt += "\n\n" + spec["example"]
        if "replace_first_example" in spec:
            start = prompt.index("Example 1\nVoice note:\n") + len("Example 1\nVoice note:\n")
            end = prompt.index("\n\nExample 2", start)
            prompt = prompt[:start] + spec["replace_first_example"] + prompt[end:]
        if "closing" in spec:
            prompt += "\n\n" + spec["closing"]
        variants[name] = prompt

    def messages(path):
        records = [json.loads(line) for line in (HERE / path).read_text().splitlines()]
        return [(r["id"], reference["user"](r["lang"], r["note"])) for r in records]

    return variants, {
        "probes": messages("cases.jsonl"),
        "holdout": messages("holdout.jsonl"),
        "later": messages("later-context.jsonl"),
        "broad": [(key, reference["user"](lang, note)) for key, lang, note, _ in reference["cases"]],
        "expand": [(f"expand{i}", message) for i, (message, _) in enumerate(reference["expand"]())],
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("suite", choices=["probes", "holdout", "later", "broad", "expand"])
    parser.add_argument("tags", nargs="+")
    parser.add_argument("--ids", nargs="+", help="Run only these cases")
    parser.add_argument("--out", type=Path, default=Path("context-answers.jsonl"))
    parser.add_argument("--include-retired", action="store_true", help="Reproduce archived prompt experiments")
    args = parser.parse_args()
    if "key_details" in args.tags and not args.include_retired:
        parser.error("key_details is retired; use --include-retired only to reproduce the archived experiment")
    variants, suites = load_trials()
    cases = [(i, u) for i, u in suites[args.suite] if args.ids is None or i in args.ids]
    done = set()
    if args.out.exists():
        for line in args.out.read_text().splitlines():
            record = json.loads(line)
            done.add((record["id"], record["tag"]))
    engine = litert_lm.Engine(
        str(Path("gemma.litertlm").resolve()),
        backend=litert_lm.Backend.CPU(),
        max_num_tokens=4096,
        cache_dir=str(Path("cache").resolve()),
    )
    sampler = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
    try:
        for tag in args.tags:
            with engine.create_conversation(system_message=variants[tag], sampler_config=sampler) as conversation:
                def render(content):
                    return conversation.render_message_to_string({"role": "user", "content": content})

                prefix = os.path.commonprefix([render("A"), render("B")])
                with engine.create_session(sampler_config=sampler, max_output_tokens=300) as cached:
                    cached.run_prefill([prefix])
                    for case, user in cases:
                        if (case, tag) in done:
                            continue
                        rendered = render(user)
                        assert rendered.startswith(prefix)
                        with cached.clone() as session:
                            session.run_prefill([rendered[len(prefix):]])
                            answer = "".join(session.run_decode().texts).strip()
                        record = dict(id=case, tag=tag, sent=user, answer=answer)
                        with args.out.open("a") as out:
                            print(json.dumps(record, ensure_ascii=False), file=out)
                        print(case, tag, repr(answer), flush=True)
    finally:
        engine.close()


if __name__ == "__main__":
    main()
