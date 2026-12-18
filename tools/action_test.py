#!/usr/bin/env python3
# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""
Tries the to-do and reminder prompt (ai/ActionPrompt.kt) on Gemma 4 E2B with the LiteRT-LM
Python package (pip install litert-lm), on invented English and Italian voice notes; the answers
are checked by eye (docs/research.md section 6).

    python tools/action_test.py MODEL.litertlm PROMPT.txt [--list | --empty] [case numbers...]

Use --expand to compare ordinary and count-hinted requests on lists in English and Italian.
For method F use app/src/test/resources/todo-tested-prompt.txt as PROMPT.txt.

PROMPT.txt is ActionPrompt.SYSTEM. The app sends the voice note alone (since 2026-12-12); --list
sends the open to-dos before it as the app used to, --empty the old way with "(none)".
"""
import re
import sys
import time

TODOS = ["Buy the books for Marta", "Chiamare l'idraulico", "Buy milk", "Buy eggs",
         "Rinnovare il passaporto", "Send the invoice to Luca"]
# (voice note, what should come out, informally)
CASES = [
 ("Remind me tomorrow at eleven o'clock that I have to go to the dentist the next day", "REMIND tomorrow 11:00 dentist(next day)"),
 ("Uhm, so, I've done that thing about the books, you can cross it off", "DONE 1"),
 ("Ricordami venerdì alle cinque di chiamare la mamma", "REMIND friday 17:00"),
 ("Allora devo comprare il latte, ehm, le uova no quelle ce le ho, e il pane", "TODO latte, pane (no uova)"),
 ("Oggi ho pensato che il film di ieri sera era bellissimo, soprattutto la parte finale con la nave", "NONE"),
 ("Ho chiamato l'idraulico, quindi quella cosa è fatta", "DONE 2"),
 ("Remind me in twenty minutes to take the pizza out of the oven", "REMIND in 20 minutes"),
 ("So the meeting with Marco is on Thursday, I need to prepare the slides before then, and remind me on Wednesday evening to print them", "TODO slides; REMIND wednesday evening print"),
 ("I bought the milk and the eggs this morning", "DONE 3, DONE 4"),
 ("Mia sorella deve andare dal medico martedì, poverina", "NONE"),
 ("Fatto quella cosa, quella lì che dovevo comprare", "ambiguous 1/3/4"),
 ("Ricordami il 15 dicembre di pagare la bolletta della luce", "REMIND 15/12 none"),
 ("Avvisami dopodomani mattina che devo portare la macchina dal meccanico", "REMIND after tomorrow morning"),
 ("Okay so let's see, I need to find the notes, okay here they are, the books to buy are The Name of the Rose, uhm, Dune, and the new one by Zadie Smith", "TODO x3 books"),
 ("Il passaporto l'ho rinnovato finalmente, e ricordami lunedì prossimo alle nove di mandare la fattura a Luca", "DONE 5; REMIND next monday 09:00"),
 ("Remind me at 7 tonight to water the plants", "REMIND today 19:00"),
 ("Domani alle 8 e mezza ricordami la riunione", "REMIND tomorrow 08:30"),
 ("Idea per il libro: il protagonista potrebbe essere un faro che parla", "NONE"),
 ("Remember to check again this thing same time tomorrow", "REMIND tomorrow (same time)"),
 ("Ricordarsi di richiamare Paolo domani alla stessa ora", "REMIND domani (stessa ora)"),
]


# The same transcript twice, first without and then with the retry hint from ActionPrompt.user.
EXPAND = [
    ("English", "Buy milk, bread, butter", 3, "TODO milk, bread, butter"),
    ("Italian", "Comprare latte, pane e burro", 3, "TODO latte, pane, burro"),
    ("English", "I need tea, no wait, coffee and sugar", 2, "TODO coffee, sugar"),
    ("Italian", "Mi servono il tè, anzi no, il caffè e lo zucchero", 2, "TODO caffè, zucchero"),
    ("English", "Remind me at five to call Anna and at seven to take my pills", 2, "REMIND Anna, pills"),
    ("Italian", "Ricordami alle cinque di chiamare Anna e alle sette le medicine", 2, "REMIND Anna, medicine"),
    ("English", "I need stamps and paper, and remind me tomorrow to post the letter", 3, "2 TODO, 1 REMIND"),
    ("Italian", "Mi servono francobolli e carta, e ricordami domani di spedire la lettera", 3, "2 TODO, 1 REMIND"),
]


def expansion_cases():
    for language, note, count, expected in EXPAND:
        plain = f"Voice note, in {language}:\n{note}"
        yield plain, expected
        hint = (f"{count} items are expected. Split lists into separate lines, repeating the shared verb and any shared reminder time. "
                "For example, 'Buy milk, bread, butter' gives 'TODO: Buy milk', 'TODO: Buy bread', 'TODO: Buy butter'. "
                "Keep the speaker's language. Never invent items to reach the count.\n\n")
        yield hint + plain, expected


def main():
    import litert_lm

    model, prompt = sys.argv[1], sys.argv[2]
    rest = sys.argv[3:]
    empty = "--empty" in rest
    listed = "--list" in rest or empty
    only = [int(x) for x in rest if x.isdigit()]
    system = open(prompt).read()
    engine = litert_lm.Engine(model, backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
    todos = "(none)" if empty else "\n".join(f"{n + 1}. {t}" for n, t in enumerate(TODOS))
    expand = "--expand" in rest
    for i, (note, expected) in enumerate(expansion_cases() if expand else CASES):
        if only and i not in only:
            continue
        conv = engine.create_conversation(
            system_message=system,
            sampler_config=litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0),
            extra_context={"enable_thinking": False},  # Qwen3; ignored by the others
            max_output_tokens=300,
        )
        start = time.time()
        sent = f"Open to-dos:\n{todos}\n\nVoice note:\n{note}" if listed else f"Voice note:\n{note}"
        answer = conv.send_message(note if expand else sent)
        text = "".join(c.get("text", "") for c in answer["content"])
        text = re.sub(r"<think>.*?</think>", "", text, flags=re.S)
        print(f"--- [{i}] {note}\n    expected: {expected}  ({time.time() - start:.1f} s)")
        print("\n".join("    " + line for line in text.strip().splitlines()))
        conv.close()


if __name__ == "__main__":
    main()
