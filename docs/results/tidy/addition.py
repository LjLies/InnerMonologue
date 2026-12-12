import sys
import litert_lm
D = "/tmp/claude-0/s/454307661184/scratchpad/"
eng = litert_lm.Engine(D + "gemma-lit/gemma-4-E2B-it.litertlm", backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
SC = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
CASES = [
 ("Test dei pennarelli sul legno", "Idee", "I test dei pennarelli sul legno sono palissandro a sinistra, mogano scuro al centro, che è quello rossiccio, e noce scuro a destra.", "Mettimi tutto in forma di lista puntata."),
 ("Utterance End Detection", "Work", "While we are looking at whether an utterance seems to be ending and flashing the down button, we should also assess whether it is a question. If it is, we should hasten the automatic pressing of the dump button.", "The button is called Done, D-O-N-E, not down or dump."),
 ("Meeting Notes with Sara", "Work", "We agreed to move the launch to March. Sara will handle the press release, and I will do the website.", "Her name is spelled Sarah, with an h."),
 ("Aggiornamenti per il commercialista", "Lavoro", "Le cose da dire al commercialista:\n- La fattura di novembre è arrivata in ritardo.\n- Il rimborso dell'IVA non è ancora arrivato.", "Metti un titolo più breve, tipo Commercialista."),
 ("Lisbon trip in March", "Travel", "- Check flight prices from Milan: last time €120 with the bag.\n- Ask Marco for the name of the hotel near Alfama.", "Also, the hotel is booked for three nights, from the 14th."),
 ("Note for the doctor", "Health", "The pain started on Monday, it's worse in the morning, and the ibuprofen helps a bit.", "Translate it into Italian, it's for Dr Bianchi."),
 ("Libri da comprare", "Spesa", "- Il nome della rosa\n- Dune\n- Il nuovo libro di Zadie Smith", "No, Dune ce l'ho già, toglilo. Aggiungi Piranesi."),
 ("Reminder for the Transport Amy session", "Work", "Give the Transport Amy session information on the missing emoji.", "TransportAmi, one word, it's the app's name."),
]
system = open(sys.argv[1]).read()
for i, (title, cat, body, add) in enumerate(CASES):
    c = eng.create_conversation(system_message=system, sampler_config=SC, max_output_tokens=500)
    u = f"The note:\nTITLE: {title}\nCATEGORY: {cat}\nNOTE:\n{body}\n\nThe addition:\n{add}"
    a = "".join(x.get("text", "") for x in c.send_message(u)["content"]); c.close()
    print(f"--- [{i}] addition: {add}\n" + "\n".join("    | " + x for x in a.strip().splitlines()), flush=True)
