import sys, time, litert_lm, os
sys.path.insert(0, sys.argv[1]); from cases import CASES
SYSTEM = open(sys.argv[2]).read()
model = "/tmp/claude-0/s/454307661184/scratchpad/gemma-lit/gemma-4-E2B-it.litertlm"
eng = litert_lm.Engine(model, backend=litert_lm.Backend.CPU(), max_num_tokens=4096, cache_dir="/tmp/claude-0/s/454307661184/scratchpad/gemma-cache")
for i,(t,lst) in enumerate(CASES):
    if os.environ.get('ONLY_IT') and not any(w in t.split() for w in ('che','il','di','per','non','devo','le','la','poi')): continue
    it = any(w in t.split() for w in ("che","il","di","per","non","devo","le","la","poi"))
    import os
    lang = ("Italian" if it else "English")
    user = "Existing categories: Work, Shopping, Ideas, Home\n\n" + (f"Voice note, in {lang}:\n" if os.environ.get("LANG_LINE") else "Voice note:\n") + t
    conv = eng.create_conversation(system_message=SYSTEM, sampler_config=litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0), max_output_tokens=500)
    t0=time.time(); r = conv.send_message(user); dt=time.time()-t0
    text = "".join(c.get("text","") for c in r["content"]) if isinstance(r, dict) else "".join(getattr(c,"text","") for c in r.contents)
    note = text.split("NOTE:",1)[-1].strip()
    bul = sum(1 for l in note.splitlines() if l.lstrip().startswith(("- ","* ")))
    ok = (bul >= 2) == lst
    print(f"--- [{i}] list={lst} bullets={bul} {'OK' if ok else 'WRONG'} ({dt:.1f}s)\n" + "\n".join("    "+l for l in text.strip().splitlines()))
    conv.close()
