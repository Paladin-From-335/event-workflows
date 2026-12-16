package com.learn.payment.kafka.mapper;

import com.eventworkflows.contracts.events.payment.PaymentFailed;
import com.eventworkflows.contracts.events.payment.PaymentFailedData;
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

    public PaymentFailed toPaymentFailed(Payment payment, String reason) {
        return PaymentFailed.newBuilder()
                .setEventId(UUID.randomUUID())
                .setOrderId(payment.getOrderId())
                .setOccurredAt(Instant.now())
                .setData(PaymentFailedData.newBuilder().setPaymentId(payment.getId()).setReason(reason).build())
                .build();
    }
}
