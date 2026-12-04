package com.learn.order.configuration;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic ordersEvents() {
        return TopicBuilder.name("orders.events")
                .partitions(3)
                .replicas(1).build();
    }

    @Bean
    public NewTopic workflowCommands() {
        return TopicBuilder.name("workflow.commands")
                .partitions(3)
                .replicas(1).build();
    }
}
