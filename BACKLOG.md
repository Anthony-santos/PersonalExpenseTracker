# Personal Expense Tracker — Development Backlog

Status: Registration and login verified. Protected routes and profile retrieval are pending. Keep the previous repository/database intact until separately authorized to modify or remove it. Work in order and update checkboxes only after completing and verifying each task. Estimated effort: 23 focused hours plus debugging/learning (roughly 25–35 hours overall).

## Phase 1 — Foundation (2h)
- [x] Initialize a new Java 21 Quarkus Maven project with its wrapper; select a stable supported BOM and matching Maven plugin. Use a separate directory/branch if needed; do not delete the previous project.
- [x] Add the platform extensions and test dependencies listed in ARCHITECTURE.md; compile for Java 21 and target JVM mode (imperative JDBC).
- [x] Remove generated example endpoints/tests if present; keep only plain JUnit/Mockito tests, no @QuarkusTest.
- [x] Configure Compose PostgreSQL with persistent storage, healthcheck and localhost binding; use a separate development database/volume for the restart if needed.
- [x] Add application.properties, .env.example and .gitignore; disable datasource Dev Services; map external database settings, prepare secure external JWT key configuration and default-deny REST access without exposing example routes.
- [x] Define shallow feature-first architecture boundaries; do not add redundant directories or unused packages.
- [x] Configure Flyway and initial user migration; set Hibernate schema validation.
- [x] Initialize Git if needed and document startup/test commands.

Acceptance: project compiles, Maven unit test command runs (and reports actual test count), Compose DB starts, Quarkus boots in dev mode with Flyway migrations applied and schema validation enabled, no unwanted routes or secrets tracked.

Verification (2026-12-25) — Java 21 clean verify succeeded with zero unit tests. Dev and packaged startup validated V1 against the healthy Compose database. An unannotated temporary resource returned 401 and was removed before packaging. OpenAPI and Swagger UI returned 200 in dev and 404 in the packaged application. Entity validation and JWT authentication checks await their respective implementations.

## Phase 2 — User domain and registration (3h)
- [x] Implement User and Email domain model.
- [x] Define user repository and password hashing ports.
- [x] Implement RegisterUser with normalization, validation and duplicate handling.
- [x] Implement separate User JPA entity, mapper, Panache repository and persistence adapter.
- [x] Implement BCrypt adapter, CDI producer wiring and atomic write-use-case transaction boundary outside the core.
- [x] Expose POST /api/v1/auth/register using Jakarta REST, @PermitAll, safe response and request validation.
- [x] Unit-test registration, invalid input, duplicate email and password hashing delegation.

Acceptance: FR01, BR01–BR02 implemented; no password hash in response; database unique constraint present. Maintain Phase 1 default-deny security configuration.

Task 2.4 verification (2026-12-25) — 88 unit tests passed. Manual checks against Compose PostgreSQL confirmed 201 with Location, normalized persisted data, BCrypt verification, 400 Problem Details and 409 for duplicates. Two concurrent requests for the same normalized email produced one 201, one 409 and one row. Commit-only conflict handling was tested with a simulated transaction failure.

Task 2.5 audit (2026-12-25) — Phase 2 registration passed clean verification with 98 unit tests. Registration now rejects non-string fields, extra or repeated keys, trailing JSON and names that cannot round-trip through PostgreSQL. All 17 invalid requests returned 400 Problem Details. Public registration, sequential duplicates, the concurrent unique constraint conflict and stored BCrypt checks passed again. A session-local read-only database check produced 500 Problem Details without persisting a row. The local database role remains a superuser. Phase 3 awaits approval.

### Task 2.6 — Application Package Refactoring

Post-acceptance structural refactoring before Phase 3.

- [x] Group application types by responsibility, mirror test packages and update documentation. Verify unchanged registration behavior, framework independence, CDI startup and all 98 unit tests.

Verification (2026-12-25) — Clean Maven verification passed all 98 tests. The compiled domain depends only on java.base and the application depends only on the domain and java.base. Quarkus started with CDI and the existing V1 schema. Manual registration returned 201 with Location, 400 for 17 invalid requests and 409 for a duplicate. Concurrent requests produced one 201 and one 409. No obsolete application imports remained.

## Phase 3 — Authentication and profile (4h)
### Task 3.1 — Authentication Application Layer
- [x] Define credential lookup, password verification and token issuance ports.
- [x] Implement Login, its input contract, immutable models and distinct credential and operational errors.
- [x] Unit-test login success, invalid input, unknown users, dummy verification, mismatches, token delegation, metadata, redaction and port failures.

Clean verification passed 129 tests, including the original 98. jdeps confirmed the authentication application depends only on java.base and the user domain's Email class.

### Task 3.2 — Security and Persistence Adapters
- [x] Implement normalized credential lookup through the user Panache repository.
- [x] Implement BCrypt verification with a reusable same-cost dummy hash.
- [x] Implement SmallRye JWT Build issuance with an external symmetric JWK, HS256, UUID subject, issuer, audience and 30-minute expiry.
- [x] Unit-test credential mapping, password verification, failure paths, signing and expiration metadata.

Clean verification passed 142 tests, including all 129 existing tests. The core dependency check remained unchanged. Credential persistence was mocked and signing used temporary synthetic keys.

### Task 3.3 — Login Endpoint
- [x] Assemble LoginUseCase through CDI and limit the transaction to credential lookup.
- [x] Expose public POST /api/v1/auth/login with strict JSON, no-store and generic Problem Details.
- [x] Test controller and error mapping and manually verify login and registration against PostgreSQL.

Clean verification passed 152 tests. Manual checks confirmed 201/400/409 for registration, 200 for exact and normalized login, valid HS256 signatures and 1,800-second lifetimes, 12 invalid login cases returning 400, identical 401 bodies for unknown accounts and wrong passwords, and a sanitized 500 for a deliberately undersized test key.

### Remaining Phase 3 work
- [ ] Implement GetCurrentUser.
- [ ] Verify inbound HS256 JWT validation with the external symmetric JWK, required issuer, audience and expiry.
- [ ] Verify stateless Quarkus Security, trusted claims, generic 401 and protected routes (@Authenticated).
- [ ] Map validated JsonWebToken subject to authenticated UUID in the outer adapter; reject missing/malformed subject.
- [ ] Expose the profile endpoint.
- [ ] Unit-test expired/invalid token handling where isolated and profile lookup.

Acceptance: FR02–FR03 work manually, protected endpoint denies unauthorized requests; invalid credentials do not reveal account existence.

## Phase 4 — Categories (3h)
- [ ] Add category domain model, type and persistence migration with uniqueness constraint.
- [ ] Define category repository and usage query ports.
- [ ] Implement create, list, get, update and delete use cases.
- [ ] Enforce owner, normalized uniqueness, and referenced-category deletion/type-change rules.
- [ ] Implement Panache persistence adapters, transaction boundaries and Jakarta REST controllers.
- [ ] Unit-test success, duplicates, missing resources, foreign ownership and in-use conflicts.

Acceptance: FR04–FR05 and relevant BR09–BR12 covered. Until Phase 5, CategoryUsageReader may return no usage because transactions do not yet exist; replace that temporary implementation before enabling transaction writes.

## Phase 5 — Transactions (5h)
- [ ] Implement Transaction, Money and DateRange domain models.
- [ ] Add transaction migration, composite category FK, check constraints and indexes.
- [ ] Define transaction repository and owned category reader ports.
- [ ] Implement create, get, list, update and delete use cases.
- [ ] Enforce category compatibility, owner isolation, amount rules and valid dates.
- [ ] Implement filters, pagination and deterministic sorting.
- [ ] Implement Panache/JPA adapters, outer transaction boundaries and update category usage reader to query real transactions.
- [ ] Expose REST routes and map expected constraint conflicts.
- [ ] Unit-test validation, ownership, mismatched type, filters and all CRUD use cases.

Acceptance: FR06–FR08 work; BR03–BR08 and BR10–BR14 enforced where relevant. A cross-user category association fails even at the DB level.

## Phase 6 — Reports (3h)
- [ ] Define report query ports and result records.
- [ ] Implement monthly summary with exact decimal net balance.
- [ ] Implement expense category aggregation.
- [ ] Implement owner/month-scoped SQL aggregation with empty-result handling.
- [ ] Expose report routes with required month validation.
- [ ] Unit-test date bounds, amount calculations, empty reports and owner propagation.

Acceptance: FR09–FR10 and BR13 pass; reports exclude other users and other months.

## Phase 7 — Quality and documentation (3h)
- [ ] Complete consistent Problem Details exception handling (including security failures).
- [ ] Configure SmallRye OpenAPI and Swagger UI with bearer authentication; keep development-only documentation exposure.
- [ ] Review schema constraints, indexes, transaction boundaries and dependency direction.
- [ ] Review password handling, token claims, owner-scoped reads/writes and secret configuration.
- [ ] Run all unit tests and fix regressions.
- [ ] Run manual acceptance checks below and record results.
- [ ] Update README with actual startup instructions, versions, API examples and limitations.

Acceptance: all functional criteria and Definition of Done satisfied; any unresolved blocker is documented.

## Manual MVP acceptance script
Use two distinct synthetic accounts A/B (never real financial data).

- [ ] Start PostgreSQL and the application on a clean development database; confirm Flyway succeeds.
- [ ] Register A/B; duplicate normalized email returns 409.
- [ ] Login successfully; invalid password and absent/expired token return 401.
- [ ] A and B each create categories with the same name; duplicates within A/type return 409.
- [ ] A creates income 4500.00 and expenses 250.00 and 1600.00 in the same month; B creates different transactions.
- [ ] Verify A's monthly totals (4500.00, 1850.00, 2650.00) and category report; verify B's entries never appear.
- [ ] Verify filters, pagination, sorting, empty month and date boundaries.
- [ ] Verify invalid amounts, malformed inputs and mismatched category type return 400.
- [ ] B attempts to get, update, delete and associate A's category/transaction IDs; expect 404 and no data changes.
- [ ] A attempts to delete/change type of a used category; expect 409; after deleting referencing transactions, confirm allowed operation.
- [ ] Restart application with preserved volume and verify data persists.
- [ ] Confirm OpenAPI, errors, logs and responses reveal no secrets.

## Unit test coverage checklist
- [x] User and email validation, normalization and equality.
- [x] Duplicate email detection during registration.
- [x] Login use-case success and failure with mocked output ports.
- [x] Issued token signature, claims and expiration metadata.
- [ ] Inbound token expiry and claim validation as isolated tests permit.
- [ ] Money precision, positivity, magnitude; date range ordering.
- [ ] Category uniqueness, ownership and in-use conflicts.
- [ ] Transaction CRUD, type/owner compatibility, filtering and pagination validation.
- [ ] Reports: month boundaries, zero totals, negative net result, exact decimals and acting user forwarding.

No automated integration tests are planned. Manual results do not replace production security assessment.

## Definition of Done
- [ ] All FRs and BRs implemented and traceable to unit tests/manual checks.
- [ ] Core layers independent of frameworks; dependencies point inward.
- [ ] Unit suite passes and manual acceptance checks recorded.
- [ ] Data ownership enforced at every entry point and appropriate database constraints.
- [ ] Migrations work on an empty development database.
- [ ] README and API documentation reflect actual behavior.
- [ ] No secrets or personal test data committed.
