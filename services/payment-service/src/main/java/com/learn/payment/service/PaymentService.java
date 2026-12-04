package com.learn.payment.service;

import com.learn.payment.model.Payment;
import com.learn.payment.repo.PaymentRepo;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepo repo;

    @Value("${payment.simulation.force-failure}")
    private boolean forceFailure;

    @Transactional
    public Payment charge(Long orderId) {
        return repo.findByOrderId(orderId).orElseGet(() -> createPayment(orderId));
    }

    private Payment createPayment(Long orderId) {
        Payment payment = Payment.builder()
                .orderId(orderId)
                .status(forceFailure ? Payment.Status.FAILED : Payment.Status.SUCCESS)
                .build();

        return repo.save(payment);
    }
}
