#!/usr/bin/env bash
# Runs all logic tests without Minecraft. Needs JDK 21 and a Gson jar.
# Usage: GSON=/path/to/gson.jar tests/run.sh
# (Gson is in your Gradle cache after the first build: find ~/.gradle -name 'gson-*.jar')
set -euo pipefail
cd "$(dirname "$0")/.."
: "${GSON:?Set GSON to the path of a gson jar}"
OUT="$(mktemp -d)"
javac -cp "$GSON" -d "$OUT" tests/stub/org/slf4j/Logger.java tests/stub/dev/cube/client/CubeClient.java \
  $(find src/main/java/dev/cube/client/{core,config,util,optimizer,gui,nametag,cosmetics,emotes,creator,integration,module,pet} -name '*.java') \
  $(find src/main/java/dev/cube/client/auction -maxdepth 1 -name '*.java') \
  src/main/java/dev/cube/client/ModuleRegistry.java tests/LogicTests.java tests/dev/cube/client/*.java
for c in LogicTests dev.cube.client.ModuleTests dev.cube.client.MoreTests dev.cube.client.ConfigTests dev.cube.client.PetTests dev.cube.client.AuctionTests dev.cube.client.CatalogTests; do
  echo "== $c"; java -cp "$OUT:$GSON" "$c" | grep -v '^PASS'
done
