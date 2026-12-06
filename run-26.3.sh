#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
export JAVA_HOME="${OB_JAVA25_HOME:-/usr/lib/jvm/java-25-openjdk}"
GRADLE="${OB_GRADLE263:-/usr/bin/gradle}"
export PATH="$JAVA_HOME/bin:$PATH"

if [[ ! -x "$JAVA_HOME/bin/java" || ! -x "$JAVA_HOME/bin/javac" ]]; then
    echo "ERROR: Java 25 JDK not found at $JAVA_HOME. Set OB_JAVA25_HOME or install jdk25-openjdk." >&2
    exit 1
fi
if [[ ! -x "$GRADLE" ]]; then
    echo "ERROR: Modern Gradle not found at $GRADLE. Set OB_GRADLE263 to its executable." >&2
    exit 1
fi
cd "$ROOT/platform/minecraft/26.3-neoforge"
if [[ $# -eq 0 ]]; then
    set -- runClient
fi
exec "$GRADLE" "$@"
