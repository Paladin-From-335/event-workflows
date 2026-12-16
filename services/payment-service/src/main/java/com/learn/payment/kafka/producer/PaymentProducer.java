package com.learn.payment.kafka.producer;

import com.eventworkflows.contracts.events.payment.PaymentFailed;
import com.eventworkflows.contracts.events.payment.PaymentSucceeded;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.avro.specific.SpecificRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentProducer {

    private final KafkaTemplate<String, SpecificRecord> kafkaTemplate;

    public void publishPaymentSucceeded(PaymentSucceeded event) {
        publish("payments.events", event.getOrderId(), event);
    }

    public void publishPaymentFailed(PaymentFailed event) {
        publish("payments.events", event.getOrderId(), event);
    }

    private void publish(String topic, Long orderId, SpecificRecord record) {
        kafkaTemplate.send(topic, orderId.toString(), record)
                .whenComplete((res, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish {} for orderId={} to topic={}",
                                record.getSchema().getName(), orderId, topic, ex);
                        return;
                    }
                    var metadata = res.getRecordMetadata();
                    log.info("Published {} for orderId={} to topic={}, partition={}, offset={}",
                            record.getSchema().getName(), orderId, topic,
                            metadata.partition(), metadata.offset());
                });
    }
}
