# payment-service

Spring Boot worker in the **`payments` namespace**. Hosts the Nexus handler that bridges `orders` → `payments`, plus the workflows that actually run payment logic.

## Why a separate namespace?

In a real company, payments is usually:
- A dedicated team with their own on-call rotation.
- Subject to stricter compliance (PCI scope, audit logging).
- Accessed via an API by dozens of other teams.

Running it in its own Temporal namespace mirrors that reality. The rest of the company doesn't get workflow-level access to payment internals; they call a Nexus operation and get a result back. Across the Nexus boundary you still get:
- Full durability — the caller's workflow history shows the operation as pending until the payment workflow finishes.
- End-to-end retries on the operation.
- Observable in both namespaces' Temporal UIs.

## What's in the module

| Class | Role |
|---|---|
| `PaymentNexusServiceImpl` | The Nexus handler. Maps each `@OperationImpl` to a workflow via `WorkflowRunOperation.fromWorkflowMethod`. |
| `PaymentWorkflowImpl` | Two-step workflow: authorize activity, then capture activity. Demonstrates durable multi-step payment flow. |
| `RefundWorkflowImpl` | Single-step refund workflow triggered by the order saga. |
| `PaymentActivitiesImpl` | Simulated processor — includes a >$200 decline rule and a 5% random transient failure to exercise retries. |

All three workflows run on the `payment-tq` task queue, which is also the target task queue for the `payments-nexus` endpoint.

## How the Nexus handler maps a call

When `OrderWorkflow` in the `orders` namespace calls:

```java
payments.charge().execute(new PaymentRequest(...));
```

1. Temporal routes the call to the `payments-nexus` endpoint.
2. The endpoint is configured (by `bootstrap-local.sh` / `bootstrap-cloud.sh`) to forward to `payments / payment-tq`.
3. A task lands on this worker; `PaymentNexusServiceImpl.charge()` handles it.
4. `WorkflowRunOperation.fromWorkflowMethod` starts a new `PaymentWorkflow` with a deterministic ID (`pay-<orderId>`).
5. The Nexus operation stays pending on the caller side until the payment workflow returns a `PaymentResult`.

The same pattern applies to `refund()`.

## Run locally

```bash
mvn -pl payment-service -am spring-boot:run
# → actuator on http://localhost:8082/actuator/health
```

## Run against Temporal Cloud

```bash
export TEMPORAL_TARGET="your-ns.tmprl.cloud:7233"
export TEMPORAL_NAMESPACE="payments.your-account"
export TEMPORAL_MTLS_CERT="$HOME/.temporal/client.pem"
export TEMPORAL_MTLS_KEY="$HOME/.temporal/client.key"

java -jar payment-service/target/payment-service.jar
```

Note the `TEMPORAL_NAMESPACE` — this service must point at the `payments` namespace, not `orders`.
