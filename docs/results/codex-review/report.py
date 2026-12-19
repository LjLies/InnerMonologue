import json, sys, collections
sys.path.insert(0, '/home/user/evalscripts')
from score import parse, check, score, when
cases = {}
for f in sys.argv[2:]:
    for l in open(f):
        r = json.loads(l); cases[r['id']] = r
outs = collections.defaultdict(dict)
for r in map(json.loads, open(sys.argv[1])): outs[r['prompt']][r['id']] = r['answer']
for p, ans in sorted(outs.items()):
    for new in (False, True):
        tot = collections.Counter(); q = 0; n = 0
        for i, a in ans.items():
            c = cases.get(i)
            if not c or ('todos' not in c and 'reminders' not in c): continue
            acts, qq = parse(a, new); q += qq; n += 1
            s = score(c, check(acts, c['note']))
            for k, v in s.items(): tot[k] += int(v)
        print(f"{p} parser={'new' if new else 'old'} notes={n} exact={tot['exact']} todos={tot['todo']}/{tot['todo_exp']} rem={tot['rem']}/{tot['rem_exp']} time={tot['time']}/{tot['time_exp']} extra={tot['extra']} quirkLines={q}")
