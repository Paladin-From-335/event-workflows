package com.learn.inventory.configuration;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic inventoryEvents() {
        return TopicBuilder.name("inventory.events")
                .partitions(3)
                .replicas(1).build();
    }
}
