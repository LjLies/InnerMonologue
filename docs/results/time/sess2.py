import sys, time, litert_lm
sys.path.insert(0, "../actions"); from cases import CASES, TODOS
eng = litert_lm.Engine("/tmp/claude-0/s/454307661184/scratchpad/gemma-lit/gemma-4-E2B-it.litertlm", backend=litert_lm.Backend.CPU(), max_num_tokens=4096, cache_dir="/tmp/claude-0/s/454307661184/scratchpad/gemma-cache")
S = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
system = open("../actions/p12.txt").read()
todos = "\n".join(f"{n+1}. {x}" for n,x in enumerate(TODOS))
def txt(r): return "".join(c.get("text","") for c in r["content"]).strip()
def render(c, user): return c.render_message_to_string({"role":"user","content":user})
r0 = eng.create_conversation(system_message=system, sampler_config=S)
a, b = render(r0, "A"), render(r0, "B")
n = 0
while a[n] == b[n]: n += 1
preface = a[:n]
t = time.time(); base = eng.create_session(sampler_config=S, max_output_tokens=300); base.run_prefill([preface]); print(f"prefill preface: {time.time()-t:.2f}s")
same = 0; tf = tc = 0
for note, _ in CASES:
    user = f"Open to-dos:\n{todos}\n\nVoice note:\n{note}"
    c = eng.create_conversation(system_message=system, sampler_config=S, max_output_tokens=300)
    t = time.time(); want = txt(c.send_message(user)); tf += time.time()-t; c.close()
    full = render(r0, user); assert full.startswith(preface)
    s = base.clone(); t = time.time(); s.run_prefill([full[len(preface):]])
    got = "".join(x for x in s.run_decode().texts).strip() if hasattr(s.run_decode, "__call__") else ""
    tc += time.time()-t; s.close()
    same += want == got
    if want != got: print("DIFF", repr(want), "|", repr(got))
print(f"same {same}/{len(CASES)}; fresh {tf/len(CASES):.2f}s, cached {tc/len(CASES):.2f}s per note")
