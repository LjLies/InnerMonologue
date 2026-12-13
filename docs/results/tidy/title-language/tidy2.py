# Tidy prompt variants on LjL's 13 December notes and more (2026-12-13): bullets where there's no
# list (one bullet, "- a. - b." on one line, a sentence split in two) and titles in English for
# notes in other languages. Sent as the app sends them: English categories, "Voice note, in X:".
import re, sys, time, litert_lm
sys.path.insert(0, "/home/user/InnerMonologue/tools")
import note_test
D = "/tmp/claude-0/s/454307661184/scratchpad/"
LANG = {"it": "Italian", "en": "English", "fr": "French", "de": "German"}
# (note, language or None, list expected: True/False/None for either)
CASES = [
 ("Ricordami fra tre quarti d'ora che la vita è breve. Ricordamelo ancora.", "it", False),
 ("Ricordami di fare una prova domani alle 6 di sera.", "it", False),
 ("Ricordami di fare un'altra prova fra un'ora e mezza.", "it", False),
 ("Ricordami di fare un'altra prova il 20 dicembre.", "it", False),
 ("Ho fatto un'altra prova.", "it?", False),
 ("Ricordami che fallire alle 7 meno 10.", "it", False),
 ("Remind me to test again in three days.", "en", False),
 ("Remind me to test in English as well as 6 PM.", "en", False),
 ("Tell my psychologist that perhaps my one reason why I get so anxious and have racing thoughts about finishing programs is because I'm scared of for of forgetting the ideas I've had, even though when I recorded them using this very app, I caused a sleepless night, so I'm not sure.", "en", False),
 ("Devo chiamare il commercialista per la dichiarazione dei redditi, entro fine mese.", "it", False),
 ("Idea per l'app: quando il telefono è in tasca, vibrare una volta sola alla fine.", "it", False),
 ("Comprare lampadine, colla vinilica e due prolunghe.", "it", True),
 ("Mi ha chiamato Giulia, sta bene, il bambino è nato ieri sera, si chiama Tommaso.", "it", False),
 ("Rappelle-moi d'appeler le plombier demain matin.", "fr", False),
 ("Ich muss morgen die Winterreifen wechseln lassen.", "de", False),
 ("Nota veloce: il codice del cancello è 4 4 1 9.", "it", False),
 ("Ricordami domani di portare il libro a Sara. E anche le chiavi.", "it", None),
] + [(n, "it" if it else "en", l) for n, it, l in note_test.CASES]
ENGLISH = {"reminder", "for", "the", "test", "another", "tomorrow", "about", "of", "to", "and", "note", "call", "quick", "new", "with", "remind", "code", "gate", "plumber", "tires", "tyres", "birth", "baby", "shopping", "list", "app", "idea"}
NATIVE_OK = {"app", "idea"}
engine = litert_lm.Engine(D + "gemma-lit/gemma-4-E2B-it.litertlm", backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
SC = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
for name in sys.argv[1:]:
    system = open(name).read(); bad_b = bad_t = 0
    for note, lang, listed in CASES:
        c = engine.create_conversation(system_message=system, sampler_config=SC, max_output_tokens=500)
        head = f"Voice note, in {LANG[lang]}:\n" if lang in LANG else "Voice note:\n"
        if name.startswith("D") and lang in LANG: head = f"Voice note, in {LANG[lang]} (write the title and the note in {LANG[lang]}):\n"
        a = "".join(x.get("text", "") for x in c.send_message("Existing categories: Personal Planning, Technical Discussion\n\n" + head + note)["content"]); c.close()
        title = (re.search(r"TITLE:\s*(.*)", a) or [None, ""])[1].strip()
        body = a.split("NOTE:", 1)[-1].strip()
        lines = [l for l in body.splitlines() if l.strip()]
        bullets = sum(l.lstrip().startswith(("- ", "* ")) for l in lines)
        inline = any(re.search(r"[.!?;]\s+-\s+\S", l) for l in lines)
        okb = (listed is None and not inline) or (listed and bullets >= 2 and not inline) or (listed is False and bullets == 0 and not inline)
        words = set(re.findall(r"[a-z]+", title.lower()))
        okt = (lang == "en") or not (words & (ENGLISH - NATIVE_OK))
        bad_b += not okb; bad_t += not okt
        print(f"{'  ' if okb else 'B!'}{'  ' if okt else 'T!'} [{lang}] {title!r:45} | {' / '.join(lines)[:150]}", flush=True)
    print(name, "bullets wrong", bad_b, "titles wrong", bad_t, "of", len(CASES), flush=True)
