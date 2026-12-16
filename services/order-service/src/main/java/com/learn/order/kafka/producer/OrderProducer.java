package com.learn.order.kafka.producer;

import com.eventworkflows.contracts.commands.ProcessPayment;
import com.eventworkflows.contracts.commands.ReserveInventory;
import com.eventworkflows.contracts.events.order.OrderCancelled;
import com.eventworkflows.contracts.events.order.OrderConfirmed;
import com.eventworkflows.contracts.events.order.OrderCreated;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.avro.specific.SpecificRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderProducer {

    private final KafkaTemplate<String, SpecificRecord> kafkaTemplate;

    public void publishOrderCreated(OrderCreated event) {
        publish("orders.events", event.getOrderId(), event);
    }

    public void publishOrderConfirmed(OrderConfirmed event) {
        publish("orders.events", event.getOrderId(), event);
    }

    public void publishOrderCancelled(OrderCancelled event) {
        publish("orders.events", event.getOrderId(), event);
    }

    public void publishReserveInventory(ReserveInventory command) {
        publish("workflow.commands", command.getOrderId(), command);
    }

    public void publishProcessPayment(ProcessPayment command) {
        publish("workflow.commands", command.getOrderId(), command);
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
