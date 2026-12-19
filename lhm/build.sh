#!/bin/sh
# ./build.sh        compiles and runs all tests
# ./build.sh demo   compiles and runs the demonstration
set -e
cd "$(dirname "$0")"
JUNIT=${JUNIT:-lib/junit-platform-console-standalone.jar}
if [ "$1" != "demo" ] && [ ! -f "$JUNIT" ]; then
    echo "JUnit JAR not found: $JUNIT (see section 3.4 of the report)"; exit 1
fi
rm -rf out; mkdir -p out/main out/test
javac --release 17 -d out/main $(find src/main -name "*.java")
if [ "$1" = "demo" ]; then java -cp out/main lhm.app.Main; exit 0; fi
javac --release 17 -d out/test -cp "out/main:$JUNIT" $(find src/test -name "*.java")
java -jar "$JUNIT" execute --class-path "out/main:out/test" \
     --scan-class-path out/test --details=tree --details-theme=ascii "$@"
