#!/bin/bash
# Starts the Word Search in the foreground (launchd supervises it:
# deploy/com.lantz.word-search.plist). Runs the jar next to this script (deployed: ~/ai-env/word-search)
# or build/libs (dev).
set -euo pipefail
DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
JAR="$(ls -1 "$DIR"/word-search-*.jar "$DIR"/build/libs/word-search-*.jar 2>/dev/null | head -1 || true)"
[[ -n "$JAR" ]] || { echo "No word-search jar next to $DIR or in build/libs" >&2; exit 1; }
mkdir -p "$DIR/logs"
[[ -e "$DIR/logs/word-search.log" ]] && mv "$DIR/logs/word-search.log" "$DIR/logs/word-search.log.last"
exec java -jar "$JAR" "$@" >"$DIR/logs/word-search.log" 2>&1 </dev/null
