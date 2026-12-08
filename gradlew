#!/usr/bin/env sh
# Gradle 9.6.1 wrapper launcher with a checksum-verified bootstrap JAR.
set -eu

APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd -P)
WRAPPER_DIR="$APP_HOME/gradle/wrapper"
WRAPPER_JAR="$WRAPPER_DIR/gradle-wrapper.jar"
WRAPPER_BASE64="$WRAPPER_JAR.base64"
EXPECTED_SHA256="497c8c2a7e5031f6aa847f88104aa80a93532ec32ee17bdb8d1d2f67a194a9c7"

if [ ! -f "$WRAPPER_JAR" ]; then
    if [ ! -f "$WRAPPER_BASE64" ]; then
        echo "Gradle wrapper bootstrap file is missing: $WRAPPER_BASE64" >&2
        exit 1
    fi

    TEMP_JAR="$WRAPPER_JAR.tmp.$$"
    rm -f "$TEMP_JAR"

    if base64 --decode "$WRAPPER_BASE64" > "$TEMP_JAR" 2>/dev/null; then
        :
    elif base64 -D "$WRAPPER_BASE64" > "$TEMP_JAR" 2>/dev/null; then
        :
    else
        rm -f "$TEMP_JAR"
        echo "Unable to decode the Gradle wrapper bootstrap JAR (base64 is required)." >&2
        exit 1
    fi

    mv "$TEMP_JAR" "$WRAPPER_JAR"
fi

if command -v sha256sum >/dev/null 2>&1; then
    ACTUAL_SHA256=$(sha256sum "$WRAPPER_JAR" | awk '{print $1}')
elif command -v shasum >/dev/null 2>&1; then
    ACTUAL_SHA256=$(shasum -a 256 "$WRAPPER_JAR" | awk '{print $1}')
else
    echo "A SHA-256 utility (sha256sum or shasum) is required to verify Gradle Wrapper." >&2
    exit 1
fi

if [ "$ACTUAL_SHA256" != "$EXPECTED_SHA256" ]; then
    rm -f "$WRAPPER_JAR"
    echo "Gradle wrapper JAR checksum mismatch; the cached JAR was removed." >&2
    exit 1
fi

if [ -n "${JAVA_HOME:-}" ]; then
    JAVA_CMD="$JAVA_HOME/bin/java"
else
    JAVA_CMD=$(command -v java || true)
fi

if [ -z "$JAVA_CMD" ] || [ ! -x "$JAVA_CMD" ]; then
    echo "Java was not found. Install JDK 17 or newer and configure JAVA_HOME." >&2
    exit 1
fi

exec "$JAVA_CMD" -Dorg.gradle.appname=gradlew -classpath "$WRAPPER_JAR" org.gradle.wrapper.GradleWrapperMain "$@"
