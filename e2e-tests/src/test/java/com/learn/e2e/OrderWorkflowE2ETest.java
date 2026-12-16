package com.learn.e2e;

import com.learn.e2e.config.E2EInfrastructure;
import com.learn.e2e.support.OrderApiClient;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;

import static com.learn.e2e.support.DatabaseHelper.queryForValue;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertAll;

@Testcontainers
class OrderWorkflowE2ETest extends E2EInfrastructure {

    private static OrderApiClient orderApi;

    @BeforeAll
    static void setUp() {
        orderApi = new OrderApiClient("http://%s:%d/orders".formatted(
                ORDER_SERVICE.getHost(), ORDER_SERVICE.getMappedPort(8082)));
    }

    @Test
    void shouldCompleteOrderWorkflow() throws Exception {
        Long orderId = orderApi.createOrder(1L, 2);
        await().atMost(Duration.ofSeconds(30)).pollInterval(Duration.ofMillis(500))
                .untilAsserted(() -> assertThat(orderApi.getOrderStatus(orderId)).isEqualTo("CONFIRMED"));

        assertAll(
                () -> assertThat(queryForValue(INVENTORY_DB,
                        "SELECT status FROM reservations WHERE order_id = ?", orderId, String.class))
                        .isEqualTo("RESERVED"),

                () -> assertThat(queryForValue(INVENTORY_DB,
                        "SELECT available_quantity FROM stock WHERE product_id = ?", 1L, Integer.class))
                        .isEqualTo(8),

                () -> assertThat(queryForValue(PAYMENT_DB,
                        "SELECT status FROM payments WHERE order_id = ?", orderId, String.class))
                        .isEqualTo("SUCCESS")
        );
    }

    @Test
    void shouldCancelOrderWhenStockIsInsufficient() throws Exception {
        Long orderId = orderApi.createOrder(3L, 100);

        await().atMost(Duration.ofSeconds(30)).pollInterval(Duration.ofMillis(500))
                .untilAsserted(() -> assertThat(orderApi.getOrderStatus(orderId)).isEqualTo("CANCELLED"));

        assertAll(
                () -> assertThat(queryForValue(INVENTORY_DB,
                        "SELECT available_quantity FROM stock WHERE product_id = ?", 3L, Integer.class))
                        .isEqualTo(5),

                () -> assertThat(queryForValue(INVENTORY_DB,
                        "SELECT COUNT(*) FROM reservations WHERE order_id = ?", orderId, Long.class))
                        .isZero(),

                () -> assertThat(queryForValue(PAYMENT_DB,
                        "SELECT COUNT(*) FROM payments WHERE order_id = ?", orderId, Long.class))
                        .isZero()
        );
    }
}
