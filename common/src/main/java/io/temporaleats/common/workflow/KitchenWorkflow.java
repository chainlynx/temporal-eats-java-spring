package io.temporaleats.common.workflow;

import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

/**
 * Child workflow for the restaurant's kitchen. Runs on its own task queue
 * to demonstrate how Temporal lets you fan work out to specialized worker
 * pools independently of the orchestrating workflow.
 */
@WorkflowInterface
public interface KitchenWorkflow {

    @WorkflowMethod
    KitchenResult prepare(String orderId, int itemCount);

    record KitchenResult(String orderId, boolean ready, int prepSeconds) {}
}
