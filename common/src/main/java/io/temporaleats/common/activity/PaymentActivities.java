package io.temporaleats.common.activity;

import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;
import io.temporaleats.common.model.PaymentRequest;
import io.temporaleats.common.model.PaymentResult;
import io.temporaleats.common.model.RefundRequest;

/** Activities that live in the payments namespace worker. */
@ActivityInterface
public interface PaymentActivities {

    @ActivityMethod
    PaymentResult authorize(PaymentRequest request);

    @ActivityMethod
    PaymentResult capture(String orderId, String authToken);

    @ActivityMethod
    PaymentResult processRefund(RefundRequest request);
}
