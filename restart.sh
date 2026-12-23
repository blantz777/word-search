#!/bin/bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 Brian Lantz

# Restarts the Word Search (launchd daemon net.blantz.word-search) and waits for its
# health endpoint.
exec "$(dirname "$0")/../cluster-build/ops/restart-service.sh" net.blantz.word-search \
  http://localhost:8089/actuator/health 'word-search-.*\.jar'
