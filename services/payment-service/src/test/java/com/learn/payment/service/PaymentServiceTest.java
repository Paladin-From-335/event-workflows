package com.learn.payment.service;

import com.learn.payment.model.Payment;
import com.learn.payment.repo.PaymentRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PaymentServiceTest {

    @Mock
    private PaymentRepo paymentRepo;

    @InjectMocks
    private PaymentService paymentService;

    @Test
    void charge() {
        Long orderId = 1L;
        ReflectionTestUtils.setField(paymentService, "forceFailure", false);

        when(paymentRepo.findByOrderId(orderId)).thenReturn(Optional.empty());
        when(paymentRepo.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));
        Payment payment = paymentService.charge(orderId);

        assertAll(
                () -> assertThat(payment.getOrderId()).isEqualTo(orderId),
                () -> assertThat(payment.getStatus()).isEqualTo(Payment.Status.SUCCESS),
                () -> assertThat(payment.getCreatedAt()).isNotNull()
        );

        verify(paymentRepo).save(payment);
    }

    @ParameterizedTest()
    @EnumSource(Payment.Status.class)
    void charge_paymentExists(Payment.Status status) {
        Long orderId = 1L;
        Payment existingPayment = Payment.builder()
                .id(1L)
                .orderId(orderId)
                .status(status)
                .build();

        when(paymentRepo.findByOrderId(orderId)).thenReturn(Optional.of(existingPayment));
        Payment payment = paymentService.charge(orderId);

        assertThat(payment).isSameAs(existingPayment);
        verify(paymentRepo, never()).save(any(Payment.class));
    }

    @ParameterizedTest
    @CsvSource({"false, SUCCESS", "true, FAILED"})
    void charge_forceFailure(boolean forceFailure, Payment.Status expectedStatus) {
        Long orderId = 1L;
        ReflectionTestUtils.setField(paymentService, "forceFailure", forceFailure);

        when(paymentRepo.findByOrderId(orderId)).thenReturn(Optional.empty());
        when(paymentRepo.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));

        Payment payment = paymentService.charge(orderId);

        assertAll(
                () -> assertThat(payment.getOrderId()).isEqualTo(orderId),
                () -> assertThat(payment.getStatus()).isEqualTo(expectedStatus),
                () -> assertThat(payment.getCreatedAt()).isNotNull()
        );

        verify(paymentRepo).save(payment);
    }
}
