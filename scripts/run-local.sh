#!/usr/bin/env bash
# ------------------------------------------------------------------------------
#  run-local.sh
#
#  Builds all Java modules and starts order-worker, payment-service, and
#  order-api as background processes with stdout piped to .local-logs/.
#  Assumes Temporal is already running and bootstrap-local.sh has been run.
#
#  Stop all with: scripts/stop-local.sh
# ------------------------------------------------------------------------------
set -euo pipefail

cd "$(dirname "$0")/.."

LOG_DIR=".local-logs"
mkdir -p "$LOG_DIR"

say() { printf "\033[36m▸ %s\033[0m\n" "$*"; }

say "Building all modules..."
./mvnw -q -DskipTests package 2>/dev/null || mvn -q -DskipTests package

run() {
  local name="$1"; shift
  local jar="$1";  shift
  if [[ ! -f "$jar" ]]; then
    echo "Missing jar: $jar" >&2
    exit 1
  fi
  say "Starting $name"
  nohup java -jar "$jar" "$@" >"$LOG_DIR/$name.log" 2>&1 &
  echo $! > "$LOG_DIR/$name.pid"
}

run payment-service payment-service/target/payment-service.jar
run order-worker    order-worker/target/order-worker.jar
run order-api       order-api/target/order-api.jar

echo
echo "Services starting. Tail logs with:"
echo "  tail -f $LOG_DIR/*.log"
echo
echo "Endpoints:"
echo "  order-api     http://localhost:8080"
echo "  order-worker  http://localhost:8081/actuator/health"
echo "  payment-svc   http://localhost:8082/actuator/health"
echo "  Temporal UI   http://localhost:8233"
