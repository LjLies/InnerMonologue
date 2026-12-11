# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
import sys, re, json, time
sys.path.insert(0, "/home/user/InnerMonologue/tools")
import time_test as T, litert_lm
eng = litert_lm.Engine(sys.argv[1], backend=litert_lm.Backend.CPU(), max_num_tokens=2048)
NOTES = {"it": "Ricordami {e} di chiamare Anna.", "de": "Erinnere mich {e} daran, Anna anzurufen.",
         "fr": "Rappelle-moi {e} d'appeler Anna.", "es": "Recuérdame {e} llamar a Anna.", "en": "Remind me {e} to call Anna."}
def lang(e):
    if re.search(r"[äöüß]|morgen|einer|heute|nächsten", e): return "de"
    if re.search(r"demain|dans|vendredi à|à midi", e): return "fr"
    if re.search(r"mañana|dentro|sábado|esta noche", e): return "es"
    if re.search(r"domani|venerdì|tra |fra |il 15|lunedì|stasera|sabato|dopodomani", e): return "it"
    return "en"
right = 0; t0 = time.time()
for e, want in T.CASES:
    note = NOTES[lang(e)].format(e=e)
    c = eng.create_conversation(system_message=T.json_system(), sampler_config=litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0), max_output_tokens=60)
    a = c.send_message(f"Voice note: {note}\nReminder: call Anna")
    text = "".join(x.get("text", "") for x in a["content"])
    m = re.search(r"\{.*\}", text, flags=re.S)
    try: call = json.loads(m.group(0)) if m else None
    except ValueError: call = None
    got = T.resolve(call) if isinstance(call, dict) else "not JSON " + text[:50]
    ok = got == want; right += ok
    if not ok: print("WRONG", e, got, want, call, flush=True)
    c.close()
print(right, "of", len(T.CASES), f"{(time.time()-t0)/len(T.CASES):.1f} s")
