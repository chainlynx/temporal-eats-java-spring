package io.temporaleats.worker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the order-side Temporal worker. The
 * {@code temporal-spring-boot-starter} auto-discovers any {@code @WorkflowImpl}
 * and {@code @ActivityImpl} beans under this package and wires them into the
 * configured workers (see application.yml).
 */
@SpringBootApplication
public class OrderWorkerApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderWorkerApplication.class, args);
    }
}
