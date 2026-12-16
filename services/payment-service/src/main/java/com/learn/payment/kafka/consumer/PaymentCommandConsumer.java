package com.learn.payment.kafka.consumer;

import com.eventworkflows.contracts.commands.ProcessPayment;
import com.learn.payment.kafka.mapper.PaymentEventMapper;
import com.learn.payment.kafka.producer.PaymentProducer;
import com.learn.payment.model.Payment;
import com.learn.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.avro.specific.SpecificRecord;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentCommandConsumer {

    private final PaymentService paymentService;
    private final PaymentProducer paymentProducer;
    private final PaymentEventMapper eventMapper;

    @KafkaListener(topics = "workflow.commands")
    public void consume(ConsumerRecord<String, SpecificRecord> record) {
        if (record.value() instanceof ProcessPayment command) {
            handleProcessPayment(command);
        }
    }

    private void handleProcessPayment(ProcessPayment command) {
        log.info("ProcessPayment received: orderId={}", command.getOrderId());
        Payment payment = paymentService.charge(command.getOrderId());
        switch (payment.getStatus()) {
            case SUCCESS -> paymentProducer.publishPaymentSucceeded(eventMapper.toPaymentSucceeded(payment));
            case FAILED -> paymentProducer.publishPaymentFailed(eventMapper.toPaymentFailed(payment, "Simulated payment failure"));
            default -> throw new IllegalStateException("Unsupported payment status: " + payment.getStatus());
        }
    }
}
