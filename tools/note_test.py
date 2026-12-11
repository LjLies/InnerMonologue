#!/usr/bin/env python3
# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""
Tries the tidying prompt (ai/NotePrompt.kt) on Gemma 4 E2B with the LiteRT-LM Python package
(pip install litert-lm): does it write prose as prose and lists as lists? (docs/research.md
section 2, "Bullets").

    python tools/note_test.py MODEL.litertlm PROMPT.txt

PROMPT.txt is NotePrompt.system() with the default style.
"""
import re
import sys
import time

import litert_lm

# (voice note, Italian?, should it be a bullet list?)
CASES = [
    ("allora niente, oggi ho parlato con Marco al bar e mi ha raccontato che ha lasciato il lavoro in banca, ehm, perché non ce la faceva più con gli orari, e adesso vuole aprire un laboratorio di ceramica con sua sorella. Mi è sembrato contento, cioè molto più tranquillo dell'ultima volta. Mi ha detto di passare a trovarlo quando aprono, forse a marzo.", True, False),
    ("so I was thinking about why the sourdough didn't rise this time, and I think it's because the kitchen was colder, like sixteen degrees instead of twenty, and the starter was maybe a bit old too, I fed it two days before instead of the night before. Next time I should probably feed it the night before and leave the dough near the radiator.", False, False),
    ("mi è venuta un'idea per il racconto, ehm, il protagonista è un guardiano del faro che riceve lettere da qualcuno che non esiste, cioè le lettere arrivano ma il mittente è morto da trent'anni, e alla fine si scopre che le scrive lui stesso nel sonno. Potrebbe essere ambientato in Sardegna, vicino a Capo Caccia.", True, False),
    ("ok so today's meeting with the landlord went fine, he said the boiler will be replaced next week, probably Wednesday, and that the rent stays the same until June. He was actually quite nice about the leak, he said it wasn't our fault and he'll pay for the ceiling repair too.", False, False),
    ("non so, mi sento un po' giù in questi giorni, forse è il buio, alle cinque è già notte, e non sto uscendo quasi mai. Dovrei fare più passeggiate la mattina quando c'è il sole, anche solo mezz'ora.", True, False),
    ("remember that the wifi password at grandma's is the name of her first dog, Bobby, then the year she moved there, nineteen seventy-eight, all together, capital B.", False, False),
    ("allora devo comprare il latte, le uova, il pane integrale, anzi no il pane normale, e poi la carta igienica e il detersivo per i piatti.", True, True),
    ("books I want to read: The Remains of the Day by Ishiguro, then uhm Piranesi, the one by Susanna Clarke, and the new Le Guin collection, and maybe Middlemarch but that one's long.", False, True),
    ("per montare la mensola, prima fai i buchi col trapano punta da sei, poi metti i tasselli, poi avviti le staffe e alla fine appoggi la mensola e la fissi con le viti piccole da sotto.", True, True),
    # A real note (LjL, 2026-12-11): the recogniser's full stops fall where the speaker paused
    ("Try to remember what was The session hand off I was thinking I do from Claude where there was something in an older session. That was compacted but is still there in the text that I want a new session to do after it learns about it. And it was something I held off. For a while as the session was doing other stuff.", False, False),
]


def main():
    model, prompt = sys.argv[1], sys.argv[2]
    system = open(prompt).read()
    engine = litert_lm.Engine(model, backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
    right = 0
    for i, (note, italian, listed) in enumerate(CASES):
        categories = "Lavoro, Spesa, Idee, Casa" if italian else "Work, Shopping, Ideas, Home"
        conv = engine.create_conversation(
            system_message=system,
            sampler_config=litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0),
            extra_context={"enable_thinking": False},  # Qwen3; ignored by the others
            max_output_tokens=500,
        )
        start = time.time()
        answer = conv.send_message(f"Existing categories: {categories}\n\nVoice note:\n{note}")
        text = "".join(c.get("text", "") for c in answer["content"])
        text = re.sub(r"<think>.*?</think>", "", text, flags=re.S)
        body = text.split("NOTE:", 1)[-1]
        bullets = sum(1 for line in body.splitlines() if line.lstrip().startswith(("- ", "* ")))
        ok = (bullets >= 2) == listed
        right += ok
        print(f"--- [{i}] list={listed} bullets={bullets} {'ok' if ok else 'WRONG'} ({time.time() - start:.1f} s)")
        print("\n".join("    " + line for line in text.strip().splitlines()))
        conv.close()
    print(f"{right} of {len(CASES)} right")


if __name__ == "__main__":
    main()
