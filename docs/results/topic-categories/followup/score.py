"""Summarize topical category membership, cardinality, and the organization probes."""
from collections import Counter
import json
from pathlib import Path
import re
import sys

HERE = Path(__file__).resolve().parent
sys.path.insert(0,str(HERE.parent))
from metrics import norm, match_plan
from search_replay import parse

def rows(path):
    return [json.loads(line) for line in path.read_text().splitlines()] if path.exists() else []

def categories(answer, limit=None):
    value = parse(answer).get('CATEGORY','')
    labels = [norm(s.strip(" *#\"'.")) for s in re.split('[,;/]',value) if s.strip(" *#\"'.")]
    return list(dict.fromkeys(labels))[:limit]

def targets(case):
    return [{norm('Technical Discussion' if v=='Technology' else v) for v in group.split('/')}
            for group in case['expected'].split(',')]

def score(records,limit=None,detail=False):
    sizes = Counter()
    groups = {}
    counts = Counter()
    for r in records:
        want = targets(r)
        given = categories(r['answer'],limit)
        given_set = set(given)
        num = len(want)
        sizes[len(given)] += 1
        group = groups.setdefault(num,Counter())
        group['notes'] += 1
        group['any'] += any(given_set & w for w in want)
        group['all'] += all(given_set & w for w in want)
        group['exact'] += all(given_set & w for w in want) and len(given)==num
        group['extra'] += len(given)>num
        group['right_size'] += len(given)==num
        counts['planning_actions'] += r['kind']!='N' and 'personal planning' in given
        counts['action_notes'] += r['kind']!='N'
        counts['routes'] += r['kind']==match_plan(parse(r['answer']))
        if detail:
            print(r['id'],r['expected'],given)
    return dict(n=len(records),sizes=dict(sorted(sizes.items())),subjects={i:dict(groups[i]) for i in sorted(groups)}, counts=dict(counts))

def main():
    new = rows(HERE/'size.jsonl')
    first = [r for f in ('raw.jsonl','mixed.jsonl') for r in rows(HERE.parent/f) if r['inventory']=='seeded']
    totals = {}
    for variant, data, limit in [('topic',first,1),('multi',first,2),('free',new,None),('strict',new,None)]:
        relevant = [r for r in data if r['variant']==variant]
        totals[variant] = score(relevant,limit,detail='--detail' in sys.argv)
        print(variant,totals[variant])
    challenge = rows(HERE/'size-extra.jsonl')
    totals['challenge'] = {}
    for variant in ('free','strict'):
        selected = [r for r in challenge if r['variant']==variant]
        totals['challenge'][variant] = score(selected,detail='--detail' in sys.argv)
        print('challenge',variant,totals['challenge'][variant])
    org = rows(HERE/'organization.jsonl')
    control = {r['id']:r for r in rows(HERE.parent/'sparse-topic.jsonl')}
    control.update({r['id']:r for r in org if r['variant']=='control'})
    probes = {name:Counter() for name in ('starters','projects','production-cold','production-seeded')}
    for r in org:
        if r['variant'] == 'starters':
            expected = {norm(v) for v in r['expected_starters']}
            before = categories(control[r['id']]['answer']) if r['id'] in control else []
            after = categories(r['answer'])
            p = probes['starters']
            p['n'] += 1
            p['control_match'] += bool(expected.intersection(before))
            p['starters_match'] += bool(expected.intersection(after))
            p['control_planning'] += 'personal planning' in before
            p['starters_planning'] += 'personal planning' in after
            print('starters',r['id'],r['expected_starters'],before,after)
        if r['variant'] == 'projects':
            c = categories(r['answer'])
            field = re.search(r'^\s*[*#_>\-]*PROJECTS[\s*_]*:\s*(.*?)\s*$',r['answer'],re.M|re.I)
            ids = field.group(1).strip('* ') if field else '<missing>'
            correct = ids.casefold()=='none' if not r['expected_ids'] else set(re.split(r',\s*',ids))==set(r['expected_ids'])
            p = probes['projects']
            p['n'] += 1
            p['parent_match'] += norm(r['expected_category']) in c
            p['id_match'] += correct
            p['parent_and_id_match'] += correct and norm(r['expected_category']) in c
            p['expected_project'] += bool(r['expected_ids'])
            p['expected_project_match'] += bool(r['expected_ids']) and correct
            p['no_project_match'] += not r['expected_ids'] and correct
            print('projects',r['id'],r['expected_category'],c,r['expected_ids'],ids,correct)
        if r['variant'].startswith('production-'):
            labels = categories(r['answer'])
            candidates = ([{norm(v) for v in r['expected_starters']}] if r['variant']=='production-cold' else targets(r))
            parsed = parse(r['answer'])
            p = probes[r['variant']]
            p['n'] += 1
            p['expected_topic'] += any(w.intersection(labels) for w in candidates)
            p['action_notes'] += r['kind']!='N'
            p['planning_actions'] += r['kind']!='N' and 'personal planning' in labels
            p['same_action_route'] += r['kind']==match_plan(parsed)
            p['tags_present'] += bool(parsed['TAGS'])
    totals.update({probe:dict(result) for probe,result in probes.items()})
    print('organization totals',probes)
    (HERE/'scores.json').write_text(json.dumps(totals,indent=2)+'\n')

if __name__ == '__main__':
    main()
