import json, litert_lm
D = "/tmp/claude-0/s/454307661184/scratchpad/"
b2 = open(D + "g8/b2.txt").read()
V = ["So here is my recipe. Bread. Butter, salt, pepper, a slice of cheese. Meat, peas.",
     "So here is my recipe. Bread. Butcher salt, pepper, A slice of cheese.",
     "So here is my recipe: bread, butcher salt, pepper, a slice of cheese, meet peace.",
     "Here is my recipe. Bread. Butter. Salt. Pepper. A slice of cheese."]
engine = litert_lm.Engine(D + "gemma-lit/gemma-4-E2B-it.litertlm", backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
SC = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
for n in V:
    c = engine.create_conversation(system_message=b2, sampler_config=SC, max_output_tokens=512)
    a = "".join(x.get("text", "") for x in c.send_message("Existing categories: Personal Planning, Technical Discussion\n\nVoice note, in English:\n" + n)["content"]); c.close()
    print([l for l in a.splitlines() if l.startswith("TODOS")], n, flush=True)
