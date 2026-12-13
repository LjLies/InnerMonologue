# One-pass reminder times: the app's E fields vs "in"/"day" fields (V1), Gemma 4 E2B, greedy.
import sys, re, json, datetime as dt
sys.path.insert(0, "/home/user/InnerMonologue/tools")
import time_test as T, litert_lm
D = "/tmp/claude-0/s/454307661184/scratchpad/"
eng = litert_lm.Engine(D + "gemma-lit/gemma-4-E2B-it.litertlm", backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
SC = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
def ask(system, user):
    c = eng.create_conversation(system_message=system, sampler_config=SC, max_output_tokens=200)
    t = "".join(x.get("text", "") for x in c.send_message(user)["content"]); c.close(); return t.strip()
NOTES = {"it": "Ricordami {e} di chiamare Anna.", "de": "Erinnere mich {e} daran, Anna anzurufen.",
         "fr": "Rappelle-moi {e} d'appeler Anna.", "es": "Recuérdame {e} llamar a Anna.", "en": "Remind me {e} to call Anna."}
NAMES = {"it": "Italian", "en": "English", "de": "German", "fr": "French", "es": "Spanish"}
def lang(e):
    if re.search(r"[äöüß]|morgen|einer|heute|nächsten", e): return "de"
    if re.search(r"demain|dans|vendredi à|à midi", e): return "fr"
    if re.search(r"mañana|dentro|sábado|esta noche", e): return "es"
    if re.search(r"[àèéìòù]|domani|alle|fra |tra |sabato|lunedì|stasera|mezz|ora |prossim|dopodomani|stessa", e): return "it"
    return "en"
T0 = dt.datetime(2026, 12, 10, 15, 20)
cases = [(NOTES[lang(e)].format(e=e), NAMES[lang(e)], T0, [w]) for e, w in T.CASES + [("in three quarters of an hour", "2026-12-10 16:05")]]
cases += [(n, "Italian", T0, ["2026-12-10 16:05"]) for n in ["Ricordami di controllare il modello fra tre quarti d'ora.", "Ricordami di ricontrollare un'altra volta tra tre quarti d'ora.", "Ricordami di provare per l'ennesima volta fra tre quarti d'ora."]]
# Whole notes, made up, the kinds of times the phone log got wrong
MORE = [
 ("Domani alle sei di sera ricordami di chiamare il veterinario per Micio.", "Italian", ["2026-12-11 18:00"]),
 ("Remind me tomorrow at 9 to send the form to the school, it's due on Friday.", "English", ["2026-12-11 09:00"]),
 ("Ricordami tra due ore di togliere il bucato dalla lavatrice.", "Italian", ["2026-12-10 17:20"]),
 ("Okay, remind me in an hour and a half to check the bread in the oven.", "English", ["2026-12-10 16:50"]),
 ("Dopodomani alle 10 ricordami che c'è la visita dall'oculista.", "Italian", ["2026-12-12 10:00"]),
 ("Ricordami domani mattina di comprare il pane, che è finito.", "Italian", ["2026-12-11 09:00"]),
 ("Remind me at 8 tonight to call mum about Christmas.", "English", ["2026-12-10 20:00"]),
 ("Remind me on Friday at 3 in the afternoon that the meeting moved to the small room.", "English", ["2026-12-11 15:00"]),
 ("Fra mezz'ora ricordami di spegnere il forno.", "Italian", ["2026-12-10 15:50"]),
 ("Tomorrow at half past six remind me to leave early for the concert.", "English", ["2026-12-11 18:30"]),
 ("Ricordami tra un quarto d'ora di richiamare Luca.", "Italian", ["2026-12-10 15:35"]),
 ("Remind me in 6 hours to take the second antibiotic.", "English", ["2026-12-10 21:20"]),
 ("Tomorrow at 6 PM remind me that the plumber is coming on Monday, so clear the kitchen.", "English", ["2026-12-11 18:00"]),
 ("Domani alle 6 del pomeriggio ricordami di passare in farmacia.", "Italian", ["2026-12-11 18:00"]),
 ("Remind me tomorrow at noon to book the table for Saturday.", "English", ["2026-12-11 12:00"]),
 ("Today at 1 pm remind me to call the bank, and remind me again at 5 pm.", "English", ["2026-12-11 13:00", "2026-12-10 17:00"]),
]
cases += [(n, l, T0, w) for n, l, w in MORE]
# The phone log's notes (2026-12-12), times literally ("tomorrow" = the next date)
LOG = [
 ("00:29", "Today at noon remind me that I have got to update my habits.", "English", ["2026-12-12 12:00"]),
 ("00:31", "Domani alle 6 del pomeriggio ricordami che in inglese funziona abbastanza bene, forse il problema è soprattutto in italiano.", "Italian", ["2026-12-13 18:00"]),
 ("00:31", "Tra tre quarti d'ora, ricordami che il problema fosse l'espressione tre quarti d'ora.", "Italian", ["2026-12-12 01:16"]),
 ("00:33", "Tomorrow at 6 PM Remind me that the question answerer should also be able to see remind times. That is because I might want to ask questions like, what things do I need to be reminded of tomorrow afternoon? Or what things are due for tomorrow afternoon.", "English", ["2026-12-13 18:00"]),
 ("00:37", "Tomorrow at 6 PM remind me that I also need to have Claude. Compress the voice messages from wherever. From WAW I mean WAV.", "English", ["2026-12-13 18:00"]),
 ("00:41", "Tomorrow at noon remind me to ask ChatGPT whether there is any open weights LLM that is fine tuned for time resolution with a suitable license.", "English", ["2026-12-13 12:00"]),
 ("00:43", "Tomorrow at 6 pm, remind me that I want to also use TTS to answer the questions.", "English", ["2026-12-13 18:00"]),
 ("00:52", "Tomorrow at 6 p.m. Remind me that it might be useful to just tell the model to provide a JSON with a number of days, hours, minutes, and an indication whether it's relative or absolute.", "English", ["2026-12-13 18:00"]),
 ("00:55", "Tomorrow at 6 pm remind me that the correct pipeline for a model to query The notes should be to first give it. The likeliest embeddings and instruct it to ask for more keywords to give back to the embeddings model if and only if it doesn't find the relevant notes from the given embeddings at first.", "English", ["2026-12-13 18:00"]),
 ("01:05", "Tomorrow at 6 PM, remind me. That while we are looking at whether an utterance seems to be ending, and flashing the down button we should also assess whether it's a question in which case we should hasten the automatic pressing of the dump button. The buttons name is D-O-N E. Correct that.", "English", ["2026-12-13 18:00"]),
 ("14:56", "Hello Joe, so this will take a while to parse, not so much, but speech to text, which isn't actually done by the app itself. Didn't feel the need to reinvent the will. The wheel the rest of the reprocessing of my note, which isn't really a note in this case, so it might do strange stuff. Anyway, I hit done now and you will see what it does. Let's try to see what it does also with reminders. So remind me about this in 30 minutes.", "English", ["2026-12-12 15:26"]),
 ("15:49", "Remind me at 6 pm today that I should give the Transport Amy session information on the missing emoji. I say Transportami in Italian. Yeah, whatever, it doesn't understand it, but you can fix that note.", "English", ["2026-12-12 18:00"]),
]
cases += [(n, l, dt.datetime.fromisoformat("2026-12-12 " + t), w) for t, n, l, w in LOG]
DAYS = {"today": 0, "tonight": 0, "tomorrow": 1, "the day after tomorrow": 2, "day after tomorrow": 2, "next week": 7}
def v1_to_fields(o):
    f = {k: o[k] for k in ("clock", "part_of_day", "same_time") if k in o}
    i = o.get("in")
    if isinstance(i, dict):
        f["hours_later"] = i.get("hours", 0); f["minutes_later"] = i.get("minutes", 0)
    day = str(o.get("day") or "").strip().lower()
    if day in DAYS: f["days_later"] = DAYS[day]
    elif re.match(r"in (\d+) days?", day): f["days_later"] = int(re.match(r"in (\d+)", day).group(1))
    elif re.match(r"\d{1,2}/\d{1,2}", day): f["date"] = day
    elif day: f["weekday"] = day
    return f
def resolve(text, v1, now):
    m = re.search(r"\{.*\}", text)
    try:
        o = json.loads(re.sub(r':\s*(\d{1,2}:\d{2})', r': "\1"', m.group(0)))
    except Exception:
        return "bad"
    return T.resolve(v1_to_fields(o) if v1 else o, now)
for name in sys.argv[1:]:
    system = open(name).read(); v1 = "V1" in name
    right = 0; total = 0
    for note, l, now, want in cases:
        a = ask(system, f"Voice note, in {l}:\n{note}")
        reminds = re.findall(r"REMIND:\s*(.*?)\s*\|", a)
        got = [resolve(r, v1, now) for r in reminds]
        ok = sorted(got) == sorted(want)
        right += ok; total += 1
        print(("ok " if ok else "XX ") + note[:70].replace("\n", " "), "|", " / ".join(reminds), "|", got, "want", want, flush=True)
    print(name, "RIGHT", right, "of", total, flush=True)
