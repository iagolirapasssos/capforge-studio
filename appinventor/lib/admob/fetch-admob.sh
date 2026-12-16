#!/usr/bin/env bash
# Downloads the Google Mobile Ads SDK (lite) and the libraries it needs from
# Google's Maven repository into appinventor/lib/admob/aars. The files are not
# kept in git: the build server workflow runs this script before it builds.
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
VERSION="${ADMOB_VERSION:-$(cat "$HERE/VERSION")}"
python3 "$HERE/resolve.py" "$HERE/aars" "com.google.android.gms:play-services-ads-lite:$VERSION" | tee "$HERE/aars/LIST.txt"
