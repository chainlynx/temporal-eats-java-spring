package io.temporaleats.common.workflow;

import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;
import io.temporaleats.common.model.PaymentResult;
import io.temporaleats.common.model.RefundRequest;

/** Workflow that handles a refund in the {@code payments} namespace. */
@WorkflowInterface
public interface RefundWorkflow {

    @WorkflowMethod
    PaymentResult refund(RefundRequest request);
}
