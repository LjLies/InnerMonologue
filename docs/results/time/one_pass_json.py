import sys, re, json
sys.argv = ["x", "/tmp/claude-0/s/454307661184/scratchpad/gemma-lit/gemma-4-E2B-it.litertlm"]
exec(open("chain.py").read().split("cases = ")[0])
system = open("actions-json.txt").read()
cases = [(NOTES[lang(e)].format(e=e), NAMES[lang(e)], w) for e, w in T.CASES + [("in three quarters of an hour", "2026-12-10 16:05")]]
cases += [(n, "Italian", "2026-12-10 16:05") for n in ["Ricordami di controllare il modello fra tre quarti d'ora.", "Ricordami di ricontrollare un'altra volta tra tre quarti d'ora.", "Ricordami di provare per l'ennesima volta fra tre quarti d'ora."]]
right = 0
for note, l, want in cases:
    a = ask(system, f"Open to-dos:\n(none)\n\nVoice note, in {l}:\n{note}", 120)
    m = re.search(r"REMIND:\s*(\{.*?\})", a, re.S)
    try: got = T.resolve(json.loads(re.sub(r':\s*(\d{1,2}:\d{2})', r': "\1"', m.group(1))))
    except Exception: got = "bad"
    right += got == want
    if got != want: print("XX", note[:60], "|", a.replace("\n", " / ")[:150], flush=True)
print("ONE PASS JSON:", right, "of", len(cases), flush=True)
