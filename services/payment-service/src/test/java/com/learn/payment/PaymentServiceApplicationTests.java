package com.learn.payment;

import com.learn.payment.config.KafkaTestConfiguration;
import com.learn.payment.config.PostgresTestConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@Import({PostgresTestConfiguration.class, KafkaTestConfiguration.class})
class PaymentServiceApplicationTests {

    @Test
    void contextLoads() {
    }

}
