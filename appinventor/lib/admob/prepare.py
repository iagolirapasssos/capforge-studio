#!/usr/bin/env python3
"""Turns the libraries that resolve.py downloaded into the files the AdMob
components use, and checks that a new SDK still fits CapForge.

usage: prepare.py RAWDIR OUTDIR LIST.txt

- A library that CapForge's Android support libraries already have, at the
  same or a newer version, is left out.
- Every other library is copied to OUTDIR as ads-<artifact>.<aar|jar>. The
  build server uses an ads- library in place of an older support copy.
- OUTDIR/SDK_VERSION gets the Mobile Ads SDK version and OUTDIR/SDKS.txt
  lists every SDK downloaded (play-services-ads, billing) with its version.
  The build server adds every ads-* file of OUTDIR to apps that use the AdMob
  or InAppBilling components.
- The build stops when the SDK asks for a newer Android version than the
  components declare, or its manifests name an activity, service, receiver or
  provider that the components do not add yet.
"""
import os, re, shutil, sys, zipfile
import xml.etree.ElementTree as ET

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.normpath(os.path.join(HERE, '..', '..'))
# CapForge's Android support libraries: the repository copy, or the copy that
# ships next to the build server (ADMOB_SUPPORT_DIR).
SUPPORT = os.environ.get('ADMOB_SUPPORT_DIR') or os.path.join(HERE, 'support')
if not os.path.isdir(SUPPORT):
    SUPPORT = os.path.join(ROOT, 'lib', 'android', 'support')
KNOWN = os.path.join(HERE, 'manifest-components.txt')
MAIN = {'play-services-ads': 24, 'play-services-ads-lite': 24, 'billing': 23,
        'text-recognition': 23, 'face-detection': 23, 'barcode-scanning': 23,
        'image-labeling': 23, 'inapp-sdk': 23, 'unity-ads': 23,
        'play-services-games-v2': 24}
# SDK: androidMinSdk of its components
A = '{http://schemas.android.com/apk/res/android}'


def vkey(v):
    return [int(x) if x.isdigit() else -1 for x in re.split(r'[.\-]', v)]


def support_versions():
    out = {}
    for f in os.listdir(SUPPORT):
        m = re.match(r'^([-a-z0-9]+)-([0-9.]+)\.(aar|jar)$', f)
        if m:
            out[m.group(1)] = m.group(2)
    return out


def classes(path):
    """Class names in an .aar or .jar, without META-INF and module-info."""
    def names(z):
        return set(n for n in z.namelist() if n.endswith('.class')
                   and not n.startswith('META-INF/') and 'module-info' not in n)
    with zipfile.ZipFile(path) as z:
        if path.endswith('.aar'):
            if 'classes.jar' not in z.namelist():
                return set()
            import io
            with zipfile.ZipFile(io.BytesIO(z.read('classes.jar'))) as inner:
                return names(inner)
        return names(z)


def main():
    raw, outdir, listfile = sys.argv[1:4]
    os.makedirs(outdir, exist_ok=True)
    for f in os.listdir(outdir):
        if f.startswith('ads-'):
            os.remove(os.path.join(outdir, f))
    have = support_versions()
    libs, problems, names, sdk = [], [], set(), None
    entries = []
    for line in open(listfile):
        parts = line.split()
        if len(parts) == 2:
            entries.append(parts)
    # Support libraries the SDK does not replace stay in the app. A new
    # library whose classes they already hold (appcompat-resources is inside
    # CapForge's appcompat) would put the same class in the app twice.
    replaced = set()
    for coord, fname in entries:
        g, a, v = coord.split(':')
        if a in have and vkey(have[a]) < vkey(v):
            replaced.add(a)
    kept = set()
    for f in os.listdir(SUPPORT):
        m = re.match(r'^([-a-z0-9]+)-([0-9.]+)\.(aar|jar)$', f)
        if m and m.group(1) not in replaced:
            kept |= classes(os.path.join(SUPPORT, f))
    sdks = {}
    for coord, fname in entries:
        g, a, v = coord.split(':')
        if a in MAIN:
            sdks[a] = v
    # An app gets the highest androidMinSdk of its components, so the libraries
    # may ask for up to that of the downloaded SDKs.
    MIN_SDK = max(MAIN[a] for a in sdks) if sdks else 24
    for coord, fname in entries:
        g, a, v = coord.split(':')
        if a in ('play-services-ads', 'play-services-ads-lite'):
            sdk = v
        if a in have and vkey(have[a]) >= vkey(v):
            print('keep support %s %s (SDK asks %s)' % (a, have[a], v))
            continue
        if a not in have and classes(os.path.join(raw, fname)) & kept:
            print('skip %s %s: CapForge support libraries already hold its classes' % (a, v))
            continue
        ext = fname.rsplit('.', 1)[1]
        target = 'ads-%s.%s' % (a, ext)
        shutil.copy(os.path.join(raw, fname), os.path.join(outdir, target))
        libs.append(target)
        print('use %s %s as %s%s' % (a, v, target,
              ' (newer than support %s)' % have[a] if a in have else ''))
        if ext != 'aar':
            continue
        with zipfile.ZipFile(os.path.join(raw, fname)) as z:
            root = ET.fromstring(z.read('AndroidManifest.xml'))
        us = root.find('uses-sdk')
        if us is not None and int(us.get(A + 'minSdkVersion', '1')) > MIN_SDK:
            problems.append('%s needs Android API %s, the components declare %d'
                            % (fname, us.get(A + 'minSdkVersion'), MIN_SDK))
        app = root.find('application')
        if app is not None:
            for el in app:
                if el.tag in ('activity', 'service', 'receiver', 'provider'):
                    names.add(el.get(A + 'name'))
    known = set(l.strip() for l in open(KNOWN) if l.strip() and not l.startswith('#'))
    for n in sorted(names - known):
        problems.append('the SDK now declares %s, which the ad, InAppBilling and Computer Vision components do not add' % n)
    libs.sort()
    with open(os.path.join(outdir, 'SDK_VERSION'), 'w') as f:
        f.write('%s\n' % sdk)
    with open(os.path.join(outdir, 'SDKS.txt'), 'w') as f:
        for a in sorted(sdks):
            f.write('%s %s\n' % (a, sdks[a]))
    print('Google SDKs %s: %d libraries' % (', '.join('%s %s' % i for i in sorted(sdks.items())), len(libs)))
    if problems:
        print('\nThis SDK does not fit CapForge yet:', file=sys.stderr)
        for p in problems:
            print('  - ' + p, file=sys.stderr)
        sys.exit(1)


main()
