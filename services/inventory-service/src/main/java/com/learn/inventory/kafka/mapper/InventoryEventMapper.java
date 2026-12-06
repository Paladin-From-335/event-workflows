package com.learn.inventory.kafka.mapper;

import com.eventworkflows.contracts.events.inventory.InventoryReserved;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class InventoryEventMapper {

    public InventoryReserved toInventoryReserved(Long orderId) {
        return InventoryReserved.newBuilder()
                .setEventId(UUID.randomUUID())
                .setOrderId(orderId)
                .setOccurredAt(Instant.now())
                .build();
    }
}
