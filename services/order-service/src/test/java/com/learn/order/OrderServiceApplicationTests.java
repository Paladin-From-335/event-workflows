package com.learn.order;

import com.learn.order.config.KafkaTestConfiguration;
import com.learn.order.config.PostgresTestConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@Import({PostgresTestConfiguration.class, KafkaTestConfiguration.class})
class OrderServiceApplicationTests {

    @Test
    void contextLoads() {
    }

}
