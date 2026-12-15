package com.learn.payment.service;


import com.learn.payment.config.PostgresTestConfiguration;
import com.learn.payment.model.Payment;
import com.learn.payment.repo.PaymentRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({PostgresTestConfiguration.class, PaymentService.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
public class PaymentServiceIntegrationTest {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private PaymentRepo paymentRepo;

    @BeforeEach
    void cleanUp() {
        paymentRepo.deleteAll();
    }

    @Test
    void charge() {
        Long orderId = 1L;

        Payment payment = paymentService.charge(orderId);
        Payment persistedPayment = paymentRepo.findByOrderId(orderId).orElseThrow();

        assertAll(
                () -> assertThat(payment.getId()).isNotNull(),
                () -> assertThat(persistedPayment.getId()).isEqualTo(payment.getId()),
                () -> assertThat(persistedPayment.getStatus()).isEqualTo(Payment.Status.SUCCESS),
                () -> assertThat(persistedPayment.getCreatedAt()).isNotNull()
        );
    }

    @Test
    void charge_duplicatePayment() {
        Long orderId = 1L;

        Payment payment1 = paymentService.charge(orderId);
        Payment payment2 = paymentService.charge(orderId);

        assertAll(
                () -> assertThat(payment2.getId()).isEqualTo(payment1.getId()),
                () -> assertThat(payment2.getStatus()).isEqualTo(payment1.getStatus()),
                () -> assertThat(paymentRepo.count()).isEqualTo(1)
        );
    }
}
