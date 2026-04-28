package io.temporaleats.api.controller;

import io.temporaleats.api.dto.BulkOrderResponse;
import io.temporaleats.api.dto.OrderAcceptedResponse;
import io.temporaleats.api.dto.SignalRequest;
import io.temporaleats.api.service.OrderService;
import io.temporaleats.common.model.OrderRequest;
import io.temporaleats.common.model.OrderStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST surface for the demo.
 *
 * <ul>
 *   <li>{@code POST /api/orders} — start a workflow, return immediately</li>
 *   <li>{@code POST /api/orders/random} — start using randomized demo data</li>
 *   <li>{@code POST /api/orders/bulk?count=N} — fire N workflows in parallel</li>
 *   <li>{@code GET  /api/orders/{id}} — live query of workflow state</li>
 *   <li>{@code POST /api/orders/{id}/signals/accept} — restaurant accepts</li>
 *   <li>{@code POST /api/orders/{id}/signals/reject} — restaurant rejects</li>
 *   <li>{@code POST /api/orders/{id}/signals/cancel} — customer cancels</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<OrderAcceptedResponse> placeOrder(@RequestBody OrderRequest request) {
        String orderId = service.placeOrder(request);
        return ResponseEntity.accepted()
                .body(new OrderAcceptedResponse(orderId, "RECEIVED",
                        "Workflow started. Poll GET /api/orders/" + orderId));
    }

    /** Convenience endpoint — picks random demo data so the UI can one-click. */
    @PostMapping("/random")
    public ResponseEntity<OrderAcceptedResponse> placeRandomOrder() {
        String orderId = service.placeOrder(service.syntheticOrder(0));
        return ResponseEntity.accepted()
                .body(new OrderAcceptedResponse(orderId, "RECEIVED", "Workflow started."));
    }

    @PostMapping("/bulk")
    public ResponseEntity<BulkOrderResponse> placeBulk(
            @RequestParam(defaultValue = "10") int count) {
        // Guard rail — one demo should not be able to spawn thousands.
        int safeCount = Math.min(Math.max(count, 1), 100);
        List<String> ids = service.placeBulkOrders(safeCount);
        return ResponseEntity.accepted().body(new BulkOrderResponse(ids.size(), ids));
    }

    @GetMapping("/{orderId}")
    public OrderStatus getStatus(@PathVariable String orderId) {
        return service.getStatus(orderId);
    }

    @PostMapping("/{orderId}/signals/accept")
    public ResponseEntity<Void> accept(@PathVariable String orderId) {
        service.signalRestaurantAccept(orderId);
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/{orderId}/signals/reject")
    public ResponseEntity<Void> reject(@PathVariable String orderId, @RequestBody SignalRequest body) {
        service.signalRestaurantReject(orderId,
                body.reason() != null ? body.reason() : "Restaurant unavailable");
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/{orderId}/signals/cancel")
    public ResponseEntity<Void> cancel(@PathVariable String orderId, @RequestBody SignalRequest body) {
        service.signalCancel(orderId,
                body.reason() != null ? body.reason() : "Customer requested cancellation");
        return ResponseEntity.accepted().build();
    }
}
