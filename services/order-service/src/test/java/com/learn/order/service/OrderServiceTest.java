package com.learn.order.service;

import com.learn.order.model.CreateOrderRequest;
import com.learn.order.model.Order;
import com.learn.order.model.OrderItem;
import com.learn.order.model.OrderItemRequest;
import com.learn.order.repo.OrderRepo;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class OrderServiceTest {

    @Mock
    private OrderRepo orderRepo;

    @InjectMocks
    private OrderService orderService;

    @Test
    void confirmOrder_Pending() {
        Long orderId = 1L;
        Order order = Order.builder().id(orderId).status(Order.Status.PENDING).build();

        when(orderRepo.findById(orderId)).thenReturn(Optional.of(order));
        orderService.confirmOrder(orderId);

        assertThat(order.getStatus()).isEqualTo(Order.Status.CONFIRMED);
    }

    @ParameterizedTest
    @EnumSource(value = Order.Status.class, names = {"CONFIRMED", "CANCELLED"})
    void confirmOrder_rejectNonPending(Order.Status status) {
        Long orderId = 1L;
        Order order = Order.builder().id(orderId).status(status).build();

        when(orderRepo.findById(orderId)).thenReturn(Optional.of(order));
        assertAll(
                () -> assertThatThrownBy(() -> orderService.confirmOrder(orderId))
                        .isInstanceOf(IllegalStateException.class)
                        .hasMessage("Cannot confirm order with status: " + status),
                () -> assertThat(order.getStatus()).isEqualTo(status)
        );
    }

    @Test
    void confirmOrder_doesNotExist() {
        Long orderId = 1L;
        when(orderRepo.findById(orderId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.confirmOrder(orderId))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Order not found: " + orderId);

    }

    @Test
    void createOrder() {
        var request = new CreateOrderRequest(List.of(
                new OrderItemRequest(1L, 2),
                new OrderItemRequest(2L, 3)));

        when(orderRepo.save(any(Order.class))).thenAnswer(i -> i.getArgument(0));
        Order order = orderService.createOrder(request);

        assertAll(
                () -> assertThat(order.getStatus()).isEqualTo(Order.Status.PENDING),
                () -> assertThat(order.getCreatedAt()).isNotNull(),
                () -> assertThat(order.getItems())
                        .extracting(OrderItem::getProductId, OrderItem::getQuantity)
                        .containsExactlyInAnyOrder(tuple(1L, 2), tuple(2L, 3)),
                () -> assertThat(order.getItems()).allSatisfy(i -> assertThat(i.getOrder()).isSameAs(order))
        );
        verify(orderRepo).save(order);
    }

    @Test
    void cancelOrder() {
        Order order = Order.builder().id(1L).status(Order.Status.PENDING).build();

        when(orderRepo.findById(1L)).thenReturn(Optional.of(order));

        orderService.cancelOrder(1L);
        assertThat(order.getStatus()).isEqualTo(Order.Status.CANCELLED);
    }

    @ParameterizedTest
    @EnumSource(value = Order.Status.class, names = {"CONFIRMED", "CANCELLED"})
    void cancelOrder_nonPending(Order.Status status) {
        Order order = Order.builder().id(1L).status(status).build();

        when(orderRepo.findById(1L)).thenReturn(Optional.of(order));
        assertAll(
                () -> assertThatThrownBy(() -> orderService.cancelOrder(1L))
                        .isInstanceOf(IllegalStateException.class),
                () -> assertThat(order.getStatus()).isEqualTo(status)
        );
    }

    @Test
    void cancelOrder_doesNotExist() {
        when(orderRepo.findById(anyLong())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.cancelOrder(1L))
                .isInstanceOf(EntityNotFoundException.class);
    }

}
