package com.learn.payment.kafka.producer;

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
        kafkaTemplate.send("payments.events", String.valueOf(event.getOrderId()), event)
                .whenComplete((res, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish PaymentSucceeded", ex);
                        return;
                    }

                    var metadata = res.getRecordMetadata();
                    log.info("Published {} for orderId={} to topic={}, partition={}, offset={}",
                            event.getSchema().getName(), event.getOrderId(),
                            metadata.topic(), metadata.partition(), metadata.offset());
                });
    }
}
