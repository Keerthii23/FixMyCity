# FixMyCity Backend

## Requirements

- JDK 21
- Maven 3.9+
- MySQL 8.4 (or Docker Compose)

## Configure the database and JWT signing key

From the repository root, copy the example environment file:

```powershell
Copy-Item .env.example .env
```

Edit `.env` and replace all placeholders. Generate a cryptographically random 32-byte JWT key and encode it as Base64 in PowerShell:

```powershell
$bytes = [byte[]](1..32 | ForEach-Object { Get-Random -Maximum 256 })
[Convert]::ToBase64String($bytes)
```

Set the resulting value as `JWT_SECRET` in your local environment file. The application rejects missing, invalid Base64, or shorter-than-32-byte signing keys. Never commit a real key or reuse the test-profile key.

Start MySQL:

```powershell
docker compose up -d mysql
```

For a locally installed MySQL instance, create a database named `fixmycity` and configure `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` in your process environment.

## Database migrations

Flyway applies versioned SQL files from `src/main/resources/db/migration` in order. Applied migrations are recorded in Flyway's schema history table and are validated on application startup. Add a new migration with the next version number; never edit a migration that has already been applied to a shared database.

Hibernate is configured with `ddl-auto: validate`. It checks that entity mappings match the migrated schema and does not create or modify application tables. Flyway clean is disabled in the normal application configuration.

## Authentication foundation

The backend has a stateless security baseline and an HS256 JWT encoder/decoder. Access tokens are configured for a short 15-minute lifetime by default. The signing key is injected through `JWT_SECRET`; no production signing key is stored in the repository. The token service is infrastructure only at this stage; registration, login, bearer-token route integration, and role authorization will be added and tested in subsequent changes.

## Run tests

From the backend directory:

```powershell
mvn clean verify
```

The test profile uses an isolated in-memory H2 database in MySQL compatibility mode. Flyway applies the same migration scripts used by the MySQL deployment, and Hibernate validates the resulting schema. No local MySQL server is required for tests.

## Run the API

Ensure the MySQL service is running and the database credentials and `JWT_SECRET` are configured. Then run:

```powershell
mvn spring-boot:run
```

The application listens on port 8080 by default. The health endpoint is:

```
http://localhost:8080/actuator/health
```
