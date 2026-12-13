# The focused set: reminders counted right? tidying as good as today's?
import json, re, sys, difflib
from collections import defaultdict
_src = open("analyse.py").read()
exec(_src[_src.index("ENGLISH ="):_src.index('variants = ["base"')])
sub = {c[0]: c for c in json.load(open("subset.json"))}
rows = [json.loads(l) for l in open("out.jsonl")]
by = defaultdict(dict)
for r in rows:
    if r["id"] in sub: by[r["id"]][r["variant"]] = r
def count_of(v, r):
    t = r["tidy"]
    if v == "base": return sum(1 for k, _ in actions(r["actions"]) if k == "REMIND")
    if v in ("m0", "b0"):
        m = re.search(r"REMINDER:\s*(\w+)", t); return None if not m else (1 if m.group(1).lower().startswith("y") else 0)
    if v in ("mN", "bN", "bT"):
        m = re.search(r"REMINDERS:\s*(\d+)", t); return None if not m else int(m.group(1))
    if v == "m2":
        acts = t.split("ACTIONS:", 1)[1] if "ACTIONS:" in t else None
        return None if acts is None else sum(1 for k, _ in actions(acts) if k == "REMIND")
def body_of(v, r):
    t = r["tidy"].split("NOTE:", 1)[-1] if "NOTE:" in r["tidy"] else ""
    for lab in ("REMINDERS:", "REMINDER:", "ACTIONS:"):
        t = t.split(lab)[0]
    return t.strip()
V = ["base", "bN", "bT"]
st = {v: defaultdict(int) for v in V}; bad = defaultdict(list)
for cid, d in by.items():
    exp = sub[cid][5]
    for v in V:
        if v not in d: continue
        r = d[v]; s = st[v]; s["n"] += 1
        c = count_of(v, r)
        if c is None: s["no_answer"] += 1; bad[v].append((cid, "no answer", exp, None))
        else:
            ok = (c > 0) == (exp > 0) if v in ("m0", "b0") else c == exp
            s["count_right"] += ok
            s["kind_right"] += (c > 0) == (exp > 0)
            if not ok: bad[v].append((cid, "count", exp, c))
        body = body_of(v, r)
        s["bullets"] += bullets_ok(body, r["listed"])
        k, n = kept(r["note"], body); s["kept"] += k; s["facts"] += n
        s["time"] += r["t_tidy"] + r.get("t_act", 0)
for v in V:
    s = st[v]
    print(f"{v:4}: {s['n']} notes; reminders right {s['count_right']} (reminder or not right {s['kind_right']}), no answer {s['no_answer']}; bullets ok {s['bullets']}; facts kept {s['kept']}/{s['facts']}; time {s['time']:.0f} s")
if "-v" in sys.argv:
    for v in V:
        print(f"\n## {v} wrong:", ", ".join(f"{cid} (expected {e}, got {g})" for cid, _, e, g in bad[v]))
