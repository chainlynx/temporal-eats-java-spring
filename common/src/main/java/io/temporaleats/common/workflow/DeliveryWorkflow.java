package io.temporaleats.common.workflow;

import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

/**
 * Child workflow that handles dispatching a driver and simulating delivery.
 * Runs on its own task queue, independent of kitchen and the parent.
 */
@WorkflowInterface
public interface DeliveryWorkflow {

    @WorkflowMethod
    DeliveryResult deliver(String orderId, String address);

    record DeliveryResult(String orderId, String driverName, int driveSeconds, boolean delivered) {}
}
