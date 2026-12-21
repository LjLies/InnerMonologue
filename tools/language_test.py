# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""Compares language identifiers on the labelled notes of earlier batteries, the time test's
phrases, and the first 3 and 5 words of every note: the old common-word list, Lingua (all
languages, and Parakeet v3's 25) and MediaPipe's language detector, which the app runs
(data/LanguageId.kt). Results in docs/results/language/.

  pip install lingua-language-detector mediapipe
  python tools/language_test.py language_detector.tflite
"""
import json, re, sys, unicodedata, time
import os
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
R = os.path.join(ROOT, "docs/results/")
MODEL = sys.argv[1] if len(sys.argv) > 1 else "language_detector.tflite"
items = []
def jl(p):
    for l in open(R + p):
        d = json.loads(l); items.append((d["lang"], d["note"], p.split("/")[0]))
# labelled test notes from earlier batteries
for p in ["codex-review/tidy_it.jsonl", "codex-review/tidy_en.jsonl", "context-actions/cases.jsonl",
          "context-actions/holdout.jsonl", "context-actions/later-context.jsonl", "multi-reminder-trials/cases.jsonl"]:
    jl(p)
# LjL's ci499 notes that went wrong (from PR 76)
for t in ["Devo mettere a posto la stanza, fare il letto", "Dovrei davvero andare dal medico tra una settimana al massimo",
          "Ti spiacerebbe ricordarmi di andare dal parrucchiere dopo domani alle tre?",
          "La mia ricetta include farina, lievito, sale e zucchero"]:
    items.append(("it", t, "ci499"))
src = open(os.path.join(ROOT, "tools/time_test.py")).read()
cases = re.findall(r'\("([^"]+)", "2026', src)
labels = "en it en en it it it en it en en it en it en it en it en en it en it en it de de de de de fr fr fr fr fr es es es es es".split()
assert len(labels) == len(cases), (len(labels), len(cases))
for l, c in zip(labels, cases): items.append((l, c, "time-phrases"))
# short versions: first 3 and 5 words of every note
base = [i for i in items if i[2] not in ("time-phrases",)]
for n in (3, 5):
    for l, t, s in base:
        w = t.split()
        if len(w) > n: items.append((l, " ".join(w[:n]), f"first{n}"))

# --- detectors
COMMON = {
 "en": "the and to is it that of i you my have this with for was remind me need what be".split(),
 "it": ("il lo gli che di e per non sono ho mi una della del devo ricordami anche poi cosa questo").split(),
 "de": "der die das und ich nicht ist mit zu ein eine auf fur mich erinnere morgen auch noch dass wir".split(),
 "fr": "le les et je ne pas est des une du pour que qui dans moi rappelle avec sur au il".split(),
 "es": "el los las y que de es por para una con no me recuerdame manana tengo pero esta lo del".split(),
}
IT76 = "mia mio miei dal dalla alla alle allo nel nella sul sulla dei delle domani dopodomani oggi ieri dopo tra fra devi deve dovrei andare fare ricordarmi ricordati".split()
def words(t):
    t = unicodedata.normalize("NFD", t.lower()); t = re.sub(r"\p{M}+" if False else r"[\u0300-\u036f]+", "", t)
    return [w for w in re.split(r"[^\w']+", t) if w and not w.isdigit()]
def wordlist(t, common):
    w = words(t); c = {k: sum(x in s for x in w) for k, s in common.items()}
    best = max(c, key=c.get); second = sorted(c.values())[-2]
    return best if c[best] >= 2 and c[best] >= second * 2 else None
C76 = dict(COMMON); C76["it"] = COMMON["it"] + IT76

from lingua import LanguageDetectorBuilder, Language, IsoCode639_1
# Parakeet v3's 25 languages
P25 = "bg hr cs da nl en et fi fr de el hu it lv lt mt pl pt ro sk sl es sv ru uk".split()
langs = [Language.from_iso_code_639_1(getattr(IsoCode639_1, c.upper())) for c in P25 if hasattr(IsoCode639_1, c.upper())]
lin_all = LanguageDetectorBuilder.from_all_languages().build()
lin_25 = LanguageDetectorBuilder.from_languages(*langs).build()
lin_25lo = LanguageDetectorBuilder.from_languages(*langs).with_low_accuracy_mode().build()
def lin(d):
    def f(t):
        r = d.detect_language_of(t); return r.iso_code_639_1.name.lower() if r else None
    return f

from mediapipe.tasks import python as mpp
from mediapipe.tasks.python import text as mpt
mp = mpt.LanguageDetector.create_from_options(mpt.LanguageDetectorOptions(base_options=mpp.BaseOptions(model_asset_path=MODEL), max_results=3))
def mpf(t):
    r = mp.detect(t).detections; return r[0].language_code.split("-")[0] if r else None
def mp25(t):
    for d in mp.detect(t).detections:
        if d.language_code.split("-")[0] in P25: return d.language_code.split("-")[0]
    return None

dets = {"wordlist (main)": lambda t: wordlist(t, COMMON), "wordlist (#76)": lambda t: wordlist(t, C76),
        "lingua all": lin(lin_all), "lingua 25": lin(lin_25), "lingua 25 low": lin(lin_25lo),
        "mediapipe": mpf, "mediapipe 25": mp25}
groups = ["all", "full notes", "time-phrases", "first5", "first3"]
def grp(s):
    return {"time-phrases": "time-phrases", "first5": "first5", "first3": "first3"}.get(s, "full notes")
print("counts:", {g: sum(1 for i in items if grp(i[2]) == g) for g in groups[1:]})
wrongs = {}
for name, f in dets.items():
    t0 = time.time(); res = {g: [0, 0, 0] for g in groups}  # right, wrong, none
    for l, t, s in items:
        p = f(t); k = 0 if p == l else (2 if p is None else 1)
        res[grp(s)][k] += 1; res["all"][k] += 1
        if k == 1 and grp(s) in ("full notes", "time-phrases"): wrongs.setdefault(name, []).append((l, p, t[:70]))
    ms = (time.time() - t0) / len(items) * 1000
    print(f"{name:16s}", "  ".join(f"{g}: {r[0]}/{sum(r)} (wrong {r[1]}, none {r[2]})" for g, r in res.items()), f" {ms:.2f} ms")
for n in ("lingua 25", "mediapipe 25"):
    print("\n", n, "wrong on full notes / phrases:"); [print("  ", w) for w in wrongs.get(n, [])]
