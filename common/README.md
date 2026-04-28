# common

Shared code used by every other Java module.

## What's in here

| Package | Contents |
|---|---|
| `io.temporaleats.common` | `TemporalConstants` — task queue names, namespace names, Nexus endpoint name. Single source of truth for wire-level identifiers. |
| `.model` | Records for requests/responses: `OrderRequest`, `OrderStatus`, `OrderResult`, `PaymentRequest`, `PaymentResult`, `RefundRequest`, and the `OrderStage` enum. Java 21 records — immutable, serializable. |
| `.workflow` | Temporal workflow interfaces (`@WorkflowInterface`): `OrderWorkflow`, `KitchenWorkflow`, `DeliveryWorkflow`, `PaymentWorkflow`, `RefundWorkflow`. |
| `.activity` | Temporal activity interfaces (`@ActivityInterface`): `OrderActivities`, `KitchenActivities`, `DeliveryActivities`, `PaymentActivities`. |
| `.nexus` | `PaymentNexusService` — the cross-namespace Nexus service contract. |

## Why interfaces live here

Both sides of every Temporal call — the caller's workflow client and the worker's implementation — need to agree on the interface. Putting them in `common` gives you compile-time type safety across the whole system:

- `order-api` depends on `common` to build strongly-typed stubs.
- `order-worker` depends on `common` to implement the interfaces.
- `payment-service` depends on `common` to implement `PaymentNexusService` and `PaymentWorkflow`.

Change a method signature once here and every dependent module fails to compile until it's updated. Exactly what you want.

## Why no implementations

Deliberate. A workflow implementation must be deterministic and should never accidentally get pulled into a client-only module. Keeping impls out of `common` removes the risk entirely.

## Build

```bash
mvn -pl common install
```

This module produces a plain library jar — not a Spring Boot jar.
