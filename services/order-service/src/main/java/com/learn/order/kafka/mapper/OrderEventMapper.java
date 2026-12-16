package com.learn.order.kafka.mapper;

import com.eventworkflows.contracts.commands.ProcessPayment;
import com.eventworkflows.contracts.commands.ReservationItemData;
import com.eventworkflows.contracts.commands.ReserveInventory;
import com.eventworkflows.contracts.commands.ReserveInventoryData;
import com.eventworkflows.contracts.events.order.*;
import com.learn.order.model.Order;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class OrderEventMapper {

    public OrderCreated toOrderCreated(Order order) {
        var items = order.getItems().stream()
                .map(i -> OrderItemData.newBuilder()
                        .setProductId(i.getProductId())
                        .setQuantity(i.getQuantity())
                        .build())
                .toList();

        return OrderCreated.newBuilder()
                .setEventId(UUID.randomUUID())
                .setOrderId(order.getId())
                .setOccurredAt(Instant.now())
                .setData(OrderCreatedData.newBuilder().setItems(items).build())
                .build();
    }

    public ReserveInventory toReserveInventory(Order order) {
        var items = order.getItems().stream()
                .map(i -> ReservationItemData.newBuilder()
                        .setProductId(i.getProductId())
                        .setQuantity(i.getQuantity())
                        .build()
                ).toList();

        return ReserveInventory.newBuilder()
                .setEventId(UUID.randomUUID())
                .setOrderId(order.getId())
                .setOccurredAt(Instant.now())
                .setData(ReserveInventoryData.newBuilder().setItems(items).build())
                .build();
    }

    public ProcessPayment toProcessPayment(Long orderId) {
        return ProcessPayment.newBuilder()
                .setEventId(UUID.randomUUID())
                .setOrderId(orderId)
                .setOccurredAt(Instant.now())
                .build();
    }

    public OrderConfirmed toOrderConfirmed(Long orderId) {
        return OrderConfirmed.newBuilder()
                .setEventId(UUID.randomUUID())
                .setOrderId(orderId)
                .setOccurredAt(Instant.now())
                .build();
    }

    public OrderCancelled toOrderCancelled(Long orderId, String reason) {
        return OrderCancelled.newBuilder()
                .setEventId(UUID.randomUUID())
                .setOrderId(orderId)
                .setOccurredAt(Instant.now())
                .setData(OrderCancelledData.newBuilder().setReason(reason).build())
                .build();
    }
}
