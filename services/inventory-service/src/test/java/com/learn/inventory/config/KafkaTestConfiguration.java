package com.learn.inventory.config;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Test infrastructure for Kafka and Schema Registry.
 * Provides isolated Docker containers and dynamic connection properties.
 *
 * @see <a href="https://java.testcontainers.org/modules/kafka/">Kafka Testcontainers</a>
 * @see <a href="https://docs.spring.io/spring-boot/reference/testing/testcontainers.html">Spring Boot Testcontainers Support</a>
 * @see <a href="https://docs.confluent.io/platform/current/installation/docker/config-reference.html">Confluent Docker Configuration</a>
 * @see <a href="https://docs.spring.io/spring-framework/reference/testing/testcontext-framework/ctx-management/dynamic-property-sources.html">Dynamic Property Sources</a>
 */
@TestConfiguration(proxyBeanMethods = false)
public class KafkaTestConfiguration {

    @Bean(destroyMethod = "close")
    public Network kafkaNetwork() {
        return Network.newNetwork();
    }

    @Bean
    @ServiceConnection
    public KafkaContainer kafkaContainer(Network kafkaNetwork) {
        return new KafkaContainer(DockerImageName.parse("apache/kafka:4.4.0"))
                .withNetwork(kafkaNetwork)
                .withListener("kafka:19092");
    }

    @Bean
    public GenericContainer<?> schemaRegistryContainer(Network kafkaNetwork, KafkaContainer kafkaContainer) {
        return new GenericContainer<>(DockerImageName.parse("confluentinc/cp-schema-registry:8.4.1"))
                .withNetwork(kafkaNetwork)
                .dependsOn(kafkaContainer)
                .withExposedPorts(8091)
                .withEnv("SCHEMA_REGISTRY_HOST_NAME", "schema-registry")
                .withEnv("SCHEMA_REGISTRY_LISTENERS", "http://0.0.0.0:8091")
                .withEnv("SCHEMA_REGISTRY_KAFKASTORE_BOOTSTRAP_SERVERS",
                        "PLAINTEXT://kafka:19092")
                .withEnv("SCHEMA_REGISTRY_KAFKASTORE_TOPIC_REPLICATION_FACTOR", "1");
    }

    @Bean
    public DynamicPropertyRegistrar schemaRegistryProperties(GenericContainer<?> schemaRegistryContainer) {
        return registry -> registry.add("spring.kafka.properties.schema.registry.url",
                () -> "http://%s:%s".formatted(
                        schemaRegistryContainer.getHost(),
                        schemaRegistryContainer.getMappedPort(8091)));
    }
}
