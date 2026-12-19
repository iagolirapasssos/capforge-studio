#!/usr/bin/env bash
# Downloads the newest Google SDKs that an app needs, with the libraries they
# use, from Google's Maven repository:
#   ads      the full Google Mobile Ads SDK (AdMob components)
#   billing  the Google Play Billing Library (InAppBilling component)
#   vision   Google ML Kit with its models inside (Computer Vision components)
#   startio  the Start.io SDK (StartIo ad components)
#   unity    the Unity Ads SDK (Unity ad components)
#   games    Google Play Games Services v2 (PlayGames component)
# usage: fetch-admob.sh [ads] [billing] [vision] [startio] [unity] [games]   (no argument: ads)
# Both are resolved together, so a library that both use is kept once, at the
# newest version either asks for. prepare.py then copies the ones CapForge
# does not have yet as ads-*.aar / ads-*.jar and writes SDKS.txt. The files are
# not kept in git: each user's build runs this script (it ships next to the
# build server) when the app needs it, and the build server reads the files
# from CAPFORGE_ADMOB_DIR.
# ADMOB_OUT sets the output folder.
# ADMOB_VERSION / BILLING_VERSION=x.y.z pin a version. SHOW_MANIFESTS=1 prints
# the manifests.
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
OUT="${ADMOB_OUT:-$HERE/aars}"
RAW="$OUT/raw"
COORDS=()
[ $# -eq 0 ] && set -- ads
for kind in "$@"; do
  case "$kind" in
    ads) COORDS+=("com.google.android.gms:play-services-ads:${ADMOB_VERSION:-$(cat "$HERE/VERSION")}") ;;
    billing) COORDS+=("com.android.billingclient:billing:${BILLING_VERSION:-$(cat "$HERE/BILLING_VERSION" 2>/dev/null || echo latest)}") ;;
    vision) for a in text-recognition face-detection barcode-scanning image-labeling; do
              COORDS+=("com.google.mlkit:$a:${VISION_VERSION:-latest}")
            done ;;
    startio) COORDS+=("com.startapp:inapp-sdk:${STARTIO_VERSION:-latest}") ;;
    unity) COORDS+=("com.unity3d.ads:unity-ads:${UNITY_VERSION:-latest}") ;;
    games) COORDS+=("com.google.android.gms:play-services-games-v2:${GAMES_VERSION:-latest}") ;;
    *) echo "Unknown SDK: $kind (use ads, billing, vision, startio, unity or games)" >&2; exit 2 ;;
  esac
done
rm -rf "$RAW"; mkdir -p "$RAW"
python3 "$HERE/resolve.py" "$RAW" "${COORDS[@]}" | tee "$OUT/LIST.txt"
if [ "${SHOW_MANIFESTS:-0}" = 1 ]; then
  for f in "$RAW"/*.aar; do
    echo "===== $(basename "$f")"
    unzip -p "$f" AndroidManifest.xml | grep -v '^\s*$' || true
  done
fi
python3 "$HERE/prepare.py" "$RAW" "$OUT" "$OUT/LIST.txt"
