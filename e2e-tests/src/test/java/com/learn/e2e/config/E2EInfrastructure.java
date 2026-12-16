package com.learn.e2e.config;

import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;

@Testcontainers
public abstract class E2EInfrastructure {

    protected static final Network NETWORK = Network.newNetwork();
    private static final String AVRO_JVM_OPTIONS =
            "-Dorg.apache.avro.SERIALIZABLE_PACKAGES=" +
                    "com.eventworkflows.contracts.commands," +
                    "com.eventworkflows.contracts.events.order," +
                    "com.eventworkflows.contracts.events.inventory," +
                    "com.eventworkflows.contracts.events.payment";

    @SuppressWarnings("resource")
    @Container
    private static final KafkaContainer KAFKA = new KafkaContainer(
            DockerImageName.parse("apache/kafka:4.4.0")) {
        @Override
        public synchronized void start() {
            if (isRunning()) {
                return;
            }
            super.start();
            KafkaTopicsInitializer.initialize(getBootstrapServers());
        }
    }
            .withNetwork(NETWORK)
            .withListener("kafka:19092")
            .withEnv("KAFKA_AUTO_CREATE_TOPICS_ENABLE", "false");

    @SuppressWarnings("resource")
    @Container
    private static final GenericContainer<?> SCHEMA_REGISTRY = new GenericContainer<>(
            DockerImageName.parse("confluentinc/cp-schema-registry:8.4.1"))
            .withNetwork(NETWORK)
            .withNetworkAliases("schema-registry")
            .dependsOn(KAFKA)
            .withExposedPorts(8091)
            .withEnv("SCHEMA_REGISTRY_HOST_NAME", "schema-registry")
            .withEnv("SCHEMA_REGISTRY_LISTENERS", "http://0.0.0.0:8091")
            .withEnv("SCHEMA_REGISTRY_KAFKASTORE_BOOTSTRAP_SERVERS",
                    "PLAINTEXT://kafka:19092")
            .withEnv("SCHEMA_REGISTRY_KAFKASTORE_TOPIC_REPLICATION_FACTOR", "1")
            .waitingFor(Wait.forHttp("/subjects").forPort(8091));

    @Container
    protected static final PostgreSQLContainer ORDER_DB =
            createPostgres("order-db", "order_db", "order_user");

    @Container
    protected static final PostgreSQLContainer INVENTORY_DB =
            createPostgres("inventory-db", "inventory_db", "inventory_user");

    @Container
    protected static final PostgreSQLContainer PAYMENT_DB =
            createPostgres("payment-db", "payment_db", "payment_user");

    @Container
    protected static final GenericContainer<?> ORDER_SERVICE =
            createService("order-service", ORDER_DB, "order-db", 8082);

    @Container
    protected static final GenericContainer<?> INVENTORY_SERVICE =
            createService("inventory-service", INVENTORY_DB, "inventory-db", 8081);

    @Container
    protected static final GenericContainer<?> PAYMENT_SERVICE =
            createService("payment-service", PAYMENT_DB, "payment-db", 8083)
                    .withEnv("PAYMENT_FORCE_FAILURE", "false");

    private static PostgreSQLContainer createPostgres(String alias, String database, String username) {
        return new PostgreSQLContainer("postgres:17.7")
                .withNetwork(NETWORK)
                .withNetworkAliases(alias)
                .withDatabaseName(database)
                .withUsername(username)
                .withPassword("test");
    }

    private static GenericContainer<?> createService(String serviceName, PostgreSQLContainer database,
                                                     String databaseHost, int port) {
        return new GenericContainer<>(DockerImageName.parse("event-workflows/" + serviceName + ":local"))
                .withNetwork(NETWORK)
                .withNetworkAliases(serviceName)
                .dependsOn(database, KAFKA, SCHEMA_REGISTRY)
                .withExposedPorts(port)
                .withEnv("DB_HOST", databaseHost)
                .withEnv("DB_PORT", "5432")
                .withEnv("DB_NAME", database.getDatabaseName())
                .withEnv("DB_USERNAME", database.getUsername())
                .withEnv("DB_PASSWORD", database.getPassword())
                .withEnv("KAFKA_BOOTSTRAP_SERVERS", "kafka:19092")
                .withEnv("SCHEMA_REGISTRY_URL", "http://schema-registry:8091")
                .withEnv("SPRING_KAFKA_CONSUMER_AUTO_OFFSET_RESET", "earliest")
                .withEnv("SPRING_KAFKA_PRODUCER_PROPERTIES_AUTO_REGISTER_SCHEMAS", "true")
                .withEnv("JAVA_TOOL_OPTIONS", AVRO_JVM_OPTIONS)
                .waitingFor(Wait.forLogMessage(".*Started .*Application in .*\\n", 1))
                .withStartupTimeout(Duration.ofMinutes(2));
    }
}
