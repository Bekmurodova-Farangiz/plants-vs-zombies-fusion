#!/bin/sh
# Compiles the game + the tests in test/ and runs them (no window is opened).

set -eu

SCRIPT_DIR=$(CDPATH= cd -- "$(dirname "$0")" && pwd)
OUT_DIR="$SCRIPT_DIR/out-test"

find_javafx_lib_dir() {
    if [ -n "${JAVAFX_HOME:-}" ] && [ -d "${JAVAFX_HOME}/lib" ]; then
        printf '%s\n' "${JAVAFX_HOME}/lib"
        return 0
    fi

    for candidate in \
        "$SCRIPT_DIR/../javafx-sdk-"* \
        "$HOME/Desktop/javafx-sdk-"* \
        "$SCRIPT_DIR/javafx-sdk-"*
    do
        if [ -d "$candidate/lib" ]; then
            printf '%s\n' "$candidate/lib"
            return 0
        fi
    done

    return 1
}

JAVAFX_LIB_DIR=$(find_javafx_lib_dir || true)

if [ -z "$JAVAFX_LIB_DIR" ]; then
    echo "JavaFX SDK not found."
    echo "Set JAVAFX_HOME or place a javafx-sdk-* folder next to this project."
    exit 1
fi

rm -rf "$OUT_DIR"
mkdir -p "$OUT_DIR"

javac \
    --module-path "$JAVAFX_LIB_DIR" \
    --add-modules javafx.controls,javafx.fxml \
    -d "$OUT_DIR" \
    $(find "$SCRIPT_DIR/src" "$SCRIPT_DIR/test" -name '*.java')

cp -R "$SCRIPT_DIR/src/assets" "$OUT_DIR/assets"

java \
    --module-path "$JAVAFX_LIB_DIR" \
    --add-modules javafx.controls,javafx.fxml \
    -cp "$OUT_DIR" \
    AllTests
