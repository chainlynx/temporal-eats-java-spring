package io.temporaleats.payment.workflow;

import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import io.temporal.spring.boot.WorkflowImpl;
import io.temporal.workflow.Workflow;
import io.temporaleats.common.TemporalConstants;
import io.temporaleats.common.activity.PaymentActivities;
import io.temporaleats.common.model.PaymentRequest;
import io.temporaleats.common.model.PaymentResult;
import io.temporaleats.common.workflow.PaymentWorkflow;

import java.time.Duration;

/**
 * Payment workflow executed in the payments namespace. Split into an
 * authorize + capture pair so the demo can demonstrate multi-step durable
 * execution across a boundary where each step can retry independently.
 */
@WorkflowImpl(taskQueues = TemporalConstants.PAYMENT_TASK_QUEUE)
public class PaymentWorkflowImpl implements PaymentWorkflow {

    private final PaymentActivities activities = Workflow.newActivityStub(
            PaymentActivities.class,
            ActivityOptions.newBuilder()
                    .setStartToCloseTimeout(Duration.ofSeconds(10))
                    .setRetryOptions(RetryOptions.newBuilder()
                            .setInitialInterval(Duration.ofMillis(500))
                            .setMaximumAttempts(3)
                            .build())
                    .build());

    @Override
    public PaymentResult charge(PaymentRequest request) {
        PaymentResult auth = activities.authorize(request);
        if (!auth.approved()) {
            return auth;
        }
        return activities.capture(request.orderId(), auth.confirmationCode());
    }
}
