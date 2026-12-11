import sys
sys.argv = ["x", "/tmp/claude-0/s/454307661184/scratchpad/gemma-lit/gemma-4-E2B-it.litertlm"]
exec(open("chain.py").read().split("cases = ")[0])
for f in ("actions.txt", "actions-said.txt"):
    system = open(f).read()
    for l, note in [("Italian", "Ricordami di controllare il modello fra tre quarti d'ora."),
                    ("Italian", "Ricordami di ricontrollare un'altra volta tra tre quarti d'ora."),
                    ("Italian", "Ricordami di provare per l'ennesima volta fra tre quarti d'ora."),
                    ("English", "Remind me to check the model in three quarters of an hour."),
                    ("English", "Remind me to try again for the umpteenth time in three quarters of an hour."),
                    ("Italian", "Ricordami di controllare il modello fra 45 minuti.")]:
        a = ask(system, f"Open to-dos:\n(none)\n\nVoice note, in {l}:\n{note}")
        print(f, "|", note[:45], "->", a.replace("\n", " / "), flush=True)
