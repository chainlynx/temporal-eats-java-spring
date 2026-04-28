#!/usr/bin/env bash
# ------------------------------------------------------------------------------
#  bootstrap-local.sh
#
#  Creates the two namespaces used by the demo and registers the Nexus
#  endpoint that lets `orders` call into `payments`. Idempotent — safe to
#  re-run.
#
#  Requires the `temporal` CLI (>= 1.3.0) and a running local Temporal server.
#  If you started Temporal via `temporal server start-dev`, that binary is
#  already on your path.
# ------------------------------------------------------------------------------
set -euo pipefail

TEMPORAL_ADDRESS="${TEMPORAL_ADDRESS:-localhost:7233}"
ORDERS_NS="orders"
PAYMENTS_NS="payments"
NEXUS_ENDPOINT="payments-nexus"
PAYMENT_TASK_QUEUE="payment-tq"

say() { printf "\033[36m▸ %s\033[0m\n" "$*"; }
ok()  { printf "\033[32m✓ %s\033[0m\n" "$*"; }

# -- Preflight ----------------------------------------------------------------
if ! command -v temporal >/dev/null 2>&1; then
  echo "ERROR: the 'temporal' CLI is not on your PATH."
  echo "Install it from https://docs.temporal.io/cli or via: brew install temporal"
  exit 1
fi

say "Using Temporal address: $TEMPORAL_ADDRESS"

# -- Namespaces ---------------------------------------------------------------
create_ns_if_missing() {
  local ns="$1"
  if temporal operator namespace describe --namespace "$ns" --address "$TEMPORAL_ADDRESS" >/dev/null 2>&1; then
    ok "Namespace '$ns' already exists"
  else
    say "Creating namespace '$ns'"
    temporal operator namespace create --namespace "$ns" --address "$TEMPORAL_ADDRESS"
    ok "Namespace '$ns' created"
  fi
}

create_ns_if_missing "$ORDERS_NS"
create_ns_if_missing "$PAYMENTS_NS"

# -- Nexus endpoint -----------------------------------------------------------
# The endpoint routes Nexus calls named `payments-nexus` from ANY caller
# namespace to the payments namespace + payment-tq task queue, where the
# PaymentNexusServiceImpl is registered.
if temporal operator nexus endpoint list --address "$TEMPORAL_ADDRESS" 2>/dev/null \
    | grep -q "^$NEXUS_ENDPOINT\b"; then
  ok "Nexus endpoint '$NEXUS_ENDPOINT' already registered"
else
  say "Registering Nexus endpoint '$NEXUS_ENDPOINT'"
  temporal operator nexus endpoint create \
    --name "$NEXUS_ENDPOINT" \
    --target-namespace "$PAYMENTS_NS" \
    --target-task-queue "$PAYMENT_TASK_QUEUE" \
    --description "Charge/refund operations exposed by the payments service" \
    --address "$TEMPORAL_ADDRESS"
  ok "Nexus endpoint '$NEXUS_ENDPOINT' registered"
fi

echo
ok "Bootstrap complete. You can now start the workers and the API."
echo
echo "Namespaces:"
echo "  - $ORDERS_NS    (order-api, order-worker)"
echo "  - $PAYMENTS_NS  (payment-service)"
echo "Nexus:"
echo "  - $NEXUS_ENDPOINT -> $PAYMENTS_NS / $PAYMENT_TASK_QUEUE"
