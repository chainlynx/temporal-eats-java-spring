#!/usr/bin/env bash
# ------------------------------------------------------------------------------
#  bootstrap-cloud.sh
#
#  Run this ONCE against your Temporal Cloud account to register the Nexus
#  endpoint. Namespaces in Cloud are created through the Temporal Cloud UI or
#  tcld — this script assumes they already exist.
#
#  Required env vars:
#    TEMPORAL_CLOUD_ADDRESS         e.g. your-ns.a1b2c.tmprl.cloud:7233
#    TEMPORAL_CLOUD_MTLS_CERT       path to client cert file
#    TEMPORAL_CLOUD_MTLS_KEY        path to client key file
#    ORDERS_NAMESPACE               e.g. orders.a1b2c
#    PAYMENTS_NAMESPACE             e.g. payments.a1b2c
#    PAYMENT_TASK_QUEUE             defaults to payment-tq
# ------------------------------------------------------------------------------
set -euo pipefail

: "${TEMPORAL_CLOUD_ADDRESS:?set TEMPORAL_CLOUD_ADDRESS}"
: "${TEMPORAL_CLOUD_MTLS_CERT:?set TEMPORAL_CLOUD_MTLS_CERT}"
: "${TEMPORAL_CLOUD_MTLS_KEY:?set TEMPORAL_CLOUD_MTLS_KEY}"
: "${ORDERS_NAMESPACE:?set ORDERS_NAMESPACE}"
: "${PAYMENTS_NAMESPACE:?set PAYMENTS_NAMESPACE}"

NEXUS_ENDPOINT="${NEXUS_ENDPOINT:-payments-nexus}"
PAYMENT_TASK_QUEUE="${PAYMENT_TASK_QUEUE:-payment-tq}"

say() { printf "\033[36m▸ %s\033[0m\n" "$*"; }
ok()  { printf "\033[32m✓ %s\033[0m\n" "$*"; }

TEMPORAL_FLAGS=(
  --address "$TEMPORAL_CLOUD_ADDRESS"
  --tls-cert-path "$TEMPORAL_CLOUD_MTLS_CERT"
  --tls-key-path  "$TEMPORAL_CLOUD_MTLS_KEY"
)

say "Verifying cloud connection..."
temporal operator namespace describe \
  --namespace "$ORDERS_NAMESPACE" "${TEMPORAL_FLAGS[@]}" >/dev/null
ok "Reached $ORDERS_NAMESPACE"

if temporal operator nexus endpoint list "${TEMPORAL_FLAGS[@]}" 2>/dev/null \
    | grep -q "^$NEXUS_ENDPOINT\b"; then
  ok "Nexus endpoint '$NEXUS_ENDPOINT' already registered"
else
  say "Registering Nexus endpoint '$NEXUS_ENDPOINT' -> $PAYMENTS_NAMESPACE / $PAYMENT_TASK_QUEUE"
  temporal operator nexus endpoint create \
    --name "$NEXUS_ENDPOINT" \
    --target-namespace "$PAYMENTS_NAMESPACE" \
    --target-task-queue "$PAYMENT_TASK_QUEUE" \
    --description "TemporalEats payments bridge" \
    "${TEMPORAL_FLAGS[@]}"
  ok "Registered"
fi

echo
ok "Cloud bootstrap complete."
