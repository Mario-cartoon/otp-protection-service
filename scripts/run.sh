#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT_DIR"

JAR="lib/postgresql-42.7.4.jar"
URL="https://repo1.maven.org/maven2/org/postgresql/postgresql/42.7.4/postgresql-42.7.4.jar"

if [ ! -f "$JAR" ]; then
    mkdir -p lib
    if command -v curl >/dev/null 2>&1; then
        echo "Downloading PostgreSQL JDBC driver..."
        curl -fsSL "$URL" -o "$JAR"
    else
        echo "Missing $JAR and curl is not available."
        echo "Download it manually from: $URL"
        exit 1
    fi
fi

"$ROOT_DIR/scripts/build.sh"
if [ -d "$ROOT_DIR/lib" ]; then
    CP="$ROOT_DIR/build/classes:$ROOT_DIR/lib/*"
else
    CP="$ROOT_DIR/build/classes"
fi
java -cp "$CP" com.promoit.otp.App
