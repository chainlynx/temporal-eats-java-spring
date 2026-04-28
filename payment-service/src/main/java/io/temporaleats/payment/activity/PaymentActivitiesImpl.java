package io.temporaleats.payment.activity;

import io.temporal.spring.boot.ActivityImpl;
import io.temporaleats.common.TemporalConstants;
import io.temporaleats.common.activity.PaymentActivities;
import io.temporaleats.common.model.PaymentRequest;
import io.temporaleats.common.model.PaymentResult;
import io.temporaleats.common.model.RefundRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Component
@ActivityImpl(taskQueues = TemporalConstants.PAYMENT_TASK_QUEUE)
public class PaymentActivitiesImpl implements PaymentActivities {

    private static final Logger log = LoggerFactory.getLogger(PaymentActivitiesImpl.class);

    @Override
    public PaymentResult authorize(PaymentRequest request) {
        // Simulate latency
        sleep(400);

        // Hard cap to demonstrate declines — anything > $200 gets rejected
        if (request.amount().compareTo(new BigDecimal("200.00")) > 0) {
            log.warn("[{}] Declined — amount {} exceeds demo limit", request.orderId(), request.amount());
            return new PaymentResult(request.orderId(), false, null, "Amount exceeds authorization limit");
        }

        // 5% random failure to showcase retries on the UI
        if (ThreadLocalRandom.current().nextInt(100) < 5) {
            log.warn("[{}] Simulated processor glitch — activity will retry", request.orderId());
            throw new RuntimeException("Transient payment processor error");
        }

        String authCode = "AUTH-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        log.info("[{}] Authorized {} {} — {}", request.orderId(), request.amount(), request.currency(), authCode);
        return new PaymentResult(request.orderId(), true, authCode, "Authorized");
    }

    @Override
    public PaymentResult capture(String orderId, String authToken) {
        sleep(200);
        String captureCode = authToken + "-CAP";
        log.info("[{}] Captured with token {}", orderId, captureCode);
        return new PaymentResult(orderId, true, captureCode, "Captured");
    }

    @Override
    public PaymentResult processRefund(RefundRequest request) {
        sleep(300);
        String refundCode = "REF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        log.info("[{}] Refunded {} — {}", request.orderId(), request.amount(), refundCode);
        return new PaymentResult(request.orderId(), true, refundCode, "Refund issued: " + request.reason());
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
