"""Category and counted-action checks from the fixed targets."""
from collections import Counter, defaultdict
import json
import re
import sys
import unicodedata

from search_replay import HERE, parse

setup = json.loads((HERE/'setup.json').read_text())
def norm(label):
    return ''.join(c for c in unicodedata.normalize('NFD',label.casefold().strip()) if not unicodedata.combining(c))

def cats(answer, variant):
    category = parse(answer).get('CATEGORY', '')
    labels = re.split('[,;/]',category) if variant == 'multi' else re.split('[,;/]',category,maxsplit=1)[:1]
    return [norm(s.strip(" *#\"'.")) for s in labels if s.strip(" *#\"'.")]

def match_plan(parsed):
    counts = [re.search(r'\d+',parsed.get(k,'')) for k in ('REMINDERS','TODOS')]
    if not all(counts):
        return '?'
    pair = tuple(int(m.group()) for m in counts)
    return {(0,0):'N',(1,0):'R',(0,1):'T'}.get(pair,'A')

def main():
    variants = defaultdict(list)
    for filename in ('raw.jsonl','mixed.jsonl','sparse-topic.jsonl'):
        path = HERE/filename
        if not path.exists():
            continue
        for line in path.read_text().splitlines():
            row = json.loads(line)
            variants[(filename,row['inventory'],row['variant'])].append(row)
    for (filename, inventory, variant), rows in variants.items():
        score = Counter()
        changes = []
        frequencies = Counter()
        terms = {norm(s) for s in setup['inventories'][inventory].split(',')}
        for r in rows:
            raw_labels = cats(r['answer'],variant)
            labels = raw_labels[:2]
            fields = parse(r['answer'])
            score['n'] += 1
            targets = [{norm(label) for label in group.split('/')} for group in r['expected'].split(',')]
            targets = [({'technical discussion'} if t=={'technology'} else t) for t in targets]
            label_set = set(labels)
            score['actions'] += r['kind'] != 'N'
            score['planning_on_actions'] += r['kind']!='N' and 'personal planning' in labels
            score['has_category'] += bool(labels)
            score['first_matches'] += bool(labels and any(labels[0] in t for t in targets))
            score['matches'] += any(label_set & t for t in targets)
            score['reuses'] += bool(labels and label_set <= terms)
            score['mixed2'] += len(targets)==2
            score['mixed2_all'] += len(targets)==2 and all(label_set & t for t in targets)
            score['two_on_one'] += len(targets)==1 and len(labels)>1
            score['multi_output'] += len(labels) > 1
            score['over_category_limit'] += len(raw_labels) > 2
            score['tagged'] += bool(fields['TAGS'])
            score['tags'] += len(fields['TAGS'])
            score['over_focused_tag_limit'] += variant == 'focused' and len(fields['TAGS']) > 2
            frequencies.update(norm(tag) for tag in fields['TAGS'])
            plan = match_plan(fields)
            score['counts_present'] += plan != '?'
            score['route_match'] += plan == r['kind']
            score['body_present'] += bool(fields['BODY'])
            if plan != r['kind']:
                changes.append((r['id'],r['kind'], plan, fields.get('REMINDERS'), fields.get('TODOS')))
            if '--detail' in sys.argv:
                print(filename,inventory,variant,r['id'],r['expected'],labels,fields['TAGS'])
        print(filename,inventory,variant,dict(score), 'tag repeats', {tag: n for tag,n in frequencies.items() if n>1}, 'routes', changes)

if __name__ == '__main__':
    main()
