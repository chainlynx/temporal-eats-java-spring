package io.temporaleats.common.activity;

import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;
import io.temporaleats.common.model.OrderRequest;

/** Side-effectful activities used by OrderWorkflow. */
@ActivityInterface
public interface OrderActivities {

    @ActivityMethod
    void validateOrder(OrderRequest request);

    @ActivityMethod
    void notifyRestaurant(String orderId, String restaurantId);

    @ActivityMethod
    void sendConfirmationEmail(String orderId, String customerEmail, String message);
}
