# b3: the two counts and an ITEM line. Counts as b2; ITEM text beside the title for single items.
import json, re
E = json.load(open("items.json")); SUB = {c[0]: c[5] for c in json.load(open("subset.json"))}
_src = open("analyse.py").read(); exec(_src[_src.index("ENGLISH ="):_src.index('variants = ["base"')])
ok = rem_ok = n = 0; wrong = []; singles = []; kf = [0, 0]; bul = 0
for l in open("out.jsonl"):
    r = json.loads(l)
    if r["variant"] != "b3" or r["id"] not in E: continue
    t = r["tidy"]; n += 1
    m = re.search(r"REMINDERS:\s*(\d+)", t); d = re.search(r"TODOS:\s*(\d+)", t)
    item = (re.search(r"ITEM:[ \t]*(.*)", t) or [None, ""])[1].strip()
    title = (re.search(r"TITLE:\s*(.*)", t) or [None, ""])[1].strip()
    body = t.split("NOTE:", 1)[-1].strip()
    k, f = kept(r["note"], body); kf[0] += k; kf[1] += f; bul += bullets_ok(body, r["listed"])
    if not (m and d): wrong.append(f"{r['id']} (none)"); continue
    total = int(m.group(1)) + int(d.group(1))
    if min(total, 2) in E[r["id"]]: ok += 1
    else: wrong.append(f"{r['id']} (expected {'/'.join(map(str, E[r['id']]))}, got {total})")
    rem_ok += int(m.group(1)) == SUB[r["id"]]
    if total == 1: singles.append((r["id"], item, title, r["note"][:80]))
print(f"b3: {n} notes, 0/1/2+ right {ok}, reminders right {rem_ok}, facts kept {kf[0]}/{kf[1]}, bullets ok {bul}")
print("   wrong:", ", ".join(wrong))
print("\nSingle items: ITEM | title | note")
for cid, item, title, note in singles: print(f"  {cid}: {item!r} | {title!r} | {note}")
