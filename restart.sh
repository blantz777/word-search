#!/bin/bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 Brian Lantz

# Restarts the Word Search (launchd daemon com.lantz.word-search) and waits for its
# health endpoint.
exec "$(dirname "$0")/../cluster-build/ops/restart-service.sh" com.lantz.word-search \
  http://localhost:8089/actuator/health 'word-search-.*\.jar'
