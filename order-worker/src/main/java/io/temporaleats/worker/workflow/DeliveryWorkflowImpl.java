package io.temporaleats.worker.workflow;

import io.temporal.activity.ActivityOptions;
import io.temporal.spring.boot.WorkflowImpl;
import io.temporal.workflow.Workflow;
import io.temporaleats.common.TemporalConstants;
import io.temporaleats.common.activity.DeliveryActivities;
import io.temporaleats.common.workflow.DeliveryWorkflow;

import java.time.Duration;

@WorkflowImpl(taskQueues = TemporalConstants.DELIVERY_TASK_QUEUE)
public class DeliveryWorkflowImpl implements DeliveryWorkflow {

    private final DeliveryActivities activities = Workflow.newActivityStub(
            DeliveryActivities.class,
            ActivityOptions.newBuilder()
                    .setStartToCloseTimeout(Duration.ofSeconds(10))
                    .build());

    @Override
    public DeliveryResult deliver(String orderId, String address) {
        String driver = activities.dispatchDriver(orderId);
        int seconds = activities.estimateDriveTime(orderId, address);
        Workflow.sleep(Duration.ofSeconds(seconds));
        activities.markDelivered(orderId);
        return new DeliveryResult(orderId, driver, seconds, true);
    }
}
