# Reads out.jsonl and compares the merged variants with today's two requests.
import json, re, sys, difflib
from collections import defaultdict
rows = [json.loads(l) for l in open("out.jsonl")]
by = defaultdict(dict)
for r in rows: by[r["id"]][r["variant"]] = r
ENGLISH = {"reminder", "for", "the", "test", "another", "tomorrow", "about", "of", "to", "and", "note", "call", "quick", "new", "with", "remind", "code", "gate", "plumber", "tires", "tyres", "birth", "baby", "shopping", "list"}
LINE = re.compile(r"^[\s*#>\-]*(TODO|TO-DO|REMIND|REMINDER|NONE)\b[\s*]*:?[\s*]*(.*)$", re.I)
def split(text, merged):
    t = text.strip()
    head, _, rest = t.partition("NOTE:")
    if merged == "m0":
        body, found, acts = rest.partition("REMINDER:")
    elif merged:
        body, found, acts = rest.partition("\nACTIONS:")
        if not found:  # ACTIONS on the same line or missing
            body, found, acts = rest.partition("ACTIONS:")
    else:
        body, found, acts = rest, True, ""
    title = (re.search(r"TITLE:\s*(.*)", head) or [None, ""])[1].strip()
    cat = (re.search(r"CATEGORY:\s*(.*)", head) or [None, ""])[1].strip()
    return title, cat, body.strip(), acts, bool(found), "NOTE:" in t
def actions(text):
    out = []
    for raw in text.splitlines():
        m = LINE.match(raw.strip())
        if not m: continue
        k = m.group(1).upper().replace("TO-DO", "TODO").replace("REMINDER", "REMIND")
        v = m.group(2).strip()
        if k == "NONE": continue
        if k == "REMIND" and "|" in v: v = v.split("|", 1)[1].strip()
        out.append((k, v))
    return out
def bullets_ok(body, listed):
    lines = [l for l in body.splitlines() if l.strip()]
    b = sum(l.lstrip().startswith(("- ", "* ")) for l in lines)
    inline = any(re.search(r"[.!?;]\s+-\s+\S", l) for l in lines)
    return (listed is None and not inline) or (listed and b >= 2 and not inline) or (listed is False and b == 0 and not inline)
def title_ok(title, lang):
    return lang in (None, "English") or not (set(re.findall(r"[a-z]+", title.lower())) & ENGLISH)
def facts(note):
    # numbers, and capitalised words not at the start of a sentence: names, places, titles
    words = re.findall(r"(?<![.!?]\s)(?<!^)\b([A-ZÀ-Ý][\w'’-]+|\d+)", note)
    return {w.lower() for w in words}
def kept(note, body):
    f = facts(note)
    b = body.lower()
    return sum(1 for w in f if w in b), len(f)
variants = ["base", "m0", "m1", "m2"]
stats = {v: defaultdict(int) for v in variants}
diffs = {v: [] for v in variants}
for cid, d in by.items():
    if "base" not in d: continue
    b = d["base"]
    bt, bc, bb, _, _, _ = split(b["tidy"], False)
    ba = actions(b["actions"])
    for v in variants:
        if v not in d: continue
        r = d[v]; s = stats[v]; s["n"] += 1
        t, c, body, acts, found, hasnote = split(r["tidy"], "m0" if v == "m0" else v != "base")
        if v == "m0":
            flag = acts.strip().lower().startswith("yes")
            s["flag_right"] += flag == any(k == "REMIND" for k, _ in ba)
            a = [("REMIND", "")] if flag else []
            ba_cmp = [x for x in ba if x[0] == "REMIND"][:1]
        else:
            a = ba if v == "base" else actions(acts)
        s["format"] += hasnote and bool(t) and (found or v == "base")
        if r["listed"] is not None or True: s["bullets"] += bullets_ok(body, r["listed"])
        s["title"] += title_ok(t, r["lang"])
        s["time"] += r["t_tidy"] + r.get("t_act", 0)
        k, n_ = kept(r["note"], body); s["facts_kept"] += k; s["facts"] += n_
        if v == "base": continue
        ratio = difflib.SequenceMatcher(None, bb, body).ratio()
        s["body_same"] += body == bb
        s["body_close"] += ratio >= 0.9
        s["title_same"] += t == bt
        kinds = sorted(k for k, _ in a); bkinds = sorted(k for k, _ in (ba_cmp if v == "m0" else ba))
        s["actions_same_kinds"] += kinds == bkinds
        s["actions_leak"] += bool(re.search(r"^\s*(TODO|REMIND|ACTIONS)\b", body, re.M))
        lost = kept(r["note"], body)[0] < kept(r["note"], bb)[0]
        s["lost_facts"] += lost
        diffs[v].append((ratio, cid, r["note"], bb, body, ba, a, r["expected"]))
for v in variants:
    s = stats[v]; n = s["n"]
    print(f"{v}: {n} notes, format {s['format']}, bullets ok {s['bullets']}, titles in the note's language {s['title']}, facts kept {s['facts_kept']}/{s['facts']}, time {s['time']:.0f} s"
          + ("" if v == "base" else f", note identical {s['body_same']}, note ≥90% similar {s['body_close']}, same title {s['title_same']}, same kinds of actions {s['actions_same_kinds']}, reminder flag agrees {s['flag_right']}, action lines in the note {s['actions_leak']}, notes keeping fewer facts than today's {s['lost_facts']}"))
if "-v" in sys.argv:
    for v in variants[1:]:
        print(f"\n######## {v}: notes furthest from today's, and every action difference")
        for ratio, cid, note, bb, body, ba, a, exp in sorted(diffs[v]):
            show = ratio < 0.9 or (v != "m0" and sorted(k for k, _ in a) != sorted(k for k, _ in ba)) or (v != "m0" and exp)
            if not show: continue
            print(f"\n== {cid} ({ratio:.2f}) {note[:200]}")
            if exp: print("   expected:", exp)
            if ratio < 0.9: print("   today:  ", bb.replace("\n", " / ")[:300]); print("   merged: ", body.replace("\n", " / ")[:300])
            print("   actions today: ", ba); print("   actions merged:", a)
