package com.learn.order.model;

import java.time.Instant;
import java.util.List;

public record OrderResponse(Long id, Order.OrderStatus status,
                            Instant createdAt, List<OrderItemResponse> items) {
}
