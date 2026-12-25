# Personal Expense Tracker

A planned multi-user REST API for tracking personal income and expenses, built as a learning project using Java 21, Quarkus and Clean Architecture.

**Status** — Phase 1 is in progress. The Maven build and local PostgreSQL service are ready. Application connectivity, migrations and API features are pending.

## Build and unit tests

Use JDK 21. The wrapper downloads Maven 3.9.11 on first use. Run these commands in PowerShell from the project root.

```powershell
.\mvnw.cmd clean compile
.\mvnw.cmd test
.\mvnw.cmd dependency:tree
```

On Linux or macOS, use `sh ./mvnw` in place of `.\mvnw.cmd`. These commands require neither Docker nor a running database.

The Quarkus 3.33.5 LTS BOM and Maven plugin share one version. The JUnit 5.14.2 BOM takes precedence for plain Jupiter tests because this Quarkus platform manages JUnit 6. Maven Surefire runs unit tests with Mockito without booting Quarkus. The initial build contains no application classes or permanent tests.

## Project features (target MVP)
- Register, log in and retrieve the current profile.
- Manage personal income and expense categories.
- Manage and filter financial transactions.
- View monthly summaries and expense totals by category.
- Protect personal data using JWT authentication and ownership checks.

## Stack
Java 21 · Quarkus · Jakarta REST · CDI · Hibernate ORM with Panache (Repository Pattern) · Maven · PostgreSQL · Flyway · Docker Compose · Quarkus Security · BCrypt · SmallRye JWT · Hibernate Validator · SmallRye OpenAPI · JUnit 5 · Mockito

## Documentation

| Document | Purpose |
|---|---|
| [AGENTS.md](AGENTS.md) | Instructions and development standards for coding agents. |
| [SPECIFICATION.md](SPECIFICATION.md) | Requirements, business rules and API contracts. |
| [ARCHITECTURE.md](ARCHITECTURE.md) | Architectural decisions, module boundaries and data model. |
| [BACKLOG.md](BACKLOG.md) | Phased development tasks and acceptance checklist. |

## Getting started with implementation

1. Extract these documents into the root of a new repository/directory (or a dedicated new branch). Preserve the previous project's files and database; do not delete them to restart.
2. Install Java 21, Maven, Git and Docker with Compose.
3. Open the directory in your preferred IDE or coding agent.
4. Initialize Git if the folder is not already a repository.
5. Continue with the next incomplete task in Phase 1 of the backlog.

For example, in PowerShell from the repository root:

```powershell
java -version
mvn -version
git --version
docker compose version
git init
```

If using Codex, ask it to read the four project documents, implement Phase 1 only, run the available unit tests and summarize changes before beginning the next phase.

## Local PostgreSQL with Docker Compose

Start Docker Desktop. From the project root in PowerShell, create the ignored local configuration only if it does not already exist.

```powershell
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
```

Set a unique, nonempty `POSTGRES_PASSWORD` in `.env` before first startup. Keep the existing password if the database has already been initialized. Shell variables override the file. Never commit credentials. The official image creates database `expense_tracker_quarkus` and bootstrap superuser `expense_app` on an empty volume only. Use this role for local development only. Editing the file later does not rotate the database password.

Validate the configuration without printing credentials, start PostgreSQL 17.12 and check that the service is healthy.

```powershell
docker compose config --quiet
docker compose up -d --wait postgres
docker compose ps
Test-NetConnection -ComputerName 127.0.0.1 -Port 5432 -InformationLevel Quiet
```

Expect `healthy` and `True`. The port is published only on IPv4 loopback. Verify SQL access over TCP inside the container using the configured credentials.

```powershell
'SELECT current_database(), current_user;' | docker compose exec -T postgres sh -c 'PGPASSWORD=$POSTGRES_PASSWORD psql -X -v ON_ERROR_STOP=1 -h 127.0.0.1 -U $POSTGRES_USER -d $POSTGRES_DB'
```

To restart and wait for readiness, run the following commands and repeat the SQL check.

```powershell
docker compose restart postgres
docker compose up -d --wait postgres
```

Stop and remove the container while preserving the named volume `expense-tracker-quarkus_postgres_data` mounted at `/var/lib/postgresql/data`.

```powershell
docker compose down
```

Run `docker compose up -d --wait postgres` to reuse the data. Avoid the `--volumes` flag because it deletes stored data.

## Planned application execution

The following commands will work **after Phase 1 creates the project files and configuration**. Database credentials and a private external symmetric JWK must be configured locally before startup. Use a separate development database and volume if preserving an earlier implementation.

Example environment variables (not real credentials):

```powershell
# Supply DB_USERNAME and DB_PASSWORD privately to match the local database.
$env:DB_URL = "jdbc:postgresql://localhost:5432/expense_tracker_quarkus"
$env:JWT_KEY_LOCATION = "<absolute path or file URI to private symmetric JWK>"
$env:JWT_ISSUER = "expense-tracker"
$env:JWT_AUDIENCE = "expense-tracker-api"
docker compose up -d
mvn quarkus:dev
```

Replace placeholders before running. Generate a symmetric JWK from at least 32 cryptographically random bytes using unpadded base64url for its k field (kty=oct); store it outside source control and restrict access. Configure signing and verification to use that key. Never commit secrets. Target API: http://localhost:8080/api/v1; development OpenAPI: http://localhost:8080/q/openapi; development Swagger UI: http://localhost:8080/q/swagger-ui/. These are planned defaults; verify against the implemented configuration.

Use the Maven wrapper (on Windows: .\\mvnw.cmd quarkus:dev) after Phase 1 generates it. Stop dev mode before starting the packaged JVM application.

Build and run the packaged JVM application:
```shell
mvn package
java -jar target/quarkus-app/quarkus-run.jar
```
Keep the complete target/quarkus-app directory together when running the packaged application.

Run unit tests:
```shell
mvn test
```

## Planned API usage

Register via POST /api/v1/auth/register, then log in via POST /api/v1/auth/login using the same email and password. Send the returned access token as an Authorization: Bearer header for all protected requests.

Create a category via POST /api/v1/categories:
```json
{"name":"Groceries","type":"EXPENSE"}
```

Create a transaction via POST /api/v1/transactions with the returned category UUID:
```json
{"description":"Groceries","amount":250.00,"type":"EXPENSE","categoryId":"<category UUID>","date":"2026-12-23"}
```

Retrieve a report via GET /api/v1/reports/monthly?month=2026-12.

See the specification for complete contracts and the backlog for verification steps.

## Development constraints
This is an educational MVP, not a production financial service. Single currency (BRL), no external banking integration, no frontend or refresh tokens. The runtime is imperative and targets the JVM; no reactive persistence or native-image build in the MVP. Automated tests are plain JUnit/Mockito unit tests only; manual checks are necessary for migrations, real SQL, authentication filters and cross-user data isolation. Use synthetic data during development; do not deploy publicly with real financial records without additional security and operational review.
