# FixMyCity Backend

## Requirements

- JDK 21
- Maven 3.9+
- MySQL 8.4 (or Docker Compose)

## Configure the database

From the repository root, copy the example environment file:

```powershell
Copy-Item .env.example .env
```

Edit .env and replace both placeholder passwords. Start MySQL:

```powershell
docker compose up -d mysql
```

For a locally installed MySQL instance, create a database named fixmycity and configure DB_URL, DB_USERNAME, and DB_PASSWORD in your process environment.

## Database migrations

Flyway applies versioned SQL files from `src/main/resources/db/migration` in order. Applied migrations are recorded in Flyway's schema history table and are validated on application startup. Add a new migration with the next version number; never edit a migration that has already been applied to a shared database.

Hibernate is configured with `ddl-auto: validate`. It checks that entity mappings match the migrated schema and does not create or modify application tables. Flyway clean is disabled in the normal application configuration.

## Run tests

From the backend directory:

```powershell
mvn clean verify
```

The test profile uses an isolated in-memory H2 database in MySQL compatibility mode. Flyway applies the same migration scripts used by the MySQL deployment, and Hibernate validates the resulting schema. No local MySQL server is required for tests.

## Run the API

Ensure the MySQL service is running and the DB_USERNAME / DB_PASSWORD values match the local database configuration. Then run:

```powershell
mvn spring-boot:run
```

The application listens on port 8080 by default. The health endpoint is:

```
http://localhost:8080/actuator/health
```
