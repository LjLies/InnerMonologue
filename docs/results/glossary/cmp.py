# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
import json,re,sys
n=lambda s:re.sub(r'[^a-zà-ù0-9]','',s.lower())
# "Claude"/names counted when letters match, ignoring case, spaces and hyphens
cfgs=sys.argv[1:]; r={c:json.load(open(f'/tmp/exp/res-{c}.json')) for c in cfgs}
from collections import defaultdict
for c in cfgs:
    by=defaultdict(lambda:[0,0]); fp=[]; ch=0
    for g,x in zip(r['greedy'],r[c]):
        grp='native' if x['voice'] in('lessac','ryan-m') else 'accented' if x['voice'].startswith('l2') else 'it'
        for w in x['names']: by[grp][1]+=1; by[grp][0]+=n(w) in n(x['text'])
        if not x['names'] and g['text']!=x['text']: fp.append((x['id'],x['voice'],g['text'],x['text']))
    print(c,dict(by),'plain changed',len(fp)); 
    if c!='greedy':
        for f in fp: print('    ',*f[:2],'\n        ',f[2],'\n        ',f[3])
