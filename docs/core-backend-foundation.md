# Core Backend Foundation

This milestone is the backend base for the AI voice-agent platform.

## Completed

- Java 21 Spring Boot service.
- Maven build and test lifecycle.
- Layered package structure for controllers, services, domain, events, config, and adapters.
- REST API foundation for banking workflows.
- Bean validation on incoming requests.
- Centralized RFC 7807-style problem responses.
- Request correlation through `X-Correlation-Id`.
- H2 default database for zero-setup local development.
- PostgreSQL-ready Docker Compose profile.
- Flyway schema migrations.
- JPA repositories with Hibernate schema validation.
- Transactional outbox table for future Kafka publishing.
- Actuator health, metrics, readiness/liveness probes, and Prometheus output.
- OpenAPI JSON and Swagger UI.
- Dockerfile and Docker Compose app profile.
- GitHub Actions CI for test and package.
- Focused unit/integration tests.

## Run Commands

```bash
mvn test
mvn spring-boot:run
docker compose -f infra/docker-compose.yml up -d
docker compose -f infra/docker-compose.yml --profile app up --build
```

## Done Criteria

Core Backend Foundation is considered complete when:

- `mvn test` passes.
- The app starts with the default H2 profile.
- The app starts against PostgreSQL through Docker Compose.
- `/health`, `/actuator/health`, `/api-docs`, and `/swagger-ui.html` respond.
- The card-block workflow writes both the workflow case and an outbox event.
- Validation failures return structured problem responses with a correlation id.

## Current Follow-Up

Milestone 2 banking workflows are now complete. Continue with Milestone 3: AI orchestration over the workflow APIs.
