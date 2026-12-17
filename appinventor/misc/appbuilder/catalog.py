"""Writes the component catalog that the AI app builder (static/js/ai-appbuilder.js) uses.

python3 catalog.py <simple_components.json> <out catalog.json>
"""
import json
import sys

SKIP_CATS = {'INTERNAL', 'LEGOMINDSTORMS', 'EXPERIMENTAL'}
SKIP = {'TinyWebDB'}

src, dest = sys.argv[1], sys.argv[2]
out = {}
for c in json.load(open(src)):
    name = c['name']
    if name in SKIP or (c['categoryString'] in SKIP_CATS and name != 'Form'):
        continue
    if c.get('external') == 'true':
        continue
    designer = {}
    for p in c['properties']:
        designer[p['name']] = [p['editorType'], p.get('defaultValue', '')] + ([p['editorArgs']] if p.get('editorArgs') else [])
    blocks = {}
    for p in c['blockProperties']:
        if p.get('deprecated') == 'true':
            continue
        blocks[p['name']] = [p['type'], {'read-write': 'rw', 'read-only': 'r', 'write-only': 'w', 'invisible': 'i'}.get(p['rw'], p['rw'])]
    events = {e['name']: [q['name'] for q in e['params']] for e in c['events'] if e.get('deprecated') != 'true'}
    methods = {m['name']: [[q['name'] for q in m['params']], m.get('returnType', '')]
               for m in c['methods'] if m.get('deprecated') != 'true'}
    out[name] = {'v': int(c['version']), 'nv': c['nonVisible'] == 'true', 'cat': c['categoryString'],
                 'p': designer, 'b': blocks, 'e': events, 'm': methods}
json.dump(out, open(dest, 'w'), separators=(',', ':'), sort_keys=True)
print(dest, len(out))
