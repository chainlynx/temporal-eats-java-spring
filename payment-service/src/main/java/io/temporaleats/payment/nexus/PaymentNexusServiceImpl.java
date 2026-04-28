package io.temporaleats.payment.nexus;

import io.nexusrpc.handler.OperationHandler;
import io.nexusrpc.handler.OperationImpl;
import io.nexusrpc.handler.ServiceImpl;
import io.temporal.client.WorkflowOptions;
import io.temporal.nexus.Nexus;
import io.temporal.nexus.WorkflowRunOperation;
import io.temporal.spring.boot.NexusServiceImpl;
import io.temporaleats.common.TemporalConstants;
import io.temporaleats.common.model.PaymentRequest;
import io.temporaleats.common.model.PaymentResult;
import io.temporaleats.common.model.RefundRequest;
import io.temporaleats.common.nexus.PaymentNexusService;
import io.temporaleats.common.workflow.PaymentWorkflow;
import io.temporaleats.common.workflow.RefundWorkflow;
import org.springframework.stereotype.Component;

/**
 * Nexus service handler.
 *
 * <p>When OrderWorkflow in the {@code orders} namespace calls
 * {@code payments.charge().execute(...)}, the Nexus endpoint routes the request
 * to the {@code payments} namespace and into this handler. The handler does
 * <b>not</b> run the payment logic directly — instead it binds the operation
 * to a fresh {@link PaymentWorkflow} execution. That's the "asynchronous
 * Nexus operation backed by a workflow" pattern.
 *
 * <p>The caller's workflow history will show the operation as a pending Nexus
 * call until this side's workflow completes, which gives you end-to-end
 * durability across the namespace boundary.
 */
@Component
@NexusServiceImpl(taskQueues = TemporalConstants.PAYMENT_TASK_QUEUE)
@ServiceImpl(service = PaymentNexusService.class)
public class PaymentNexusServiceImpl {

    @OperationImpl
    public OperationHandler<PaymentRequest, PaymentResult> charge() {
        return WorkflowRunOperation.fromWorkflowMethod((ctx, details, input) ->
                Nexus.getOperationContext()
                        .getWorkflowClient()
                        .newWorkflowStub(
                                PaymentWorkflow.class,
                                WorkflowOptions.newBuilder()
                                        .setWorkflowId("pay-" + input.orderId())
                                        .setTaskQueue(TemporalConstants.PAYMENT_TASK_QUEUE)
                                        .build())
                        ::charge);
    }

    @OperationImpl
    public OperationHandler<RefundRequest, PaymentResult> refund() {
        return WorkflowRunOperation.fromWorkflowMethod((ctx, details, input) ->
                Nexus.getOperationContext()
                        .getWorkflowClient()
                        .newWorkflowStub(
                                RefundWorkflow.class,
                                WorkflowOptions.newBuilder()
                                        .setWorkflowId("refund-" + input.orderId())
                                        .setTaskQueue(TemporalConstants.PAYMENT_TASK_QUEUE)
                                        .build())
                        ::refund);
    }
}
