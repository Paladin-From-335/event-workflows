package com.learn.inventory.kafka.consumer;

import com.eventworkflows.contracts.commands.ReserveInventory;
import com.learn.inventory.mapper.InventoryCommandMapper;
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

    private final InventoryService service;
    private final InventoryCommandMapper mapper;

    @KafkaListener(topics = "workflow.commands")
    public void consume(ConsumerRecord<String, SpecificRecord> record) {
        log.info("Received command: key={}, partition={}, offset={}",
                record.key(), record.partition(), record.offset());

        if (record.value() instanceof ReserveInventory command) {
            handleReserveInventory(command);
        }
    }

    private void handleReserveInventory(ReserveInventory command) {
        log.info("Reserving inventory for orderId={}", command.getOrderId());
        service.reserve(mapper.toReserveRequest(command));
        log.info("Inventory reserved for orderId={}", command.getOrderId());
    }
}
