package io.temporaleats.worker.workflow;

import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import io.temporal.failure.ApplicationFailure;
import io.temporal.failure.CanceledFailure;
import io.temporal.failure.TemporalFailure;
import io.temporal.spring.boot.WorkflowImpl;
import io.temporal.workflow.CancellationScope;
import io.temporal.workflow.ChildWorkflowOptions;
import io.temporal.workflow.NexusOperationOptions;
import io.temporal.workflow.NexusServiceOptions;
import io.temporal.workflow.Saga;
import io.temporal.workflow.Workflow;
import io.temporaleats.common.TemporalConstants;
import io.temporaleats.common.activity.OrderActivities;
import io.temporaleats.common.model.*;
import io.temporaleats.common.nexus.PaymentNexusService;
import io.temporaleats.common.workflow.DeliveryWorkflow;
import io.temporaleats.common.workflow.KitchenWorkflow;
import io.temporaleats.common.workflow.OrderWorkflow;
import org.slf4j.Logger;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Orchestration of the full order lifecycle.
 *
 * <p>This class exercises most of the Temporal feature set in one place:
 * <ul>
 *   <li><b>Activities</b> — validateOrder, notifyRestaurant, sendConfirmationEmail</li>
 *   <li><b>Nexus</b> — charge() and refund() against the payments namespace</li>
 *   <li><b>Timer + Signal</b> — 30s window for the restaurant to accept</li>
 *   <li><b>Child workflows</b> — KitchenWorkflow, DeliveryWorkflow (each on
 *       their own task queue so specialized workers can scale independently)</li>
 *   <li><b>CancellationScope</b> — kitchen + delivery are cancellable mid-flight</li>
 *   <li><b>Saga</b> — automatic refund compensation if anything fails post-charge</li>
 *   <li><b>Query</b> — getStatus() powers the UI's real-time timeline</li>
 * </ul>
 */
@WorkflowImpl(taskQueues = TemporalConstants.ORDER_TASK_QUEUE)
public class OrderWorkflowImpl implements OrderWorkflow {

    private static final Logger log = Workflow.getLogger(OrderWorkflowImpl.class);

    // --- Workflow state. All of this is reconstructed from history on replay,
    //     so it must be deterministic — no clocks, no UUID.randomUUID(), no I/O. ---
    private OrderStage stage = OrderStage.RECEIVED;
    private final List<OrderStatus.StageEvent> timeline = new ArrayList<>();
    private String paymentConfirmation;
    private String driverName;
    private String failureReason;
    private OrderRequest request;

    // Signal bookkeeping
    private boolean restaurantAccepted = false;
    private boolean restaurantRejected = false;
    private boolean cancelled = false;
    private String signalDetail;

    // Holds the in-flight kitchen+delivery work so cancelOrder can cancel it.
    private CancellationScope cancellableWork;

    // --- Stubs ----------------------------------------------------------------
    private final OrderActivities activities = Workflow.newActivityStub(
        OrderActivities.class,
        ActivityOptions.newBuilder()
            .setStartToCloseTimeout(Duration.ofSeconds(10))
            .setRetryOptions(RetryOptions.newBuilder()
                .setInitialInterval(Duration.ofSeconds(1))
                .setMaximumAttempts(3)
                .build())
            .build());

    private final PaymentNexusService payments = Workflow.newNexusServiceStub(
        PaymentNexusService.class,
        NexusServiceOptions.newBuilder()
            .setEndpoint(TemporalConstants.PAYMENT_NEXUS_ENDPOINT)
            .setOperationOptions(NexusOperationOptions.newBuilder()
                .setScheduleToCloseTimeout(Duration.ofMinutes(2))
                .build())
            .build());

    @Override
    public OrderResult processOrder(OrderRequest request) {
        this.request = request;
        String orderId = Workflow.getInfo().getWorkflowId();
        log.info("[{}] Order received from {}", orderId, request.customerName());
        recordStage(OrderStage.RECEIVED, "Order placed by " + request.customerName());

        // Saga — we register compensations as we go and run them on failure.
        Saga saga = new Saga(new Saga.Options.Builder().setParallelCompensation(false).build());

        try {
            // 1) Validate -------------------------------------------------
            recordStage(OrderStage.VALIDATING, "Validating order details");
            activities.validateOrder(request);

            // 2) Charge via Nexus ----------------------------------------
            recordStage(OrderStage.CHARGING_PAYMENT,
                "Charging $" + request.totalAmount() + " via payments namespace (Nexus)");

            PaymentResult charge = payments.charge(new PaymentRequest(
                orderId,
                request.customerId(),
                request.totalAmount(),
                "USD"));

            if (!charge.approved()) {
                return fail("Payment declined: " + charge.reason());
            }
            this.paymentConfirmation = charge.confirmationCode();
            log.info("[{}] Payment approved, confirmation={}", orderId, paymentConfirmation);

            // Register compensating refund — runs automatically on later throw.
            saga.addCompensation(() -> {
                log.warn("[{}] Compensating: issuing refund via Nexus", orderId);
                payments.refund(new RefundRequest(
                    orderId, paymentConfirmation, request.totalAmount(), "Order failed"));
            });

            // 3) Notify restaurant and wait up to 30s for signal ---------
            activities.notifyRestaurant(orderId, request.restaurantId());
            recordStage(OrderStage.AWAITING_RESTAURANT,
                "Waiting up to 30s for restaurant to accept");

            boolean gotSignal = Workflow.await(Duration.ofSeconds(30),
                () -> restaurantAccepted || restaurantRejected || cancelled);

            if (cancelled) {
                throw ApplicationFailure.newFailure(
                    "Cancelled by customer: " + signalDetail, "CancelledByCustomer");
            }
            if (!gotSignal) {
                throw ApplicationFailure.newFailure(
                    "Restaurant did not respond within 30s", "RestaurantTimeout");
            }
            if (restaurantRejected) {
                recordStage(OrderStage.RESTAURANT_REJECTED, signalDetail);
                throw ApplicationFailure.newFailure(
                    "Restaurant rejected: " + signalDetail, "RestaurantRejected");
            }

            // 4 + 5) Kitchen + delivery, both cancellable via cancelOrder.
            //
            // CancellationScope.run() blocks until the body finishes OR the
            // scope is cancelled. If a cancel signal arrives, child workflows
            // inside the scope get a cancellation request and throw
            // CanceledFailure, which propagates out of run() — and we catch
            // it below as part of TemporalFailure.
            cancellableWork = Workflow.newCancellationScope(() -> {
                recordStage(OrderStage.PREPARING, "Kitchen is preparing the food");
                KitchenWorkflow kitchen = Workflow.newChildWorkflowStub(
                    KitchenWorkflow.class,
                    ChildWorkflowOptions.newBuilder()
                        .setTaskQueue(TemporalConstants.KITCHEN_TASK_QUEUE)
                        .setWorkflowId(orderId + "-kitchen")
                        .build());
                kitchen.prepare(orderId, request.items().size());

                recordStage(OrderStage.DISPATCHING_DRIVER, "Finding a driver");
                DeliveryWorkflow delivery = Workflow.newChildWorkflowStub(
                    DeliveryWorkflow.class,
                    ChildWorkflowOptions.newBuilder()
                        .setTaskQueue(TemporalConstants.DELIVERY_TASK_QUEUE)
                        .setWorkflowId(orderId + "-delivery")
                        .build());
                DeliveryWorkflow.DeliveryResult dr =
                    delivery.deliver(orderId, request.deliveryAddress());
                this.driverName = dr.driverName();

                recordStage(OrderStage.OUT_FOR_DELIVERY,
                    dr.driverName() + " is on the way (ETA " + dr.driveSeconds() + "s)");
            });
            cancellableWork.run();   // blocks until completion or cancellation

            // 6) Done ----------------------------------------------------
            recordStage(OrderStage.DELIVERED, "Food delivered. Enjoy!");
            activities.sendConfirmationEmail(orderId, request.customerId(),
                "Your order has been delivered by " + driverName);

            return new OrderResult(orderId, true, "Delivered", paymentConfirmation, driverName);

        } catch (TemporalFailure e) {
            // A cancel can surface as either CanceledFailure directly (if it
            // hit a Workflow.sleep/await) or as ChildWorkflowFailure with
            // CanceledFailure as the cause. Walk the cause chain to detect
            // cancellation either way. ApplicationFailure (timeout, rejection,
            // explicit cancel throw) and ActivityFailure also land here, and
            // they all want the same saga + final-stage handling.
            boolean wasCancelled = cancelled || isCausedByCancellation(e);

            saga.compensate();

            OrderStage finalStage;
            if (wasCancelled) {
                finalStage = paymentConfirmation != null ? OrderStage.REFUNDED : OrderStage.CANCELLED;
            } else if (paymentConfirmation != null) {
                finalStage = OrderStage.REFUNDED;
            } else {
                finalStage = OrderStage.FAILED;
            }

            String message = wasCancelled
                ? "Order cancelled" + (signalDetail != null ? ": " + signalDetail : "")
                : e.getMessage();

            recordStage(finalStage, message);
            this.failureReason = message;
            return new OrderResult(orderId, false, message, paymentConfirmation, driverName);
        }
    }

    // --- Signals ------------------------------------------------------------

    @Override
    public void restaurantAccepted() {
        this.restaurantAccepted = true;
        this.signalDetail = "Restaurant accepted";
    }

    @Override
    public void restaurantRejected(String reason) {
        this.restaurantRejected = true;
        this.signalDetail = reason;
    }

    @Override
    public void cancelOrder(String reason) {
        this.cancelled = true;
        this.signalDetail = reason;
        // If we're past the AWAITING_RESTAURANT step, this scope will be set,
        // and we cancel the in-flight child workflow. The await() during the
        // restaurant window watches the `cancelled` flag directly, so no
        // scope-cancel is needed there.
        if (cancellableWork != null && !cancellableWork.isCancelRequested()) {
            cancellableWork.cancel("Customer cancelled: " + reason);
        }
    }

    // --- Query --------------------------------------------------------------

    @Override
    public OrderStatus getStatus() {
        return new OrderStatus(
            Workflow.getInfo().getWorkflowId(),
            stage,
            request != null ? request.restaurantName() : null,
            request != null ? request.customerName() : null,
            List.copyOf(timeline),
            paymentConfirmation,
            driverName,
            failureReason);
    }

    // --- Helpers ------------------------------------------------------------

    private void recordStage(OrderStage newStage, String detail) {
        this.stage = newStage;
        long ts = Workflow.currentTimeMillis();
        timeline.add(new OrderStatus.StageEvent(newStage, ts, detail));
    }

    private OrderResult fail(String message) {
        this.failureReason = message;
        recordStage(OrderStage.FAILED, message);
        return new OrderResult(
            Workflow.getInfo().getWorkflowId(), false, message, paymentConfirmation, driverName);
    }

    private static boolean isCausedByCancellation(Throwable t) {
        Throwable cur = t;
        while (cur != null) {
            if (cur instanceof CanceledFailure) return true;
            cur = cur.getCause();
        }
        return false;
    }
}