import json, re, collections
EN = set("the a an and to of for in on with is are my i me remember buy call about from at this that it need have".split())
IT = set("il lo la le gli un una di da per con che non e è al alla del della dei mi ricordami comprare chiamare devo sono ho".split())
def lang(t):
    w = re.findall(r"[a-zà-ÿ']+", t.lower()); e = sum(x in EN for x in w); i = sum(x in IT for x in w)
    return 'en' if e > i else ('it' if i > e else '?')
cases = {}
for f in ['/home/user/evaldata/tidy_en.jsonl', '/home/user/evaldata/tidy_it.jsonl']:
    for l in open(f): c = json.loads(l); cases[c['id']] = c['lang']
rows = [json.loads(l) for l in open('/home/user/evaldata/mix.jsonl')]
by = collections.defaultdict(list)
for r in rows: by[(r['prompt'], cases[r['id']])].append(r)
for (p, lg), R in sorted(by.items()):
    wrong_t = wrong_n = 0; cats = collections.Counter(); ex = []
    for r in R:
        a = r['answer']; t = (re.search(r'TITLE:\s*(.*)', a) or [0, ''])[1]; n = a.split('NOTE:', 1)[-1]
        c = (re.search(r'CATEGORY:\s*(.*)', a) or [0, '-'])[1].strip(); cats[c] += 1
        lt, ln = lang(t), lang(n)
        if lt not in (lg, '?'): wrong_t += 1; ex.append(('title', r['id'], t[:50]))
        if ln not in (lg, '?'): wrong_n += 1; ex.append(('note', r['id'], n.strip()[:50]))
    it_cats = sum(v for k, v in cats.items() if k in ('Giardinaggio', 'Cucina', 'Casa'))
    print(f"{p:12} {lg} n={len(R):3} title-wrong-lang={wrong_t} note-wrong-lang={wrong_n} italian-categories={it_cats}")
    print('   top cats', cats.most_common(6)); [print('   ', e) for e in ex[:8]]
