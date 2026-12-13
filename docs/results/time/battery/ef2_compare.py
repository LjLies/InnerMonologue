# F against F2 (F with examples of "to" times, a date in words, a holiday and "this time"), case
# by case; F's answers re-scored with run2.py's current reading, F2 from f2.log. 2026-12-13.
import re, json, sys
sys.argv = ["x"]
src = open("run2.py").read(); src = src[:src.index("for name in")]
src = src.replace('eng = litert_lm.Engine', 'eng = None and litert_lm.Engine')
exec(src)
def lines(path, which):
    out, cur = {}, []
    for l in open(path):
        m = re.match(r"(ok|XX) (\w\w) ('.*?'|\".*?\")\s+(\{.*?\}|\S.*?)\s+(\d{4}-\d\d-\d\d \d\d:\d\d|none|\? clock) want (.*)$", l.rstrip())
        if m: cur.append(m.groups())
        m2 = re.match(r"(\S+\.txt) RIGHT", l)
        if m2: out.setdefault(m2.group(1), []).append(cur); cur = []
    return out
def ok(got, want): return got[5:] in want.split("|")
F = {}
for path in ("efg.log", "wide.log"):
    for blk in lines(path, "F.txt")["F.txt"]:
        for r in blk: F[(r[1], r[2])] = r
F2 = {}
for blk in lines("f2.log", "F2.txt")["F2.txt"]:
    for r in blk: F2[(r[1], r[2])] = r
SEEN = {"'at a quarter to nine'", "'alle sette meno dieci'", "\"domani a quest'ora\"", "'on Christmas Eve'", "'la vigilia di Natale'", "'on December 20th at 10 am'", "'il 20 dicembre'", "'at ten to six'"}
t = {"F": 0, "F2": 0, "n": 0}
for k, r2 in F2.items():
    r1 = F[k]; o1 = ok(r1[4], r1[5]); o2 = ok(r2[4], r2[5])
    if k[1] in SEEN: print("(in the examples)", k, "F", r1[4], "F2", r2[4], r2[3]); continue
    t["F"] += o1; t["F2"] += o2; t["n"] += 1
    if o1 != o2: print("F2 " + ("gains" if o2 else "loses"), k[0], k[1], r1[3], "->", r2[3])
print(t)
