package com.learn.inventory;

import com.learn.inventory.config.KafkaTestConfiguration;
import com.learn.inventory.config.PostgresTestConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@Import({PostgresTestConfiguration.class, KafkaTestConfiguration.class})
class InventoryServiceApplicationTests {

    @Test
    void contextLoads() {
    }

}
