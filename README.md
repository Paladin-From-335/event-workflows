# Event Workflows

A Gradle multi-project repository for learning event-driven services and distributed workflows.

## Services

- `services/order-service`: Spring Boot application (port 8080)
- `services/inventory-service`: Spring Boot application (port 8081)
- `services/payment-service`: Spring Boot application (port 8082)

Each service has its own source tree and build file. The root `settings.gradle` includes all three projects, so the Gradle wrapper can build them together or run them independently.

See [roadmap.md](roadmap.md) for the implementation plan, learning goals, and documentation links.

## Requirements

- Java 25

## Commands

```bash
./gradlew build
./gradlew :services:order-service:bootRun
./gradlew :services:inventory-service:bootRun
./gradlew :services:payment-service:bootRun
```

Run the three `bootRun` commands in separate terminals. These are starter applications; Kafka, databases, and the order workflow are future steps.
