# Personal Expense Tracker

Track personal and shared family finances in Brazilian reais. The owner accepted the Quarkus REST API on 2026-12-30. The Angular client has an independent startup page in Brazilian Portuguese.

| Location | Purpose |
|---|---|
| [backend/](backend/README.md) | Java 21 API, Maven wrapper, tests and Flyway migrations |
| [frontend/](frontend/README.md) | Angular SPA, npm scripts, documentation and roadmap |
| Repository root | Product documents, Git, Compose and local environment configuration |

See the [product scope](SPECIFICATION.md), [architecture](ARCHITECTURE.md), [roadmap](BACKLOG.md) and [working agreement](AGENTS.md).

## Run the frontend

From the repository root, run the following commands in a separate shell. The initialization page works without Quarkus or PostgreSQL.

```powershell
Set-Location frontend
npm.cmd ci
npm.cmd start
```

Open [localhost:4200](http://localhost:4200/). See the [frontend guide](frontend/README.md) for versions, tests and production builds.

## Build the backend

In PowerShell from the repository root, use JDK 21. Unit tests run without PostgreSQL.

```powershell
Set-Location backend
.\mvnw.cmd -B -ntp clean verify
Set-Location ..
```

## Local environment

Start Docker Desktop. Run Compose from the repository root. For a **new** checkout, copy `.env.example` to `.env` only if missing. Set a nonempty database password and follow the [external JWT key instructions](backend/README.md#configure-jwt-settings-before-starting-quarkus). Use an absolute file URI for the private JWK outside the repository. Preserve the existing password and key on configured machines.

Compose reads the root `.env`. Quarkus launched from `backend/` does not read its parent directory automatically. In each new PowerShell session, export the settings before changing directories. This example accepts the template's plain, unquoted single-line values and preserves existing shell overrides. For quoted or interpolated values, export the resolved variables directly instead.

```powershell
Get-Content -LiteralPath .env -Encoding UTF8 | ForEach-Object {
    if ($_ -match '^(POSTGRES_DB|POSTGRES_USER|POSTGRES_PASSWORD|JWT_KEY_LOCATION|JWT_ISSUER|JWT_AUDIENCE|DB_URL|DB_USERNAME|DB_PASSWORD)=(.+)$') {
        $name = $Matches[1]
        if (-not (Test-Path "Env:$name")) { Set-Item -Path "Env:$name" -Value $Matches[2] }
    }
}
docker compose ps
```

On first setup use `docker compose up -d --wait postgres`. For an existing stopped container use `docker compose start postgres`. If already healthy, leave it running. Keep the named volume. Never print or commit credentials.

## Development backend

From the root after loading the environment, run the following commands.

```powershell
Set-Location backend
.\mvnw.cmd quarkus:dev
```

Visit [Swagger UI](http://localhost:8080/q/swagger-ui/) in development. Stop with Ctrl+C before starting a second instance.

## Packaged backend

Start in a fresh shell at the root. Load the local environment above and use the following defaults for the local Compose database. Supply separate DB settings for other environments.

```powershell
if (!$env:DB_URL) { $env:DB_URL = "jdbc:postgresql://127.0.0.1:5432/$env:POSTGRES_DB" }
if (!$env:DB_USERNAME) { $env:DB_USERNAME = $env:POSTGRES_USER }
if (!$env:DB_PASSWORD) { $env:DB_PASSWORD = $env:POSTGRES_PASSWORD }
Set-Location backend
.\mvnw.cmd -B -ntp clean verify
java -jar target/quarkus-app/quarkus-run.jar
```

The default API base is `http://localhost:8080/api/v1`. See the [backend guide](backend/README.md) for synthetic registration, login, profile and financial requests.
