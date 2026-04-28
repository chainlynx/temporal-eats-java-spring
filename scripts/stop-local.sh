#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

LOG_DIR=".local-logs"
if [[ ! -d "$LOG_DIR" ]]; then
  echo "Nothing to stop."
  exit 0
fi

for pidfile in "$LOG_DIR"/*.pid; do
  [[ -f "$pidfile" ]] || continue
  name=$(basename "$pidfile" .pid)
  pid=$(cat "$pidfile")
  if kill -0 "$pid" 2>/dev/null; then
    echo "Stopping $name (pid $pid)"
    kill "$pid"
  fi
  rm -f "$pidfile"
done
echo "Stopped."
