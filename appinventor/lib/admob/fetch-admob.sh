#!/usr/bin/env bash
# Downloads the Google Mobile Ads SDK (lite) and the libraries it needs from
# Google's Maven repository into appinventor/lib/admob/aars. The files are not
# kept in git: the build server workflow runs this script before it builds.
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
VERSION="${ADMOB_VERSION:-$(cat "$HERE/VERSION")}"
OUT="$HERE/aars"
WORK="$(mktemp -d)"
mkdir -p "$OUT"
cat > "$WORK/pom.xml" <<POM
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <groupId>io.github.capforge</groupId><artifactId>admob-fetch</artifactId><version>1</version>
  <repositories>
    <repository><id>google</id><url>https://maven.google.com</url></repository>
  </repositories>
  <dependencies>
    <dependency>
      <groupId>com.google.android.gms</groupId><artifactId>play-services-ads-lite</artifactId>
      <version>$VERSION</version><type>aar</type>
    </dependency>
  </dependencies>
</project>
POM
(cd "$WORK" && mvn -q -B dependency:tree -Dverbose=false > "$OUT/tree.txt" 2>&1 || true)
(cd "$WORK" && mvn -q -B dependency:copy-dependencies -DoutputDirectory="$OUT" -DexcludeTransitive=false)
cat "$OUT/tree.txt" || true
ls -la "$OUT"
