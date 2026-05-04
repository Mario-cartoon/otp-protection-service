#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT_DIR"

POSTGRES_JAR="lib/postgresql-42.7.4.jar"
POSTGRES_URL="https://repo1.maven.org/maven2/org/postgresql/postgresql/42.7.4/postgresql-42.7.4.jar"
JSMPP_JAR="lib/jsmpp-3.0.1.jar"
JSMPP_URL="https://repo1.maven.org/maven2/org/jsmpp/jsmpp/3.0.1/jsmpp-3.0.1.jar"
ANGUS_MAIL_JAR="lib/angus-mail-2.0.5.jar"
ANGUS_MAIL_URL="https://repo1.maven.org/maven2/org/eclipse/angus/angus-mail/2.0.5/angus-mail-2.0.5.jar"
ANGUS_CORE_JAR="lib/angus-core-2.0.5.jar"
ANGUS_CORE_URL="https://repo1.maven.org/maven2/org/eclipse/angus/angus-core/2.0.5/angus-core-2.0.5.jar"
ANGUS_SMTP_JAR="lib/smtp-2.0.5.jar"
ANGUS_SMTP_URL="https://repo1.maven.org/maven2/org/eclipse/angus/smtp/2.0.5/smtp-2.0.5.jar"
ANGUS_ACTIVATION_JAR="lib/angus-activation-2.0.3.jar"
ANGUS_ACTIVATION_URL="https://repo1.maven.org/maven2/org/eclipse/angus/angus-activation/2.0.3/angus-activation-2.0.3.jar"
JAKARTA_MAIL_API_JAR="lib/jakarta.mail-api-2.1.3.jar"
JAKARTA_MAIL_API_URL="https://repo1.maven.org/maven2/jakarta/mail/jakarta.mail-api/2.1.3/jakarta.mail-api-2.1.3.jar"
JAKARTA_ACTIVATION_API_JAR="lib/jakarta.activation-api-2.1.3.jar"
JAKARTA_ACTIVATION_API_URL="https://repo1.maven.org/maven2/jakarta/activation/jakarta.activation-api/2.1.3/jakarta.activation-api-2.1.3.jar"

ensure_jar() {
    local jar_path="$1"
    local jar_url="$2"
    if [ ! -f "$jar_path" ]; then
        mkdir -p lib
        if command -v curl >/dev/null 2>&1; then
            echo "Downloading $(basename "$jar_path")..."
            curl -fsSL "$jar_url" -o "$jar_path"
        else
            echo "Missing $jar_path and curl is not available."
            echo "Download it manually from: $jar_url"
            exit 1
        fi
    fi
}

ensure_jar "$POSTGRES_JAR" "$POSTGRES_URL"
ensure_jar "$JSMPP_JAR" "$JSMPP_URL"
ensure_jar "$ANGUS_MAIL_JAR" "$ANGUS_MAIL_URL"
ensure_jar "$ANGUS_CORE_JAR" "$ANGUS_CORE_URL"
ensure_jar "$ANGUS_SMTP_JAR" "$ANGUS_SMTP_URL"
ensure_jar "$ANGUS_ACTIVATION_JAR" "$ANGUS_ACTIVATION_URL"
ensure_jar "$JAKARTA_MAIL_API_JAR" "$JAKARTA_MAIL_API_URL"
ensure_jar "$JAKARTA_ACTIVATION_API_JAR" "$JAKARTA_ACTIVATION_API_URL"

mkdir -p build/classes
javac --release 17 -cp "lib/*" -d build/classes $(find src/main/java -name '*.java')

if [ -d src/main/resources ]; then
    find src/main/resources -type f | while read -r resource; do
        target="build/classes/${resource#src/main/resources/}"
        mkdir -p "$(dirname "$target")"
        cp "$resource" "$target"
    done
fi
