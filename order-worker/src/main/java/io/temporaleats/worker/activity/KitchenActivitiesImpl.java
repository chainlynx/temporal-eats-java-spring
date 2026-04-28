package io.temporaleats.worker.activity;

import io.temporal.spring.boot.ActivityImpl;
import io.temporaleats.common.TemporalConstants;
import io.temporaleats.common.activity.KitchenActivities;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.ThreadLocalRandom;

@Component
@ActivityImpl(taskQueues = TemporalConstants.KITCHEN_TASK_QUEUE)
public class KitchenActivitiesImpl implements KitchenActivities {

    private static final Logger log = LoggerFactory.getLogger(KitchenActivitiesImpl.class);

    @Override
    public int estimatePrepTime(String orderId, int itemCount) {
        // 3s base + 2s per item, ± a couple seconds of jitter
        int base = 3 + (itemCount * 2);
        int jitter = ThreadLocalRandom.current().nextInt(-1, 3);
        int total = Math.max(2, base + jitter);
        log.info("[{}] Estimated prep time: {}s for {} items", orderId, total, itemCount);
        return total;
    }

    @Override
    public void markFoodReady(String orderId) {
        log.info("[{}] Food is ready for pickup", orderId);
    }
}
