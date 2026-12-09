package com.learn.inventory.kafka.producer;

import com.eventworkflows.contracts.events.inventory.InventoryReserved;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.avro.specific.SpecificRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class InventoryProducer {

    private final KafkaTemplate<String, SpecificRecord> kafkaTemplate;

    public void publishInventoryReserved(InventoryReserved event) {
        kafkaTemplate.send("inventory.events", String.valueOf(event.getOrderId()), event)
                .whenComplete((res, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish InventoryReserved", ex);
                        return;
                    }
                    var metadata = res.getRecordMetadata();
                    log.info("Published {} for orderId={} to topic={}, partition={}, offset={}",
                            event.getSchema().getName(), event.getOrderId(),
                            metadata.topic(), metadata.partition(), metadata.offset());
                });
    }
}
