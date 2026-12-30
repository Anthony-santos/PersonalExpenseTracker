# Personal Expense Tracker

A Java 21 and Quarkus learning project for personal and shared family finances in BRL. [Specification 2.0](SPECIFICATION.md) defines the expanded MVP.

**Backend accepted on 2026-12-30.** The project owner accepted Phase 9 and the completed backend MVP. All 50 REST operations are implemented. [Phase 9 verification](BACKLOG.md#phase-9--quality-and-documentation) records 599 passing unit tests and manual acceptance results.

## Independent frontend

[Frontend Specification 1.0](../frontend/SPECIFICATION.md) and [ADRs 005–008](../frontend/ARCHITECTURE.md) are approved. The client will use Angular, TypeScript and Brazilian Portuguese. The [frontend backlog](../frontend/BACKLOG.md) contains 48 pending tasks across FE1–FE9. Read [frontend instructions](../frontend/AGENTS.md) before implementation.

Run Maven and Java commands from `backend/`. Run Docker Compose commands from the repository root. See the [root quick start](../README.md) for the shared environment setup.

## Source structure

Production code starts at `src/main/java/com/expensetracker`. Unit tests mirror it under `src/test/java/com/expensetracker`.

```text
user/
  domain/                User and Email
  application/
    RegistrationPasswordPolicy.java
    usecase/             Registration and current profile use cases and interfaces
    port/                Repository and password hasher interfaces
    model/               Registration command and results for both operations
    exception/           Duplicate email and missing user errors
  controller/            Registration and profile endpoints and DTOs
  persistence/           JPA entity, mapper, repository and adapter
auth/
  application/
    usecase/             Login and LoginUseCase
    port/                Credential reader, password verifier and token issuer
    model/               Login command, result, credentials and issued token
    exception/           Invalid credentials and operational failures
  controller/            Login endpoint and DTOs
  security/              BCrypt hashing and verification, SmallRye token issuance
category/domain/         Immutable personal and family categories
category/application/    Personal and family category use cases, contracts, results and errors
category/persistence/    Category mapping and scoped Panache repository adapter
category/controller/     Personal and family category routes and HTTP DTOs
transaction/domain/      Immutable transactions and category references
transaction/application/ Personal and family transaction use cases, filters and output ports
transaction/persistence/ Scoped Panache queries, entity mapping and live category usage
transaction/controller/  Authenticated personal and family transaction routes and HTTP DTOs
savingpot/domain/        Immutable family saving pots, statuses and balance movements
savingpot/application/   Family access, pot management use cases and repository contracts
savingpot/persistence/   Versioned pots and append-only movement history
savingpot/controller/    Authenticated family saving pot routes and HTTP DTOs
report/application/      Personal, family and reserve report use cases and contracts
report/persistence/      Scoped PostgreSQL aggregates through JDBC
report/controller/       Authenticated report routes and HTTP responses
shared/application/model/ Framework-independent page results
shared/domain/           FinancialScope, TransactionType, Money and DateRange
family/domain/           Family groups, memberships, invitations, roles and statuses
family/application/      Group, invitation and membership use cases, contracts, models and errors
family/controller/       Group, invitation and membership endpoints and HTTP DTOs
family/persistence/      Family JPA mappings, Panache repositories and output adapters
infrastructure/config/   CDI assembly and transaction decorator
shared/controller/       Strict JSON reader and Problem Details mapping
```

A single policy stays in `application` until multiple classes justify `application.policy`. See [ADR 001](ARCHITECTURE.md#adr-001--organize-application-packages-by-responsibility) for the rationale.

## Saving pot domain

A saving pot belongs to one family and has a nonblank name, a nonnegative BRL balance and an optional positive target. An opening balance of zero produces no movement. Opening with BRL 100.00 records a change from 0.00 to 100.00. Each movement keeps both balances and derives the signed difference. A change from 150.00 to 120.00 records −30.00. Movements do not create income or expenses.

## Saving pot management

Current owners and members can create, list, retrieve, rename and archive pots in their family. Lists include archived pots. Archived pots remain readable and reserve their names. Name comparisons ignore case and surrounding whitespace within a family. Rename and archive require the current version and preserve the creator, balance and optional target.

## Saving pot HTTP API

Use a bearer token and the collection path `/api/v1/families/{familyId}/saving-pots`. Send JSON numbers for BRL amounts. Use the latest version from the server for each change.

| Method | Relative path | Example body | Success |
| --- | --- | --- | --- |
| POST | Collection | `{"name":"Travel","initialBalance":100.00,"targetAmount":200.00}` | 201 pot with Location |
| GET | Collection | — | 200 array including archived pots |
| GET | `/{potId}` | — | 200 pot |
| PATCH | `/{potId}` | `{"version":1,"name":"Trip","targetAmount":250.00}` | 200 updated pot |
| POST | `/{potId}/movements` | `{"version":2,"newBalance":150.00,"description":"Deposit"}` | 201 receipt or 204 if unchanged |
| GET | `/{potId}/movements` | — | 200 history in recording order |
| POST | `/{potId}/archive` | `{"version":3}` | 204 |

The example balance change returns an amountChanged of +50.00. Submit an absolute new balance to correct an earlier entry. A zero opening, unchanged balance or goal-only edit creates no movement. Omitting targetAmount on PATCH preserves it. Sending null clears it. Progress is uncapped and rounded half up to two percentage decimals. Remaining amount never falls below zero. Both are null without a goal.

Invalid data returns 400 and inaccessible resources return 404. Archived writes, duplicate names and stale versions return 409. After a stale write, retrieve the pot and review its new balance before retrying. Archived pots and their history remain readable to authorized members.

## Transaction domain

Personal entries belong to their creator. Family entries belong to a family and retain their original author through edits. A category reference must match the scope, owner and transaction type.

## Personal transaction use cases

Create, get, list, update and delete use only the acting user's personal records. Creating or updating an entry checks the selected category through OwnedCategoryReader. Listing also checks category access when a category filter is supplied. Missing and inaccessible IDs share the same error.

Type, category and inclusive date bounds combine with AND. Pages start at 0 and default to 20 items, with sizes from 1 through 100. Date descending is the default. Date and amount each support both directions with ascending transaction ID as the tie-breaker.

## Family transaction use cases

Current members can read family transactions and create entries in an active family. Only the original author or current owner may edit or delete them. A departing author loses family access immediately. Their entries remain available to current members and retain the original creator when edited by an owner. Archived families allow retained members to read history only.

Family queries use the same filters and ordering as personal queries. The application checks the selected family on every transaction and category lookup. Results include familyGroupId and createdBy.

## Transaction persistence

V4 creates the transactions table with exclusive personal or family ownership, immutable identity and authorship, and two restrictive category foreign keys. PostgreSQL applies owner and filter predicates to counts and rows. The application validates amounts before storage in NUMERIC(19,2).

Money accepts positive BRL amounts up to 99999999999999999.99 and rejects more than two fractional digits without rounding. Descriptions contain 1–255 Unicode code points after trimming. The transaction date is required and may be in the future. Date ranges allow either or both bounds to be omitted and include both endpoints when present.

## Category domain

Personal categories belong to their creator. Family categories belong to a single family and retain the original author's UUID. Names preserve case and internal spacing after trimming and must contain 1–100 Unicode code points. A referenced category can be renamed but cannot change type or be deleted.

Task 5.1 passed 292 unit tests, including 18 category cases. The model takes reference status as input. The application and persistence layers obtain that status from trusted storage, enforce case-insensitive uniqueness per owner and type, and check current family access.

## Personal category use cases

Task 5.2 passed 310 isolated tests, including 18 new cases. Personal create, list, get, update and delete operations use the acting user's UUID independently of family membership. Lists optionally filter by transaction type. Reads exclude family records even when the caller created them. Missing and inaccessible categories share the same error.

The application checks trimmed names in lowercase with Locale.ROOT per owner and type, excluding the current category on rename. Display case is preserved. Type changes and deletion consult CategoryUsageReader.

## Family category use cases

Current owners and members can create, list, view, update and delete categories in an active family. Members who retain access after archival can only read categories. Removed members lose access. Each operation checks membership in the requested family and restricts category data to that family, even when the actor belongs to several families.

The family owns the category and the authenticated actor is recorded as its creator. Names must be unique after normalization within each family and transaction type. Referenced categories cannot be deleted.

## Category persistence

V3 enforces exclusive ownership and immutable identity, authorship and creation time. Separate unique indexes compare trimmed names case-insensitively per user or family and transaction type. The adapter scopes reads and mutations by owner and scope. Only violations of the two name indexes map to duplicate names. Each operation runs in a transaction. Live usage checks and V4 foreign keys block deletion or type changes while a category is referenced. Renaming remains available.

## Category HTTP API

Send a bearer token to `/api/v1/categories` for personal categories or `/api/v1/families/{familyId}/categories` for a family. Use the same operations on either collection.

| Method | Path relative to collection | Result |
| --- | --- | --- |
| POST | Collection | 201 with Location and category |
| GET | Collection, optionally `?type=EXPENSE` or `?type=INCOME` | 200 array |
| GET | `/{id}` | 200 category |
| PUT | `/{id}` | 200 updated category |
| DELETE | `/{id}` | 204 without a body |

POST and PUT require JSON with exactly two string fields, for example `{"name":"Groceries","type":"EXPENSE"}`. Responses include id, name, type and createdAt. Family responses also include familyGroupId and createdBy. Invalid data returns 400, inaccessible categories return 404 and duplicate names or archived writes return 409.

## Family domain

Task 4.1 passed clean Maven verification with 192 tests, including 20 new family tests. Immutable records enforce required attributes, nonblank text names, chronological changes and archive guards. The initial owner membership derives from the group creator. Members can leave once while retaining their history. Owners must transfer ownership first. Pending invitations can be accepted, declined or cancelled once. Only invitee responses set `respondedAt`.

## Family group management

Task 4.2 passed clean Maven verification with 213 tests, including 21 new JUnit and Mockito cases. Creation generates separate family and membership UUIDs and uses one clock instant for both. Current members can list and retrieve their groups, including archived groups. Only the current owner can rename or archive an active group. The creator remains unchanged. Missing and inaccessible groups share one error.

## Invitations and membership

Task 4.3 passed clean Maven verification with 235 tests, including 22 new isolated cases. Owners can invite registered users, remove members and transfer ownership to another active member. Recipients can list their invitations and accept or decline pending invitations. Active members can view the current roster, including in archived families. Departure preserves history and requires an owner to transfer first. Rejoining creates a fresh membership.

## Family persistence

V2 adds `family_groups`, `family_members` and `family_invitations`. CDI wraps each operation in a transaction. Creation includes the owner, acceptance includes joining, transfer changes both roles and archiving cancels pending invitations. A family row lock serializes competing changes. Partial unique indexes prevent duplicate current memberships, owners and pending invitations. Deferred triggers reject active groups without an owner at commit.

Task 4.4 passed 247 isolated tests. Manual checks through a temporary local command console verified the CDI operations, competing invitations, acceptance and ownership transfers against Compose PostgreSQL. Separate SQL checks confirmed uniqueness and rollback of an ownerless transfer. The console was removed before the final build.

## Build and unit tests

Use JDK 21. The wrapper downloads Maven 3.9.11 on first use. Run these commands in PowerShell from `backend/`.

```powershell
.\mvnw.cmd clean compile
.\mvnw.cmd test
.\mvnw.cmd dependency:tree
```

On Linux or macOS, use `sh ./mvnw` in place of `.\mvnw.cmd`. These commands require neither Docker nor a running database.

The Quarkus 3.33.5 LTS BOM and Maven plugin share one version. The JUnit 5.14.2 BOM takes precedence for plain Jupiter tests because this Quarkus platform manages JUnit 6. Maven Surefire runs unit tests without booting Quarkus. Registration tests use Mockito for the repository and password hasher.

Registration strips surrounding whitespace from names and preserves password input exactly. Passwords must be nonblank, contain at least 12 Unicode code points and fit in 72 UTF-8 bytes. The use case raises `DuplicateEmailException` for an existing normalized email. The persistence adapter and transaction decorator translate SQLSTATE `23505` for `users_email_unique` at flush or commit to the same error.

The user domain accepts nonblank names of up to 100 Unicode code points. Email addresses are trimmed and lowercased with `Locale.ROOT` before comparison. The current format accepts unquoted ASCII addresses with a dotted domain and up to 254 characters. The user constructor checks the encoded BCrypt format only. The security adapter generates salted BCrypt hashes with cost 12.

## Family authorization

Task 4.5 passed 257 isolated tests. Manual PostgreSQL checks confirmed that ownership transfer and removal take effect on the next lookup. The application checks current membership for the acting UUID and selected family on every operation. Active members can read and perform member writes. Only the current owner can administer the family. Archived groups allow retained members to read only.

## Backend development roadmap

Phases 1–3 established the foundation, registration, authentication and profile retrieval. [The backlog](BACKLOG.md) tracks verification and owner approval.

| Phase | Scope |
|---|---|
| 4 · Family groups | Join multiple groups by invitation, manage membership, transfer ownership and archive groups. |
| 5 · Categories | Manage private or family income and expense categories in separate scopes. |
| 6 · Transactions | Record and filter private entries without joining a family. Explicitly share an entry by creating it in a family. Only its active author or the family owner can edit or delete it. |
| 7 · Saving pots | Track shared reserves and optional goals. Set an absolute balance and see signed differences in immutable history. No real transfers or automatic transactions occur. |
| 8 · Reports | See personal activity plus authored family activity, including restricted historical aggregates after leaving. Family reports cover only that family. Reserve summaries stay separate from cash flow. |
| 9 · Quality and documentation | Review architecture, security, integrity, tests and API documentation before MVP acceptance. |

## Stack
Java 21 · Quarkus · Jakarta REST · CDI · Hibernate ORM with Panache (Repository Pattern) · Maven · PostgreSQL · Flyway · Docker Compose · Quarkus Security · BCrypt · SmallRye JWT · Hibernate Validator · SmallRye OpenAPI · JUnit 5 · Mockito

## Documentation

| Document | Purpose |
|---|---|
| [AGENTS.md](AGENTS.md) | Instructions and development standards for coding agents. |
| [SPECIFICATION.md](SPECIFICATION.md) | Requirements, business rules and API contracts. |
| [ARCHITECTURE.md](ARCHITECTURE.md) | Architectural decisions, module boundaries and data model. |
| [BACKLOG.md](BACKLOG.md) | Phased development tasks and acceptance checklist. |

## Prerequisites

Use JDK 21, Git and Docker with Compose. The checkout root contains Compose and `.env`. Run Maven inside `backend/`. The Maven wrapper supplies Maven.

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

## Configure JWT settings before starting Quarkus

Set `JWT_KEY_LOCATION`, `JWT_ISSUER` and `JWT_AUDIENCE` in the environment or the ignored local `.env`. Existing database setups can add just these entries without replacing credentials. Use a private symmetric JWK outside the checkout. For example, run this once in PowerShell to create a fresh development key in your user profile. Keep the file private and reuse its URI across restarts.

```powershell
$keyFile = Join-Path $HOME 'expense-tracker-dev.jwk'
if (Test-Path $keyFile) { throw 'Use the existing key or choose a new path.' }
$bytes = New-Object byte[] 32
$rng = [Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$rng.Dispose()
$k = [Convert]::ToBase64String($bytes).TrimEnd('=').Replace('+','-').Replace('/','_')
$jwk = @{ kty = 'oct'; alg = 'HS256'; k = $k } | ConvertTo-Json -Compress
New-Item -ItemType File -Path $keyFile -Value $jwk | Out-Null
Remove-Variable bytes, k, jwk
```

Set these values in each new shell if they are absent from `.env`.

```powershell
$env:JWT_KEY_LOCATION = ([uri](Join-Path $HOME 'expense-tracker-dev.jwk')).AbsoluteUri
$env:JWT_ISSUER = 'expense-tracker'
$env:JWT_AUDIENCE = 'expense-tracker-api'
```

Unannotated REST methods are denied by default. Signing and verification share the external key. Tokens are configured for a 30-minute lifetime with required subject, expiration, issuer and audience. The shared AuthenticatedUser adapter checks the verified UUID subject and enforces expiration without grace. An optional future nbf also causes rejection.

## Swagger UI in development

Start Quarkus in dev mode using the commands below. Open [Swagger UI](http://localhost:8080/q/swagger-ui/) and register a synthetic account. Log in and paste only the returned access token into **Authorize**. Swagger adds the Bearer prefix for the 48 protected operations. Registration and login are public. Writes persist in PostgreSQL. Clear the token after testing. The [OpenAPI document](http://localhost:8080/q/openapi?format=json) describes operation parameters, success codes and Problem Details. Both documentation routes return 404 in the packaged application.

## Run Quarkus and verify persistence

Start in the repository root and [load the root environment](../README.md#local-environment) into the current PowerShell session. Quarkus starts in `backend/` and does not automatically load the parent `.env`. Development uses the exported Compose settings unless DB_URL, DB_USERNAME and DB_PASSWORD override them.

```powershell
docker compose up -d --wait postgres
Set-Location backend
.\mvnw.cmd quarkus:dev
```

Datasource Dev Services are disabled. Flyway applies pending migrations from `src/main/resources/db/migration`. V1 creates users, V2 adds the three family tables, V3 creates categories, V4 creates transactions and V5 adds saving pots and movements. Flyway cleaning and Hibernate SQL initialization are disabled. Hibernate validates user, family, category, transaction and saving pot mappings at startup.

In a second PowerShell window at the project root, inspect the history and table definition.

```powershell
@'
SELECT installed_rank, version, script, checksum, installed_on, success
FROM public.flyway_schema_history ORDER BY installed_rank;
\d public.users
\d public.family_groups
\d public.family_members
\d public.family_invitations
\d public.categories
\d public.transactions
\d public.saving_pots
\d public.saving_pot_movements
'@ | docker compose exec -T postgres sh -c 'PGPASSWORD=$POSTGRES_PASSWORD psql -X -v ON_ERROR_STOP=1 -h 127.0.0.1 -U $POSTGRES_USER -d $POSTGRES_DB'
```

Stop Quarkus with Ctrl+C and run the same startup command again. With no new migrations, Flyway should report an up-to-date schema. Each version should retain one successful history row with its original timestamp and checksum. Add future changes in new versioned migrations. Never edit applied scripts.

## Packaged JVM application

From `backend/`, follow the [packaged environment instructions](../README.md#packaged-backend). Stop dev mode and set DB_URL, DB_USERNAME, DB_PASSWORD, JWT_KEY_LOCATION, JWT_ISSUER and JWT_AUDIENCE as described above. Keep the external JWK outside target because a clean build removes that directory. Use a clean build when switching from dev mode so the packaged application includes all configuration resources.

Build and run the packaged JVM application:
```powershell
.\mvnw.cmd -B -ntp clean verify
java -jar target/quarkus-app/quarkus-run.jar
```
Keep the complete target/quarkus-app directory together when running the packaged application.

Run unit tests:
```powershell
.\mvnw.cmd test
```

## Register a synthetic local account

With Quarkus running, send a public JSON request from PowerShell. This example creates a persistent test account and generates a disposable password in memory.

```powershell
$body = @{
    name = "Demo User"
    email = "demo-$([guid]::NewGuid())@example.org"
    password = [guid]::NewGuid().ToString()
} | ConvertTo-Json
$response = Invoke-WebRequest -UseBasicParsing -Method Post -Uri 'http://localhost:8080/api/v1/auth/register' -ContentType 'application/json' -Body $body
$response.StatusCode
$response.Headers['Location']
$response.Content
Remove-Variable body
```

Send one JSON object with exactly three string fields, `name`, `email` and `password`. Extra fields, repeated keys, non-string values and trailing JSON are rejected. Names must contain valid Unicode without null characters.

Expect HTTP 201 with only `id`, `name`, `email` and `createdAt`. The Location points to `/api/v1/users/me`, the authenticated profile route. Reusing the normalized email returns 409. Invalid input returns 400. Unexpected failures return 500. These errors use `application/problem+json`.

Phase 2 verification on 2026-12-25 passed 98 unit tests with `.\mvnw.cmd clean verify`. Manual checks confirmed normalized rows and BCrypt matches in PostgreSQL, 17 invalid requests, sequential duplicate rejection and one 201 plus one 409 for simultaneous requests with case variants of the same email. An application run with read-only database sessions returned a generic 500 and left no row for the failed request.

## Login

Send a public `POST /api/v1/auth/login` with `Content-Type: application/json`. Supply exactly two string fields, `email` and `password`. Both authentication endpoints reject duplicate keys, unknown fields, trailing documents and implicit JSON type conversions.

For a combined smoke check, replace the final `Remove-Variable body` line in the registration example with this block. It prints only the HTTP status, cache policy, token type and lifetime.

```powershell
$account = $body | ConvertFrom-Json
$credentials = @{ email = $account.email; password = $account.password } | ConvertTo-Json
try {
    $login = Invoke-WebRequest -UseBasicParsing -Method Post -Uri 'http://localhost:8080/api/v1/auth/login' -ContentType 'application/json' -Body $credentials
    $login.StatusCode
    $login.Headers['Cache-Control']
    $login.Content | ConvertFrom-Json | Select-Object tokenType, expiresIn
} finally {
    Remove-Variable account, credentials, login, body -ErrorAction SilentlyContinue
}
```

Success returns HTTP 200 with `Cache-Control: no-store` and the fields `accessToken`, `tokenType` (Bearer) and `expiresIn` (1800 seconds). Treat the token as a secret. Invalid input returns 400. Unknown users and incorrect passwords return identical 401 Problem Details. Unexpected authentication failures return a generic 500.

CDI assembles the use case from its three output ports. Only credential lookup opens a transaction. Password verification and signing run after that read completes.

`Login` normalizes the email with the existing `Email` value object. It preserves password whitespace and accepts nonblank, well-formed input up to 72 UTF-8 bytes without enforcing the registration minimum. Invalid input stops before credential lookup.

The credential reader in `user.persistence` binds the normalized email to a Panache query and returns only a UUID and stored hash. The BCrypt verifier prepares a dummy hash at startup using registration's cost factor of 12. Missing accounts still run one password comparison and always fail, even if the dummy hash matches. A missing account and a wrong password both produce `InvalidCredentialsException`. Malformed hashes and other port failures produce a separate sanitized `AuthenticationFailureException`.

Only a verified account UUID reaches the issuer. The SmallRye JWT Build adapter loads the external symmetric JWK using the configured signing key location. It signs with HS256 and sets the UUID subject, configured issuer and audience, issuance time and expiration. The returned lifetime is the difference between expiration and issuance in seconds (1,800). The key is loaded when the issuer is constructed. Restart after rotating it.

Task 3.3 passed 152 isolated unit tests. Manual checks against PostgreSQL verified registration, normalized login, identical 401 bodies, 12 invalid login requests, a sanitized signing failure, no-store and HS256 signatures and claims using a temporary key. Inbound bearer verification is recorded below.

## Current user profile

Send `GET /api/v1/users/me` with `Authorization: Bearer <access-token>`. Insert these lines inside the login example's try block after checking the login status. Use synthetic accounts and keep tokens out of logs and shell history.

```powershell
$profile = Invoke-WebRequest -UseBasicParsing -Uri 'http://localhost:8080/api/v1/users/me' -Headers @{
    Authorization = 'Bearer ' + ($login.Content | ConvertFrom-Json).accessToken
}
$profile.StatusCode
$profile.Headers['Cache-Control']
$profile.Content | ConvertFrom-Json | Select-Object id, name, email, createdAt
Remove-Variable profile
```

Success returns HTTP 200, `application/json`, `Cache-Control: no-store` and exactly the four fields shown. Only the validated JWT subject selects the account. Missing or invalid credentials, wrong signatures or algorithms, missing required claims, issuer or audience mismatches, malformed UUID subjects, expired tokens and future not-before times produce generic 401 Problem Details with `WWW-Authenticate: Bearer`. Expiration is exclusive. A token is invalid at the exact expiration second. A valid identity with no user returns 404. Unexpected lookup failures return a sanitized 500.

Task 3.4 verification on 2026-12-27 passed 172 isolated tests with no failures, errors or skips. Separate packaged HTTP checks against Compose PostgreSQL confirmed two-account isolation, ignored identity overrides, 19 authentication rejections, missing-user handling and a controlled connection failure. Runtime filter and database behavior require manual verification. Tokens have no refresh or early revocation mechanism in this MVP.

## Family HTTP API

All routes require a bearer token. Use the login example's `$login` inside its try block. This example creates a persistent synthetic group and retrieves its roster.

```powershell
$headers = @{ Authorization = 'Bearer ' + ($login.Content | ConvertFrom-Json).accessToken }
try {
    $base = 'http://localhost:8080/api/v1'
    $family = Invoke-RestMethod -Method Post -Uri "$base/families" -Headers $headers -ContentType 'application/json' -Body '{"name":"Demo household"}'
    Invoke-RestMethod -Uri "$base/families/$($family.id)/members" -Headers $headers
} finally {
    Remove-Variable headers
}
```

Use `name` for creation and rename, `invitedUserId` for invitations and `userId` for ownership transfer. Supply target UUIDs as strings. Only the verified token identifies the caller. See the [family routes](SPECIFICATION.md#family-api) for methods, paths and responses.

Task 4.6 passed 274 unit tests. Manual checks exercised all 13 endpoints with three synthetic accounts, including authorization failures, invitation privacy, membership revocation and archive restrictions.

Task 4.7 passed clean verification on 2026-12-28 with 274 isolated tests. Manual HTTP checks covered the family lifecycle, revocation and both orderings of concurrent invitation acceptance and archiving. PostgreSQL rejected an ownerless commit and restored the prior invitation and membership state. See the [Phase 4 acceptance record](BACKLOG.md#phase-4--family-groups) for evidence and limitations.

## Transaction HTTP API

Send `Authorization: Bearer <token>` with each request. Use `/api/v1/transactions` for personal entries or `/api/v1/families/{familyId}/transactions` for shared entries. Select a category from the same scope, owner and type.

| Method | Path relative to collection | Success |
| --- | --- | --- |
| POST | Collection | 201 with Location and entry |
| GET | Collection | 200 with a page |
| GET | `/{id}` | 200 with entry |
| PUT | `/{id}` | 200 with updated entry |
| DELETE | `/{id}` | 204 without a body |

Create a category via POST /api/v1/categories:
```json
{"name":"Groceries","type":"EXPENSE"}
```

Create a transaction via POST /api/v1/transactions with the returned category UUID:
```json
{"description":"Groceries","amount":250.00,"type":"EXPENSE","categoryId":"<category UUID>","date":"2026-12-23"}
```

PUT requires the same five fields. Use a JSON number for amount and a calendar date in YYYY-MM-DD format. Responses add id, createdAt and updatedAt. Family entries also include familyGroupId and createdBy.

For example, list December expenses in ascending amount order with

```http
GET /api/v1/transactions?type=EXPENSE&startDate=2026-12-01&endDate=2026-12-31&page=0&size=20&sort=amount,asc
```

Add `categoryId=<UUID>` to restrict the results further. Supported orders are `date,desc` (default), `date,asc`, `amount,asc` and `amount,desc`. Each filter can appear once. A page contains items, page, size, totalElements and totalPages. Out-of-range pages preserve the matching totals and return an empty items array.

## Reports

Send authenticated GET requests under `/api/v1` with the same bearer token used for transactions. Replace the path placeholders with UUIDs.

| Path | Query |
|---|---|
| `/reports/monthly` | `?month=2026-12` |
| `/reports/categories` | `?month=2026-12` |
| `/families/{id}/reports/monthly-summary` | `?month=2026-12` |
| `/families/{id}/reports/expenses-by-category` | `?month=2026-12` |
| `/families/{id}/reports/income-by-category` | `?month=2026-12` |
| `/families/{id}/reports/saving-pots` | None |
| `/families/{id}/saving-pots/{potId}/reports/balance-evolution` | Optional inclusive UTC dates such as `?startDate=2026-12-01&endDate=2026-12-31` |

Monthly report contracts use calendar months, exact BRL totals and a signed income-minus-expenses balance. Personal expense totals include a single anonymous `restrictedTotal` for the caller's expenses in families they have left. This subtotal is already included in the overall total.

Personal results include your private transactions and family activity you authored. Family results include all authors in that family. Adding these views together would count shared activity twice. Remaining members can read archived history. Archived pots do not contribute to the active balance. Withdrawals appear as negative changes and a positive withdrawal total.

See the specification for complete contracts and the backlog for verification steps.

## Development constraints
This educational backend uses BRL only and excludes banking integrations and refresh tokens. It runs on the JVM using imperative persistence. Backend automation uses isolated JUnit and Mockito tests. Check migrations, SQL, authentication filters and cross-user isolation manually. Use synthetic data and complete a separate security and operational review before public deployment with real financial records.
