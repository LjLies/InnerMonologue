#!/usr/bin/env python3
# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""
Asking the notes (ai/AskPrompt.kt), tried with the LiteRT-LM Python package (pip install
litert-lm numpy) on the notes of tools/embedding_test.py; results in docs/research.md section 7.

    python tools/ask_test.py MODELS_DIR

MODELS_DIR holds gemma-4-E2B-it.litertlm and embeddinggemma-2-text-270m.litertlm. It prints
Gemma's answers to ten questions (checked by eye), then how often the right note comes first
with the app's search orders, with and without Gemma's keywords. ASK here is the prompt as first
tried; the current one, with notes' categories, is tried in tools/ask_topic_test.py.
"""
import math
import re
import sys
import time
import unicodedata

import litert_lm
import numpy as np

from embedding_test import NOTES, QUERIES

ASK = """You answer a person's question from their own voice notes, given below with the day each was recorded. Use only what the notes say; don't add advice or anything else. Answer in one or two short sentences, in the language of the question. End with the numbers of the notes you used, in square brackets: [2] or [1, 3].
If the notes don't answer the question, answer only: NOT FOUND"""

KEYWORDS = """You help search a person's voice notes, written in Italian or English. Given what they are looking for, write the words most likely to appear in the note itself: the key nouns and verbs, with common synonyms, each in both Italian and English. Leave out question words and words like "note", "said", "find". Answer with one line of 6 to 10 single words, separated by commas, and nothing else."""

days = ["Tuesday 9 December 2026", "Monday 8 December 2026", "Friday 5 December 2026", "Wednesday 3 December 2026", "Sunday 30 November 2026"]
# question, indices of the 5 notes retrieved (the right one may or may not be in them)
CASES = [
  ("When is the dentist?", [1, 7, 10, 18, 19]),
  ("quando devo andare dal dentista?", [1, 7, 10, 18, 19]),
  ("what should I buy for Giulia?", [2, 20, 9, 11, 12]),
  ("cosa devo portare al comune?", [7, 1, 6, 9, 23]),
  ("how much was the flight to Lisbon?", [12, 13, 22, 14, 7]),
  ("che cosa avevo detto sulla macchina?", [13, 3, 18, 12, 5]),
  ("what's the vet's phone number?", [19, 10, 17, 1, 18]),
  ("when does the insurance renew?", [22, 7, 5, 16, 6]),
  ("what's my sister's address?", [2, 20, 10, 8, 11]),
  ("a che ora è la riunione di condominio?", [6, 23, 14, 7, 3]),
]

STOP = set("the and for with about that this these those what when where which who how did does was were been have has had from there find show note notes talked talk said say told tell something thing things some any can you your mine one remember che chi cosa come quando dove quale quali quella quello quelle quelli questa questo del della dello dei degli delle dal dalla nel nella nei nelle sul sulla alla allo agli alle con per tra fra una uno non sono era ero ho hai abbiamo avevo aveva detto dicevo parlato parlavo nota note appunto trova trovami mostra mostrami cerca cercami qualcosa ricordi ricordo".split())


def fold(s):
    return unicodedata.normalize("NFD", s.lower()).encode("ascii", "ignore").decode()


def words(s):
    return re.findall(r"[a-z0-9]+", fold(s))


DOCS = [set(words(t + " " + b)) for t, b in NOTES]


def matching(w):
    return [i for i, d in enumerate(DOCS) if any(x.startswith(w) for x in d)]


def all_words(q):
    ws = words(q)
    return [i for i, d in enumerate(DOCS) if ws and all(any(x.startswith(w) for x in d) for w in ws)]


def some_words(ws):
    """Like NoteStore.searchSome: rarer words count more, filler and common words don't."""
    ws = [w for w in dict.fromkeys(ws) if w not in STOP and len(w) >= 3]
    score, n = {}, len(DOCS)
    for w in ws:
        ids = matching(w)
        if not ids or len(ids) * 2 > n:
            continue
        for i in ids:
            score[i] = score.get(i, 0) + math.log(1 + n / len(ids))
    return sorted(score, key=lambda i: -score[i])


def report(name, lists):
    top1 = sum(1 for r, (_, want) in zip(lists, QUERIES) if r and r[0] == want)
    top3 = sum(1 for r, (_, want) in zip(lists, QUERIES) if want in r[:3])
    print(f"{name}: first {top1}/{len(QUERIES)}, in the first 3 {top3}/{len(QUERIES)}")


def main(models):
    greedy = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
    gemma = litert_lm.Engine(f"{models}/gemma-4-E2B-it.litertlm", backend=litert_lm.Backend.CPU(), max_num_tokens=4096)

    def generate(system, user, tokens):
        c = gemma.create_conversation(system_message=system, sampler_config=greedy, max_output_tokens=tokens)
        try:
            return "".join(getattr(x, "text", "") for x in c.send_message(user).contents).strip()
        finally:
            c.close()

    print("Answers:")
    for q, idx in CASES:
        ctx = "\n\n".join(f"[{n + 1}] {days[n]}: {NOTES[i][0]}\n{NOTES[i][1]}" for n, i in enumerate(idx))
        start = time.time()
        a = generate(ASK, f"Today: Thursday 11 December 2026\n\nNotes:\n{ctx}\n\nQuestion: {q}", 200)
        print(f"--- {q} ({time.time() - start:.1f} s)\n    {a}")

    print("\nSearch:")
    kw = [generate(KEYWORDS, q, 60) for q, _ in QUERIES]
    emb = litert_lm.EmbeddingEngine(f"{models}/embeddinggemma-2-text-270m.litertlm")

    def vec(t):
        v = np.array(emb.compute_embedding(t).embedding)
        return v / np.linalg.norm(v)

    notes = [vec(t + "\n" + b) for t, b in NOTES]

    def hybrid(q, exact):
        """Search.combine: word matches, then close in meaning."""
        v = vec(q)
        sims = sorted(((float(v @ d), i) for i, d in enumerate(notes)), reverse=True)
        best = sims[0][0]
        return exact + [i for s, i in sims if s >= 0.68 and s >= best - 0.08 and i not in exact][:5]

    report("meaning only", [sorted(range(len(notes)), key=lambda i, v=vec(q): -float(v @ notes[i])) for q, _ in QUERIES])
    report("all words, some words, then meaning", [
        hybrid(q, all_words(q) + [i for i in (some_words(words(q)) if len(words(q)) >= 3 else []) if i not in all_words(q)])
        for q, _ in QUERIES])
    report("all words, meaning, then some words (the app)", [
        (lambda m: m + [i for i in (some_words(words(q)) if len(words(q)) >= 3 else []) if i not in m])(hybrid(q, all_words(q)))
        for q, _ in QUERIES])
    report("all words, meaning, then Gemma's keywords", [
        (lambda m: m + [i for i in some_words(words(k)) if i not in m])(hybrid(q, all_words(q)))
        for (q, _), k in zip(QUERIES, kw)])
    report("no search model: some words", [all_words(q) + [i for i in some_words(words(q)) if i not in all_words(q)] for q, _ in QUERIES])
    report("no search model: some words and Gemma's keywords", [
        all_words(q) + [i for i in some_words(words(q) + words(k)) if i not in all_words(q)] for (q, _), k in zip(QUERIES, kw)])


if __name__ == "__main__":
    main(sys.argv[1])
