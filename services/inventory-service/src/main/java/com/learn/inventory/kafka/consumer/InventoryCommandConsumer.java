package com.learn.inventory.kafka.consumer;

import com.eventworkflows.contracts.commands.ReserveInventory;
import com.learn.inventory.exception.InsufficientStockException;
import com.learn.inventory.kafka.mapper.InventoryCommandMapper;
import com.learn.inventory.kafka.mapper.InventoryEventMapper;
import com.learn.inventory.kafka.producer.InventoryProducer;
import com.learn.inventory.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.avro.specific.SpecificRecord;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class InventoryCommandConsumer {

    private final InventoryService inventoryService;
    private final InventoryCommandMapper commandMapper;
    private final InventoryProducer inventoryProducer;
    private final InventoryEventMapper eventMapper;

    @KafkaListener(topics = "workflow.commands")
    public void consume(ConsumerRecord<String, SpecificRecord> record) {
        log.info("Received command: key={}, partition={}, offset={}",
                record.key(), record.partition(), record.offset());

        if (record.value() instanceof ReserveInventory command) {
            handleReserveInventory(command);
        }
    }

    private void handleReserveInventory(ReserveInventory command) {
        Long orderId = command.getOrderId();
        log.info("Reserving inventory for orderId={}", orderId);
        try {
            inventoryService.reserve(commandMapper.toReserveRequest(command));
        } catch (InsufficientStockException e) {
            log.info("Reservation rejected for orderId={}: {}", orderId, e.getMessage());
            inventoryProducer.publishInventoryReservationFailed(
                    eventMapper.toInventoryReservationFailed(orderId, e.getMessage()));
            return;
        }
        inventoryProducer.publishInventoryReserved(eventMapper.toInventoryReserved(orderId));
    }
}
