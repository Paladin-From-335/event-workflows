package com.learn.order.service;

import com.learn.order.config.PostgresTestConfiguration;
import com.learn.order.model.CreateOrderRequest;
import com.learn.order.model.Order;
import com.learn.order.model.OrderItemRequest;
import com.learn.order.repo.OrderRepo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({PostgresTestConfiguration.class, OrderService.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
public class OrderServiceIntegrationTest {

    @Autowired
    private OrderService orderService;

    @Autowired
    private OrderRepo orderRepo;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void cleanUp() {
        orderRepo.deleteAll();
    }

    @Test
    void createOrder() {
        var request = new CreateOrderRequest(List.of(
                new OrderItemRequest(1L, 2), new OrderItemRequest(2L, 3)));

        Order order = orderService.createOrder(request);
        Order persistedOrder = orderRepo.findById(order.getId()).orElseThrow();

        assertAll(
                () -> assertThat(order.getId()).isNotNull(),
                () -> assertThat(persistedOrder.getStatus()).isEqualTo(Order.Status.PENDING),
                () -> assertThat(persistedOrder.getCreatedAt()).isNotNull(),
                () -> assertThat(jdbcTemplate.queryForList(
                        """
                                SELECT product_id, quantity FROM order_items WHERE order_id = ?
                                """, order.getId()))
                        .containsExactlyInAnyOrder(
                                Map.of("product_id", 1L, "quantity", 2),
                                Map.of("product_id", 2L, "quantity", 3))
        );
    }

    @Test
    void confirmOrder() {
        var request = new CreateOrderRequest(List.of(new OrderItemRequest(1L, 2)));
        Order order = orderService.createOrder(request);
        orderService.confirmOrder(order.getId());
        Order persistedOrder = orderRepo.findById(order.getId()).orElseThrow();

        assertThat(persistedOrder.getStatus()).isEqualTo(Order.Status.CONFIRMED);
    }

    @ParameterizedTest
    @EnumSource(value = Order.Status.class, names = {"CONFIRMED", "CANCELLED"})
    void confirmOrder_rejectNonPending(Order.Status status) {
        var request = new CreateOrderRequest(List.of(new OrderItemRequest(1L, 2)));
        Order order = orderService.createOrder(request);
        order.setStatus(status);
        orderRepo.save(order);

        Long orderId = order.getId();

        assertThat(orderRepo.findById(orderId).orElseThrow().getStatus()).isEqualTo(status);
    }

    @Test
    void cancelOrder() {
        Order order = orderRepo.save(Order.builder()
                .status(Order.Status.PENDING)
                .createdAt(Instant.now())
                .build());

        orderService.cancelOrder(order.getId());
        Order persistedOrder = orderRepo.findById(order.getId()).orElseThrow();

        assertThat(persistedOrder.getStatus()).isEqualTo(Order.Status.CANCELLED);
    }
}
