package com.learn.payment.config;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

@TestConfiguration(proxyBeanMethods = false)
public class PostgresTestConfiguration {

    // Container lifecycle is managed by Spring Boot
    @Bean
    @ServiceConnection
    @SuppressWarnings("resource")
    public PostgreSQLContainer postgreSQLContainer() {
        return new PostgreSQLContainer("postgres:17.7")
                .withDatabaseName("payment_db")
                .withUsername("payment_user")
                .withPassword("test");
    }
}
