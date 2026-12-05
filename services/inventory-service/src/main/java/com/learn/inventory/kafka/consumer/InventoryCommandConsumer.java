package com.learn.inventory.kafka.consumer;

import com.eventworkflows.contracts.commands.ReserveInventory;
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

    @KafkaListener(topics = "workflow.commands")
    public void consume(ConsumerRecord<String, SpecificRecord> record) {
        log.info("Received command: key={}, partition={}, offset={}",
                record.key(), record.partition(), record.offset());

        if (record.value() instanceof ReserveInventory command) {
            log.info("RserveInventory received: orderId={}, items={}",
                    command.getOrderId(), command.getData().getItems());
        }
    }
}
