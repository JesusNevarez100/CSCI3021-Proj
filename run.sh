#!/usr/bin/env sh
set -eu

PROJECT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
BUILD_DIR="$PROJECT_DIR/build"

mkdir -p "$BUILD_DIR/classes"
javac --add-modules jdk.httpserver \
  -d "$BUILD_DIR/classes" \
  "$PROJECT_DIR/src/main/java/edu/nmt/web/Main.java"
cp -R "$PROJECT_DIR/src/main/resources/." "$BUILD_DIR/classes/"

exec java --add-modules jdk.httpserver -cp "$BUILD_DIR/classes" edu.nmt.web.Main
