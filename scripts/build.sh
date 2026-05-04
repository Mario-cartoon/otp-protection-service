#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT_DIR"

mkdir -p build/classes
javac --release 17 -d build/classes $(find src/main/java -name '*.java')

if [ -d src/main/resources ]; then
    find src/main/resources -type f | while read -r resource; do
        target="build/classes/${resource#src/main/resources/}"
        mkdir -p "$(dirname "$target")"
        cp "$resource" "$target"
    done
fi
