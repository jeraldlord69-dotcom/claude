#!/usr/bin/env bash
# Builds the mod jar. Needs Java 25 and CP = the Minecraft 26.4.1 / Forge 68.0.2 library jars, joined with ":".
set -euo pipefail
cd "$(dirname "$0")"; : "${CP:?set CP to the library jars}"
VERSION=$(sed -n 's/^version="\(.*\)"/\1/p' src/main/resources/META-INF/mods.toml | head -1)
rm -rf build; mkdir -p build/main build/test
javac --release 25 -Xlint:deprecation -cp "$CP" -d build/main $(find src/main/java -name '*.java')
cp -r src/main/resources/. build/main/
printf 'MixinConfigs: chromeneon.mixins.json\n' > build/manifest.txt
jar --create --file "build/chromeneon-$VERSION.jar" --manifest build/manifest.txt -C build/main .
javac --release 25 -cp "$CP:build/main" -d build/test $(find src/test/java -name '*.java')
cp -r src/test/resources/. build/test/
jar --create --file build/cntest.jar -C build/test .
echo "built build/chromeneon-$VERSION.jar"
