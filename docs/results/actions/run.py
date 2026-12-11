import sys, time, litert_lm, importlib.util
sys.path.insert(0, sys.argv[1]); from cases import CASES, TODOS
SYSTEM = open(sys.argv[2]).read()
model = "/tmp/claude-0/s/454307661184/scratchpad/gemma-lit/gemma-4-E2B-it.litertlm"
eng = litert_lm.Engine(model, backend=litert_lm.Backend.CPU(), max_num_tokens=4096, cache_dir="/tmp/claude-0/s/454307661184/scratchpad/gemma-cache")
only = [int(x) for x in sys.argv[3:]]
for i,(t,exp) in enumerate(CASES):
    system = SYSTEM
    if only and i not in only: continue
    import os
    todos = "(none)" if os.environ.get("EMPTY") else "\n".join(f"{n+1}. {x}" for n,x in enumerate(TODOS))
    user = (f"Voice note:\n{t}\n\nOpen to-dos (only for DONE):\n{todos}" if "ORDER2" in system else f"Open to-dos:\n{todos}\n\n" + ("Voice note, said on Thursday 10 December 2026 at 15:20:" if "said on" in system else "Voice note, said at 15:20:" if "said at" in system else "Voice note:") + f"\n{t}")
    system = system.replace("ORDER2\n","")
    conv = eng.create_conversation(system_message=system, sampler_config=litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0), max_output_tokens=300)
    t0=time.time(); r = conv.send_message(user); dt=time.time()-t0
    text = "".join(getattr(c,"text","") for c in r.contents) if hasattr(r,"contents") else ("".join(c.get("text","") for c in r["content"]) if isinstance(r, dict) else str(r))
    print(f"--- [{i}] {t}\n    expect: {exp}  ({dt:.1f}s)\n" + "\n".join("    "+l for l in text.strip().splitlines()))
    conv.close()
