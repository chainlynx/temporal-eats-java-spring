package io.temporaleats.common.activity;

import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

@ActivityInterface
public interface DeliveryActivities {

    @ActivityMethod
    String dispatchDriver(String orderId);

    @ActivityMethod
    int estimateDriveTime(String orderId, String address);

    @ActivityMethod
    void markDelivered(String orderId);
}
