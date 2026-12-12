import sys, litert_lm
D = "/tmp/claude-0/s/454307661184/scratchpad/"
eng = litert_lm.Engine(D + "gemma-lit/gemma-4-E2B-it.litertlm", backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
SC = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
system = open("V1.txt").read()
for l, n in [("English", "Remind me in 3 days to call Anna."), ("English", "In three days remind me to pay the rent."),
             ("Italian", "Ricordami tra tre giorni di chiamare Anna."), ("Italian", "Fra una settimana ricordami di rinnovare l'abbonamento."),
             ("English", "Remind me in two weeks to book the dentist."), ("English", "Remind me in 10 days at 5 pm to send the invoice."),
             ("Italian", "Tra quattro giorni alle nove ricordami la visita."), ("French", "Rappelle-moi dans trois jours d'appeler Anna."),
             ("English", "Remind me next week to check the boiler."), ("English", "Remind me in a day or two to water the plants.")]:
    c = eng.create_conversation(system_message=system, sampler_config=SC, max_output_tokens=120)
    a = "".join(x.get("text", "") for x in c.send_message(f"Voice note, in {l}:\n{n}")["content"]); c.close()
    print(n, "=>", a.strip().replace("\n", " / "), flush=True)
