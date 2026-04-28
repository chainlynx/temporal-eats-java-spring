package io.temporaleats.worker.workflow;

import io.temporal.activity.ActivityOptions;
import io.temporal.spring.boot.WorkflowImpl;
import io.temporal.workflow.Workflow;
import io.temporaleats.common.TemporalConstants;
import io.temporaleats.common.activity.KitchenActivities;
import io.temporaleats.common.workflow.KitchenWorkflow;

import java.time.Duration;

@WorkflowImpl(taskQueues = TemporalConstants.KITCHEN_TASK_QUEUE)
public class KitchenWorkflowImpl implements KitchenWorkflow {

    private final KitchenActivities activities = Workflow.newActivityStub(
            KitchenActivities.class,
            ActivityOptions.newBuilder()
                    .setStartToCloseTimeout(Duration.ofSeconds(15))
                    .build());

    @Override
    public KitchenResult prepare(String orderId, int itemCount) {
        int prepSeconds = activities.estimatePrepTime(orderId, itemCount);
        // Simulated prep time using Temporal's durable timer (survives worker restarts)
        Workflow.sleep(Duration.ofSeconds(prepSeconds));
        activities.markFoodReady(orderId);
        return new KitchenResult(orderId, true, prepSeconds);
    }
}
