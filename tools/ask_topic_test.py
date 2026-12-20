#!/usr/bin/env python3
# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""
Questions about which notes are about something ("which notes talk about coding?"), on notes like
LjL's (most of them about the app itself), and the old questions of tools/ask_test.py; results
in docs/research.md section 7. Needs the LiteRT-LM Python package (pip install litert-lm numpy).

    python tools/ask_topic_test.py MODELS_DIR [NOTES_SENT|rounds [PROMPT_FILE…]]

MODELS_DIR holds gemma-4-E2B-it.litertlm and embeddinggemma-2-text-270m.litertlm. It prints
how many of the right notes the search sends to the model, the app's way before and after
research.md §7's change, then Gemma's answers with the earlier prompt and the current one.
A topic answer passes when it cites only right notes, at least half of those sent (or
NOT FOUND when none was sent); "INLINE" marks note numbers written inside the sentence.
"""
import math
import re
import sys
import time
import unicodedata

import litert_lm
import numpy as np

from embedding_test import NOTES as OLD_NOTES

# The notes of LjL's log of 19 December 2026 (title, category, tags, text, day of December),
# shortened, and a few made up for the test, marked (S).
NOTES = [
 ("Note Formatting Suggestion", "App coding", "UI, design, text", "I would make the note text thinner and smaller in the note itself, I think.", 19),
 ("Question Answerer Note Quirk", "App coding", "bug, questions, answers", "There is a quirk in the question asked answerer. When I ask for a list of notes, it says things like, \"this is found in nodes 1, 2, 3, com4, and blah blah blah.\" Then that sentence gets the numbers replaced with the notes and it prints a series of, \"What we should do instead is to divide that sentence into two and be like the notes that respond to the description are,\" and then there is a list of the notes, and then we finish the rest of the sentence whatever it was that the question answerer wrote at the end in the trailer.", 13),
 ("To-do list consistency thoughts", "App coding", "UI, to-dos, design", "The to-do lists look more consistent now.\nI still think the text might be a bit too big and should be more consistent with the note text in the categories rather than the title text of the notes themselves.\nI'm not sure.\nI just might have too many to-do's.", 19),
 ("Feature Request for Notes and To-dos", "App coding", "feature, swipe, to-dos", "I must remember I want to be able to swipe away items from either the notes or the to-dos, or perhaps just the notes, since the to-do's have checkboxes.", 19),
 ("Editing Immutable Notes", "App coding", "editing, feature, notes", "Maybe it shouldn't be added.\nI cannot add it to the previous note because we still haven't added additions to nodes.\nWe should do this because right now we cannot edit them by keyboard and we cannot change them by directing the model to do so.\nIt is essentially immutable.\nWe cannot even edit the title, which is a problem, I think.", 19),
 ("Feedback on Assistant Question Recall", "App coding", "assistant, questions, animation", "I noticed that when I ask a question, it goes back to the question afterwards, but the assistant still answers the question or tries to find notes about it, even though I don't remember the exact text.\n\nWe removed the status banners in the notes themselves in favor of graphical ones.\n\nWe should do the same here.\n\nI am not sure exactly how, maybe a book that is moving pages, or I am not sure really. Maybe in the search box itself. There should be an icon like a book like that, an animation icon.", 19),
 ("Note on previous note status", "App coding", "skeleton, to-dos", "And with the earlier note that had no to-do's, no skeleton did flash.", 19),
 ("Action Hints for To-Dos and Reminders", "App coding", "UX, Feature suggestion, Logic", "I wanted to mention that we should give actions a hint about how many to-dos and how many reminders to expect when trying to expand them. If it only gets one reminder but tidy also wanted it to do, it should say try both.\nBased on what happened before, if Jemma just doesn't think so, it will not do it, which is fine.\nWhat is not fine is that if it doesn't do it, the expand button appears again.\nIt is deterministic, so it won't change anything; we will just waste CPU cycles and user time.\nThe expand button should disappear after the first attempt, whether or not we add further prompts to make it better.", 19),
 ("Hashtag Interaction Idea", "App coding", "Feature idea, Search, User experience", "I think when you tap a hashtag, which is currently not used for much of anything except searching for it, it should be tappable.\nIt could be at the top in a different color and in bold, right in the notes.\nIf you tap one of those, it should directly search for that word or phrase.\nWe already have search ability, so we don't need to add anything except a hook into it.", 19),
 ("Code Suggestion and UI Feedback", "App coding", "UI, Code, Feedback, Design", "- Accepted a suggestion given as a fine suggestion.\n- The shimmering of the tidy step looks very good in the light theme.\n- It is a bit too blatant now in the dark theme.\n- If it is the same code for both themes, keep it that way.\n- It is clear what it is doing.", 19),
 ("Merge PR and coordinate edits", "App coding", "PR, merge, coordinate, editing", "The editing works, so you can tell the other thread that and we can merge that PR as long as it doesn't conflict with yours. So coordinate that.", 19),
 ("Test Setting Change", "App coding", "testing, setting change, option removal", "The test setting where I can pick between A, B, C, D, E, F, and it has been at F forever. Let's just remove it and keep it at F.", 19),
 ("Model Speed and Performance", "Technical Discussion", "model, speed, performance", "The model is very slow to start up. However, once it has started up, it is faster. If you use the model repeatedly for subsequent notes, it is plenty fast for my book.", 19),
 ("Bulleted List Disappointment", "Personal Planning", "frustration, list", "I am disappointed by the use of a bulleted list for no particular reason. We will never get rid of those.", 19),
 ("Rename AI terms for friend", "Personal Planning", "AI, rename, friend", "Remind me tomorrow morning to rename all the artificial intelligence from the AI to advanced IME because my Greek friend believes they are autocomplete or 19 year old junior coders. This is just an aside and I can delete it because I don't have text editing in this note-taking app.", 19),
 ("English Coding and Personal Planning Note", "Coding projects", "English, Coding, Planning", "This is an English note about coding projects and app coding and also a bit of personal planning. It should definitely stay in English and not get translated into Italian.", 19),
 ("Watch version of InTime (S)", "Coding projects", "InTime, Wear OS, watch", "Once the notes app is stable, the next thing I want to build is a watch version of InTime, so the reminders show up on my wrist.", 17),
 ("Backup script rewrite (S)", "Coding projects", "backup, script, Python", "Rewrite the old backup shell script in Python some day, it keeps breaking when a folder name has spaces.", 10),
 ("Tomorrow's Schedule", "Personal Planning", "schedule, errands, appointments", "- Tomorrow at nine go to the grocery shop.\n- Then at 10 go to the hairstylist.\n- Then at 11 go to the bank.\n- At 12 have lunch.\n- At one just sleep a little bit.", 19),
 ("Nightly Reminder", "Personal Planning", "reminder, nightly", "- Remind me to do something nightly at 1 AM.", 19),
 ("Ricordami cose da fare domani", "Personal Planning", "promemoria, domani", "Ricordami di fare la cosa A e la cosa B domani pomeriggio.", 16),
 ("Reminder for another test", "Personal Planning", "promemoria, prova", "Ricordami di fare un'altra prova fra un'ora e mezza.", 13),
 ("Ricordami di fare la cosa A", "Personal Planning", "promemoria", "Domani alle 10 ricordami di fare la cosa A.", 16),
 ("Forgotten Topic Inquiry", "Personal Planning", "forgotten, thread", "I forgot what it was. Was it for this thread or some other thread?", 19),
 ("Trying CI358", "Technical Discussion", "CI, test", "I am about to try CI358.", 19),
 ("Bread Recipe Ingredients and Shopping", "Cooking", "recipe, bread, ingredients, shopping", "- Recipe for bread: flour, butter, milk, salt, and an oven.\n- Maybe I should buy those things.", 19),
 ("Bread Recipe Ingredients", "Cooking", "recipe, bread, ingredients", "My recipe for bread is flour, butter, salt, leavening agent, I don't know. Something else.", 19),
 ("Zuppa di lenticchie della nonna (S)", "Cooking", "zuppa, lenticchie", "Soffritto di cipolla, carota e sedano, poi le lenticchie e una foglia di alloro. Cuocere 40 minuti a fuoco basso.", 8),
 ("Spostare l'appuntamento dal dentista (S)", "Health", "dentista", "Chiamare il dentista per spostare l'appuntamento a martedì prossimo. Chiedere anche il preventivo per la pulizia.", 9),
 ("Lavatrice rumorosa (S)", "Home", "lavatrice", "La lavatrice fa un rumore forte durante la centrifuga. Controllare il filtro; se continua, chiamare il tecnico.", 7),
]
APP = [i for i, n in enumerate(NOTES) if n[1] == "App coding"]
CODING = APP + [i for i, n in enumerate(NOTES) if n[1] == "Coding projects"]
COOK = [i for i, n in enumerate(NOTES) if n[1] == "Cooking"]
# question, the right notes (none: NOT FOUND is right)
TOPIC = [
 ("What notes are about cooking?", COOK),
 ("Quali note parlano di cucina?", COOK),
 ("Which notes are about Android applications.", APP),
 ("Which notes talk about computer coding?", CODING),
 ("What's the next coding project I need to do?", [16]),
 ("Which notes are about the search feature?", [8, 1]),
 ("Which notes are about the to-do lists?", [2, 3, 6, 7]),
 ("What do I have to do tomorrow morning?", [18, 14]),
 ("Che progetti di programmazione ho in mente?", [15, 16, 17]),
 ("Which notes are about my health?", [28]),
 ("Which notes are about app coding?", APP),
]
REM = [19, 20, 21, 22, 14, 18]
TOPIC += [
 ("Which notes are about the user interface?", [0, 2, 9, 5]),
 ("Quali note parlano dell'app?", APP),
 ("Which notes mention reminders?", REM + [7]),
 ("What did I say about the dark theme?", [9]),
 ("What notes are about the model's speed?", [12]),
 ("Which notes are about pull requests?", [10]),
 ("What recipes do I have?", COOK),
 ("Quali note riguardano la casa?", [29]),
 ("Which notes are about gardening?", []),
 ("Which notes are about my car?", []),
 ("What did I want to do with hashtags?", [8]),
 ("Which notes are about testing?", [11, 24]),
 ("What do I need to buy?", [25]),
 ("Quali note parlano di promemoria?", REM),
]

OLD_CATEGORIES = ["Giardinaggio", "Salute", "Regali", "Casa", "Cucina", "Casa", "Casa", "Documenti", "Salute", "Spesa", "Salute", "Libri",
                  "Travel", "Car", "Work", "App ideas", "Computer", "Gardening", "Health", "Pets", "Gifts", "Podcasts", "Home", "School"]
OLD_DAYS = ["Tuesday 9 December 2026", "Monday 8 December 2026", "Friday 5 December 2026", "Wednesday 3 December 2026", "Sunday 30 November 2026"]
OLD = [("When is the dentist?", [1, 7, 10, 18, 19], 1), ("quando devo andare dal dentista?", [1, 7, 10, 18, 19], 1),
  ("what should I buy for Giulia?", [2, 20, 9, 11, 12], 2), ("cosa devo portare al comune?", [7, 1, 6, 9, 23], 7),
  ("how much was the flight to Lisbon?", [12, 13, 22, 14, 7], 12), ("che cosa avevo detto sulla macchina?", [13, 3, 18, 12, 5], 13),
  ("what's the vet's phone number?", [19, 10, 17, 1, 18], 19), ("when does the insurance renew?", [22, 7, 5, 16, 6], 22),
  ("what's my sister's address?", [2, 20, 10, 8, 11], None), ("a che ora è la riunione di condominio?", [6, 23, 14, 7, 3], 6)]
LOG = {  # the notes the app sent in LjL's log, by title
 "Which notes are about Android applications.": ["Feature Request for Notes and To-dos", "Note Formatting Suggestion", "Note on previous note status", "Feedback on Assistant Question Recall", "Rename AI terms for friend"],
 "Which notes talk about computer coding?": ["Note Formatting Suggestion", "Question Answerer Note Quirk", "Note on previous note status", "Editing Immutable Notes", "To-do list consistency thoughts"],
 "What notes are about cooking?": ["Note Formatting Suggestion", "Question Answerer Note Quirk", "Bread Recipe Ingredients and Shopping", "Bread Recipe Ingredients", "To-do list consistency thoughts"],
 # 20 December, without PR 65 on the phone
 "Which notes are about app coding?": ["English Coding and Personal Planning Note", "Note Formatting Suggestion", "Feature Request for Notes and To-dos", "To-do list consistency thoughts", "Note on previous note status"],
}

ASK_BEFORE = """You answer a person's question from their own voice notes, given below with the day each was recorded. Use only what the notes say; don't add advice or anything else. Answer in one or two short sentences, in the language of the question. End with the numbers of the notes you used, in square brackets: [2] or [1, 3].
If the notes don't answer the question, answer only: NOT FOUND"""

ASK = """You answer a person's question from their own voice notes, given below with the day each was recorded and its category. Use only what the notes say; don't add advice or anything else. Answer in one or two short sentences, in the language of the question. If the question asks which notes are about something, the answer is the notes on that subject, even when they say it in other words: say in a few words what they are about, in a sentence that is complete without the note numbers, without listing them. Write no note numbers in your sentences: put them only at the very end, in square brackets: [2] or [1, 3].
If the notes don't answer the question, answer only: NOT FOUND"""

# NoteStore.STOPWORDS, Search.FRAME and AskPrompt.QUESTION_WORDS
STOP = set("the and for with about that this these those what when where which who how did does was were been have has had from there find show note notes talked talk said say told tell something thing things some any can you your mine one remember che chi cosa come quando dove quale quali quella quello quelle quelli questa questo del della dello dei degli delle dal dalla nel nella nei nelle sul sulla alla allo agli alle con per tra fra una uno non sono era ero ho hai abbiamo avevo aveva detto dicevo parlato parlavo nota note appunto trova trovami mostra mostrami cerca cercami qualcosa ricordi ricordo".split())
FRAME = set("are is do i me my need to of in on talks mention mentions parlano parla di riguardano riguarda mi mente".split())
QW = set("what when where who how which why did do does is are was were have had cosa che quando dove chi come quale quali perché perche quanto quanti quante devo ho avevo ero c'è è".split())
def meaning_query(q):
    kept = [w for w in re.findall(r"[\w'’-]+", q) if (w.lower().replace("’", "'").removesuffix("'s")) not in STOP | FRAME | QW]
    return " ".join(kept) if kept else q.strip()


def fold(s):
    return unicodedata.normalize("NFD", s.lower()).encode("ascii", "ignore").decode()


def words(s):
    return re.findall(r"[a-z0-9]+", fold(s))


DOCS = [set(words(" ".join(n[:4]))) for n in NOTES]  # the full-text index: title, category, tags, text


def matching(w):
    return [i for i, d in enumerate(DOCS) if any(x.startswith(w) for x in d)]


def every_word(q):
    ws = words(q)
    return [i for i, d in enumerate(DOCS) if ws and all(any(x.startswith(w) for x in d) for w in ws)][::-1]


def some_words(q):
    """NoteStore.searchSome."""
    ws = words(q)
    if len(ws) < 3:
        return []
    every, score, n = set(every_word(q)), {}, len(DOCS)
    for w in dict.fromkeys(x for x in ws if x not in STOP and len(x) >= 3):
        ids = matching(w)
        if not ids or (n >= 4 and len(ids) * 2 > n):
            continue
        for i in ids:
            if i not in every:
                score[i] = score.get(i, 0) + math.log(1 + n / len(ids))
    best = max(score.values(), default=0)
    return sorted([i for i in score if score[i] >= best / 2], key=lambda i: (-score[i], -i))[:20]


def sent(q, v, vectors, count=None):
    """Search.combine, then the first ones as Asker sends them."""
    count = count or SENT
    sims = sorted(((float(v @ d), i) for i, d in enumerate(vectors)), reverse=True)
    exact = every_word(q)
    related = [i for s, i in sims if s >= 0.68 and s >= sims[0][0] - 0.08 and i not in exact][:count]
    return (exact + related + [i for i in some_words(q) if i not in exact and i not in related])[:count]


brackets = re.compile(r"\[(\d+(?:\s*,\s*\d+)*)]")


EN_WORDS = set("the you your is are a of to and in about notes note".split())
IT_WORDS = set("il la le di che sono è un una per hai devi nota note alla del della sulla".split())


def wrong_language(q, a):
    """An Italian question answered in another language, or an English one in Italian."""
    if a.upper().startswith("NOT FOUND"):
        return False
    lang = lambda t: (lambda w: "it" if len(w & IT_WORDS) > len(w & EN_WORDS) else "en")(set(re.findall(r"[a-zà-ù']+", t.lower())))
    asked = "it" if re.match(r"(?i)(quando|cosa|che|quali|quale|a che|come|dove|chi)\b", q) else "en"
    return asked != lang(a)


def parsed(a):
    """AskPrompt.parse's text, roughly: the numbers taken out."""
    t = re.sub(r"(?i)\s*\[\d+(?:\s*,\s*\d+)*](?:\s*,?\s*(?:and|or|e|o|ed)?\s*\[\d+(?:\s*,\s*\d+)*])+", "", a)
    t = re.sub(r"\s*\[(\d+(?:\s*,\s*\d+)*)]", "", t)
    return re.sub(r"\s+([.,;!?])", r"\1", t).strip()


def block(entries, category):
    """AskPrompt.user's notes: [n] day · category: title, then the text."""
    return "\n\n".join(f"[{k + 1}] {day}" + (f" · {c}" if category and c else "") + f": {t}\n{b.strip()}"
                       for k, (day, c, t, b) in enumerate(entries))


def main(models):
    emb = litert_lm.EmbeddingEngine(f"{models}/embeddinggemma-2-text-270m.litertlm")

    def vec(t):
        v = np.array(emb.compute_embedding(t).embedding)
        return v / np.linalg.norm(v)

    before = [vec(n[0] + "\n" + n[3]) for n in NOTES]
    after = [vec(n[1] + ": " + n[0] + "\n" + n[3]) for n in NOTES]
    chosen, search_pool = {}, {}
    print("Search (right notes among the five sent):")
    for name, docs, query in (("before: title and text, the question as asked", before, lambda q: q),
                              ("after: category, title and text, the question's frame left out", after, meaning_query)):
        total, row = 0.0, []
        for q, want in TOPIC:
            s = sent(q, vec(query(q)), docs)
            chosen[q] = s
            if ROUNDS:
                search_pool[q] = sent(q, vec(query(q)), docs, ROUNDS[-1])
            hit = sum(1 for i in s if i in want)
            total += hit / min(len(want), SENT) if want else 1
            row.append(f"{hit}/{min(len(want), SENT)}")
        print(f"  {name}: {total:.1f} of {len(TOPIC)}  {' '.join(row)}")

    gemma = litert_lm.Engine(f"{models}/gemma-4-E2B-it.litertlm", backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
    greedy = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
    title = {n[0]: i for i, n in enumerate(NOTES)}
    days = {d: f"{['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday'][(d - 14) % 7]} {d} December 2026" for d in range(1, 32)}
    prompts = [(open(f).read().strip(), True) for f in PROMPT_FILES] or [(ASK_BEFORE, False), (ASK, True)]
    for system, category in prompts:
        def generate(user):
            c = gemma.create_conversation(system_message=system, sampler_config=greedy, max_output_tokens=200)
            try:
                return "".join(getattr(x, "text", "") for x in c.send_message(user).contents).strip()
            finally:
                c.close()
        passed = inline = total = dangle = wrong = 0
        seconds = chars = 0.0
        rounds_run = 0
        print(f"\n##### {'the current prompt, with categories' if category else 'the earlier prompt'}")
        for q, idx, want in OLD:
            e = [(OLD_DAYS[k], OLD_CATEGORIES[i], OLD_NOTES[i][0], OLD_NOTES[i][1]) for k, i in enumerate(idx)]
            a = generate(f"Today: Thursday 11 December 2026\n\nNotes:\n{block(e, category)}\n\nQuestion: {q}")
            nf = a.upper().startswith("NOT FOUND")
            cited = {int(x) for m in brackets.findall(a) for x in m.split(",")}
            ok = nf if want is None else (not nf and idx.index(want) + 1 in cited)
            wrong += wrong_language(q, a)
            passed += ok
            total += 1
            print(f"{'OK ' if ok else 'BAD'} {q}\n      {a}")
        cases = [(q, [title[t] for t in LOG[q]], want, "log") for q, want in TOPIC if q in LOG] + [(q, chosen[q], want, "new") for q, want in TOPIC]
        for q, idx, want, source in cases:
            e = [(days[NOTES[i][4]], NOTES[i][1], NOTES[i][0], NOTES[i][3]) for i in idx]
            start = time.time()
            if ROUNDS and source == "new":
                # AskPrompt.ROUNDS: again with more notes while the answer cites every one
                pool, kept = search_pool[q], idx
                for size in ROUNDS:
                    idx = pool[:size]
                    e = [(days[NOTES[i][4]], NOTES[i][1], NOTES[i][0], NOTES[i][3]) for i in idx]
                    user = f"Today: Saturday 19 December 2026\n\nNotes:\n{block(e, category)}\n\nQuestion: {q}"
                    b = generate(user)
                    chars += len(user)
                    if b.upper().startswith("NOT FOUND") and size > ROUNDS[0]:
                        idx = kept  # the earlier answer stands
                        break
                    a, kept = b, idx
                    rounds_run += 1
                    c = {int(x) for m in brackets.findall(a) for x in m.split(",")}
                    if len(c) < len(idx) or len(pool) <= len(idx):
                        break
            else:
                user = f"Today: Saturday 19 December 2026\n\nNotes:\n{block(e, category)}\n\nQuestion: {q}"
                a = generate(user)
                chars += len(user)
            seconds += time.time() - start
            right = {k + 1 for k, i in enumerate(idx) if i in want}
            cited = {int(x) for m in brackets.findall(a) for x in m.split(",")}
            nf = a.upper().startswith("NOT FOUND")
            ok = (nf and not right) or bool(right and not nf and cited and cited <= right and len(cited) >= max(1, len(right) // 2))
            numbers_inside = bool(re.search(r"\[\d[^\]]*]\s*\S", a.rstrip(". ")) or re.search(r"\bnotes?\s+\d", a, re.I))
            shown = parsed(a)
            dangling = not nf and bool(re.search(r"(:|\b(are|is|include|includes|sono|è|riguardano)[.:]?)$", shown, re.I))
            wrong += wrong_language(q, a)
            passed += ok
            inline += numbers_inside
            dangle += dangling
            total += 1
            print(f"{'OK ' if ok else 'BAD'}{' INLINE' if numbers_inside else ''}{' DANGLING' if dangling else ''} ({source}) {q}  right={sorted(right)}\n      {a}")
        print(f"##### passed {passed} of {total}, numbers inside the sentence {inline}, answers ending on a bare 'are:' {dangle}, in another language {wrong}; topic questions: {chars / len(cases):.0f} characters, {seconds / len(cases):.1f} s on average" + (f", {rounds_run} rounds for {sum(1 for c in cases if c[3] == 'new')} questions" if ROUNDS else ""))


if __name__ == "__main__":
    # notes sent at once, or "rounds": 5, then 10, then 20 while every one is cited (AskPrompt.ROUNDS)
    ROUNDS = [5, 10, 20] if len(sys.argv) > 2 and sys.argv[2] == "rounds" else None
    SENT = 5 if ROUNDS or len(sys.argv) <= 2 else int(sys.argv[2])
    PROMPT_FILES = sys.argv[3:]  # instead of the earlier and current prompts
    main(sys.argv[1])
