"""Replay the app's initial hybrid search against baseline notes, with and without tags."""
from collections import defaultdict
import json
import math
import re
import sqlite3

import litert_lm
from search_replay import HERE, QUERIES, parse

EXTRA = [
    ('question','What was my idea for the app interface?', 'n2'),
    ('question','What did I say I liked about the hotel I stayed at?', 'n10'),
    ('question','How did I fix the bathroom leak?', 'n13'),
    ('question','What do I need to do about the appointment for my teeth?', 'r1'),
    ('question','Cosa devo ricordare di pagare lunedì?', 'r9'),
    ('question','What did I have to do with my library book?', 't2'),
    ('question','Che cosa devo rinnovare per continuare ad allenarmi?', 't8'),
    ('question','What should I do before taking the trip?', 'a9'),
    ('question','Dove devo portare l’auto giovedì?', 'a16'),
    ('question','À qui dois-je téléphoner au sujet du chauffage ?', 'battery-62'),
]
APP = HERE.parents[2]/'app/src/main/java/io/github/ljlies/innermonologue'
store_code = (APP/'data/NoteStore.kt').read_text()
search_code = (APP/'data/Search.kt').read_text()
stop = set(re.findall(r'"([^"]+)"',store_code.split('val STOPWORDS = setOf(')[1].split(')')[0]))
def const(code, name):
    return float(re.search(fr'const val {name} = ([0-9.]+)',code).group(1))
floor = const(search_code, 'FLOOR')
margin = const(search_code, 'MARGIN')
max_related = int(const(search_code, 'MAX_RELATED'))
min_words = int(const(store_code, 'MIN_WORDS_FOR_SOME'))
max_some = int(const(store_code, 'MAX_SOME'))

def words(s):
    return re.findall(r'[^\W_]+',s.lower())

def lexical(rows, keep_tags):
    db = sqlite3.connect(':memory:')
    db.execute('CREATE VIRTUAL TABLE notes_fts USING fts4(title, body, transcript, category, tags, tokenize=unicode61)')
    for r in rows:
        meta = r['parsed']
        db.execute('INSERT INTO notes_fts VALUES (?, ?, ?, ?, ?)',
                   (meta.get('TITLE',''),meta['BODY'],r['note'],meta.get('CATEGORY',''),' '.join(meta['TAGS']) if keep_tags else ''))
    def match(terms):
        return [i for i, in db.execute('SELECT docid FROM notes_fts WHERE notes_fts MATCH ? ORDER BY docid DESC',
                                        (' '.join(term+'*' for term in terms),))]
    def search(query):
        terms = words(query)
        exact = match(terms)
        scores = defaultdict(float)
        if len(terms) >= min_words:
            exact_ids = set(exact)
            for word in dict.fromkeys(terms):
                if word in stop or (len(word)<3 and not any(c.isdigit() for c in word)):
                    continue
                ids = match([word])
                if not ids or (len(rows)>=4 and len(ids)*2>len(rows)):
                    continue
                weight = math.log1p(len(rows)/len(ids))
                for i in ids:
                    if i not in exact_ids:
                        scores[i] += weight
        best = max(scores.values(),default=0)
        partial = sorted((i for i,s in scores.items() if s>=best/2),key=lambda i:(-scores[i],-i))[:max_some]
        return exact, partial
    return search, db

def main():
    source = map(json.loads,(HERE/'raw.jsonl').read_text().splitlines())
    rows = [dict(r, parsed=parse(r['answer'])) for r in source if (r['inventory'],r['variant'])==('seeded','baseline')]
    assert len(rows)==27
    queries = QUERIES+EXTRA
    model = HERE/'embeddinggemma-2-text-270m.litertlm'
    with litert_lm.EmbeddingEngine(str(model),cache_dir=str(HERE/'embedding-cache')) as embedding:
        def normalized(text):
            v = embedding.compute_embedding(text, options=litert_lm.EmbeddingOptions(normalize=True)).embedding
            norm = math.sqrt(sum(x*x for x in v))
            return [x/norm for x in v]
        docs = [normalized((r['parsed'].get('TITLE') or ' '.join(r['note'].split()[:7]))+'\n'+(r['parsed']['BODY'] or r['note'])) for r in rows]
        query_vecs = [normalized(query) for _,query,_ in queries]
    outcomes = []
    with_tags, with_db = lexical(rows,True)
    without_tags, without_db = lexical(rows,False)
    for (kind,query,want),vec in zip(queries,query_vecs):
        sims = sorted(((i,sum(x*y for x,y in zip(doc,vec))) for i,doc in enumerate(docs,1)),key=lambda pair:-pair[1])
        def result(search):
            exact, partial = search(query)
            related = [i for i,s in sims if s>=floor and s>=sims[0][1]-margin and i not in exact][:max_related]
            ranked = exact+related+[i for i in partial if i not in exact and i not in related]
            return [rows[i-1]['id'] for i in ranked]
        outcomes.append(dict(kind=kind,query=query,want=want,with_tags=result(with_tags),without_tags=result(without_tags)))
    with_db.close()
    without_db.close()
    for kind in (None,'spoken','topic_or_synonym','question'):
        group = [r for r in outcomes if kind is None or r['kind']==kind]
        for variant in ('with_tags','without_tags'):
            print(kind,variant,'rank 1',sum(r['want'] in r[variant][:1] for r in group),
                  'top 5',sum(r['want'] in r[variant][:5] for r in group),'of',len(group))
    for r in outcomes:
        if r['with_tags'] != r['without_tags']:
            print(r)
    (HERE/'hybrid.json').write_text(json.dumps(outcomes,ensure_ascii=False,indent=2)+'\n')

if __name__ == '__main__':
    main()
