import json, re, sys
from collections import Counter, defaultdict
def plan(a):
    r = re.search(r'REMINDERS:\s*(\d+)', a); t = re.search(r'TODOS:\s*(\d+)', a)
    if not r or not t: return "?"
    r, t = int(r.group(1)), int(t.group(1))
    return "N" if (r, t) == (0, 0) else "R" if (r, t) == (1, 0) else "T" if (r, t) == (0, 1) else "A"
rows = [json.loads(l) for l in open("out.jsonl")]
for p in sorted({r["prompt"] for r in rows}):
    conf = defaultdict(Counter); wrong = []
    for r in rows:
        if r["prompt"] != p: continue
        g = plan(r["answer"]); conf[r["want"]][g] += 1
        if g != r["want"]: wrong.append((r["id"], r["want"], g, re.findall(r'(?:REMINDERS|TODOS):\s*\d+', r["answer"]), r["note"][:80]))
    print("==", p, "right:", sum(conf[w][w] for w in conf), "/", sum(sum(c.values()) for c in conf.values()))
    for w in "NRTA": print("  want", w, dict(conf[w]))
    for x in wrong: print("   ", *x)
