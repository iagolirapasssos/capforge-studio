#!/usr/bin/env python3
"""Gives the reference pages of the static site CapForge Studio's own header and footer.

Usage: brand-docs.py <site dir>
The documentation text comes from MIT App Inventor (CC BY-SA 4.0); the footer keeps
that attribution and license.
"""
import os
import re
import sys

site = sys.argv[1]
ref = os.path.join(site, 'reference')

NAV_RE = re.compile(r'<nav class="navbar.*?</nav>', re.S)
FOOTER_RE = re.compile(r'<div class="footer background-green">.*?\n</div>\n(?=<script)', re.S)
GOTO_RE = re.compile(r'window\.open\("http://ai2\.appinventor\.mit\.edu/", "new"\)')

STYLE = ('<style>.cf-top{display:flex;align-items:center;gap:12px;padding:10px 20px;background:#fff;'
         'border-bottom:1px solid #e1e4ee;font-family:Poppins,system-ui,sans-serif}'
         '.cf-top a{color:#3730A3;text-decoration:none}.cf-top b{font-size:18px;margin-right:auto}'
         '.cf-top .cf-btn{background:#4F46E5;color:#fff;border-radius:999px;padding:6px 14px}'
         '.cf-foot{padding:18px 20px;text-align:center;color:#5d6478;font-size:13px;'
         'font-family:Poppins,system-ui,sans-serif;border-top:1px solid #e1e4ee}'
         '.cf-foot a{color:#3730A3}body.mit_app_inventor{background:#f5f6fb}</style>')

changed = 0
for root, _dirs, files in os.walk(ref):
    for name in files:
        if not name.endswith('.html'):
            continue
        path = os.path.join(root, name)
        depth = os.path.relpath(site, root).replace(os.sep, '/')
        up = '' if depth == '.' else depth + '/'
        with open(path, encoding='utf-8') as f:
            html = f.read()
        orig = html
        nav = (STYLE + '<nav class="cf-top"><img src="%sstatic/images/capforge-icon.svg" width="30" '
               'height="30" alt=""><b><a href="%s">CapForge Studio</a></b>'
               '<a href="%shelp.html">Ajuda · Help</a>'
               '<a class="cf-btn" href="%s">Criar apps · Create apps</a></nav>') % (up, up, up, up)
        html = NAV_RE.sub(lambda m: nav, html, count=1)
        foot = ('<div class="cf-foot">CapForge Studio · Documentação baseada na documentação do '
                'MIT App Inventor, © Massachusetts Institute of Technology, sob a licença '
                '<a href="https://creativecommons.org/licenses/by-sa/4.0/" target="_blank" '
                'rel="noopener">CC BY-SA 4.0</a>. Documentation based on MIT App Inventor\'s, '
                'under the same license.</div>\n')
        html = FOOTER_RE.sub(lambda m: foot, html, count=1)
        html = GOTO_RE.sub('window.open("%s", "new")' % (up or './'), html)
        # Root-relative paths break when the site is served from a sub-folder (GitHub Pages).
        html = html.replace('src="/static/', 'src="%sstatic/' % up)
        html = html.replace('href="/static/', 'href="%sstatic/' % up)
        html = html.replace('<gcse:searchbox-only></gcse:searchbox-only>', '')
        if html != orig:
            with open(path, 'w', encoding='utf-8') as f:
                f.write(html)
            changed += 1
print('Branded %d reference pages' % changed)
