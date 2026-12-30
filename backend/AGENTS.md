# AGENTS.md — Personal Expense Tracker

## Repository scope

The owner accepted backend Phase 9 and the completed backend MVP on 2026-12-30. The rules below govern the Java backend in `backend/`. Run the Maven wrapper here and Compose from the repository root. The independent Angular client follows [frontend instructions](../frontend/AGENTS.md) and its own approved roadmap. Read both sets of documents for cross-application work. Keep API behavior authoritative on the server and obtain explicit approval before starting a frontend task.

## Backend purpose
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
- Automated tests are unit tests only (plain JUnit/Mockito, no @QuarkusTest or runtime/database startup). No Testcontainers or automated integration suites. Manually check HTTP, authorization, migrations, constraints, rollback and concurrent writes before acceptance.
- English source code, identifiers, comments, commit messages and technical documentation.
- No frontend, microservices, banking integrations, refresh tokens or multiple currencies in the backend MVP.

## Architectural rules
- Domain and application packages must not import Quarkus, CDI, Jakarta REST, Jakarta Persistence, Jakarta Transactions, Jakarta Validation, Panache, MicroProfile JWT or other framework/transport/database classes.
- Model domain entities separately from JPA persistence entities.
- Define use cases and repository/security output ports in the inner layers; outer adapters implement them.
- REST controllers translate HTTP requests/responses and delegate to use cases. Do not put business rules in controllers.
- Keep use cases as plain Java classes. Use constructor injection and CDI producer methods in infrastructure/config to assemble them.
- Organize each feature's application layer by responsibility. Put use case implementations and input contracts in `application.usecase`, output ports in `application.port`, commands, results and internal models in `application.model`, and application exceptions in `application.exception`.
- Keep a single application policy directly in `application`. Create `application.policy` only when multiple policy classes justify it. Keep `RegistrationPasswordPolicy` at the application root for now.
- Apply these rules to user, auth, family, category, transaction, savingpot and report. Create only populated packages and mirror production packages in tests. Do not add `port.in`, `port.out` or nested adapter packages. Keep controllers and HTTP DTOs together in `controller` and persistence models and adapters together in `persistence`.
- Keep one atomic transaction boundary per write use case; implement it outside the core with an infrastructure decorator using QuarkusTransaction or an equivalent CDI-managed transactional boundary. Do not put @Transactional in the core.
- Never pass framework-specific PanacheQuery, Page, Sort, security principals or HTTP exceptions into the core.

## Security and data integrity
- Derive the acting user UUID from the validated JWT, never from client-supplied user IDs.
- Use narrow application contracts across features. Never access another feature's persistence implementation. Follow ADRs 001–004.
- Enforce one immutable PERSONAL user or FAMILY group owner per category and transaction. Derive immutable authorship from the actor. Match category scope, owner and type. Personal finance must work without membership.
- Scope every query and write to its authorized context. Verify nested parent IDs and consult current persisted membership, OWNER/MEMBER role, authorship and archive state through ports. Ignore family claims in tokens. Only the author or owner may edit/delete family transactions while active. Recheck permissions within writes to prevent races.
- Deny inaccessible resources with 404, insufficient privileges on visible resources with 403, conflicting states with 409, invalid input with 400 and invalid authentication with 401. Preserve history on departure, revoke family access immediately and freeze archived resources. Allow former members only their own authored aggregates in personal reports without restricted metadata.
- Compute reports in PostgreSQL. Avoid double counting and keep saving pots separate from income and expenses.
- Never log passwords, password hashes, tokens or secrets; never return password hashes in API responses.
- Hash passwords with BCrypt; reject passwords exceeding 72 UTF-8 bytes rather than truncating them.
- Validate HS256 JWT signature, required UUID subject, expiry, issuer and audience. Use externally managed key material, not hardcoded secrets. Default-deny unannotated REST endpoints; explicitly permit registration/login and require authentication for financial resources.
- Store money as BigDecimal / NUMERIC(19,2); reject nonpositive transaction amounts and goals and fractions beyond two decimal places. Never use float or double for money.
- Family saving pots accept nonnegative absolute balances. Check optimistic versions and atomically persist balance changes and immutable signed movements with previous and new balances. Reject stale writes. Skip unchanged balances and goal-only updates. Correct history through new movements only. Never generate transactions from movements.
- Use Flyway for all schema changes. Keep database constraints consistent with business rules.
- Do not reset databases, delete user data, commit secrets or overwrite unrelated changes without authorization.

## Workflow for coding agents
1. Inspect the repository, existing conventions and the next incomplete backlog task. Specification 2.0 approves design only. Wait for explicit owner approval before implementation or moving to another task. Preserve accepted phases and applied migrations. Preserve existing files/data until a separate, explicit destructive action is authorized.
2. Propose a small implementation increment; implement only that increment unless asked otherwise.
3. For implementation tasks, add domain/use-case unit tests for success, failure and cross-user access as relevant.
4. For implementation tasks, run `mvn test` (or `./mvnw test` if a wrapper exists). Report failures honestly.
5. Review the diff for architecture violations, security leaks and missing validation.
6. Update the backlog only for tasks actually completed; update README examples if behavior changes.
7. Summarize changed files, test results, limitations and next steps. Do not commit or push unless requested.

## Definition of done
A task is complete when its acceptance criteria are met, relevant unit tests pass, ownership is enforced, architecture boundaries hold, and applicable documentation is updated. Never claim that tests or manual checks ran if they did not.
