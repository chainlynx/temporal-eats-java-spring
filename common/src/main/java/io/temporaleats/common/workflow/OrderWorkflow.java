package io.temporaleats.common.workflow;

import io.temporal.workflow.QueryMethod;
import io.temporal.workflow.SignalMethod;
import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;
import io.temporaleats.common.model.OrderRequest;
import io.temporaleats.common.model.OrderResult;
import io.temporaleats.common.model.OrderStatus;

/**
 * Top-level order orchestration workflow.
 *
 * <p>Lifecycle:
 * <ol>
 *   <li>Validate the order (activity)</li>
 *   <li>Charge payment via a Nexus operation to the {@code payments} namespace</li>
 *   <li>Notify the restaurant and await an accept/reject signal (timer-bounded)</li>
 *   <li>Run {@code KitchenWorkflow} as a child (food prep)</li>
 *   <li>Run {@code DeliveryWorkflow} as a child (driver + tracking)</li>
 *   <li>If any post-payment step fails, compensate with a Nexus refund</li>
 * </ol>
 *
 * <p>The workflow ID is the order ID, so the UI can poll status by the same
 * identifier it got back from the REST POST.
 */
@WorkflowInterface
public interface OrderWorkflow {

    @WorkflowMethod
    OrderResult processOrder(OrderRequest request);

    /** Sent by the (simulated) restaurant system — must arrive within 30s. */
    @SignalMethod
    void restaurantAccepted();

    /** Sent by the (simulated) restaurant system. */
    @SignalMethod
    void restaurantRejected(String reason);

    /** Sent by the customer. */
    @SignalMethod
    void cancelOrder(String reason);

    /** Called by the REST API — every second from the UI. */
    @QueryMethod
    OrderStatus getStatus();
}
