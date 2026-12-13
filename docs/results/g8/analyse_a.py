# The combined count (bA): things to do or be reminded of, as the buckets 0, 1, 2+.
import json, re, sys
from collections import defaultdict
E = json.load(open("items.json"))
LINE = re.compile(r"^[\s*#>\-]*(TODO|TO-DO|REMIND|REMINDER)\b", re.I)
res = defaultdict(dict)
for l in open("out.jsonl"):
    r = json.loads(l)
    if r["id"] not in E: continue
    if r["variant"] == "base":
        res[r["id"]]["today"] = (sum(1 for x in r["actions"].splitlines() if LINE.match(x.strip())), r)
    elif r["variant"] == "bA":
        m = re.search(r"THINGS:\s*(\d+)", r["tidy"])
        res[r["id"]]["count"] = (int(m.group(1)) if m else None, r)
    elif r["variant"] == "bI":
        m = re.search(r"ITEMS:\s*(\d+)", r["tidy"])
        res[r["id"]]["items"] = (int(m.group(1)) if m else None, r)
    elif r["variant"] == "b2":
        m = re.search(r"REMINDERS:\s*(\d+)", r["tidy"]); n = re.search(r"TODOS:\s*(\d+)", r["tidy"])
        res[r["id"]]["two"] = (int(m.group(1)) + int(n.group(1)) if m and n else None, r)
        res[r["id"]]["two_rem"] = (int(m.group(1)) if m else None, r)
SUB = {c[0]: c[5] for c in json.load(open("subset.json"))}
for v in ("today", "count", "items", "two"):
    ok = miss = n = 0; wrong = []
    for cid, d in res.items():
        if v not in d: continue
        n += 1; c = d[v][0]
        if c is None: miss += 1; wrong.append(f"{cid} (none)"); continue
        if min(c, 2) in E[cid]: ok += 1
        else: wrong.append(f"{cid} (expected {'/'.join(map(str, E[cid]))}, got {c})")
    print(f"{v}: {n} notes, right {ok}, no answer {miss}\n   wrong: {', '.join(wrong)}")
ok = n = 0; wrong = []
for cid, d in res.items():
    if "two_rem" not in d: continue
    n += 1; c = d["two_rem"][0]
    if c == SUB[cid]: ok += 1
    else: wrong.append(f"{cid} (expected {SUB[cid]}, got {c})")
print(f"two, its reminder count alone: {n} notes, right {ok}\n   wrong: {', '.join(wrong)}")
if "-t" in sys.argv:  # titles of the notes counted as one thing: would they do as the item's text?
    for cid, d in res.items():
        if "count" in d and d["count"][0] == 1:
            t = re.search(r"TITLE:\s*(.*)", d["count"][1]["tidy"])
            print(f"  {cid}: {t.group(1) if t else '?'}   <- {d['count'][1]['note'][:90]}")
