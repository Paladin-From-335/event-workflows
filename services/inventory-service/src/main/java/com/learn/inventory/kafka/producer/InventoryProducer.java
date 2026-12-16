package com.learn.inventory.kafka.producer;

import com.eventworkflows.contracts.events.inventory.InventoryReservationFailed;
import com.eventworkflows.contracts.events.inventory.InventoryReserved;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.avro.specific.SpecificRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryProducer {

    private final KafkaTemplate<String, SpecificRecord> kafkaTemplate;

    public void publishInventoryReserved(InventoryReserved event) {
        publish("inventory.events", event.getOrderId(), event);
    }

    public void publishInventoryReservationFailed(InventoryReservationFailed event) {
        publish("inventory.events", event.getOrderId(), event);
    }

    private void publish(String topic, Long orderId, SpecificRecord record) {
        kafkaTemplate.send(topic, orderId.toString(), record)
                .whenComplete((res, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish to {}", topic, ex);
                        return;
                    }
                    var metadata = res.getRecordMetadata();
                    log.info("Published {} for orderId={} to topic={}, partition={}, offset={}",
                            record.getSchema().getName(), orderId, topic,
                            metadata.partition(), metadata.offset());
                });
    }
}
