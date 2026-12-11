import sys, time
sys.path.insert(0, "/home/user/InnerMonologue/tools")
from embedding_test import NOTES
import litert_lm
SYSTEM = open(sys.argv[1]).read()
eng = litert_lm.Engine("/tmp/claude-0/s/454307661184/scratchpad/gemma-lit/gemma-4-E2B-it.litertlm", backend=litert_lm.Backend.CPU(), max_num_tokens=4096, cache_dir="/tmp/claude-0/s/454307661184/scratchpad/gemma-cache")
days = ["Tuesday 9 December 2026", "Monday 8 December 2026", "Friday 5 December 2026", "Wednesday 3 December 2026", "Sunday 30 November 2026"]
# question, indices of the 5 notes retrieved (the right one may or may not be in them)
CASES = [
  ("When is the dentist?", [1, 7, 10, 18, 19]),
  ("quando devo andare dal dentista?", [1, 7, 10, 18, 19]),
  ("what should I buy for Giulia?", [2, 20, 9, 11, 12]),
  ("cosa devo portare al comune?", [7, 1, 6, 9, 23]),
  ("how much was the flight to Lisbon?", [12, 13, 22, 14, 7]),
  ("che cosa avevo detto sulla macchina?", [13, 3, 18, 12, 5]),
  ("what's the vet's phone number?", [19, 10, 17, 1, 18]),
  ("when does the insurance renew?", [22, 7, 5, 16, 6]),
  ("what's my sister's address?", [2, 20, 10, 8, 11]),
  ("a che ora è la riunione di condominio?", [6, 23, 14, 7, 3]),
]
for q, idx in CASES:
    ctx = "\n\n".join(f"[{n+1}] {days[n]}: {NOTES[i][0]}\n{NOTES[i][1]}" for n, i in enumerate(idx))
    user = f"Today: Thursday 11 December 2026\n\nNotes:\n{ctx}\n\nQuestion: {q}"
    c = eng.create_conversation(system_message=SYSTEM, sampler_config=litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0), max_output_tokens=200)
    t = time.time(); r = c.send_message(user); dt = time.time() - t
    print(f"--- {q} ({dt:.1f}s)\n    " + "".join(getattr(x, 'text', '') for x in r.contents).strip().replace("\n", "\n    "))
    c.close()
