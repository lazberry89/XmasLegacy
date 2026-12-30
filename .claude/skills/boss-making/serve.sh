#!/bin/bash
# Runs a fight on a throwaway server with fake players. Usage: bash serve.sh <work folder> <Probe.java> <folder of .bbmodel> ...
# PLAY=1 with a *Play.java: stays open for a person at 127.0.0.1:25565 (keeps its world; Ctrl+C or the stop command ends it).
# <work folder>/srv needs server.jar, libraries, versions, eula.txt and plugins/bettermodel-*-paper.jar (see SKILL.md). Compile the project first.
set -e
K="$(cd "$(dirname "$0")" && pwd -W 2>/dev/null || pwd)"; R="$(cd "$K/../../.." && pwd -W 2>/dev/null || pwd)"
N="$(cd "$1" && pwd -W 2>/dev/null || pwd)"; PROBE="$(realpath "$2")"; shift 2
JB="${JAVA25:-/c/Program Files/Java/jdk-25.0.2}/bin"; G=~/.gradle/caches/modules-2
[ -f "$N/srv/server.jar" ] || { echo "no $N/srv/server.jar"; exit 1; }
mkdir -p "$N/srv/plugins/BetterModel/models"
for d in "$@"; do cp "$d"/*.bbmodel "$N/srv/plugins/BetterModel/models/"; done
rm -rf "$N/probe" && mkdir -p "$N/probe/out" "$N/probe/src" && cd "$N/probe"
cp -r "$K/probe/." src/ && rm -f src/*.txt && cp "$PROBE" src/Probe.java
cp -r "$R/common/build/classes/java/main/." "$R/paper/build/classes/java/main/." out/ && rm -f out/org/lazberry/xmaslegacy/XmasLegacy*.class
LIBS="$(find $G -name "jedis-8.0.2.jar" -o -name "commons-pool2-2.13.1.jar" -o -name "redis-authx-core-0.1.1-beta2.jar")"
CP="$N/probe/out"; for j in "$N"/srv/versions/*/paper-*.jar $(find "$N/srv/libraries" -name "*.jar") $(find $G -name "bettermodel-*.jar") $LIBS; do CP="$CP;$(cygpath -m "$j")"; done
echo "-cp \"$CP\"" > args.txt
"$JB/javac" -encoding UTF-8 -nowarn --release 25 @args.txt -d out src/*.java src/stub/*.java
printf 'name: XmasLegacy\nversion: "1"\nmain: org.lazberry.xmaslegacy.XmasLegacy\napi-version: "1.21.11"\nsoftdepend: [BetterModel]\n' > out/plugin.yml; echo 'server-type: main' > out/config.yml
(cd out && for x in $LIBS; do "$JB/jar" xf "$(cygpath -m "$x")"; done; rm -rf META-INF)
"$JB/jar" cf "$N/srv/plugins/Probe.jar" -C out .
cd "$N/srv"
if [ -n "$PLAY" ]; then
	printf 'server-ip=127.0.0.1\nserver-port=25565\nonline-mode=false\nlevel-type=flat\nspawn-protection=0\nview-distance=6\nsimulation-distance=5\n' > server.properties
	exec "$JB/java" -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Xms512M -Xmx1200M -jar server.jar nogui
fi
rm -rf world world_nether world_the_end logs
printf 'server-ip=127.0.0.1\nserver-port=25997\nonline-mode=false\nlevel-type=flat\n' > server.properties
timeout 110 "$JB/java" -Drate="${RATE:-150}" -Dcheck=true -Dstdout.encoding=UTF-8 -Dfile.encoding=UTF-8 -Xmx2G -jar server.jar nogui < /dev/null > "$N/server.log" 2>&1 || true
grep -aE "PROBE|Exception|^\s+at org.lazberry|Caused by|BetterModel.*(rror|arn|ailed)" "$N/server.log" | sed 's/.*STDOUT\] //' | cut -c1-400
grep -aq "PROBE DONE fails 0" "$N/server.log" || { echo "NOT PASSED: a FAIL above, or it never reached DONE"; exit 1; }
