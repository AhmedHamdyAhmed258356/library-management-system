#!/usr/bin/env bash
# Compiles the Library Management System into build/classes.
set -e
cd "$(dirname "$0")"
JAVAC="${JAVAC:-javac}"
rm -rf build/classes
mkdir -p build/classes
find src/main/java -name '*.java' > build/sources.txt
"$JAVAC" --release 8 -encoding UTF-8 -d build/classes -cp "lib/*" @build/sources.txt
cp -r sql build/classes/
echo "Compiled to build/classes"
