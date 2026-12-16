#!/usr/bin/env bash
# Downloads the newest Google Mobile Ads SDK (the full one, which carries its own ad engine instead of relying on the version of Google Play services on the phone) and the libraries it needs
# from Google's Maven repository, then prepare.py copies the ones CapForge
# does not have yet to appinventor/lib/admob/aars as ads-*.aar / ads-*.jar and
# writes their list into AdMobLibraries.java. The files are not kept in git:
# the build server workflow runs this script before it builds.
# ADMOB_VERSION=x.y.z pins a version. SHOW_MANIFESTS=1 prints the manifests.
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
VERSION="${ADMOB_VERSION:-$(cat "$HERE/VERSION")}"
RAW="$HERE/aars/raw"
rm -rf "$RAW"; mkdir -p "$RAW"
python3 "$HERE/resolve.py" "$RAW" "com.google.android.gms:play-services-ads:$VERSION" | tee "$HERE/aars/LIST.txt"
if [ "${SHOW_MANIFESTS:-0}" = 1 ]; then
  for f in "$RAW"/*.aar; do
    echo "===== $(basename "$f")"
    unzip -p "$f" AndroidManifest.xml | grep -v '^\s*$' || true
  done
fi
python3 "$HERE/prepare.py" "$RAW" "$HERE/aars" "$HERE/aars/LIST.txt"
