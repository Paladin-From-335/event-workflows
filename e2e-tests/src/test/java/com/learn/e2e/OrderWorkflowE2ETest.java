package com.learn.e2e;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.*;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertAll;

@Testcontainers
class OrderWorkflowE2ETest {

    private static final HttpClient HTTP_CLIENT = HttpClient.newHttpClient();
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static final Network NETWORK = Network.newNetwork();
    private static final String AVRO_JVM_OPTIONS =
            "-Dorg.apache.avro.SERIALIZABLE_PACKAGES=" +
                    "com.eventworkflows.contracts.commands," +
                    "com.eventworkflows.contracts.events.order," +
                    "com.eventworkflows.contracts.events.inventory," +
                    "com.eventworkflows.contracts.events.payment";

    @Container
    private static final KafkaContainer KAFKA = new KafkaContainer(DockerImageName.parse("apache/kafka:4.4.0"))
            .withNetwork(NETWORK)
            .withListener("kafka:19092");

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
    private static final PostgreSQLContainer ORDER_DB =
            createPostgres("order-db", "order_db", "order_user");

    @Container
    private static final PostgreSQLContainer INVENTORY_DB =
            createPostgres("inventory-db", "inventory_db", "inventory_user");

    @Container
    private static final PostgreSQLContainer PAYMENT_DB =
            createPostgres("payment-db", "payment_db", "payment_user");

    @Container
    private static final GenericContainer<?> ORDER_SERVICE =
            createService("order-service", ORDER_DB, "order-db", 8082);

    @Container
    private static final GenericContainer<?> INVENTORY_SERVICE =
            createService("inventory-service", INVENTORY_DB, "inventory-db", 8081);

    @Container
    private static final GenericContainer<?> PAYMENT_SERVICE =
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
                .withEnv("SPRING_KAFKA_PRODUCER_PROPERTIES_AUTO_REGISTER_SCHEMAS", "true")
                .withEnv("JAVA_TOOL_OPTIONS", AVRO_JVM_OPTIONS)
                .waitingFor(Wait.forLogMessage(".*Started .*Application in .*\\n", 1))
                .withStartupTimeout(Duration.ofMinutes(2));
    }

    private Long createOrder(Long productId, int quantity) throws Exception {
        String body = """
                {
                    "items": [
                        {
                            "productId": %d,
                            "quantity": %d
                        }
                    ]
                }
                """.formatted(productId, quantity);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(ordersUrl()))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(10))
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(201);
        return OBJECT_MAPPER.readTree(response.body()).get("id").asLong();
    }

    private String getOrderStatus(Long orderId) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(ordersUrl() + "/" + orderId))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();

        HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        return OBJECT_MAPPER.readTree(response.body()).get("status").asText();
    }

    private String ordersUrl() {
        return "http://%s:%d/orders".formatted(ORDER_SERVICE.getHost(), ORDER_SERVICE.getMappedPort(8082));
    }

    private <T> T queryForValue(PostgreSQLContainer db, String sql,
                                Long parameter, Class<T> type) throws SQLException {
        try (Connection connection = DriverManager.getConnection(db.getJdbcUrl(), db.getUsername(), db.getPassword());
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, parameter);

            try (ResultSet result = statement.executeQuery()) {
                assertThat(result.next()).isTrue();
                T value = result.getObject(1, type);
                assertThat(result.next()).isFalse();
                return value;
            }
        }
    }

    @AfterAll
    static void cleanup() {
        NETWORK.close();
    }

    @Test
    void infrastructureSmokeTest() {
        assertAll(
                () -> assertThat(KAFKA.isRunning()).isTrue(),
                () -> assertThat(SCHEMA_REGISTRY.isRunning()).isTrue(),
                () -> assertThat(ORDER_DB.isRunning()).isTrue(),
                () -> assertThat(INVENTORY_DB.isRunning()).isTrue(),
                () -> assertThat(PAYMENT_DB.isRunning()).isTrue(),
                () -> assertThat(ORDER_SERVICE.isRunning()).isTrue(),
                () -> assertThat(INVENTORY_SERVICE.isRunning()).isTrue(),
                () -> assertThat(PAYMENT_SERVICE.isRunning()).isTrue()
        );
    }

    @Test
    void shouldCompleteOrderWorkflow() throws Exception {
        Long orderId = createOrder(1L, 2);
        await().atMost(Duration.ofSeconds(30)).pollInterval(Duration.ofMillis(500))
                .untilAsserted(() -> assertThat(getOrderStatus(orderId)).isEqualTo("CONFIRMED"));

        assertAll(
                () -> assertThat(queryForValue(INVENTORY_DB,
                        "SELECT status FROM reservations WHERE order_id = ?", orderId, String.class))
                        .isEqualTo("RESERVED"),

                () -> assertThat(queryForValue(INVENTORY_DB,
                        "SELECT available_quantity FROM stock WHERE product_id = ?", 1L, Integer.class))
                        .isEqualTo(8),

                () -> assertThat(queryForValue(PAYMENT_DB,
                        "SELECT status FROM payments WHERE order_id = ?", orderId, String.class))
                        .isEqualTo("SUCCESS")
        );
    }

    @Test
    void shouldCancelOrderWhenStockIsInsufficient() throws Exception {
        Long orderId = createOrder(3L, 100);

        await().atMost(Duration.ofSeconds(30)).pollInterval(Duration.ofMillis(500))
                .untilAsserted(() -> assertThat(getOrderStatus(orderId)).isEqualTo("CANCELLED"));

        assertAll(
                () -> assertThat(queryForValue(INVENTORY_DB,
                        "SELECT available_quantity FROM stock WHERE product_id = ?", 3L, Integer.class))
                        .isEqualTo(5),

                () -> assertThat(queryForValue(INVENTORY_DB,
                        "SELECT COUNT(*) FROM reservations WHERE order_id = ?", orderId, Long.class))
                        .isZero(),

                () -> assertThat(queryForValue(PAYMENT_DB,
                        "SELECT COUNT(*) FROM payments WHERE order_id = ?", orderId, Long.class))
                        .isZero()
        );
    }
}
