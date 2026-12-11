import litert_lm, sys
sys.argv=[0,"."]
exec(open("run.py").read().split("model = ")[0].replace("sys.path.insert(0, sys.argv[1]); from cases import CASES, TODOS","").replace("SYSTEM = open(sys.argv[2]).read()",""))
eng = litert_lm.Engine("/tmp/claude-0/s/454307661184/scratchpad/gemma-lit/gemma-4-E2B-it.litertlm", backend=litert_lm.Backend.CPU(), max_num_tokens=4096, cache_dir="/tmp/claude-0/s/454307661184/scratchpad/gemma-cache")
for sysm in [None, "Use the when_is tool to work out dates and times. Never work them out yourself."]:
  for q in ["What time will it be in a quarter of an hour?", "Remind me the day after tomorrow in the morning to call Anna. When is that exactly?"]:
    calls.clear()
    conv = eng.create_conversation(system_message=sysm, tools=[when_is], sampler_config=litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0), max_output_tokens=200)
    r = conv.send_message(q)
    print(sysm is not None, q, "\n  calls:", calls, "\n  ", str(r)[:400])
    conv.close()
