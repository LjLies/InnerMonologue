"""Score ACTIONS answers (out.jsonl) against labelled cases, app-like parse+check, approximate timing."""
import json, re, sys, unicodedata
from datetime import datetime, timedelta
NOW = datetime(2026, 12, 9, 15, 20)
LINE = re.compile(r'^[\s*#>\-]*(TODO|TO-DO|REMIND|REMINDER|DONE|NONE)\b[\s*]*:?[\s*]*(.*)$', re.I)
JSON_START = re.compile(r'''^(?:\{\s*(?:["'}]|$)|\[\s*(?:["{\[\]0-9-]|true\b|false\b|null\b|$))''')
TEXT_KEYS = ["what to remind", "what", "reminder text", "reminder", "remind", "text", "todo", "task", "action", "label"]
REMIND_WORDS = ["remind", "reminder", "remember", "don't forget", "don’t forget", "dont forget", "alert me", "alarm", "wake me", "tell me", "let me know", "notify",
 "ricord", "promemoria", "non dimenticar", "non scordar", "avvis", "svegli", "dimmi", "allarme", "recuerd", "avisa", "rappelle", "rappel", "previens", "erinner", "wecke", "lembr", "avise"]
def fold(s):
    s = unicodedata.normalize('NFD', s.lower().strip()); s = re.sub(r'\p{M}+' if False else r'[\u0300-\u036f]+', '', s); return s.rstrip('.!')
def looks_json(t): return bool(JSON_START.search(t.lstrip().removeprefix('- ').lstrip()))
def json_obj(v):
    i = v.find('{')
    if i < 0: return None
    d = 0; q = False; e = False
    for j in range(i, len(v)):
        c = v[j]
        if e: e = False
        elif q and c == '\\': e = True
        elif c == '"': q = not q
        elif q: pass
        elif c == '{': d += 1
        elif c == '}':
            d -= 1
            if d == 0:
                try: return json.loads(v[i:j+1])
                except Exception: return None
    return None
def json_text(v):
    o = json_obj(v)
    if not isinstance(o, dict): return None
    for k in list(o):
        if fold(k).replace('_', ' ') in TEXT_KEYS and isinstance(o[k], str) and o[k].strip():
            t = o.pop(k).strip()
            if looks_json(t): return None
            return t, json.dumps(o)
    return None
def sep(v):
    if not v.startswith('{'): return v.find('|')
    d = 0; q = False; e = False
    for i, c in enumerate(v):
        if e: e = False
        elif q and c == '\\': e = True
        elif c == '"': q = not q
        elif q: pass
        elif c == '{': d += 1
        elif c == '}': d -= 1
        elif c == '|' and d == 0: return i
    return -1
def parse(out, new):
    acts = []; quirks = 0
    for raw in out.splitlines():
        m = LINE.search(raw.strip())
        if not m: continue
        v = m.group(2).strip().strip('"*`').strip(); k = m.group(1).upper()
        if k in ('TODO', 'TO-DO'):
            t = (json_text(v) or (None,))[0] if (looks_json(v) and new) else (None if looks_json(v) else v)
            if t and fold(t) not in {"none", "nessuno", "nessuna", "niente", "-", "n/a", "nothing"}: acts.append(('T', t.removesuffix('.'), None))
        elif k in ('REMIND', 'REMINDER'):
            s = sep(v)
            if s < 0:
                jt = json_text(v)
                if jt: quirks += 1
                if not (jt and new): continue
                label, wt = jt
            else:
                wt, label = v[:s].strip(), v[s+1:].strip()
                if looks_json(label):
                    jt = json_text(label) if new else None
                    if not jt: continue
                    label = jt[0]
            label = label.removesuffix('.')
            if label.strip(): acts.append(('R', label, wt))
    return acts, quirks
def words(s): return set(re.findall(r'\w+', fold(s)))
def check(acts, note):
    asks = any(w in fold(note) for w in REMIND_WORDS)
    rk = {fold(a[1]) for a in acts if a[0] == 'R'}; seen = set(); nw = words(note); res = []
    for a in acts:
        if a[0] == 'R':
            if asks: res.append(a)
        else:
            k = fold(a[1]); w = words(a[1])
            echo = len(nw) >= 5 and sum(1 for x in nw if x in w) >= len(nw) * 0.85
            if k not in rk and not echo and k not in seen: seen.add(k); res.append(a)
    return res
WD = ['monday','tuesday','wednesday','thursday','friday','saturday','sunday']
def when(wt):
    o = json_obj(wt) if wt else None
    if not isinstance(o, dict): return None
    base = NOW
    inn = o.get('in')
    if isinstance(inn, dict) and inn:
        try: return NOW + timedelta(hours=float(inn.get('hours', 0) or 0), minutes=float(inn.get('minutes', 0) or 0), days=float(inn.get('days', 0) or 0))
        except Exception: return None
    day = str(o.get('day', '') or '').lower().strip(); d = NOW.date(); haveday = False
    if day:
        haveday = True
        if day == 'today': pass
        elif day == 'tomorrow': d += timedelta(1)
        elif 'after tomorrow' in day: d += timedelta(2)
        elif day.removeprefix('next ') in WD: n = WD.index(day.removeprefix('next ')); d += timedelta((n - d.weekday()) % 7 or 7)
        elif day == 'next week': d += timedelta(7)
        elif re.match(r'in (\d+) days?', day): d += timedelta(int(re.match(r'in (\d+)', day).group(1)))
        elif re.match(r'\d{1,2}/\d{1,2}', day):
            dd, mm = map(int, day.split('/')[:2]);
            try: d = datetime(2026 if mm >= 12 else 2027, mm, dd).date()
            except Exception: return None
        else: return None
    clock = str(o.get('clock', '') or '').strip(); pod = str(o.get('part_of_day', '') or '').lower()
    h, mi = None, 0
    if clock:
        m = re.match(r'^(\d{1,2})(?:[:.h](\d{2}))?$', clock)
        if not m: return None
        h, mi = int(m.group(1)), int(m.group(2) or 0)
        if pod in ('afternoon', 'evening', 'night') and h < 12: h += 12
    elif pod:
        h = {'morning': 9, 'noon': 12, 'afternoon': 15, 'evening': 19, 'night': 21, 'midnight': 0}.get(pod)
        if h is None: return None
    elif not haveday: return None
    else: h = 9
    t = datetime(d.year, d.month, d.day, h % 24, mi)
    if clock and not pod and not haveday and t < NOW: t += timedelta(hours=12) if h < 12 and t + timedelta(hours=12) > NOW else timedelta(1)
    return t
def match(groups, text):
    t = fold(text)
    return all(any(fold(o) in t for o in g) for g in groups)
def score(case, acts):
    exp_t = case.get('todos', []); exp_r = case.get('reminders', [])
    todos = [a for a in acts if a[0] == 'T']; rems = [a for a in acts if a[0] == 'R']
    got_t = 0; used = set()
    for g in exp_t:
        for i, a in enumerate(todos + rems):
            if i not in used and match(g, a[1]): used.add(i); got_t += 1; break
    got_r = 0; good_time = 0; usedr = set()
    for r in exp_r:
        for i, a in enumerate(rems):
            if i not in usedr and match(r['contains'], a[1]):
                usedr.add(i); got_r += 1
                if r.get('at'):
                    w = when(a[2])
                    if w and w == datetime.fromisoformat(r['at']): good_time += 1
                break
    extra = len(acts) - got_r - got_t
    return dict(todo=got_t, todo_exp=len(exp_t), rem=got_r, rem_exp=len(exp_r), time=good_time,
                time_exp=sum(1 for r in exp_r if r.get('at')), extra=max(extra, 0),
                exact=(got_t == len(exp_t) and got_r == len(exp_r) and extra <= 0))
