import json, sys, os
sys.path.insert(0, os.path.dirname(__file__))
from examples import EX
I18N = os.path.join(os.path.dirname(__file__), 'i18n')
LANGS = ['en','ca','de','es','fr','hu','hy','it','ja','ko','lt','nl','pl','pt','pt_BR','ru','sv','tr','uk','zh_CN','zh_TW']
strings = {}
for l in LANGS:
    d = {}
    for line in open(os.path.join(I18N, l + '.txt'), encoding='utf-8'):
        line = line.rstrip('\n')
        if not line: continue
        k, v = line.split('=', 1)
        d[k] = v
    strings[l] = d
out = {'version': 1, 'langs': LANGS, 'strings': strings, 'examples': []}
for e in EX:
    scm = json.dumps(e['scm'], ensure_ascii=False, separators=(',', ':'))
    scm = scm.replace('{{title}}', '{{%s.t}}' % e['id'])
    item = {'id': e['id'], 'cat': e['cat'], 'icon': e['icon'],
            'scm': '#|\n$JSON\n' + scm + '\n|#', 'bky': e['bky']}
    if e.get('screens'):
        item['screens'] = []
        for sc in e['screens']:
            s2 = json.dumps(sc['scm'], ensure_ascii=False, separators=(',', ':')).replace('{{title}}', '{{%s.t}}' % e['id'])
            item['screens'].append({'name': sc['name'], 'scm': '#|\n$JSON\n' + s2 + '\n|#', 'bky': sc['bky']})
    if e.get('assets'):
        item['assets'] = e['assets']
    out['examples'].append(item)
dest = sys.argv[1]
json.dump(out, open(dest, 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
print(dest, os.path.getsize(dest))
