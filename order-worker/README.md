# order-worker

Spring Boot worker in the `orders` namespace. Hosts the top-level `OrderWorkflow` and its two child workflows (`KitchenWorkflow` and `DeliveryWorkflow`), plus their activities.

## What runs here

| Workflow | Task queue | Purpose |
|---|---|---|
| `OrderWorkflowImpl` | `order-tq` | Top-level orchestrator — validates, charges via Nexus, waits on restaurant, spawns children, compensates on failure. |
| `KitchenWorkflowImpl` | `kitchen-tq` | Simulates food prep with a durable timer based on item count. |
| `DeliveryWorkflowImpl` | `delivery-tq` | Assigns a driver, simulates drive time. |

All three are registered automatically via the Temporal Spring Boot starter's package scan (see `application.yml`). Activities are Spring `@Component` beans, so you can DI real clients into them when you replace the simulated logic.

## The interesting bits of `OrderWorkflowImpl`

This is the meat of the demo — most of Temporal's feature set in one class:

- **Nexus stub** via `Workflow.newNexusServiceStub(PaymentNexusService.class, ...)` — calls the `payments-nexus` endpoint to reach the `payments` namespace.
- **Timer + signals** — `Workflow.await(Duration.ofSeconds(30), () -> restaurantAccepted || restaurantRejected || cancelled)`. The workflow blocks durably until a signal arrives or the timer fires.
- **Child workflows** — `Workflow.newChildWorkflowStub(KitchenWorkflow.class, ...)` and the same for delivery, each targeting their own task queue.
- **Saga compensation** — `Saga` registers a refund callback once payment succeeds. If any later step throws, `saga.compensate()` runs the Nexus `refund` automatically.
- **Query method** — `getStatus()` returns a live snapshot. The UI calls this once a second. Queries are read-only and don't add to workflow history.

## Scaling separately

Because the three workflows are on separate task queues, you could split this module into three if you needed to scale kitchen or delivery independently of the orchestrator. For the demo they share a JVM for convenience; in production you'd copy the `application.yml` `workers:` block into three different services and only register the relevant `@WorkflowImpl` / `@ActivityImpl` in each.

## Run locally

```bash
mvn -pl order-worker -am spring-boot:run
# → actuator on http://localhost:8081/actuator/health
```

## Run against Temporal Cloud

Same env vars as order-api — see the [root README](../README.md#deploying-to-temporal-cloud).
