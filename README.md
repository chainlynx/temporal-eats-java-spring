# TemporalEats

> A visually-striking demo of **Temporal + Spring Boot + Java 21** modeled as a food-delivery orchestrator. Built to showcase durable execution, signals, child workflows, Nexus cross-namespace calls, and saga-style compensation — with a live-updating React UI on top.

![Java 21](https://img.shields.io/badge/java-21-f89820) ![Spring Boot 3.5](https://img.shields.io/badge/spring_boot-3.5.13-6db33f) ![Temporal 1.34](https://img.shields.io/badge/temporal--sdk-1.34.0-127DD4) ![Nexus](https://img.shields.io/badge/nexus-enabled-c53dff)

---

## What this demo shows

TemporalEats is a food-delivery platform. The instant you hit **Place an order** in the UI, a top-level `OrderWorkflow` starts in Temporal and drives the full lifecycle end-to-end. Every stage is durable: crash the worker mid-order and it picks up right where it left off when it restarts.

| Temporal feature | Where it lives |
|---|---|
| **Workflow orchestration** | `OrderWorkflow` in `order-worker` |
| **Activities** | Validate, notify restaurant, send confirmation (all retried with policy) |
| **Child workflows** | `KitchenWorkflow` (prep) and `DeliveryWorkflow` (dispatch + drive) run on their own task queues |
| **Signals** | Restaurant accept/reject (with a 30-second timer bound), customer cancel |
| **Queries** | `getStatus()` — the UI polls this every second for live progress |
| **Timers** | `Workflow.await(Duration.ofSeconds(30), ...)` for the accept window; `Workflow.sleep()` for prep/drive simulation |
| **Saga / compensation** | Automatic refund if anything fails after payment |
| **Nexus** | Payment lives in a **separate namespace** (`payments`) and is invoked from `orders` across a registered Nexus endpoint |
| **Non-blocking API** | `POST /api/orders` returns immediately with a workflow ID; the UI polls status |
| **Bulk & load** | `POST /api/orders/bulk?count=N` or click "Start firing" in the UI to kick off orders every 800ms |

---

## Architecture

```
                           ┌──────────────────────────────────┐
                           │        React UI (port 3000)      │
                           │  - Live polling every 1s         │
                           │  - Launcher, bulk-fire, signals  │
                           └───────────────┬──────────────────┘
                                           │ /api/*
                                           ▼
                           ┌──────────────────────────────────┐
                           │     order-api  (port 8888)       │   Spring Boot REST
                           │     WorkflowClient only          │   (client, no worker)
                           └───────────────┬──────────────────┘
                                           │ gRPC
                                           ▼
                       ┌───────────────────────────────────────┐
                       │          Temporal Server              │
                       │   ┌─────────────┐   ┌─────────────┐   │
                       │   │  orders ns  │   │ payments ns │   │
                       │   └──────┬──────┘   └──────┬──────┘   │
                       │          │ ◄── Nexus ──►   │          │
                       │          │  (payments-     │          │
                       │          │   nexus         │          │
                       │          │   endpoint)     │          │
                       └──────────┼─────────────────┼──────────┘
                                  │                 │
                       ┌──────────▼──────┐  ┌───────▼─────────┐
                       │  order-worker   │  │ payment-service │
                       │  (port 8081)    │  │  (port 8082)    │
                       │  OrderWorkflow  │  │ PaymentWorkflow │
                       │  KitchenWorkflow│  │ RefundWorkflow  │
                       │  DeliveryWflow  │  │ Nexus handler   │
                       └─────────────────┘  └─────────────────┘
```

The **two Temporal namespaces** exist to demonstrate Nexus: `OrderWorkflow` doesn't call `PaymentWorkflow` directly — it calls a Nexus operation, and Temporal routes that call across the namespace boundary. This is the pattern you'd use to expose a service team's workflows to the rest of your company without giving them cluster-wide access.

---

## Module layout

| Module | What it is | Build output |
|---|---|---|
| `common` | Shared DTOs (records), workflow & activity interfaces, Nexus service contract | library jar |
| `order-api` | Spring Boot REST API — `WorkflowClient` only | runnable jar, port 8080 |
| `order-worker` | Spring Boot worker hosting `OrderWorkflow` + children | runnable jar, port 8081 |
| `payment-service` | Spring Boot worker in the `payments` namespace with the Nexus handler | runnable jar, port 8082 |
| `web-ui` | React + Vite + Tailwind UI | static bundle served by nginx |
| `infra/docker` | Dockerfiles + `docker-compose.yml` | — |
| `scripts` | Bootstrap and run scripts | — |

Each Java module is an independent Spring Boot application with its own jar — you can scale any piece separately in production (more workers, more API replicas, etc.). The root `pom.xml` aggregates them so you open the repo once in IntelliJ and see everything.

---

## Quickstart — fully local with Docker Compose

**Prerequisites:** Docker, Docker Compose. Nothing else.

```bash
git clone <this repo>
cd temporal-eats
docker compose -f infra/docker/docker-compose.yml up --build
```

That's it. The compose file spins up:

- Temporal dev server with Nexus enabled (gRPC `:7233`, UI `:8233`)
- A bootstrap container that creates both namespaces and registers the `payments-nexus` endpoint
- All three Spring Boot services
- The React UI behind nginx

Then open:

| URL | What |
|---|---|
| <http://localhost:8090> | TemporalEats UI |
| <http://localhost:8233> | Temporal's built-in Web UI |
| <http://localhost:8080/actuator/health> | order-api health |

Click **Place an order** in the UI and watch the pipeline animate. Click on any workflow ID in the Temporal UI to see the full event history — activities, timers, signals, child workflow handles, and the Nexus operations.

---

## Quickstart — run services directly (without Docker for the JVM side)

Useful during development so you can hot-reload from your IDE.

### 1. Start Temporal

Install the [Temporal CLI](https://docs.temporal.io/cli) (`brew install temporal` on macOS) and then:

```bash
temporal server start-dev --dynamic-config-value system.enableNexus=true
```

### 2. Bootstrap namespaces + Nexus endpoint

```bash
./scripts/bootstrap-local.sh
```

### 3. Build and run services

```bash
# In separate terminals — or use ./scripts/run-local.sh
mvn -pl payment-service -am spring-boot:run
mvn -pl order-worker    -am spring-boot:run
mvn -pl order-api       -am spring-boot:run
```

### 4. Run the UI in dev mode

```bash
cd web-ui
npm install
npm run dev
# → http://localhost:5173
```

Vite proxies `/api` to `http://localhost:8080`, so hot-reload + fast iteration works out of the box.

---

## Deploying to Temporal Cloud

Temporal Cloud uses the same SDK — only the connection parameters change.

### 1. Create two namespaces in the Cloud UI

Something like `orders.<your-account-id>` and `payments.<your-account-id>`. Download a client cert pair for each (or a shared one that has access to both).

### 2. Register the Nexus endpoint

```bash
export TEMPORAL_CLOUD_ADDRESS="your-account.a1b2c.tmprl.cloud:7233"
export TEMPORAL_CLOUD_MTLS_CERT="$HOME/.temporal/client.pem"
export TEMPORAL_CLOUD_MTLS_KEY="$HOME/.temporal/client.key"
export ORDERS_NAMESPACE="orders.a1b2c"
export PAYMENTS_NAMESPACE="payments.a1b2c"

./scripts/bootstrap-cloud.sh
```

### 3. Point the services at Cloud

Every Spring Boot service reads its connection config from environment variables:

```bash
export TEMPORAL_TARGET="your-account.a1b2c.tmprl.cloud:7233"
export TEMPORAL_MTLS_CERT="$HOME/.temporal/client.pem"
export TEMPORAL_MTLS_KEY="$HOME/.temporal/client.key"

# Then each service — note the different namespace for payment-service
TEMPORAL_NAMESPACE="orders.a1b2c"    java -jar order-api/target/order-api.jar
TEMPORAL_NAMESPACE="orders.a1b2c"    java -jar order-worker/target/order-worker.jar
TEMPORAL_NAMESPACE="payments.a1b2c"  java -jar payment-service/target/payment-service.jar
```

The UI and Docker containers for your Spring Boot services still run locally — only the Temporal server moves to Cloud. This is the most common production topology.

---

## Iterating on a single module

Because each module is its own Spring Boot jar, you can rebuild and restart just one piece without touching the others:

```bash
# Change something in order-worker, rebuild, restart its container
docker compose -f infra/docker/docker-compose.yml up -d --build order-worker
```

Or against the JVM-direct setup, kill the one JVM and `mvn spring-boot:run -pl order-worker` again.

---

## Demo tips for showing it off

- **Kick off a single order** — watch the pipeline animate. The magenta dot (3rd step) is the Nexus call to payments; the shimmer bar during that step is a different color to emphasize that the request is *crossing a namespace boundary*.
- **Click "Start firing"** — the auto-fire mode launches an order every 800ms. Open the Temporal UI in another tab and watch the workflow list grow. The workers handle it without breaking a sweat.
- **Hit Reject on an AWAITING_RESTAURANT card** — the saga refunds the payment. Look at the workflow history in the Temporal UI; you'll see the Nexus `refund` operation appear as a compensation.
- **Kill a worker mid-order** — `docker compose kill order-worker`, then `docker compose up -d order-worker`. The workflow keeps going from exactly where it was, proving durable execution.
- **Point to the Temporal UI** — every card in the app has a matching workflow ID you can paste into the Temporal UI search to see the full history.

---

## Further reading

- [`common/README.md`](./common/README.md) — the shared contract between services
- [`order-api/README.md`](./order-api/README.md) — REST endpoints
- [`order-worker/README.md`](./order-worker/README.md) — the main orchestration workflow
- [`payment-service/README.md`](./payment-service/README.md) — the Nexus handler
- [`web-ui/README.md`](./web-ui/README.md) — the React app

---

## A note on versions

This demo uses **Spring Boot 3.5.13**, not 4.0.x, because the official Temporal Spring Boot starter targets 2.x/3.x. When the starter ships 4.x support, bump the version in the parent POM and everything else will follow.
