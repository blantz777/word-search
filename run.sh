#!/bin/bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 Brian Lantz

# Starts the Word Search in the foreground (launchd supervises it:
# deploy/net.blantz.word-search.plist). Runs the jar next to this script (deployed: ~/ai-env/word-search)
# or build/libs (dev).
set -euo pipefail
DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
JAR="$(ls -1 "$DIR"/word-search-*.jar "$DIR"/build/libs/word-search-*.jar 2>/dev/null | head -1 || true)"
[[ -n "$JAR" ]] || { echo "No word-search jar next to $DIR or in build/libs" >&2; exit 1; }
mkdir -p "$DIR/logs"
[[ -e "$DIR/logs/word-search.log" ]] && mv "$DIR/logs/word-search.log" "$DIR/logs/word-search.log.last"
# A ceiling on the heap: without one Java takes a quarter of the machine (30 GB on defiant) as
# its limit, so a leak or a request built to use memory could grow that far beside the models.
# The most used in two weeks was 128 MB (cluster-build#47). At the ceiling the app stops and
# launchd starts it again, rather than carrying on after an OutOfMemoryError in some thread.
exec java -Xmx256m -XX:+ExitOnOutOfMemoryError -jar "$JAR" "$@" >"$DIR/logs/word-search.log" 2>&1 </dev/null
