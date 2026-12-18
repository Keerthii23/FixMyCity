# MySQL Integration Tests

The default backend test profile uses H2 for fast, isolated controller and service tests. The MySQL schema integration test uses Testcontainers to start a real MySQL 8.4 instance and apply every Flyway migration before Hibernate validates the entity mappings.

Run it with Docker available:

    cd backend
    ./mvnw -Dtest=MySqlSchemaIntegrationTest test

The test verifies the latest migration version and checks that the department and issue-assignment columns exist in the actual MySQL schema. It is configured to skip when Docker is unavailable, so the normal H2 test suite remains usable on developer machines without Docker.
