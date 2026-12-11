import time, litert_lm
eng = litert_lm.Engine("/tmp/claude-0/s/454307661184/scratchpad/gemma-lit/gemma-4-E2B-it.litertlm", backend=litert_lm.Backend.CPU(), max_num_tokens=4096, cache_dir="/tmp/claude-0/s/454307661184/scratchpad/gemma-cache")
S = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
system = open("../actions/p12.txt").read()
conv = eng.create_conversation(system_message=system, sampler_config=S)
import inspect; print(inspect.signature(conv.render_message_to_string))
u = conv.render_message_to_string({"role":"user","content":"HELLO"})
print(repr(u[:300])); print(repr(u[-200:]))
