"""stage.py 2: build jobs2 from out1. stage.py report: print the comparison."""
import json, sys, collections
sys.path.insert(0, '/tmp/exp/lib'); sys.path.insert(0, '/tmp/exp')
from score import parse, check, score, when, match, fold, REMIND_WORDS
import hints
from datetime import datetime
L = {"en": "English", "it": "Italian"}
cases = {json.loads(l)["id"]: json.loads(l) for l in open('/tmp/exp/all.jsonl')}
out = {}
for f in ['/tmp/exp/out1.jsonl', '/tmp/exp/out2.jsonl']:
    try:
        for l in open(f): r = json.loads(l); out[r['key']] = r['answer']
    except FileNotFoundError: pass
def counts(a):
    import re
    r = re.search(r'REMINDERS\s*:\s*(\d+)', a); t = re.search(r'TODOS\s*:\s*(\d+)', a)
    return (int(r.group(1)) if r else -1, int(t.group(1)) if t else -1)
def acts(answer, note, allow_rem):
    a, _ = parse(answer, True)
    if allow_rem:  # check() but keeping reminders
        rem = [x for x in a if x[0] == 'R']; rest = check([x for x in a if x[0] != 'R'] + [('R', x[1], x[2]) for x in rem], note + " remind")
        return rest
    return check(a, note)
def asks(note): return any(w in fold(note) for w in REMIND_WORDS)
groups = {'suggest': [], 'expand': [], 'one': [], 'nocount': []}
for i, c in cases.items():
    r, t = counts(out.get('tidy|' + i, ''))
    c['R'], c['T'] = r, t
    if r < 0 or t < 0: groups['nocount'].append(i); continue
    if r + t == 0: groups['suggest'].append(i)
    elif r + t == 1: groups['one'].append(i)
    else:
        found = len(acts(out['plain|' + i], c['note'], False))
        found_new = len(acts(out['plain|' + i], c['note'], r > 0))
        c['found'], c['found_new'] = found, found_new
        if found_new < r + t: groups['expand'].append(i)
if sys.argv[1] == '2':
    with open('/tmp/exp/jobs2.jsonl', 'w') as f:
        for i in groups['suggest']:
            c = cases[i]; v = f"Voice note, in {L[c['lang']]}:\n{c['note'].strip()}"
            for name, h in (('S1', hints.S1), ('S2', hints.S2)):
                f.write(json.dumps({"key": f"{name}|{i}", "system": "/tmp/exp/actions.txt", "user": h + v}, ensure_ascii=False) + "\n")
        for i in groups['expand']:
            c = cases[i]; v = f"Voice note, in {L[c['lang']]}:\n{c['note'].strip()}"
            for name, h in (('E0', hints.E0), ('E1', hints.E1)):
                f.write(json.dumps({"key": f"{name}|{i}", "system": "/tmp/exp/actions.txt", "user": h(c['R'], c['T']) + v}, ensure_ascii=False) + "\n")
    print({k: len(v) for k, v in groups.items()})
