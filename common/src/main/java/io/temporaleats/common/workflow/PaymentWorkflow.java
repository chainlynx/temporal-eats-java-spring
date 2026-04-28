package io.temporaleats.common.workflow;

import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;
import io.temporaleats.common.model.PaymentRequest;
import io.temporaleats.common.model.PaymentResult;
import io.temporaleats.common.model.RefundRequest;

/**
 * Workflow that actually runs in the {@code payments} namespace. It is started
 * by the Nexus charge() operation. Keeping this as an interface in common
 * means the handler can construct a stub against its name.
 */
@WorkflowInterface
public interface PaymentWorkflow {

    @WorkflowMethod
    PaymentResult charge(PaymentRequest request);
}
