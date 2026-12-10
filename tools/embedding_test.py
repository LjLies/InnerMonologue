# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""Retrieval test for embedding models on voice-note-like notes (Italian and English).

Usage (pip install litert-lm): python tools/embedding_test.py MODELS_DIR
MODELS_DIR holds embeddinggemma-2-text-270m.litertlm and Vela-1.0-Encoder-307M-Embedding_fp16.litertlm
(from litert-community on Hugging Face). Results of 2026-12-10: docs/research.md §2.
Each query should find one note; queries paraphrase the note without its key words where
possible, some across languages. Reports top-1, recall@3 and MRR per configuration, and the
keyword baseline (SQLite FTS4 prefix AND, like the app's current search).
"""
import sqlite3, sys, time, re
import litert_lm

NOTES = [
    ("Note sul giardino", "Le piante di pomodoro l'anno scorso si sono ammalate: forse peronospora, forse troppa acqua.\n- Comprare un fungicida a base di rame.\n- Spostare l'orto verso il muro, dove c'è più sole.\n- Comprare una prolunga da 15 metri per il tubo dell'acqua.\n- Piantare il basilico vicino ai pomodori.\n- Potare la rosa prima della fine di febbraio."),
    ("Spostare l'appuntamento dal dentista", "Chiamare il dentista per spostare l'appuntamento a martedì prossimo. Chiedere anche il preventivo per la pulizia."),
    ("Regalo per Giulia", "Idee per il compleanno di Giulia:\n- un corso di ceramica;\n- un libro di Calvino.\nBudget massimo 60 euro."),
    ("Lavatrice rumorosa", "La lavatrice fa un rumore forte durante la centrifuga. Controllare il filtro; se continua, chiamare il tecnico."),
    ("Zuppa di lenticchie della nonna", "Soffritto di cipolla, carota e sedano, poi le lenticchie e una foglia di alloro. Cuocere 40 minuti a fuoco basso."),
    ("Bolletta troppo alta", "La bolletta della luce di novembre è molto più alta del solito. Confrontare le tariffe di altri fornitori."),
    ("Riunione di condominio", "Giovedì alle 21 riunione condominiale: si decide se sostituire l'ascensore, con una quota straordinaria."),
    ("Rinnovo carta d'identità", "La carta d'identità scade: prenotare l'appuntamento al comune e portare due fototessere."),
    ("Camminare al mattino", "Mi sento più sereno quando cammino al mattino presto. Provare ad alzarmi alle 6 per qualche settimana."),
    ("Spesa", "- Latte\n- Pane integrale\n- Uova\n- Caffè\n- Detersivo per i piatti"),
    ("Pastiglia della mamma", "Ricordare alla mamma di prendere la pastiglia per la pressione dopo cena."),
    ("Libro consigliato da Paolo", "Paolo mi ha consigliato di leggere \"Il nome della rosa\"."),
    ("Lisbon trip in March", "- Check flight prices from Milan: last time €120 with the bag.\n- Ask Marco for the name of the hotel near Alfama.\n- Check the ID card.\n- Visit the Bertrand bookshop.\n- Day trip to Sintra if the weather is fine."),
    ("Rear tyre", "The rear tyre keeps losing pressure. Book a check at the garage before the motorway trip."),
    ("Quarterly review slides", "Prepare the slides for Monday's quarterly review. Ask Anna for the sales figures."),
    ("Widget idea", "An app widget that shows how many days it's been since I last called each friend."),
    ("Password manager", "Move the old accounts into the password manager and turn on two-factor login for the bank."),
    ("Tulip bulbs", "Plant the tulip bulbs in the balcony pots before the first frost."),
    ("Back pain", "Lower back hurts after running. Try stretching; see a physiotherapist if it doesn't improve within two weeks."),
    ("Cat's vaccination", "The cat's vaccination is due in January. The vet's number is on the fridge magnet."),
    ("Dad's retirement", "Gift for Dad's retirement: an engraved watch, or a fishing trip."),
    ("Podcast", "Podcast recommendation on the history of Rome: the episode about Augustus."),
    ("Home insurance", "The home insurance policy renews in February. Compare quotes before then."),
    ("School meeting", "Parent-teacher meeting on Wednesday at 5 pm. Bring the signed permission form for the trip."),
]

QUERIES = [
    ("malattia delle piante", 0), ("appuntamento per i denti", 1), ("visita odontoiatrica", 1),
    ("regalo per un'amica", 2), ("elettrodomestico guasto", 3), ("come si fa la minestra di legumi", 4),
    ("spese per l'elettricità", 5), ("assemblea dei vicini di casa", 6), ("documento in scadenza", 7),
    ("fare passeggiate all'alba", 8), ("cosa prendere al supermercato", 9), ("medicina di mia madre", 10),
    ("romanzo di Umberto Eco", 11),
    ("holiday in Portugal", 12), ("flat tire", 13), ("presentation for the boss", 14),
    ("feature to keep in touch with friends", 15), ("account security", 16), ("flowers to plant in autumn", 17),
    ("my back aches", 18), ("pet injections", 19), ("present for my father", 20),
    ("audio show about ancient emperors", 21), ("renewing the house cover", 22), ("talk with my kid's teachers", 23),
    ("cosa volevo fare con il gatto dal veterinario?", 19), ("che cosa avevo detto sulla macchina?", 13),
    ("viaggio a Lisbona", 12), ("gomma bucata", 13), ("mal di schiena", 18), ("vaccino del gatto", 19),
    ("dentist appointment", 1), ("grocery list", 9), ("lentil soup recipe", 4), ("condo meeting", 6),
    ("what did I say about my mum's pills?", 10),
]


def score(ranked):
    """ranked: list of note-index lists per query (best first)."""
    top1 = sum(r[0] == q[1] for r, q in zip(ranked, QUERIES) if r)
    r3 = sum(q[1] in r[:3] for r, q in zip(ranked, QUERIES))
    mrr = sum(1 / (r.index(q[1]) + 1) if q[1] in r else 0 for r, q in zip(ranked, QUERIES))
    n = len(QUERIES)
    return f"top-1 {top1}/{n}  recall@3 {r3}/{n}  MRR {mrr / n:.2f}"


def keyword():
    db = sqlite3.connect(":memory:")
    db.execute("CREATE VIRTUAL TABLE f USING fts4(title, body, tokenize=unicode61)")
    for i, (t, b) in enumerate(NOTES):
        db.execute("INSERT INTO f(docid, title, body) VALUES (?, ?, ?)", (i, t, b))
    ranked = []
    for q, _ in QUERIES:
        words = re.findall(r"\w+", q.lower())
        rows = db.execute("SELECT docid FROM f WHERE f MATCH ?", (" ".join(w + "*" for w in words),)).fetchall()
        ranked.append([r[0] for r in rows])
    return ranked


def embed_ranked(engine, query_fmt, doc_fmt, failures):
    t = time.time()
    docs = [engine.compute_embedding(doc_fmt(title, body)).embedding for title, body in NOTES]
    t_docs = (time.time() - t) / len(NOTES)
    ranked = []
    for q, want in QUERIES:
        qv = engine.compute_embedding(query_fmt(q)).embedding
        sims = [sum(a * b for a, b in zip(qv, d)) for d in docs]
        order = sorted(range(len(NOTES)), key=lambda i: -sims[i])
        ranked.append(order)
        if order[0] != want:
            failures.append(f"    {q!r} → {NOTES[order[0]][0]!r} (wanted {NOTES[want][0]!r}, rank {order.index(want) + 1})")
    return ranked, t_docs


def main(models):
    print("keyword (FTS4, every word as a prefix):", score(keyword()))
    configs = {
        "embeddinggemma-2-text-270m.litertlm": {
            "plain": (lambda q: q, lambda t, b: f"{t}\n{b}"),
            "prompts": (lambda q: f"task: search result | query: {q}", lambda t, b: f"title: {t} | text: {b}"),
        },
        "Vela-1.0-Encoder-307M-Embedding_fp16.litertlm": {
            "plain": (lambda q: q, lambda t, b: f"{t}\n{b}"),
        },
    }
    for file, variants in configs.items():
        engine = litert_lm.EmbeddingEngine(f"{models}/{file}")
        for name, (qf, df) in variants.items():
            failures = []
            ranked, t_docs = embed_ranked(engine, qf, df, failures)
            print(f"{file} [{name}]: {score(ranked)}  ({t_docs * 1000:.0f} ms per note here)")
            print("\n".join(failures))
        engine.close()


if __name__ == "__main__":
    main(sys.argv[1])
