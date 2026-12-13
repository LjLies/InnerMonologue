# G8 desktop test: today's two requests (tidy + to-dos/reminders, method F) against one merged
# request (m1: rules; m2: rules and examples), on LjL's real notes and the made-up cases.
# Gemma 4 E2B, LiteRT-LM, CPU, greedy. Writes one JSON line per note and variant to out.jsonl.
import json, re, sys, time, os
sys.path.insert(0, os.path.dirname(__file__))
import litert_lm, note_test, action_test
D = "/tmp/claude-0/s/454307661184/scratchpad/"
LANG = {"it": "Italian", "en": "English", "fr": "French", "de": "German"}
IT = re.compile(r"\b(ricord|devo|domani|allora|che|il|la|di|fatto|mia|oggi|avvisami|idea per)\b", re.I)
cases = []  # (id, note, language name or None, list expected, expected actions or None)
for i, (lang, n) in enumerate(json.load(open(D + "g8/real.json"))):
    cases.append((f"real-{i}", n, lang, None, None))
TL = [
 ("Ricordami fra tre quarti d'ora che la vita è breve. Ricordamelo ancora.", "it", False),
 ("Ricordami di fare una prova domani alle 6 di sera.", "it", False),
 ("Ricordami di fare un'altra prova fra un'ora e mezza.", "it", False),
 ("Ricordami di fare un'altra prova il 20 dicembre.", "it", False),
 ("Ho fatto un'altra prova.", "it?", False),
 ("Ricordami che fallire alle 7 meno 10.", "it", False),
 ("Remind me to test again in three days.", "en", False),
 ("Remind me to test in English as well as 6 PM.", "en", False),
 ("Tell my psychologist that perhaps my one reason why I get so anxious and have racing thoughts about finishing programs is because I'm scared of for of forgetting the ideas I've had, even though when I recorded them using this very app, I caused a sleepless night, so I'm not sure.", "en", False),
 ("Devo chiamare il commercialista per la dichiarazione dei redditi, entro fine mese.", "it", False),
 ("Idea per l'app: quando il telefono è in tasca, vibrare una volta sola alla fine.", "it", False),
 ("Comprare lampadine, colla vinilica e due prolunghe.", "it", True),
 ("Mi ha chiamato Giulia, sta bene, il bambino è nato ieri sera, si chiama Tommaso.", "it", False),
 ("Rappelle-moi d'appeler le plombier demain matin.", "fr", False),
 ("Ich muss morgen die Winterreifen wechseln lassen.", "de", False),
 ("Nota veloce: il codice del cancello è 4 4 1 9.", "it", False),
 ("Ricordami domani di portare il libro a Sara. E anche le chiavi.", "it", None),
] + [(n, "it" if it else "en", l) for n, it, l in note_test.CASES]
for i, (n, lang, listed) in enumerate(TL):
    cases.append((f"tidy-{i}", n, LANG.get(lang), listed, None))
for i, (n, exp) in enumerate(action_test.CASES):
    cases.append((f"act-{i}", n, "Italian" if len(IT.findall(n)) >= 2 else "English", None, exp))
seen = set(); uniq = []
for c in cases:
    if c[1] not in seen: seen.add(c[1]); uniq.append(c)
cases = uniq
COUNT = {}
if os.environ.get("SUBSET"):  # the focused set, with the number of reminders expected
    sub = json.load(open(D + "g8/subset.json"))
    cases = [tuple(c[:5]) for c in sub]; COUNT = {c[0]: c[5] for c in sub}
if os.environ.get("EXTRA"):  # the other made-up cases, from extra_cases.json
    cases = [tuple(c) for c in json.load(open(D + "g8/extra_cases.json"))]
only = sys.argv[1:]  # variants to run
variants = only or ["base", "m1", "m2"]
tidy, actF, m1, m2, m0, mN, b0, bN, bT, bA, bI, b2, b3 = (open(D + "g8/" + f).read() for f in ("tidy.txt", "actF.txt", "m1.txt", "m2.txt", "m0.txt", "mN.txt", "b0.txt", "bN.txt", "bT.txt", "bA.txt", "bI.txt", "b2.txt", "b3.txt"))
engine = litert_lm.Engine(D + "gemma-lit/gemma-4-E2B-it.litertlm", backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
SC = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
def ask(system, user):
    c = engine.create_conversation(system_message=system, sampler_config=SC, max_output_tokens=1024)
    t = time.time()
    a = "".join(x.get("text", "") for x in c.send_message(user)["content"]); c.close()
    return a, time.time() - t
CATS = "Existing categories: Personal Planning, Technical Discussion\n\n"
done = {(json.loads(l)["id"], json.loads(l)["variant"]) for l in open(D + "g8/out.jsonl")} if os.path.exists(D + "g8/out.jsonl") else set()
out = open(D + "g8/out.jsonl", "a")
print(len(cases), "cases", flush=True)
for cid, note, lang, listed, exp in cases:
    head = f"Voice note, in {lang}:\n" if lang else "Voice note:\n"
    for v in variants:
        if (cid, v) in done: continue
        r = {"id": cid, "variant": v, "lang": lang, "listed": listed, "expected": exp, "note": note}
        if v == "base":
            r["tidy"], r["t_tidy"] = ask(tidy, CATS + head + note)
            r["actions"], r["t_act"] = ask(actF, head + note)
        else:
            r["tidy"], r["t_tidy"] = ask({"m1": m1, "m2": m2, "m0": m0, "mN": mN, "b0": b0, "bN": bN, "bT": bT, "bA": bA, "bI": bI, "b2": b2, "b3": b3}[v], CATS + head + note)
        out.write(json.dumps(r, ensure_ascii=False) + "\n"); out.flush()
        print(cid, v, round(r["t_tidy"], 1), round(r.get("t_act", 0), 1), flush=True)
