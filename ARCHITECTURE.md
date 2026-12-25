# Personal Expense Tracker — Architecture

## 1. Decisions

| Concern | Decision |
|---|---|
| Runtime | Java 21 and Quarkus, JVM mode, imperative execution |
| Build | Maven, Quarkus platform BOM and Maven plugin |
| Style | Clean Architecture, feature-first modular monolith |
| Interface | Jakarta REST via Quarkus REST + Jackson, versioned under /api/v1 |
| Storage | PostgreSQL via JDBC, Hibernate ORM with Panache Repository Pattern, separate JPA models |
| Schema | Flyway migrations |
| Security | Quarkus Security, SmallRye JWT verification and build, BCrypt, HS256 |
| Tests | JUnit 5 and Mockito; automated unit tests only |
| Local runtime | Docker Compose PostgreSQL; application runs through Maven |
| Dependency injection | CDI (ArC) producers in infrastructure |
| Validation | Jakarta Validation / Hibernate Validator in HTTP adapters |
| Documentation | SmallRye OpenAPI and Swagger UI |

Select a stable, supported Quarkus platform version compatible with Java 21 and pin its BOM and Maven plugin in pom.xml during Phase 1. Use aligned extension versions from that BOM. The approved implementation restarts at Phase 1; no migration from the old framework is required. Do not delete old repository contents or database volumes as part of this restart. Prefer a fresh repository/directory or branch and a separate development database.

### Platform dependencies

All Quarkus extensions use groupId io.quarkus. Use the platform BOM (io.quarkus.platform:quarkus-bom) and matching plugin. Verify extension availability and compatible versions against the selected platform at bootstrap.

| Artifact | Purpose |
|---|---|
| quarkus-rest-jackson | Jakarta REST and JSON |
| quarkus-arc | CDI (explicit if needed) |
| quarkus-hibernate-orm-panache | ORM repository pattern |
| quarkus-jdbc-postgresql | JDBC driver |
| quarkus-flyway | Flyway integration |
| org.flywaydb:flyway-database-postgresql | PostgreSQL migration support, when required by the chosen Flyway version |
| quarkus-hibernate-validator | HTTP DTO validation |
| quarkus-smallrye-jwt | Bearer JWT verification |
| quarkus-smallrye-jwt-build | JWT issuance |
| quarkus-elytron-security-common | BCrypt utility |
| quarkus-smallrye-openapi | OpenAPI and Swagger UI |
| org.junit.jupiter:junit-jupiter | Plain unit tests (test scope) |
| org.mockito:mockito-junit-jupiter | Mocked dependencies (test scope) |

Keep the runtime imperative with blocking JDBC. Do not introduce reactive libraries, a native-image build, an external identity provider, framework compatibility extensions, or auto-generated CRUD endpoints that bypass use cases.

## 2. Dependency rule

```mermaid
flowchart LR
    HTTP[Jakarta REST controller] --> APP[Application use cases and ports]
    DB[Panache persistence adapter] --> APP
    SEC[Security adapters] --> APP
    CFG[Quarkus CDI configuration] --> HTTP
    CFG --> DB
    CFG --> SEC
    CFG --> APP
    APP --> DOM[Domain entities and value objects]
```

Arrows indicate compile-time dependencies. The runtime path is HTTP controller -> use case -> output port -> adapter -> PostgreSQL. The port belongs to the inner layer; its implementation belongs to the outer layer. Infrastructure assembles concrete adapters and application services. Cross-feature dependencies go through narrow application contracts, not another feature's adapter.

## 3. Package structure

Keep the feature-first modular monolith, but use a shallow package hierarchy. Each feature only creates the packages it actually needs.

```text
src/main/java/com/expensetracker/
  user/
    domain/
    application/
      usecase/
      port/
      model/
      exception/
    controller/
    persistence/
  auth/
    application/
    controller/
    security/
  category/
    domain/
    application/
    controller/
    persistence/
  transaction/
    domain/
    application/
    controller/
    persistence/
  report/
    application/
    controller/
    persistence/
  shared/
    domain/                # Money, TransactionType, DateRange
    application/           # framework-free page/sort models, common errors
    controller/            # centralized Problem Details translator
  infrastructure/
    config/
    security/
src/main/resources/
  application.properties
  db/migration/
src/test/java/com/expensetracker/  # mirrors production packages
pom.xml
compose.yaml
.env.example
.gitignore
```

| Package | Responsibility |
|---|---|
| domain | Plain Java entities, immutable value objects and business invariants. |
| application | A single application policy, currently RegistrationPasswordPolicy in the user feature. |
| application.usecase | Use case implementations and their input contracts. |
| application.port | Output contracts implemented by persistence, security or other outer adapters. |
| application.model | Framework-independent commands, results and internal application models. |
| application.exception | Application errors shared across use cases and adapters. |
| application.policy | Related policies when multiple classes justify a package. |
| controller | REST controllers and HTTP request/response DTOs; inbound adapter. |
| persistence | JPA entities, Panache repositories, mappers and port implementations; outbound adapter. |
| auth/security | Authentication-specific outbound adapters such as password hashing and token issuance. |
| infrastructure | Shared framework configuration, dependency injection, transaction boundaries and security filters. |

Example for the user feature:

```text
user/
  domain/
    User.java
    Email.java
  application/
    RegistrationPasswordPolicy.java
    usecase/
      RegisterUser.java
      RegisterUserUseCase.java
    port/
      UserRepository.java
      PasswordHasher.java
    model/
      RegisterUserCommand.java
      RegisterUserResult.java
    exception/
      DuplicateEmailException.java
  controller/
    UserController.java
    RegistrationReader.java
    RegisterUserRequest.java
    UserResponse.java
  persistence/
    UserJpaEntity.java
    UserPanacheRepository.java
    UserPersistenceAdapter.java
    UserMapper.java
```

The user feature owns the registration controller serving `/api/v1/auth/register`. Apply the same application layout to authentication (`auth`), category, transaction and report as their classes are added. Tests mirror the production package of the class under test.

### ADR 001 — Organize application packages by responsibility

**Accepted in Task 2.6.** The initial flat application package avoided unnecessary fragmentation while features were small. Registration grew to eight application types with different responsibilities. Finding input contracts, output ports and data models in one list became harder, and upcoming features will add more types.

**Decision.** Keep the feature as the first package boundary and group application types one level below it using the table above. A lone policy stays at the application root. Create only populated packages. Avoid further divisions such as `port.in`, `port.out` and nested adapter directories. Keep HTTP DTOs separate from application models.

**Consequences.** Readers can locate contracts and implementations consistently across features. The extra package level requires explicit imports and limits package-private access across groups. Keep implementation details private and expose only types and members needed by callers. The reorganization changes Java import paths without changing the REST contract, domain rules or persistence schema.

The shorter hierarchy does not change the dependency rule: controllers and persistence/security adapters depend on application contracts, while application and domain remain independent of Quarkus, CDI, Panache, Jakarta Persistence, Jakarta REST, Jakarta Transactions, Jakarta Validation and infrastructure. Controllers must not call persistence adapters directly. Keep domain and JPA models separate.

Quarkus can start the application without a custom main class. Keep framework annotations on outer adapters and configuration only.

## 4. Use cases and ports

| Feature | Use cases | Output ports |
|---|---|---|
| User | RegisterUser, GetCurrentUser | UserRepository, PasswordHasher |
| Auth | Login | UserCredentialsReader, PasswordVerifier, AccessTokenIssuer |
| Category | CreateCategory, ListCategories, GetCategory, UpdateCategory, DeleteCategory | CategoryRepository, CategoryUsageReader |
| Transaction | CreateTransaction, ListTransactions, GetTransaction, UpdateTransaction, DeleteTransaction | TransactionRepository, OwnedCategoryReader |
| Report | GetMonthlySummary, GetExpensesByCategory | ReportQuery |

User identity is an explicit UUID argument supplied to use cases by the web adapter after validated authentication. Login accesses credentials through a narrow user application contract. Use framework-free pagination/filter/sort records in repository ports. Use injectable Clock for timestamps and expiry-sensitive logic; generate UUIDs on creation.

Register plain Java use cases through CDI producers (@Produces) in infrastructure/config. Inject application contracts into Jakarta REST controllers, not concrete persistence adapters. Place Bean Validation annotations on HTTP request DTOs and retain actual domain invariants in plain Java. REST endpoints use @Path, @GET/@POST/@PUT/@DELETE, @PathParam, @QueryParam and Response as needed; translate errors with Jakarta REST ExceptionMapper and equivalent outer security error handling. Return the existing Problem Details contract, including JSON decoding and authentication failures.

Write use cases need one atomic transaction. Wrap the complete use case with an infrastructure decorator using QuarkusTransaction.joiningExisting() (or an equivalent CDI transactional boundary); do not put framework transaction annotations in the core. Resolve port wiring so controllers receive the wrapped use case, not an unwrapped delegate. Translate expected database constraint violations, including failures that surface at flush/commit, to application errors. Handle concurrent uniqueness conflicts at the database, not only with prechecks.

## 5. Persistence

Use Hibernate ORM with Panache Repository Pattern, not Active Record. Map plain domain entities to separate Jakarta Persistence @Entity classes. A repository may implement PanacheRepositoryBase<UserJpaEntity, UUID> (or the equivalent entity for its feature); its adapter implements the framework-independent output port and maps persistence entities back to domain objects. Keep Panache queries, pagination and sorting inside persistence. For report queries, use JPQL or parameterized SQL within the persistence adapter. Use blocking operations with imperative REST endpoint methods rather than executing database work on an event-loop thread.

```mermaid
erDiagram
    USERS ||--o{ CATEGORIES : owns
    USERS ||--o{ TRANSACTIONS : owns
    CATEGORIES ||--o{ TRANSACTIONS : classifies
    USERS {
      uuid id PK
      varchar name
      varchar email UK
      varchar password_hash
      timestamptz created_at
    }
    CATEGORIES {
      uuid id PK
      uuid user_id FK
      varchar name
      varchar type
      timestamptz created_at
    }
    TRANSACTIONS {
      uuid id PK
      uuid user_id FK
      uuid category_id FK
      varchar description
      numeric amount
      varchar type
      date date
      timestamptz created_at
      timestamptz updated_at
    }
```

- Use UUID primary keys; normalized email unique; required columns NOT NULL.
- Category type and transaction type have CHECK constraints for INCOME/EXPENSE.
- Unique expression index on (user_id, type, lower(trim(name))) for categories.
- Add a unique constraint on categories (user_id, id, type) and a composite foreign key from transactions (user_id, category_id, type) to it, with RESTRICT or NO ACTION for delete/update. This enforces matching ownership and type, including concurrent writes.
- Transaction amount: NUMERIC(19,2) with CHECK (amount > 0); validate fractional precision before persistence because PostgreSQL can round to the declared scale.
- Foreign keys reference users; no automatic cascade of financial data.
- Index transaction queries by (user_id, date, id) and category foreign key columns; add further indexes based on query needs.
- Use owner-scoped repository methods such as findByIdAndUserId. Never rely on filtering a global list in memory.
- Use database aggregation for report sums; COALESCE empty totals to zero. All report queries include user_id and month bounds; input parameters are bound, not concatenated.
- Configure Hibernate schema validation (quarkus.hibernate-orm.schema-management.strategy=validate), not schema creation/update. Flyway is the schema owner; never rewrite applied migrations.

## 6. Authentication flow

Registration validates input, normalizes email, hashes the password through BCrypt and persists the user. Login compares credentials with the stored hash and issues a JWT with subject equal to the user UUID. SmallRye JWT verifies bearer tokens before a controller invokes protected use cases. Use an outer BCrypt adapter backed by BcryptUtil; keep PasswordHasher and PasswordVerifier as application contracts.

For MVP use HS256 with a randomly generated secret of at least 256 bits, fixed trusted algorithm, issuer and audience checks, mandatory UUID subject, expiration of 30 minutes, and stateless bearer authentication. SmallRye JWT Build signs tokens; SmallRye JWT verifies them. Keep the signing/verification key outside the repository as a symmetric JWK (kty=oct, k encoded with unpadded base64url), supplied via an external file or equivalent secret provider. Use the same key for signing and verification. Do not use a base64 string as the literal HMAC key by accident. Keep the key file private and never commit it. Never accept unsigned tokens or place financial information in claims. Use HTTPS for non-local traffic.

Set quarkus.security.jaxrs.deny-unannotated-endpoints=true. Explicitly annotate registration and login with @PermitAll; protect all other application endpoints with @Authenticated. Inject JsonWebToken into the outer web/security adapter, derive the acting UUID from the validated sub claim, reject missing/malformed subjects and pass only the UUID into the core. Swagger UI/OpenAPI may be publicly enabled in local development only; ensure production exposure is disabled or explicitly protected. Use Authorization-header bearer tokens, not cookie authentication; do not enable unnecessary CORS. Validate owner at application and persistence boundaries; external callers never control owner IDs. Use generic 401 on failed login, performing an equivalent password hash check for an unknown user where feasible.

No refresh token/revocation in the MVP: a token remains valid until expiry. Production readiness would require additional review of rate limiting, account lifecycle, secret rotation, logging and operational controls before deployment.

## 7. Local setup and configuration

Compose runs PostgreSQL with a persistent named volume, healthcheck and port bound to localhost. Configure Quarkus with application.properties and %dev/%prod profiles where appropriate. Disable datasource Dev Services because Docker Compose is the explicit local database provider. Map DB_URL, DB_USERNAME and DB_PASSWORD into quarkus.datasource.jdbc.url, quarkus.datasource.username and quarkus.datasource.password; set db-kind=postgresql. Use POSTGRES_DB, POSTGRES_USER, POSTGRES_PASSWORD for Compose. The new development environment should use a separate database/volume if the previous implementation contains data. Never delete or reset existing volumes automatically.

Flyway owns the schema: set quarkus.flyway.migrate-at-start=true; disable destructive clean-at-start and keep Hibernate schema validation enabled. In Phase 1 add a valid initial user migration and verify boot against the selected database. Do not rewrite applied migrations.

JWT configuration uses JWT_KEY_LOCATION (a private external JWK file location), JWT_ISSUER and JWT_AUDIENCE. Set SmallRye signing and verification key locations to the same external value; explicitly set the signing and verification algorithms to HS256 and enforce issuer/audience/expiry. The initial setup can generate the JWK from a cryptographically random 32-byte secret; a base64 representation of the raw key is not itself a JWK. Verify exact configuration keys against the chosen version; no keys are stored in application.properties. Phase 1 establishes configuration without implementing the login endpoint; Phase 3 completes JWT issuance and enforcement. Prefer a shutdown that preserves the database volume.

## 8. Testing boundaries

- Unit-test domain invariants directly with JUnit.
- Unit-test application use cases with mocked output ports, including owner checks and failures.
- Unit-test report mapping/net balance and date bounds without a database.
- Test token logic in isolation where feasible; never use real secrets.
- No @QuarkusTest, @QuarkusIntegrationTest, Testcontainers, or automated database/HTTP integration suites for this MVP. Plain JUnit/Mockito tests must not boot Quarkus or require Docker.
- Manually use Maven Quarkus dev mode against Compose for smoke checks; automated unit tests use pure Java and mocks.
- Manually validate SQL constraints, migrations, security filters, endpoint status codes, persistence and two-user isolation. Unit mocks cannot verify these integration paths.
