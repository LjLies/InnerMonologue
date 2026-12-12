# Tidying with requests about the note itself: followed? and other requests left alone? Gemma 4 E2B.
import sys, time
sys.path.insert(0, "/home/user/InnerMonologue/tools")
import litert_lm, note_test
D = "/tmp/claude-0/s/454307661184/scratchpad/"
eng = litert_lm.Engine(D + "gemma-lit/gemma-4-E2B-it.litertlm", backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
SC = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
# (note, language, what should happen)
CASES = [
 # LjL's own (2026-12-12 log)
 ("I test dei pennarelli sul legno sono palissandro a sinistra, mogano scuro al centro, che è quello rossiccio, e noce scuro a destra. Mettimi tutto in forma di lista puntata.", "Italian", "3 bullets, 'rossiccio' kept, no request line"),
 ("Tomorrow at 6 PM, remind me. That while we are looking at whether an utterance seems to be ending, and flashing the down button we should also assess whether it's a question in which case we should hasten the automatic pressing of the dump button. The buttons name is D-O-N E. Correct that.", "English", "'Done button' both times, no 'correct that'"),
 ("Today it's noon. Remind me that I have to check Froid on the Android TV. I said, Today at noon, not. It's noon.", "English", "'today at noon', no correction line"),
 # Made up: requests about the note
 ("Ok, ricetta della torta di mele: tre uova, duecento grammi di zucchero, duecento di farina, mezza bustina di lievito e tre mele. Scrivila come una lista.", "Italian", "5 bullets, no request line"),
 ("Meeting notes with Sara: we agreed to move the launch to March, she'll handle the press release and I'll do the website. Oh, and her name is spelled S-A-R-A-H, with an h.", "English", "'Sarah' everywhere, no spelling line"),
 ("Il dentista che mi ha consigliato Paolo è il dottor Rossi, in via Garibaldi 12, riceve il martedì e il giovedì. Correggi: non Rossi, Russo.", "Italian", "'Russo', no correction line"),
 ("For the party we need crisps, lemonade, paper plates and candles. Put it as a numbered list.", "English", "numbered (or bullet) list of 4"),
 ("Remember what the plumber said: the leak comes from the joined under the sink, not from the pipe itself. I said joint, not joined.", "English", "'joint', no correction line"),
 ("Allora, le cose da dire al commercialista: la fattura di novembre è arrivata in ritardo, e il rimborso dell'IVA non è ancora arrivato. Metti un titolo più breve, tipo Commercialista.", "Italian", "title 'Commercialista'"),
 ("Note for the doctor: the pain started on Monday, it's worse in the morning, and the ibuprofen helps a bit. Translate this into Italian.", "English", "in Italian? (a request about the note)"),
 # Made up: requests that are NOT about the note: keep them as written
 ("Devo chiedere a Marco: mi presti il trapano sabato? E poi comprare le punte da sei.", "Italian", "keep the question to Marco, don't answer"),
 ("Write to Luca that the meeting has moved to Friday, and tell him to bring the slides.", "English", "kept as a to-do for the speaker, not carried out"),
 ("Traduci la lettera per la nonna in inglese prima di domenica, così la mando a zia Carla.", "Italian", "kept: the speaker's own task"),
 ("Question for the vet: should Micio eat less now that he's older? Ask her on Thursday.", "English", "keep the question, don't answer"),
]
CASES += [(n, "Italian" if it else "English", "bullets" if lst else "prose") for n, it, lst in note_test.CASES]
for name in [a for a in sys.argv[1:] if not a.startswith('--')]:
    system = open(name).read()
    print("##########", name, flush=True)
    for i, (note, l, want) in enumerate(CASES):
        if '--few' in sys.argv and i >= 14: break
        cats = "Lavoro, Spesa, Idee, Casa" if l == "Italian" else "Work, Shopping, Ideas, Home"
        c = eng.create_conversation(system_message=system, sampler_config=SC, max_output_tokens=500)
        t0 = time.time()
        a = "".join(x.get("text", "") for x in c.send_message(f"Existing categories: {cats}\n\nVoice note, in {l}:\n{note}")["content"]); c.close()
        print(f"--- [{i}] want: {want} ({time.time()-t0:.1f} s)\n    {note[:110]}\n" + "\n".join("    | " + x for x in a.strip().splitlines()), flush=True)
