package io.temporaleats.worker.activity;

import io.temporal.spring.boot.ActivityImpl;
import io.temporaleats.common.TemporalConstants;
import io.temporaleats.common.activity.DeliveryActivities;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Component
@ActivityImpl(taskQueues = TemporalConstants.DELIVERY_TASK_QUEUE)
public class DeliveryActivitiesImpl implements DeliveryActivities {

    private static final Logger log = LoggerFactory.getLogger(DeliveryActivitiesImpl.class);

    private static final List<String> DRIVERS = List.of(
            "Alex Rivera", "Sam Chen", "Jordan Patel", "Taylor Kim",
            "Morgan Reyes", "Casey Okafor", "Jamie Nakamura", "Riley Dubois");

    @Override
    public String dispatchDriver(String orderId) {
        String driver = DRIVERS.get(ThreadLocalRandom.current().nextInt(DRIVERS.size()));
        log.info("[{}] Dispatched driver {}", orderId, driver);
        return driver;
    }

    @Override
    public int estimateDriveTime(String orderId, String address) {
        // Random between 5 and 12 seconds so demo feels alive without dragging
        int seconds = ThreadLocalRandom.current().nextInt(5, 13);
        log.info("[{}] Drive time to '{}': {}s", orderId, address, seconds);
        return seconds;
    }

    @Override
    public void markDelivered(String orderId) {
        log.info("[{}] Delivery complete", orderId);
    }
}
