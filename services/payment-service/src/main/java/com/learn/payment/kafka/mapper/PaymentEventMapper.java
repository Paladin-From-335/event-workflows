package com.learn.payment.kafka.mapper;

import com.eventworkflows.contracts.events.payment.PaymentSucceeded;
import com.eventworkflows.contracts.events.payment.PaymentSucceededData;
import com.learn.payment.model.Payment;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class PaymentEventMapper {

    public PaymentSucceeded toPaymentSucceeded(Payment payment) {
        return PaymentSucceeded.newBuilder()
                .setEventId(UUID.randomUUID())
                .setOrderId(payment.getOrderId())
                .setOccurredAt(Instant.now())
                .setData(PaymentSucceededData.newBuilder().setPaymentId(payment.getId()).build())
                .build();
    }
}
