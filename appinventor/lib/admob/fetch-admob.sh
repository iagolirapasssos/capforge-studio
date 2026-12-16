#!/usr/bin/env bash
# Downloads the Google Mobile Ads SDK (lite) and the libraries it needs from
# Google's Maven repository into appinventor/lib/admob/aars. The files are not
# kept in git: the build server workflow runs this script before it builds.
# Set SHOW_MANIFESTS=1 to print each library's AndroidManifest.xml.
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
VERSION="${ADMOB_VERSION:-$(cat "$HERE/VERSION")}"
mkdir -p "$HERE/aars"
python3 "$HERE/resolve.py" "$HERE/aars" "com.google.android.gms:play-services-ads-lite:$VERSION" | tee "$HERE/aars/LIST.txt"
if [ "${SHOW_MANIFESTS:-0}" = 1 ]; then
  for f in "$HERE"/aars/*.aar; do
    echo "===== $(basename "$f")"
    unzip -p "$f" AndroidManifest.xml | grep -v '^\s*$' || true
    unzip -l "$f" | grep -c " res/" | sed 's/^/res files: /' || true
  done
fi
