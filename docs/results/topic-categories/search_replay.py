"""Small exact-FTS comparison. Queries and targets chosen before reviewing tag output."""
from collections import defaultdict
import json
from pathlib import Path
import re
import sqlite3

HERE = Path(__file__).resolve().parent
QUERIES = [
    ('spoken','record button','n2'), ('spoken','breakfast','n10'),
    ('spoken','pasta sauce','n11'), ('spoken','leaking tap','n13'),
    ('spoken','analisi del sangue','n19'), ('spoken','preventivo','n26'),
    ('spoken','dentist','r1'), ('spoken','water tomatoes','r4'),
    ('spoken','affitto','r9'), ('spoken','palestra','t8'),
    ('spoken','cat food','a3'), ('spoken','train hotel','a9'),
    ('spoken','terriccio','a13'), ('spoken','gommista','a16'), ('spoken','dentista bollo','a15'),
    ('topic_or_synonym','app design','n2'), ('topic_or_synonym','vacation','n10'),
    ('topic_or_synonym','recipe','n11'), ('topic_or_synonym','plumbing','n13'),
    ('topic_or_synonym','esami del sangue','n19'), ('topic_or_synonym','dental','r1'),
    ('topic_or_synonym','baking','r2'), ('topic_or_synonym','gardening','r4'),
    ('topic_or_synonym','pagamento','r9'), ('topic_or_synonym','spesa','r11'),
    ('topic_or_synonym','banking','t1'), ('topic_or_synonym','reading','t2'),
    ('topic_or_synonym','manutenzione auto','a16'), ('topic_or_synonym','viaggio','a9'),
    ('topic_or_synonym','giardinaggio','a13'),
]

LABELS = re.compile(r'^\s*[*#_>\-]*(TITLE|TITOLO|CATEGORY|CATEGORIES|CATEGORIA|TAGS?|ETICHETTE|REMINDERS|TODOS|NOTE|NOTA|TESTO)[\s*_]*:[\s*_]*(.*)$', re.I)
def parse(answer):
    fields = {}
    body = []
    for line in answer.strip().removeprefix('```').removesuffix('```').splitlines():
        match = LABELS.match(line) if not body else None
        if not match:
            if body or line.strip():
                body.append(line)
            continue
        label, value = match.groups()
        label = dict(TITOLO='TITLE', CATEGORIA='CATEGORY', CATEGORIES='CATEGORY', TAG='TAGS',
                     ETICHETTE='TAGS', NOTA='NOTE', TESTO='NOTE').get(label.upper(),label.upper())
        if label == 'NOTE':
            body.append(value)
        else:
            fields[label] = value.strip()
    body = [line.rstrip() for line in body if not line.strip().startswith('```')]
    body = ['- ' + line.strip()[2:] if line.strip().startswith(('* ', '• ', '– ')) else line for line in body]
    if sum(line.startswith('- ') for line in body) == 1:
        body = [line.removeprefix('- ') for line in body]
    fields['BODY'] = re.sub(r'\n{3,}', '\n\n', '\n'.join(body)).strip()
    tags = [s.strip().strip("#*\"'.").strip() for s in re.split('[,;]',fields.get('TAGS',''))]
    fields['TAGS'] = list(dict((s.lower(),s) for s in tags if s and s.lower() not in ('none','nessuno')).values())[:5]
    return fields

def replay(rows, keep_tags, fixed=None):
    con = sqlite3.connect(':memory:')
    con.execute('CREATE VIRTUAL TABLE notes_fts USING fts4(title, body, transcript, category, tags, tokenize=unicode61)')
    ids = []
    for r in rows:
        meta = parse(r['answer'])
        text = fixed[r['id']] if fixed else meta
        con.execute('INSERT INTO notes_fts VALUES (?, ?, ?, ?, ?)',
                    (text.get('TITLE',''),text['BODY'],r['note'],meta.get('CATEGORY',''),' '.join(meta['TAGS']) if keep_tags else ''))
        ids.append(r['id'])
    def find(query):
        terms = ' '.join(word+'*' for word in re.findall(r'[^\W_]+',query.lower()))
        return [ids[docid-1] for docid, in con.execute('SELECT docid FROM notes_fts WHERE notes_fts MATCH ? ORDER BY docid DESC',(terms,))]
    replay = [dict(kind=kind, query=query, want=want, hits=find(query)) for kind,query,want in QUERIES]
    con.close()
    return replay

def main():
    variants = defaultdict(list)
    for line in (HERE/'raw.jsonl').read_text().splitlines():
        row = json.loads(line)
        if row['inventory'] == 'seeded':
            variants[row['variant']].append(row)
    baseline = variants['baseline']
    base_text = {r['id']:parse(r['answer']) for r in baseline}
    variants = {'baseline':(baseline,True), 'baseline_minus_tags':(baseline,False),
                **{name:(variants[name],name=='focused') for name in ('topic','multi','focused')}}
    all_results = {}
    for name,(rows,with_tags) in variants.items():
        results = replay(rows,with_tags,fixed=base_text)
        all_results[name] = results
        print(name, [(kind,sum(r['want'] in r['hits'] for r in results if r['kind']==kind)) for kind in ('spoken','topic_or_synonym')],
              'other matches',sum(len(set(r['hits'])-{r['want']}) for r in results))
    for yes, no in zip(all_results['baseline'],all_results['baseline_minus_tags']):
        if yes['hits'] != no['hits']:
            print(yes['query'],yes['want'],yes['hits'],no['hits'])
    (HERE/'search.json').write_text(json.dumps(all_results,ensure_ascii=False,indent=2)+'\n')

if __name__ == '__main__':
    main()
