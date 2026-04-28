package io.temporaleats.common.activity;

import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

@ActivityInterface
public interface KitchenActivities {

    @ActivityMethod
    int estimatePrepTime(String orderId, int itemCount);

    @ActivityMethod
    void markFoodReady(String orderId);
}
