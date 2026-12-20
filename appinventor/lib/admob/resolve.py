#!/usr/bin/env python3
"""Downloads an Android library from Google's Maven repository with the
libraries it depends on (compile and runtime scope), keeping the newest
version asked for when two libraries ask for different ones.

usage: resolve.py OUTDIR group:artifact:version [...]
The version can be "latest" for the newest stable release.
Prints one line per library: group:artifact:version file
"""
import os, re, sys, time, urllib.error, urllib.request, xml.etree.ElementTree as ET

REPOS = ['https://maven.google.com/', 'https://repo.maven.apache.org/maven2/']
NS = '{http://maven.apache.org/POM/4.0.0}'


def fetch(path):
    """Reads path from the first repository that has it. A repository that answers
    "not found" is skipped; any other failure (a busy server, a dropped connection) is
    tried again a few times, waiting longer each time."""
    missing = set()
    for attempt in range(5):
        for r in REPOS:
            if r in missing:
                continue
            try:
                with urllib.request.urlopen(r + path, timeout=60) as f:
                    return f.read()
            except urllib.error.HTTPError as e:
                if e.code in (403, 404, 410):
                    missing.add(r)
            except Exception:
                pass
        if len(missing) == len(REPOS):
            return None
        time.sleep(2 ** attempt * 3)
    return None


def vkey(v):
    return [int(x) if x.isdigit() else -1 for x in re.split(r'[.\-]', v)]


def clean(v):
    """A plain version stays as it is; a range like [1.3,2) is kept for in_range."""
    return (v or '').strip()


def versions(g, a):
    data = fetch('%s/%s/maven-metadata.xml' % (g.replace('.', '/'), a))
    if not data:
        return []
    root = ET.fromstring(data)
    return [v.text.strip() for v in root.iter('version') if v.text]


def in_range(g, a, spec):
    """The newest stable version inside a Maven range such as [1.3,2) or [16,17)."""
    m = re.match(r'^([\[(])\s*([^,]*?)\s*(?:,\s*([^\])]*?)\s*)?([\])])$', spec)
    if not m:
        return spec
    lo_inc, lo, hi, hi_inc = m.group(1) == '[', m.group(2), m.group(3), m.group(4) == ']'
    if hi is None:              # [1.0] is exactly 1.0
        return lo
    ok = []
    for v in versions(g, a):
        if not re.fullmatch(r'[0-9.]+', v):
            continue
        if lo and (vkey(v) < vkey(lo) or (not lo_inc and vkey(v) == vkey(lo))):
            continue
        if hi and (vkey(v) > vkey(hi) or (not hi_inc and vkey(v) == vkey(hi))):
            continue
        ok.append(v)
    if not ok:
        return lo or spec
    return max(ok, key=vkey)


def pom(g, a, v):
    data = fetch('%s/%s/%s/%s-%s.pom' % (g.replace('.', '/'), a, v, a, v))
    return ET.fromstring(data) if data else None


def deps_of(root):
    out = []
    props = {}
    pe = root.find(NS + 'properties')
    if pe is not None:
        for c in pe:
            props[c.tag.replace(NS, '')] = (c.text or '').strip()
    ds = root.find(NS + 'dependencies')
    if ds is None:
        return out
    for d in ds.findall(NS + 'dependency'):
        scope = (d.findtext(NS + 'scope') or 'compile').strip()
        if scope not in ('compile', 'runtime') or (d.findtext(NS + 'optional') or '') == 'true':
            continue
        v = d.findtext(NS + 'version') or ''
        v = re.sub(r'\$\{([^}]+)\}', lambda m: props.get(m.group(1), ''), v)
        out.append((d.findtext(NS + 'groupId').strip(), d.findtext(NS + 'artifactId').strip(), clean(v)))
    return out


def latest(g, a):
    """Newest stable release listed in the repository's maven-metadata.xml."""
    data = fetch('%s/%s/maven-metadata.xml' % (g.replace('.', '/'), a))
    if not data:
        sys.exit('Cannot read the versions of %s:%s' % (g, a))
    root = ET.fromstring(data)
    vs = [v.text.strip() for v in root.iter('version') if v.text]
    stable = [v for v in vs if re.fullmatch(r'[0-9.]+', v)]
    if not stable:
        sys.exit('No stable version of %s:%s' % (g, a))
    return max(stable, key=vkey)


def main():
    outdir = sys.argv[1]
    os.makedirs(outdir, exist_ok=True)
    chosen = {}
    queue = []
    for x in sys.argv[2:]:
        g, a, v = x.split(':')
        if v == 'latest':
            v = latest(g, a)
            print('LATEST %s:%s %s' % (g, a, v), file=sys.stderr)
        queue.append((g, a, v))
    while queue:
        g, a, v = queue.pop(0)
        if not v:
            continue
        if v[0] in '[(':
            v = in_range(g, a, v)
        key = g + ':' + a
        if key in chosen and vkey(chosen[key]) >= vkey(v):
            continue
        chosen[key] = v
        root = pom(g, a, v)
        if root is None:
            print('MISSING POM', key, v, file=sys.stderr)
            continue
        queue.extend(deps_of(root))
    for key in sorted(chosen):
        g, a = key.split(':')
        v = chosen[key]
        root = pom(g, a, v)
        pack = (root.findtext(NS + 'packaging') if root is not None else None) or 'jar'
        ext = 'aar' if pack == 'aar' else 'jar'
        base = '%s/%s/%s/%s-%s' % (g.replace('.', '/'), a, v, a, v)
        data = fetch(base + '.' + ext)
        if data is None and ext == 'jar':
            ext = 'aar'
            data = fetch(base + '.aar')
        if data is None:
            print('MISSING', key, v, file=sys.stderr)
            continue
        name = '%s-%s.%s' % (a, v, ext)
        open(os.path.join(outdir, name), 'wb').write(data)
        print('%s:%s %s' % (key, v, name))


main()
