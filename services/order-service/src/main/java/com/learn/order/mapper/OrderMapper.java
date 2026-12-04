package com.learn.order.mapper;

import com.learn.order.model.Order;
import com.learn.order.model.OrderItem;
import com.learn.order.model.OrderItemResponse;
import com.learn.order.model.OrderResponse;
import org.springframework.stereotype.Component;

@Component
public class OrderMapper {

    public OrderResponse toResponse(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getStatus(),
                order.getCreatedAt(),
                order.getItems().stream().map(this::toItemResponse).toList());
    }

    private OrderItemResponse toItemResponse(OrderItem item) {
        return new OrderItemResponse(
                item.getProductId(),
                item.getQuantity());
    }
}
