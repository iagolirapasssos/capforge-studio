#!/usr/bin/env bash
# Builds a static copy of App Inventor that runs in the browser with no server.
#
# Usage: local/build-site.sh <outdir>
# Run from appinventor/appengine after:
#   ant -Dlocal.services=true YaClientApp && ant CopyToBuildWarPost
# The output can be served by any static host, such as GitHub Pages.
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
APPENGINE="$(dirname "$HERE")"
WAR="$APPENGINE/build/war"
OUT="${1:?Usage: build-site.sh <outdir>}"

[ -f "$WAR/ode/ode.nocache.js" ] || { echo "Compile the client first (ode.nocache.js missing)"; exit 1; }

rm -rf "$OUT"
mkdir -p "$OUT"
# Everything the browser needs, without the Java server parts.
(cd "$WAR" && tar -cf - --exclude=WEB-INF --exclude='*.jsp' --exclude='ode/*.gwt.rpc' \
   --exclude='ode/*.symbolMap' --exclude='index.html' .) | (cd "$OUT" && tar -xf -)

blockly=$(cd "$OUT/ode" && ls aiblockly-*.js | head -1)
blockly=${blockly#aiblockly-}
blockly=${blockly%.js}
postfix=nocache
case "$blockly" in *.cache) postfix=cache ;; esac
locales=$(cd "$OUT/ode" && ls messages*."$postfix".js | sed -e "s/^messages_\{0,1\}//" -e "s/\.$postfix\.js$//" \
  | awk 'BEGIN{printf "["} {if ($0=="") $0="en"; printf "%s\"%s\"", (NR>1?",":""), $0} END{printf "]"}')

sed -e "s|@BLOCKLY@|$blockly|g" -e "s|@POSTFIX@|$postfix|g" -e "s|@LOCALES@|$locales|g" \
  "$HERE/index.html" > "$OUT/index.html"
cp "$APPENGINE/war/ai-local-sw.js" "$OUT/ai-local-sw.js"
# Help pages are plain files; copy them straight from the source tree.
cp "$APPENGINE/war/help.html" "$OUT/help.html"
rm -rf "$OUT/help" && cp -r "$APPENGINE/war/help" "$OUT/help"
python3 "$HERE/brand-docs.py" "$OUT"
# Google Search Console looks for this file at the root of the site.
cp "$HERE/google329f8a729a90c0e3.html" "$OUT/google329f8a729a90c0e3.html"
# Makes the editor installable, together with the service worker above.
cp "$HERE/manifest.webmanifest" "$OUT/manifest.webmanifest"
touch "$OUT/.nojekyll"
echo "Static App Inventor written to $OUT ($(du -sh "$OUT" | cut -f1))"
