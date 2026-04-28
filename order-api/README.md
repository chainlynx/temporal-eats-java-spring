# order-api

Spring Boot REST API. Starts workflows, queries status, sends signals. **Does not host any workers** — it's a pure Temporal client.

## Endpoints

| Method & path | Purpose |
|---|---|
| `POST /api/orders` | Start a workflow from an explicit `OrderRequest` JSON body. Returns 202 with the workflow ID immediately. |
| `POST /api/orders/random` | Start a workflow with randomized demo data. Convenient one-click path for the UI. |
| `POST /api/orders/bulk?count=N` | Fire N workflows in parallel (capped at 100). Returns all IDs. |
| `GET /api/orders/{id}` | **Query** the live workflow state. The UI polls this every second. |
| `POST /api/orders/{id}/signals/accept` | Signal: restaurant accepts the order. |
| `POST /api/orders/{id}/signals/reject` | Signal: restaurant rejects; body: `{"reason": "..."}`. |
| `POST /api/orders/{id}/signals/cancel` | Signal: customer cancels; body: `{"reason": "..."}`. |

All endpoints are **non-blocking** — even the POST endpoints return the moment Temporal has durably enqueued the workflow start. No endpoint waits for the workflow to finish.

## Key design decisions

- **No worker in this module.** A client-only app keeps its deploy surface small and lets you scale the API horizontally without multiplying worker slots against Temporal.
- **Workflow ID == order ID.** Whatever the API returns from `POST /api/orders` is exactly what you use to query status or send signals. One less thing to keep mapped.
- **Fire-and-forget via `WorkflowClient.start(stub::processOrder, req)`.** Returns a `WorkflowExecution` handle as soon as the history record lands. The controller never blocks on the workflow.
- **CORS is scoped to the UI's dev port and nginx port** (`WebConfig.java`). Tighten before any real deployment.

## Run locally

```bash
# From repo root — start Temporal first
temporal server start-dev --dynamic-config-value system.enableNexus=true
./scripts/bootstrap-local.sh

mvn -pl order-api -am spring-boot:run
# → http://localhost:8080
```

## Run against Temporal Cloud

```bash
export TEMPORAL_TARGET="your-ns.tmprl.cloud:7233"
export TEMPORAL_NAMESPACE="orders.your-account"
export TEMPORAL_MTLS_CERT="$HOME/.temporal/client.pem"
export TEMPORAL_MTLS_KEY="$HOME/.temporal/client.key"

java -jar order-api/target/order-api.jar
```

## Try it from curl

```bash
# Kick one off
curl -X POST http://localhost:8080/api/orders/random

# Watch it
curl http://localhost:8080/api/orders/<orderId> | jq

# Signal the restaurant to accept
curl -X POST http://localhost:8080/api/orders/<orderId>/signals/accept

# Fire 25 in parallel
curl -X POST "http://localhost:8080/api/orders/bulk?count=25" | jq
```
