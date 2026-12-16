package com.learn.e2e.config;

import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.errors.TopicExistsException;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

public final class KafkaTopicsInitializer {

    private KafkaTopicsInitializer() {
    }

    public static void initialize(String bootstrapServers) {
        try (Admin admin = Admin.create(Map.of(
                AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG,
                bootstrapServers
        ))) {
            List<NewTopic> topics = List.of(
                    new NewTopic("orders.events", 3, (short) 1),
                    new NewTopic("workflow.commands", 3, (short) 1),
                    new NewTopic("inventory.events", 3, (short) 1),
                    new NewTopic("payments.events", 3, (short) 1));
            var results = admin.createTopics(topics).values();

            for (var result : results.entrySet()) {
                try {
                    result.getValue().get(30, TimeUnit.SECONDS);
                } catch (ExecutionException e) {
                    if (!(e.getCause() instanceof TopicExistsException)) {
                        throw e;
                    }
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Failed to initialize Kafka topics", e);
        }
    }
}
