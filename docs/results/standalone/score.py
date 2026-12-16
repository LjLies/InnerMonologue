# SPDX-FileCopyrightText: 2026 LjL
# SPDX-License-Identifier: GPL-3.0-or-later
"""Run here after compileDebugKotlin, with JAVA_HOME and GRADLE_USER_HOME set."""
import base64, json, os, runpy, subprocess
from pathlib import Path

root = Path(__file__).resolve().parents[3]
cases = runpy.run_path(str(root / 'docs/results/lists/new68/cases.py'))['CASES']
classes = root / 'app/build/intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes'
cache = Path(os.environ['GRADLE_USER_HOME']) / 'caches/modules-2/files-2.1/org.jetbrains.kotlin/kotlin-stdlib'
stdlib = next(cache.glob('2.4.21/*/*.jar'))

def encode(text):
    return base64.b64encode(text.encode()).decode()

records = [json.loads(line) for line in Path('answers.jsonl').read_text().splitlines()]
inputs = ''.join(encode(r['sent'].splitlines()[-1]) + '\t' + encode(r['answer']) + '\n' for r in records)
lines = subprocess.check_output(['java', '-cp', os.pathsep.join(map(str, [classes, stdlib])), 'Check.java'],
                                input=inputs, text=True).splitlines()
results = {(r['id'], r['tag']): line.split('\t', 2) for r, line in zip(records, lines, strict=True)}
tags = ['app', 'standalone', 'subject', 'example', 'routed']
for i, lang, transcript, target in cases:
    original_routing = 'app' if results[i, 'app'][0] == 'true' else 'standalone'
    results[i, 'routed'] = results[i, original_routing]
for tag in tags:
    good = {i for i, lang, transcript, target in cases if results[i,tag][1] == target}
    if tag == 'app':
        original = good
    print(tag, len(good), 'lost', sorted(original-good), 'gained', sorted(good-original))
print('All missed', [i for i,_,_,target in cases if all(results[i,t][1]!=target for t in tags)])
with Path('comparison.md').open('w') as f:
    print('# Filtered responses by note', file=f)
    for i,lang,transcript,target in cases:
        print(f'\n## {i} · {target}\n\n{transcript}\n', file=f)
        for tag in tags:
            _,label,answer = results[i,tag]
            print(f'- **{tag}** ({label}) `{answer}`', file=f)
