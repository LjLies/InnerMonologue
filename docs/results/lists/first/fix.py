# The recipe note LjL tried (13 Dec): ingredients only named were counted as 3 to-dos, and the
# to-do request then wrote "Buy ..." for each. Current wording (b2, actF) against a rule that
# needs words saying so (c1, actG). Gemma 4 E2B, CPU, greedy.
import json, re, sys, time, os
import litert_lm
D = "/tmp/claude-0/s/454307661184/scratchpad/"
b2 = open(D + "g8/b2.txt").read(); actF = open(D + "g8/actF.txt").read()
OLD_T = 'each counted once: "I need batteries, a ladder and some glue" is 3.'
NEW_T = OLD_T + ' Count only what comes with words that say so ("I need", "I have to", "buy", "devo", "mi serve", "comprare"); things only named, with nothing saying they are to be done, bought or got, are not to-dos.'
assert OLD_T in b2; c1 = b2.replace(OLD_T, NEW_T)
OLD_A = 'Not what goes in a REMIND.'
NEW_A = OLD_A + ' Write only what the speaker said to do: never add a verb such as "buy" or "get" to things only named.'
assert OLD_A in actF; actG = actF.replace(OLD_A, NEW_A, 1)
open(D + "fix/c1.txt", "w").write(c1); open(D + "fix/actG.txt", "w").write(actG)
CASES = [  # id, language, note, to-dos expected
 ("ljl", "English", "So here is my recipe. Bread. Butcher salt, pepper, A slice of cheese. Meet Peace.", 0),
 ("soup", "English", "Ingredients for the soup: carrots, two potatoes, an onion, some celery.", 0),
 ("pesto", "Italian", "Ricetta del pesto: basilico, pinoli, aglio, parmigiano e olio.", 0),
 ("garage", "English", "Things in the garage: the drill, two ladders, a box of tiles.", 0),
 ("torta", "Italian", "Ok, ricetta della torta di mele: tre uova, duecento grammi di zucchero, duecento di farina, mezza bustina di lievito, tre mele. Scrivila come una lista.", 0),
 ("need", "English", "I need to buy bread, butter and two lemons.", 3),
 ("devo", "Italian", "Devo comprare il pane, il latte e le uova.", 3),
 ("comprare", "Italian", "Comprare lampadine, colla vinilica e due prolunghe.", 3),
 ("shopping", "English", "Shopping list: bread, milk, eggs.", 3),
 ("party", "English", "For the party we need crisps, lemonade, paper plates and candles. Put it as a numbered list.", 4),
]
engine = litert_lm.Engine(D + "gemma-lit/gemma-4-E2B-it.litertlm", backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
SC = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
def ask(system, user):
    c = engine.create_conversation(system_message=system, sampler_config=SC, max_output_tokens=1024)
    a = "".join(x.get("text", "") for x in c.send_message(user)["content"]); c.close(); return a
CATS = "Existing categories: Personal Planning, Technical Discussion\n\n"
out = open(D + "fix/out.jsonl", "a")
for cid, lang, note, exp in CASES:
    head = f"Voice note, in {lang}:\n"
    r = {"id": cid, "expected": exp, "note": note}
    for v, p in (("b2", b2), ("c1", c1)):
        r[v] = ask(p, CATS + head + note)
    for v, p in (("actF", actF), ("actG", actG)):
        r[v] = ask(p, head + note)
    out.write(json.dumps(r, ensure_ascii=False) + "\n"); out.flush(); print(cid, flush=True)
