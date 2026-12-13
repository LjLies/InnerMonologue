# Would E and F disagreeing flag F's wrong times? (2026-12-13) From efg.log and wide.log.
import re
def load(path):
    res, cur = {}, []
    for l in open(path):
        m = re.match(r"(ok|XX) (\w\w) ('.*?'|\".*?\")\s+.*?(\d{4}-\d\d-\d\d \d\d:\d\d|none|\? clock) want ", l)
        if m: cur.append((m.group(2), m.group(3), m.group(4), m.group(1) == "ok"))
        m2 = re.match(r"(\S+\.txt) RIGHT", l)
        if m2: res[m2.group(1)] = cur; cur = []
    return res
total = {}
for path in ["efg.log", "wide.log"]:
    r = load(path)
    E = {(a, b): g for a, b, g, ok in r["E.txt"]}
    for a, b, g, ok in r["F.txt"]:
        k = ("agree" if E.get((a, b)) == g else "differ") + (", F right" if ok else ", F wrong")
        total[k] = total.get(k, 0) + 1
        if k == "agree, F wrong": print("missed:", a, b, g)
print(total)
