# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""Run the public follow-up cases from a scratch directory with gemma.litertlm."""
import json
from pathlib import Path

import litert_lm

from evaluate import variants

CASES = [
    ("roof", "English", "Tell my landlord about the leaking roof. Do something about it."),
    ("school", "English", "Tell my teacher about the bullying at school. Do something about it."),
    ("street", "English", "Tell the city council about the dangerous crossing. Do something about it."),
    ("jump", "English", "Tell the repair shop about the skipping chain. Do something about it."),
    ("explicit", "English", "I need to tell my landlord about the leaking roof and I need to do something about it."),
    ("unknown", "English", "I need to do something about it."),
    ("durable", "English", "Our roof leaks. I must do something about it."),
    ("reminder", "English", "Tell my landlord about the leaking roof. Remind me tomorrow at ten to do something about it."),
    ("italian", "Italian", "Devo dire al proprietario che il tetto perde. Devo fare qualcosa per questo."),
]


def main():
    sampler = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
    engine = litert_lm.Engine(
        str(Path("gemma.litertlm").resolve()),
        backend=litert_lm.Backend.CPU(),
        max_num_tokens=4096,
        cache_dir=str(Path("cache").resolve()),
    )
    try:
        for case, language, transcript in CASES:
            user = f"Voice note, in {language}:\n{transcript}"
            for variant, system in variants.items():
                with engine.create_conversation(system_message=system, sampler_config=sampler) as conversation:
                    response = conversation.send_message({"role": "user", "content": user})
                print(json.dumps(dict(
                    id=case, variant=variant, language=language, transcript=transcript, response=response,
                ), ensure_ascii=False), flush=True)
    finally:
        engine.close()


if __name__ == "__main__":
    main()
