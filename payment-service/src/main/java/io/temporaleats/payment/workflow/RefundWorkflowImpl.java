package io.temporaleats.payment.workflow;

import io.temporal.activity.ActivityOptions;
import io.temporal.spring.boot.WorkflowImpl;
import io.temporal.workflow.Workflow;
import io.temporaleats.common.TemporalConstants;
import io.temporaleats.common.activity.PaymentActivities;
import io.temporaleats.common.model.PaymentResult;
import io.temporaleats.common.model.RefundRequest;
import io.temporaleats.common.workflow.RefundWorkflow;

import java.time.Duration;

@WorkflowImpl(taskQueues = TemporalConstants.PAYMENT_TASK_QUEUE)
public class RefundWorkflowImpl implements RefundWorkflow {

    private final PaymentActivities activities = Workflow.newActivityStub(
            PaymentActivities.class,
            ActivityOptions.newBuilder()
                    .setStartToCloseTimeout(Duration.ofSeconds(10))
                    .build());

    @Override
    public PaymentResult refund(RefundRequest request) {
        return activities.processRefund(request);
    }
}
