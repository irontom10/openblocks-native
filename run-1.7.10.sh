#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
export JAVA_HOME="${OB_JAVA8_HOME:-/usr/lib/jvm/java-8-openjdk}"
GRADLE="${OB_GRADLE1710:-$HOME/.local/opt/gradle-4.4.1/bin/gradle}"
export PATH="$JAVA_HOME/bin:$PATH"

if [[ ! -x "$JAVA_HOME/bin/java" || ! -x "$JAVA_HOME/bin/javac" ]]; then
    echo "ERROR: Java 8 JDK not found at $JAVA_HOME. Set OB_JAVA8_HOME or install jdk8-openjdk." >&2
    exit 1
fi
if [[ ! -x "$GRADLE" ]]; then
    echo "ERROR: Gradle 4.4.1 not found at $GRADLE. Set OB_GRADLE1710 to its executable." >&2
    exit 1
fi
cd "$ROOT/platform/minecraft/1.7.10-forge"
if [[ $# -eq 0 ]]; then
    set -- runClient
fi
exec "$GRADLE" "$@"
