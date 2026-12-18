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

## Run tests

From the backend directory:

```powershell
mvn clean verify
```

The test profile uses an isolated in-memory H2 database and does not require a running MySQL server.

## Run the API

Ensure the MySQL service is running and the DB_USERNAME / DB_PASSWORD values match the local database configuration. Then run:

```powershell
mvn spring-boot:run
```

The application listens on port 8080 by default. The health endpoint is:

```
http://localhost:8080/actuator/health
```

Database schema migrations and domain endpoints will be introduced in their respective feature changes. Hibernate schema generation is set to validate so application startup cannot silently create or modify production tables.
