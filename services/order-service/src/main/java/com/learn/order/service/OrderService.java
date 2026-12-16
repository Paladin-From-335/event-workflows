package com.learn.order.service;

import com.learn.order.model.CreateOrderRequest;
import com.learn.order.model.Order;
import com.learn.order.model.OrderItem;
import com.learn.order.repo.OrderRepo;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepo orderRepo;

    @Transactional
    public Order createOrder(CreateOrderRequest request) {
        Order order = Order.builder()
                .createdAt(Instant.now())
                .status(Order.Status.PENDING)
                .build();

        for (var itemRequest : request.items()) {
            OrderItem item = OrderItem.builder()
                    .productId(itemRequest.productId())
                    .quantity(itemRequest.quantity())
                    .build();
            order.addItem(item);
        }
        return orderRepo.save(order);
    }

    @Transactional
    public void confirmOrder(Long orderId) {
        Order order = getOrderById(orderId);
        if (order.getStatus() != Order.Status.PENDING) {
            throw new IllegalStateException("Cannot confirm order with status: " + order.getStatus());
        }
        order.setStatus(Order.Status.CONFIRMED);
    }

    @Transactional
    public void cancelOrder(Long orderId) {
        Order order = getOrderById(orderId);
        if (order.getStatus() != Order.Status.PENDING) {
            throw new IllegalStateException("Cannot cancel order with status: " + order.getStatus());
        }
        order.setStatus(Order.Status.CANCELLED);
    }


    public Order getOrderById(Long id) {
        return orderRepo.findById(id).orElseThrow(() -> new EntityNotFoundException("Order not found: " + id));
    }

}
