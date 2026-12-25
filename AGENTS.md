# AGENTS.md — Personal Expense Tracker

## Purpose
Build a small, maintainable, multi-user personal expense tracker REST API. This is a learning project: prefer explicit business rules, simple code and incremental delivery over unnecessary abstractions.

## Sources of truth
- SPECIFICATION.md: functional scope, business rules, API contracts and acceptance criteria.
- ARCHITECTURE.md: boundaries, package layout, persistence and security decisions.
- BACKLOG.md: ordered implementation tasks and completion criteria.
- README.md: setup and usage instructions.

Read these documents before changing code. If they conflict or a requirement is unclear, flag the issue instead of silently expanding scope. Update affected documents when an agreed decision changes.

## Technology and constraints
- Java 21, Quarkus, Maven, Jakarta REST, CDI (ArC), Hibernate ORM with Panache (repository pattern), PostgreSQL, Flyway, Docker Compose, Quarkus Security, SmallRye JWT, BCrypt, Hibernate Validator, SmallRye OpenAPI, JUnit 5 and Mockito.
- Clean Architecture; feature-oriented modular monolith with shallow packages as defined in ARCHITECTURE.md.
- Imperative JDBC, JVM execution, and native Quarkus extensions only. No reactive persistence, native-image build, or compatibility extensions for the previous framework in the MVP.
- Automated tests are unit tests only (plain JUnit/Mockito, no @QuarkusTest or runtime/database startup). Manual API smoke checks are required before MVP acceptance.
- English source code, identifiers, comments, commit messages and technical documentation.
- No frontend, microservices, banking integrations, refresh tokens or multiple currencies in the MVP.

## Architectural rules
- Domain and application packages must not import Quarkus, CDI, Jakarta REST, Jakarta Persistence, Jakarta Transactions, Jakarta Validation, Panache, MicroProfile JWT or other framework/transport/database classes.
- Model domain entities separately from JPA persistence entities.
- Define use cases and repository/security output ports in the inner layers; outer adapters implement them.
- REST controllers translate HTTP requests/responses and delegate to use cases. Do not put business rules in controllers.
- Keep use cases as plain Java classes. Use constructor injection and CDI producer methods in infrastructure/config to assemble them.
- Organize each feature's application layer by responsibility. Put use case implementations and input contracts in `application.usecase`, output ports in `application.port`, commands, results and internal models in `application.model`, and application exceptions in `application.exception`.
- Keep a single application policy directly in `application`. Create `application.policy` only when multiple policy classes justify it. Keep `RegistrationPasswordPolicy` at the application root for now.
- Apply these rules to user, auth, category, transaction and report. Create only populated packages and mirror production packages in tests. Do not add `port.in`, `port.out` or nested adapter packages. Keep controllers and HTTP DTOs together in `controller` and persistence models and adapters together in `persistence`.
- Keep one atomic transaction boundary per write use case; implement it outside the core with an infrastructure decorator using QuarkusTransaction or an equivalent CDI-managed transactional boundary. Do not put @Transactional in the core.
- Never pass framework-specific PanacheQuery, Page, Sort, security principals or HTTP exceptions into the core.

## Security and data integrity
- Derive the acting user UUID from the validated JWT, never from client-supplied user IDs.
- Scope every category, transaction and report read/write to the acting user. Return 404 for absent or foreign-owned resources.
- Never log passwords, password hashes, tokens or secrets; never return password hashes in API responses.
- Hash passwords with BCrypt; reject passwords exceeding 72 UTF-8 bytes rather than truncating them.
- Validate HS256 JWT signature, required UUID subject, expiry, issuer and audience. Use externally managed key material, not hardcoded secrets. Default-deny unannotated REST endpoints; explicitly permit registration/login and require authentication for financial resources.
- Store money as BigDecimal / NUMERIC(19,2); reject nonpositive amounts and fractions beyond two decimal places. Never use float or double for money.
- Use Flyway for all schema changes. Keep database constraints consistent with business rules.
- Do not reset databases, delete user data, commit secrets or overwrite unrelated changes without authorization.

## Workflow for coding agents
1. Inspect the repository, existing conventions and the next incomplete backlog task. The Quarkus implementation restarts at Phase 1; do not assume any previous implementation work satisfies the new acceptance criteria. Preserve existing files/data until a separate, explicit destructive action is authorized.
2. Propose a small implementation increment; implement only that increment unless asked otherwise.
3. Add domain/use-case unit tests for success, failure and cross-user access as relevant.
4. Run `mvn test` (or `./mvnw test` if a wrapper exists). Report failures honestly.
5. Review the diff for architecture violations, security leaks and missing validation.
6. Update the backlog only for tasks actually completed; update README examples if behavior changes.
7. Summarize changed files, test results, limitations and next steps. Do not commit or push unless requested.

## Definition of done
A task is complete when its acceptance criteria are met, relevant unit tests pass, ownership is enforced, architecture boundaries hold, and applicable documentation is updated. Never claim that tests or manual checks ran if they did not.
