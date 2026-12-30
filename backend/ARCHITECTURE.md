# Personal Expense Tracker — Architecture

The owner accepted backend Phase 9 and the backend MVP on 2026-12-30. ADRs 001–004 remain in force. The independent client follows [ADRs 005–008](../frontend/ARCHITECTURE.md). Angular code belongs under `frontend/`. The backend lives in `backend/` and communicates with the client through the versioned REST API.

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

The Java 21 build pins Quarkus 3.33.5 for the BOM and plugin and imports JUnit 5.14.2 first for Jupiter. Phase 3 is accepted. V1 creates users. V2 adds family groups, members and invitations. Family persistence, application services and REST endpoints are implemented. Task 5.1 implements Category and the shared FinancialScope and TransactionType enums. Task 5.2 adds personal category use cases and output ports. Task 5.3 adds family category use cases and a FamilyCategoryAccess port backed by AuthorizeFamilyAccessUseCase through an infrastructure adapter. Task 5.4 adds V3 and a scoped Panache repository adapter. Task 5.5 exposes both sets of category endpoints. CategoryConfig wraps each operation in a transaction so family authorization and mutation share the same lock lifetime. Task 6.1 adds the transaction domain and shared Money and DateRange values. Task 6.2 adds personal transaction use cases and actor-scoped repository and category reader ports. Task 6.3 adds family transaction use cases. Task 6.4 adds V4, scoped Panache persistence and live category reference checks. Task 6.5 adds authenticated personal and family transaction controllers. They share request parsing, filters and page mapping. Only the family response includes familyGroupId and createdBy. Task 7.1 adds the saving pot domain. Task 7.2 adds saving pot management use cases. Tasks 7.3–7.8 add signed movement history, optional goals, V5 persistence, transactional CDI assembly and seven authenticated saving pot routes. Tasks 8.1–8.4 define reporting contracts and application use cases. Personal reports use one consolidated actor-scoped projection. Family reports require current read access through FamilyReportAccess before querying. ReportQuery supplies database totals. The application checks projection consistency, including active balances and signed movement totals. Evolution filters use inclusive UTC dates. PostgresReportQuery uses bound JDBC statements against the existing schema. Membership checks use EXISTS to avoid multiplying entries on rejoining. Personal expense groups mask inaccessible category IDs before aggregation. Family access and the corresponding read share a transaction in ReportConfig.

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
    SCOPED[Scoped use cases] --> ACCESS[Current access port]
    GUARD[Family adapter] --> ACCESS
    GUARD --> FAMILY[Family application contract]
    READ[Report adapter] --> QUERY[Report query port]
    SCOPED --> DOM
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
  family/
    domain/
    application/
      usecase/
      port/
      model/
      exception/
    controller/
    persistence/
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
  savingpot/
    domain/
    application/
      usecase/
      port/
      model/
      exception/
    controller/
    persistence/
  report/
    application/
    controller/
    persistence/
  shared/
    domain/                # FinancialScope, Money, TransactionType, DateRange
    application/           # framework-free page/sort models, common errors
    controller/            # shared StrictJsonReader and Problem Details translator
  infrastructure/
    config/
src/main/resources/
  application.properties
  db/migration/
src/test/java/com/expensetracker/  # mirrors production packages
pom.xml
../compose.yaml
../.env.example
../.gitignore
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
      GetCurrentUser.java
      GetCurrentUserUseCase.java
      RegisterUser.java
      RegisterUserUseCase.java
    port/
      UserRepository.java
      PasswordHasher.java
    model/
      RegisterUserCommand.java
      RegisterUserResult.java
      GetCurrentUserResult.java
    exception/
      DuplicateEmailException.java
      UserNotFoundException.java
  controller/
    UserController.java
    RegisterUserRequest.java
    UserResponse.java
  persistence/
    UserJpaEntity.java
    UserPanacheRepository.java
    UserPersistenceAdapter.java
    UserMapper.java
```

The user feature owns the registration controller serving `/api/v1/auth/register`. Apply the same application layout to authentication (`auth`), family, category, transaction, savingpot and report as their classes are added. Tests mirror the production package of the class under test.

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
| Family | Manage groups, invitations, membership, transfer and archive | Group, membership and invitation persistence ports |
| Saving pot | CreateSavingPot, ListSavingPots, GetSavingPot, UpdateSavingPot (including rename), ArchiveSavingPot, SetSavingPotBalance, ListSavingPotMovements | SavingPotRepository, FamilySavingPotAccess |
| Category | CreateCategory, ListCategories, GetCategory, UpdateCategory, DeleteCategory, CreateFamilyCategory, ListFamilyCategories, GetFamilyCategory, UpdateFamilyCategory, DeleteFamilyCategory | CategoryRepository, CategoryUsageReader, FamilyCategoryAccess |
| Transaction | CreateTransaction, ListTransactions, GetTransaction, UpdateTransaction, DeleteTransaction, CreateFamilyTransaction, ListFamilyTransactions, GetFamilyTransaction, UpdateFamilyTransaction, DeleteFamilyTransaction | TransactionRepository, OwnedCategoryReader, FamilyTransactionAccess |
| Report | Individual and family summaries, category aggregates and reserve evolution | ReportQuery, FamilyReportAccess |

User identity is an explicit UUID argument supplied to use cases by the web adapter after validated authentication. Login accesses credentials through the auth-owned UserCredentialsReader implemented in user.persistence. Use framework-free pagination/filter/sort records in repository ports. Use injectable Clock for timestamps and expiry-sensitive logic; generate UUIDs on creation.

Personal transaction queries apply the actor and PERSONAL scope to both rows and counts. The repository combines supplied filters with AND and orders by date or amount followed by ascending UUID before paging. The application checks returned rows against the requested scope, filters and order. When primary values tie, UUIDs are compared in unsigned byte order. No Panache types enter the core.

Family transactions use the same filters and page checks within the authorized family. FamilyTransactionAccessAdapter calls AuthorizeFamilyAccessUseCase for each operation. The application checks the stored parent before comparing the original author with the actor. Only a current owner may override authorship. TransactionConfig keeps the family lock through the entire operation as specified in ADR 003.

TransactionPersistenceAdapter implements TransactionRepository and CategoryUsageReader. The category feature supplies OwnedCategoryReader through its own repository. Neither adapter imports the other feature’s persistence classes. Immediate composite foreign keys protect the gap between lookup and write. Only violations of the named V4 category keys with SQLSTATE 23503 translate to IN_USE on category mutations or CONFLICT on transaction writes.

Register plain Java use cases through CDI producers (@Produces) in infrastructure/config. Inject application contracts into Jakarta REST controllers, not concrete persistence adapters. Place Bean Validation annotations on HTTP request DTOs and retain actual domain invariants in plain Java. REST endpoints use @Path, @GET/@POST/@PUT/@DELETE, @PathParam, @QueryParam and Response as needed; translate errors with Jakarta REST ExceptionMapper and equivalent outer security error handling. Return the existing Problem Details contract, including JSON decoding and authentication failures.

Write use cases need one atomic transaction. Wrap the complete use case with an infrastructure decorator using QuarkusTransaction.joiningExisting() (or an equivalent CDI transactional boundary); do not put framework transaction annotations in the core. Resolve port wiring so controllers receive the wrapped use case, not an unwrapped delegate. Translate expected database constraint violations, including failures that surface at flush/commit, to application errors. Handle concurrent uniqueness conflicts at the database, not only with prechecks.

## 5. Persistence

Use Hibernate ORM with Panache Repository Pattern, not Active Record. Map plain domain entities to separate Jakarta Persistence @Entity classes. A repository may implement PanacheRepositoryBase<UserJpaEntity, UUID> (or the equivalent entity for its feature); its adapter implements the framework-independent output port and maps persistence entities back to domain objects. Keep Panache queries, pagination and sorting inside persistence. For report queries, use JPQL or parameterized SQL within the persistence adapter. Use blocking operations with imperative REST endpoint methods rather than executing database work on an event-loop thread.

```mermaid
erDiagram
    USERS ||--o{ FAMILY_GROUPS : creates
    USERS ||--o{ FAMILY_MEMBERS : participates
    FAMILY_GROUPS ||--|{ FAMILY_MEMBERS : retains
    FAMILY_GROUPS ||--o{ FAMILY_INVITATIONS : issues
    USERS ||--o{ FAMILY_INVITATIONS : receives
    USERS ||--o{ FAMILY_INVITATIONS : sends
    USERS |o--o{ CATEGORIES : privatelyOwns
    USERS |o--o{ TRANSACTIONS : privatelyOwns
    FAMILY_GROUPS |o--o{ CATEGORIES : owns
    FAMILY_GROUPS |o--o{ TRANSACTIONS : owns
    USERS ||--o{ CATEGORIES : authors
    USERS ||--o{ TRANSACTIONS : authors
    CATEGORIES ||--o{ TRANSACTIONS : classifies
    FAMILY_GROUPS ||--o{ SAVING_POTS : owns
    SAVING_POTS ||--o{ SAVING_POT_MOVEMENTS : records
    USERS ||--o{ SAVING_POTS : creates
    USERS ||--o{ SAVING_POT_MOVEMENTS : records
    USERS {
      uuid id PK
      varchar name
      varchar email UK
      varchar password_hash
      timestamptz created_at
    }
    FAMILY_GROUPS {
      uuid id PK
      varchar name
      uuid created_by FK
      timestamptz created_at
      timestamptz updated_at
      varchar status
    }
    FAMILY_MEMBERS {
      uuid id PK
      uuid family_group_id FK
      uuid user_id FK
      varchar role
      timestamptz joined_at
      timestamptz left_at
    }
    FAMILY_INVITATIONS {
      uuid id PK
      uuid family_group_id FK
      uuid invited_user_id FK
      uuid invited_by FK
      varchar status
      timestamptz created_at
      timestamptz responded_at
    }
    SAVING_POTS {
      uuid id PK
      uuid family_group_id FK
      varchar name
      numeric current_balance
      numeric target_amount
      uuid created_by FK
      timestamptz created_at
      timestamptz updated_at
      varchar status
      bigint version
    }
    SAVING_POT_MOVEMENTS {
      uuid id PK
      uuid saving_pot_id FK
      bigint pot_version
      numeric previous_balance
      numeric new_balance
      numeric amount_changed
      varchar description
      uuid created_by FK
      timestamptz created_at
    }
    CATEGORIES {
      uuid id PK
      varchar scope
      uuid family_group_id FK
      uuid created_by FK
      uuid user_id FK
      varchar name
      varchar type
      timestamptz created_at
    }
    TRANSACTIONS {
      uuid id PK
      varchar scope
      uuid family_group_id FK
      uuid created_by FK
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
### PostgreSQL constraints and queries

V2 implements the family constraints below. FamilyConfig wraps the use cases in Quarkus transactions. Member-scoped detail and invitation response lookups lock the family row before re-reading current membership or invitation state. This also serializes group detail and roster reads for the same family. Transfers demote before promotion under the lock. Deferred checks enforce the lower owner bound at commit. V3–V5 add categories, transactions and saving pots. The report adapter reads scoped aggregates from those tables.

- Use new Flyway versions only. All actor and target user references point to users, family references to family_groups and movement parents to saving_pots. Preserve history with restrictive foreign keys, departure timestamps and archive states. Use UTC TIMESTAMPTZ for server events and DATE for transaction dates. Allow nulls only for optional fields and inapplicable owners or lifecycle timestamps.
- In categories and transactions check PERSONAL with user_id alone or FAMILY with family_group_id alone. Derive created_by from authentication. Enforce immutable scope, owner and author. For categories use separate unique indexes for each owner column plus type and lower(trim(name)) on its applicable rows.
- For each owner column define a category unique key (owner column, id, type) and a restrictive composite transaction FK (owner column, category_id, type). With MATCH SIMPLE only the inactive nullable path is skipped. Exclusive ownership makes the applicable path mandatory. Block referenced deletes and type changes even during races.
- Require positive transaction amounts. Validate scale before PostgreSQL rounding. Use NUMERIC(19,2) for all BRL fields. Require nonnegative current, previous and new balances and a positive target when present. Enforce signed nonzero change equal to new minus previous. Keep pot names case-insensitively unique per family across statuses.
- Partial unique indexes cover active (family_group_id, user_id) with left_at null, one active OWNER per family, and pending (family_group_id, invited_user_id). Serialize lifecycle writes on the group and check exactly one active owner at transaction completion. A unique index alone only guarantees the upper bound. Transfer atomically, retain departed rows and cancel outstanding invitations in the archive transaction.
- Index active memberships by user and family, invitations by recipient and status, transactions by each owner plus date and id, by author and date for family activity and by category FK columns. Index pots by family and status and movements by pot, timestamp and id.
- Bind all query inputs. Apply private ownership or authorized family predicates and parent IDs in SQL, including counts. Aggregate in PostgreSQL with zero defaults and half-open monthly ranges. Combine disjoint private-owner and family-author rows for individual reports. Avoid membership joins that multiply rows. Return only safe aggregates after departure. Family totals filter by family regardless of author. Aggregate reserves independently, summing only active pots for current totals.
- Configure Hibernate schema validation (quarkus.hibernate-orm.schema-management.strategy=validate), not schema creation/update. Flyway is the schema owner; never rewrite applied migrations.

## 6. Authentication flow

Registration validates input, normalizes email, hashes the password through BCrypt and persists the user. Login compares credentials with the stored hash and issues a JWT with subject equal to the user UUID. SmallRye JWT verifies bearer tokens before a controller invokes protected use cases. Use an outer BCrypt adapter backed by BcryptUtil; keep PasswordHasher and PasswordVerifier as application contracts.

For MVP use HS256 with a randomly generated secret of at least 256 bits, fixed trusted algorithm, issuer and audience checks, mandatory UUID subject, expiration of 30 minutes, and stateless bearer authentication. SmallRye JWT Build signs tokens; SmallRye JWT verifies them. Keep the signing/verification key outside the repository as a symmetric JWK (kty=oct, k encoded with unpadded base64url), supplied via an external file or equivalent secret provider. Use the same key for signing and verification. Do not use a base64 string as the literal HMAC key by accident. Keep the key file private and never commit it. Never accept unsigned tokens or place financial information in claims. Use HTTPS for non-local traffic.

Set quarkus.security.jaxrs.deny-unannotated-endpoints=true. Explicitly annotate registration and login with @PermitAll; protect all other application endpoints with @Authenticated. Inject JsonWebToken into the outer web/security adapter, derive the acting UUID from the validated sub claim, reject missing/malformed subjects and pass only the UUID into the core. Swagger UI/OpenAPI may be publicly enabled in local development only; ensure production exposure is disabled or explicitly protected. Use Authorization-header bearer tokens, not cookie authentication; do not enable unnecessary CORS. Validate owner at application and persistence boundaries; external callers never control owner IDs. Use generic 401 on failed login, performing an equivalent password hash check for an unknown user where feasible.

No refresh token/revocation in the MVP: a token remains valid until expiry. Production readiness would require additional review of rate limiting, account lifecycle, secret rotation, logging and operational controls before deployment.

## 7. Local setup and configuration

Compose runs PostgreSQL with a persistent named volume, healthcheck and port bound to localhost. Configure Quarkus with application.properties and %dev/%prod profiles where appropriate. Disable datasource Dev Services because Docker Compose is the explicit local database provider. Map DB_URL, DB_USERNAME and DB_PASSWORD into quarkus.datasource.jdbc.url, quarkus.datasource.username and quarkus.datasource.password; set db-kind=postgresql. Use POSTGRES_DB, POSTGRES_USER, POSTGRES_PASSWORD for Compose. The new development environment should use a separate database/volume if the previous implementation contains data. Never delete or reset existing volumes automatically.

Flyway owns the schema: set quarkus.flyway.migrate-at-start=true; disable destructive clean-at-start and keep Hibernate schema validation enabled. Phase 1 verified V1 on PostgreSQL. Do not rewrite applied migrations.

JWT configuration uses JWT_KEY_LOCATION (a private external JWK file location), JWT_ISSUER and JWT_AUDIENCE. Set SmallRye signing and verification key locations to the same external value; explicitly set the signing and verification algorithms to HS256 and enforce issuer/audience/expiry. The initial setup can generate the JWK from a cryptographically random 32-byte secret; a base64 representation of the raw key is not itself a JWK. Verify exact configuration keys against the chosen version; no keys are stored in application.properties. The request-scoped AuthenticatedUser adapter shared by profile and family controllers additionally checks exp and optional nbf against its Clock with zero grace after signature verification. Task 3.4 verified these boundaries with a fixed test clock and manual HTTP checks. Prefer a shutdown that preserves the database volume.

## 8. Testing boundaries

- Unit-test domain invariants directly with JUnit.
- Unit-test application use cases with mocked output ports, including owner checks and failures.
- Unit-test report mapping/net balance and date bounds without a database.
- Test token logic in isolation where feasible; never use real secrets.
- No @QuarkusTest, @QuarkusIntegrationTest, Testcontainers, or automated database/HTTP integration suites for this MVP. Plain JUnit/Mockito tests must not boot Quarkus or require Docker.
- Manually use Maven Quarkus dev mode against Compose for smoke checks; automated unit tests use pure Java and mocks.
- Manually validate SQL constraints, migrations, security filters, endpoint status codes, persistence and two-user isolation. Unit mocks cannot verify these integration paths.

## 9. Accepted architecture decisions

### ADR 002 — Family Groups and Financial Data Ownership

**Accepted for Specification 2.0, category domain implemented in Task 5.1.** A user may join many families. A shared plain Java financial scope distinguishes PERSONAL and FAMILY in one category model and one transaction model. Every record has one immutable owner and a separate immutable creator. Users explicitly select family context at creation and use that family's own categories. Departure preserves authorship, history and only the narrow personal aggregate access in BR26.

Duplicating personal and shared models would duplicate validation. Sharing private categories would couple private changes to group history. The selected model requires paired constraints and distinct query predicates but keeps private finances independent of membership.

### ADR 003 — Family-Based Resource Authorization

**Accepted for Specification 2.0, family access contract implemented in Task 4.5.** Retain default-deny JWT authentication. Each consuming use case requests current access via a narrow port implemented through family application contracts. No feature imports another feature's persistence classes. Report adapters use scoped aggregate projections through application ports. Keep transactions and CDI wiring outside the core.

Use `AuthorizeFamilyAccessUseCase` inside the protected operation's transaction. The scoped lookup requires an existing transaction so the family lock remains held through the operation. READ permits retained members of archived groups. WRITE requires an active group. ADMINISTER also requires the current OWNER role. The returned role applies only to this actor, family and operation. Never cache it or accept a role from the client. Future consumers must still scope child queries to the authorized family and check resource state and authorship separately.

```mermaid
flowchart TD
    JWT[Verify bearer and UUID] --> M[Load current membership and family state]
    M --> P[Check nested parent and resource visibility]
    P --> R[Check role and transaction author]
    R --> L[Check archive state and write conflicts]
    L --> Q[Execute scoped query or atomic write]
```

Reject invalid authentication with 401, invisible families or wrong parents with 404, unauthorized actions within visible resources with 403 and conflicting states with 409. Validate input with 400. Apply the specification matrix. Both OWNER and MEMBER may manage shared categories and pots. Only an active author or OWNER may mutate a family transaction. Only OWNER administers the family. Invitation responses check the recipient and pending state before joining. Serialize permission-sensitive writes with membership and archive changes and recheck access inside the transaction. Archived resources allow authorized reads only.

Embedding permissions in JWTs would delay revocation. Live checks add reads and coordination but immediately revoke family access on departure even with an unexpired token. Personal reporting uses a separate author predicate without granting family access.

### ADR 004 — Saving Pots and Immutable Movement History

**Accepted for Specification 2.0, implemented in Phase 7.** A reserve tracks a balance independently of cash flow. Optional positive goals support uncapped progress and nonnegative remaining amounts. The domain stays free of JPA. Store an optimistic version on the JPA entity.

SavingPot.open returns the immutable pot together with its optional opening movement. Reconstructing a stored pot does not generate history. Balances allow zero and reuse Money validation for positive values. SavingPotMovement derives amountChanged from the two balances, so callers cannot supply a contradictory delta. The caller supplies trusted actor IDs and server timestamps.

FamilySavingPotAccessAdapter delegates to the family authorization use case for each operation. SavingPotResult pairs an immutable pot with its storage version. Rename and archive compare the supplied version with the current one and forward it to the repository for an atomic check. The insert contract accepts the entire opening.

SavingPotConfig keeps authorization, the version comparison, pot flush and history append inside one transaction. Hibernate uses @Version on the pot. V5 reserves normalized names across active and archived pots. A unique pot and version pair orders movements even when timestamps coincide. Version gaps are expected after metadata changes. A deferred trigger rejects unpaired balance changes at commit. Another trigger verifies continuity and rejects history updates and deletes. The adapter translates stale writes at flush or commit.

Progress is uncapped and rounded to two percentage decimal places with HALF_UP. A missing target yields null for progress and remaining amount. Only the percentage is rounded. Monetary inputs with excessive scale are rejected before persistence.

```mermaid
flowchart TD
    A[Authorize active family and pot within write boundary] --> V[Compare client version and validate absolute balance]
    V --> D[Compute new minus persisted balance]
    D -->|Zero| N[No movement]
    D -->|Signed change| U[Update pot with version check]
    U --> H[Append both balances and signed delta with actor and server time]
    H --> C[Commit together]
    U -->|Stale| X[Rollback and return conflict]
    H -->|Failure| F[Rollback both writes]
```

Treat opening as a change from zero. Goal-only updates create no movement. Guard updates at flush and commit and translate stale writes to 409. Restrict UPDATE and DELETE on movement history at the database boundary and allow corrections only through subsequent entries. Verify with a non-superuser role. The local bootstrap superuser cannot demonstrate least privilege.

Replacing balances alone loses history. Client-supplied deltas would require callers to calculate changes. Absolute balances with an append-only audit trail require version retries and extra storage but support traceability without event sourcing, CQRS or messaging. No movement creates a transaction.
