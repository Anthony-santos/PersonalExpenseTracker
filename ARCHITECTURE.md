# Full-stack architecture

One Git repository contains two independently operated applications. [ADR 005](frontend/ARCHITECTURE.md#adr-005--angular-frontend-and-repository-organization) records the approved FE0 layout.

- `backend/` contains the Java 21 Quarkus modular monolith, Maven wrapper and Flyway scripts. [ADRs 001–004](backend/ARCHITECTURE.md) govern application packages, ownership, authorization and reserve history.
- `frontend/` contains the approved client documentation. [ADRs 005–008](frontend/ARCHITECTURE.md) govern the planned Angular client, lazy feature boundaries, in-memory session and responsive UI.
- The client will use HTTP JSON under `/api/v1`. It neither accesses PostgreSQL nor imports backend implementation classes. The server validates bearer identity, enforces access and computes financial results.
- Root `compose.yaml` owns PostgreSQL under project `expense-tracker-quarkus`. Preserve the `expense-tracker-quarkus_postgres_data` volume and localhost binding. The [setup guide](README.md#local-environment) explains environment resolution. Database credentials and symmetric signing material stay outside the client.

The backend build does not invoke npm. The frontend build will not invoke Maven. The local frontend proxy belongs to FE1.4.
