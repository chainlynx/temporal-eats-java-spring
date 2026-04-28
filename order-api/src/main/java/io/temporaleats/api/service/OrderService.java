package io.temporaleats.api.service;

import io.temporal.api.common.v1.WorkflowExecution;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import io.temporal.client.WorkflowStub;
import io.temporaleats.common.TemporalConstants;
import io.temporaleats.common.model.OrderRequest;
import io.temporaleats.common.model.OrderStatus;
import io.temporaleats.common.workflow.OrderWorkflow;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Thin service layer that wraps {@link WorkflowClient}. The REST controller
 * stays clean; Temporal-specific details (workflow IDs, stubs, options) live
 * here.
 *
 * <p>Every {@code placeOrder} call is <b>fire-and-forget</b> from the caller's
 * perspective: we use {@link WorkflowClient#start(io.temporal.workflow.Functions.Func1, Object)}
 * which returns a {@link WorkflowExecution} handle the moment the workflow is
 * enqueued on the task queue. The actual work happens on the worker.
 */
@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final WorkflowClient workflowClient;

    public OrderService(WorkflowClient workflowClient) {
        this.workflowClient = workflowClient;
    }

    /** Starts an OrderWorkflow and returns the assigned workflow ID immediately. */
    public String placeOrder(OrderRequest request) {
        String orderId = "order-" + UUID.randomUUID();

        OrderWorkflow stub = workflowClient.newWorkflowStub(
                OrderWorkflow.class,
                WorkflowOptions.newBuilder()
                        .setWorkflowId(orderId)
                        .setTaskQueue(TemporalConstants.ORDER_TASK_QUEUE)
                        .build());

        // Fire-and-forget. Returns as soon as the history record is persisted.
        WorkflowExecution execution = WorkflowClient.start(stub::processOrder, request);
        log.info("Started workflow {} runId={}", execution.getWorkflowId(), execution.getRunId());

        return orderId;
    }

    /** Starts many orders in parallel for bulk demo purposes. */
    public List<String> placeBulkOrders(int count) {
        return java.util.stream.IntStream.range(0, count)
                .parallel()
                .mapToObj(i -> placeOrder(syntheticOrder(i)))
                .toList();
    }

    /** Live query — returns the current OrderStatus snapshot from the workflow. */
    public OrderStatus getStatus(String orderId) {
        return workflowClient.newWorkflowStub(OrderWorkflow.class, orderId).getStatus();
    }

    // --- Signals ------------------------------------------------------------

    public void signalRestaurantAccept(String orderId) {
        workflowClient.newWorkflowStub(OrderWorkflow.class, orderId).restaurantAccepted();
    }

    public void signalRestaurantReject(String orderId, String reason) {
        workflowClient.newWorkflowStub(OrderWorkflow.class, orderId).restaurantRejected(reason);
    }

    public void signalCancel(String orderId, String reason) {
        workflowClient.newWorkflowStub(OrderWorkflow.class, orderId).cancelOrder(reason);
    }

    /**
     * Terminates a workflow execution entirely. Distinct from the cancel signal
     * because it forcibly stops the workflow without running compensations.
     */
    public void terminate(String orderId, String reason) {
        WorkflowStub stub = workflowClient.newUntypedWorkflowStub(orderId);
        stub.terminate(reason);
    }

    // --- Demo data ----------------------------------------------------------

    private static final List<String> RESTAURANTS = List.of(
            "Kumo Ramen", "Taqueria Los Compadres", "Brass Fig Pizza",
            "Saffron Route", "Green Haus Salads", "Smoke & Oak BBQ",
            "Blue Tide Sushi", "Café Mercato", "Noodle Lantern",
            "Ember Pasta");

    private static final List<String> CUSTOMERS = List.of(
            "Ari Solomon", "Priya Venkat", "Marco Silva", "Zoe Park",
            "Theo Nakamura", "Lila Okoye", "Devon Jiang", "Nura Hassan");

    private static final List<String> ITEMS = List.of(
            "Tonkotsu Ramen", "Spicy Tuna Roll", "Pepperoni Pizza", "Caesar Salad",
            "Lamb Biryani", "Carne Asada Tacos", "Bacon Cheeseburger", "Pad Thai",
            "Margherita Pizza", "Tikka Masala", "California Roll", "Pho Dac Biet");

    public OrderRequest syntheticOrder(int index) {
        var rng = ThreadLocalRandom.current();
        String customer = CUSTOMERS.get(rng.nextInt(CUSTOMERS.size()));
        String restaurant = RESTAURANTS.get(rng.nextInt(RESTAURANTS.size()));
        int itemCount = rng.nextInt(1, 4);

        List<OrderRequest.OrderItem> items = java.util.stream.IntStream.range(0, itemCount)
                .mapToObj(i -> new OrderRequest.OrderItem(
                        ITEMS.get(rng.nextInt(ITEMS.size())),
                        rng.nextInt(1, 3),
                        BigDecimal.valueOf(rng.nextInt(800, 2400) / 100.0)))
                .toList();

        BigDecimal total = items.stream()
                .map(it -> it.price().multiply(BigDecimal.valueOf(it.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new OrderRequest(
                "cust-" + rng.nextInt(100, 999),
                customer,
                "rest-" + (RESTAURANTS.indexOf(restaurant) + 1),
                restaurant,
                items,
                total,
                rng.nextInt(100, 9999) + " Main St, Demo City");
    }
}
