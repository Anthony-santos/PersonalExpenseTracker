# Personal Expense Tracker — Development Backlog

**Owner acceptance — 2026-12-30.** The project owner formally accepted Phase 9 and approved the completed backend MVP, including all nine phases. Earlier status notes record the state at each review. The [frontend backlog](../frontend/BACKLOG.md) is independent. Frontend planning approval does not start implementation.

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

### Task 3.4 — Current User Profile

Accepted by the project owner on 2026-12-27.

- [x] Verify GetCurrentUser, UUID lookup, CDI assembly and protected GET /api/v1/users/me. Confirm public fields, no-store, missing users, sanitized failures and two-account isolation.
- [x] Verify inbound HS256 with an external JWK, issuer, audience, expiry without grace, malformed subjects, tampering, generic 401 and bearer challenges.

Technical verification (2026-12-27) — Clean Maven verification passed 172 isolated tests with no failures, errors or skips. jdeps showed only java.base and internal core dependencies. The packaged application started with Hibernate validation and Flyway verified unchanged V1. Both profiles matched PostgreSQL despite conflicting identity hints. All 19 negative authentication cases returned generic 401 Problem Details with Bearer challenges, including exp equal to the current second. User-table scan counters stayed unchanged across the rejection checks. A missing user returned 404. Disconnecting only the verification application's database connection produced a sanitized 500. Public registration, duplicate handling, login, invalid credentials and 1,800-second token issuance passed regression checks.

### Task 3.5 — Authentication Validation

- [x] Complete technical validation of FR02–FR03, stateless bearer authentication, default-deny configuration, registration regressions and credential protection.
- [x] Phase 3 accepted by the project owner on 2026-12-27. Task 4.1 authorized.

Technical review (2026-12-27) — Clean Maven verification passed 172 unit tests with zero failures, errors or skips. Tests cover BCrypt verification and the reusable dummy hash for unknown accounts. jdeps confirmed core isolation. Review confirmed ADR 001, constructor injection, CDI assembly and transaction boundaries outside the core.

The packaged application started against the healthy Compose database with unchanged V1. Two synthetic registrations returned 201 and used BCrypt cost 12. Duplicate registration returned 409 and invalid registration and login returned 400. Normalized login succeeded. Unknown users and incorrect passwords received identical 401 responses. Both HS256 signatures, issuer, audience, UUID subjects and 1,800-second lifetimes were verified. Profiles matched their respective accounts despite conflicting identity headers and parameters. Login and profile returned no-store without session cookies. All 19 negative bearer checks, including exact expiry, and a separate cookie-only request returned 401 Problem Details with Bearer challenges. A missing user returned 404.

Deferred work includes reviewing provider clock skew on upgrades, improving sanitized diagnostics, replacing the development superuser for deployment and addressing Mockito dynamic agent warnings on future JDKs. Keep the controller's strict time checks. Extract verified UUID and time validation into a shared outer adapter when another protected controller needs them.

### Task 3.6 — Specification 2.0 documentation

- [x] Accepted by the project owner on 2026-12-27. Specification 2.0, the nine-phase roadmap and ADRs 002–004 were approved. The documentation consistency review across all five documents was completed. Task 3.6 introduced no functionality.

## Planned implementation

All tasks below require owner authorization and accepted Specification 2.0 documentation. Dependencies are cumulative. Unit checks use only isolated JUnit 5 and Mockito. Manual design reviews precede runnable adapters. Verify real migrations, constraints, HTTP behavior, rollback and concurrency manually when available.

## Phase 4 — Family Groups

Task 4.1 accepted by the project owner on 2026-12-27.

Task 4.1 verification (2026-12-27) — Clean Maven verification passed all 192 tests, including 172 existing tests and 20 family tests. jdeps reported only java.base for the family domain. Reviewed the creator's initial OWNER membership, pending invitation outcomes, MEMBER departure with preserved history and archive guards. No persistence or membership creation on invitation acceptance runs at this stage.

Task 4.2 verification (2026-12-27) — Clean Maven verification passed all 213 tests, including the 192 existing cases and 21 new isolated tests. jdeps reported only java.base for the family feature. Reviewed creation with initial ownership, current membership isolation, archived reads, owner-only renaming and archiving, cancellation ordering and sanitized failures.

Task 4.2 accepted by the project owner on 2026-12-27.

Task 4.3 verification (2026-12-27) — Clean Maven verification passed 235 tests with no failures, errors or skips. The 22 new isolated cases cover invitation and membership operations, including recipient isolation, duplicate conflicts, archived groups, owner transfer followed by departure, and creation of a fresh membership on rejoining. jdeps reported only java.base for the family feature. Repository calls were mocked. Real transactions and concurrent constraints remain unverified.

Task 4.3 accepted by the project owner on 2026-12-27.

Task 4.4 verification (2026-12-27) — Clean Maven verification passed 247 tests including 12 new persistence tests. jdeps confirmed family core independence. Flyway applied V2 and validated both versions on restart. V1 retained checksum -329277698. Manual CDI calls against Compose exercised all 13 group, invitation and membership use cases. Concurrent duplicate invites and acceptances each produced one success and one conflict. Two competing transfers produced one success and one permission denial after the role changed. PostgreSQL rejected duplicate active membership, pending invitation and owner rows. A deliberately ownerless commit rolled back, preserving one owner. Departure, rejoining and removal retained history. Archive cancelled the remaining invitation and blocked a rename.

Task 4.4 accepted by the project owner on 2026-12-27.

Task 4.5 verification (2026-12-27) — Clean Maven verification passed 257 isolated tests, including 10 new authorization cases. jdeps confirmed family core independence. Manual CDI calls against Compose PostgreSQL verified no access before joining, immediate loss of administrative rights after transfer, denial of reads and writes after removal, independent membership in another family and read-only archive access. A lookup outside a transaction failed closed. The temporary console was removed before the final build. HTTP checks await Task 4.6.

Task 4.5 accepted by the project owner on 2026-12-27.

Task 4.6 verification (2026-12-27) — Clean Maven verification passed 274 tests including 17 new controller, parsing and error cases. A manual three-account HTTP exercise against Compose exposed a routing conflict on invitation creation. Moving that operation to the families controller restored 201. All 13 routes passed authorized checks and returned 401 Problem Details with a Bearer challenge without authentication. Verified 400 for malformed input, 403 for insufficient privileges, 404 for inaccessible resources and 409 for conflicts. Checked inbox privacy, transfer, revocation, departure, cancellation on archive and read-only history. A fresh registration and login also verified profile and family creator identity. HTTP 500 mapping was unit-tested.

Task 4.6 accepted by the project owner on 2026-12-28.

### Task 4.7 — Technical acceptance (2026-12-28)

Clean Maven verification passed 274 isolated tests with no failures, errors or skips. jdeps confirmed the family domain depends only on java.base and the application only on java.base and the domain. The packaged application validated V1 and V2 without applying a migration.

- FR12 — Verified creation, scoped listing, detail, rename and archive over HTTP. Archived membership allowed reads and blocked edits and repeat archiving.
- FR13 — Verified invitation creation, recipient isolation, inbox, decline and acceptance. Two concurrent acceptance/archive runs produced both valid outcomes. Acceptance first returned 204 and preserved the new member's read access. Archive first cancelled the invitation and acceptance returned 409 without granting access.
- FR14 — Verified listing, removal, transfer, owner departure restrictions and immediate access loss after departure. A synthetic OWNER claim did not override persisted roles.
- BR15–18 and BR20 — PostgreSQL rejected an ownerless commit and rolled back both demotion and invitation cancellation. After the subsequent valid archives, all three synthetic families had exactly one owner and no pending invitations. Two ended memberships retained their history. The rollback check used direct SQL. HTTP races exercised the application transactions.

No blocking findings. Concurrent checks sampled both orderings. Family detail and roster reads still take a group lock. The local PostgreSQL role retains development superuser privileges.

| Pending task and objective | Depends on | Scope and deliverable | Unit tests | Manual verification | Acceptance |
|---|---|---|---|---|---|
| [x] 4.1 — Family domain | 3.5 | Model groups, members, invitations and roles | Creator, multiple groups, lifecycle | Trace join and leave | Creator represented as initial owner and local transitions enforced |
| [x] 4.2 — Group management application layer | 4.1 | Deliver create, list, detail, rename and archive contracts | Owner checks and archive cancellation | Review state transitions | Archived groups reject changes |
| [x] 4.3 — Invitation and membership application layer | 4.2 | Implement invite, inbox, accept, decline, member list, remove, leave and transfer | Duplicates, recipient, last owner | Trace transfer and rejoin | Membership history survives |
| [x] 4.4 — Persistence and Flyway migrations | 4.3 | Map three tables, partial indexes and atomic lifecycle writes | Mapping and conflicts | Migrate and race invitations and transfers | No duplicate membership or owner gap |
| [x] 4.5 — Family authorization | 4.4 | Provide current access contracts and scoped lookups | Roles, revocation, archive and wrong family | Inspect access after removal | No stale grant or foreign access |
| [x] 4.6 — REST endpoints | 4.5 | Expose all family and invitation routes | DTOs and error mappings | Exercise each route with three accounts | Matrix and Problem Details match |
| [x] 4.7 — Technical acceptance | 4.6 | Record FR12–14 audit | Run lifecycle regressions | Race acceptance and archive, verify rollback | Single owner, cancelled invitations and read-only history verified |

The project owner accepted Phase 4 on 2026-12-28.

## Phase 5 — Categories

Task 5.1 verification (2026-12-28) — Clean Maven verification passed 292 isolated tests, including all 274 existing tests and 18 category cases. jdeps confirmed only shared domain and java.base dependencies. Reviewed both scopes, absent, conflicting and mismatched owners, original authorship, trimmed Unicode name limits and restrictions on referenced categories. Usage lookup, uniqueness and access checks remain pending.

Task 5.1 accepted by the project owner on 2026-12-28.

Task 5.2 verification (2026-12-28) — Clean Maven verification passed 310 tests with zero failures, errors or skips. The 18 new isolated cases covered personal CRUD, type filtering, normalized duplicate checks, missing and foreign rows, family exclusion, referenced categories and storage failures. jdeps showed only java.base and the category and shared domain packages. Repository and usage ports were mocked. Persistence, concurrent constraint enforcement and HTTP remain pending.

The owner accepted Task 5.2 and authorized Task 5.3 on 2026-12-28.

Task 5.3 verification (2026-12-28) — Clean Maven verification passed all 334 tests with zero failures, errors or skips. The 24 new isolated cases cover family category operations and access checks, including family isolation, removed membership and archived groups. jdeps confirmed that the category core depends only on java.base and category and shared domain classes. Tests used mocked storage. Database and HTTP verification remain pending.

The owner accepted Task 5.3 and authorized Task 5.4 on 2026-12-28.

Task 5.4 verification (2026-12-28) — Clean Maven verification passed 344 tests, including 10 new persistence cases. jdeps confirmed core independence. Packaged startup applied V3 and validated mappings. Restart required no migration. PostgreSQL rejected mixed ownership, personal author mismatch, reassignment and duplicate names. Separate owners and types accepted matching names. Concurrent case variants blocked in both scopes and retries succeeded after rollback. No test categories remained. HTTP checks await 5.5 and transaction references await 6.4.

The owner accepted Task 5.4 and authorized Task 5.5 on 2026-12-28.

Task 5.5 verification (2026-12-28) — Clean Maven verification passed 363 isolated tests, including 19 new cases. Packaged HTTP checks against PostgreSQL covered personal and family CRUD, Location headers, response fields, type filters, 400 for invalid input, 401 without authentication, 404 for foreign reads and mutations and mixed scopes, and 409 for case variants. The two synthetic accounts and one family remain. Both test categories were deleted through their respective routes. Transaction usage remains pending until Task 6.4.

The owner accepted Task 5.5 and authorized Task 5.6 on 2026-12-28.

### Task 5.6 — Technical acceptance (2026-12-28)

Clean Maven verification passed all 363 isolated tests, including 89 category and access adapter cases, with zero failures, errors or skips. jdeps confirmed only java.base and category and shared domain dependencies in the category core. Packaged startup validated V1–V3 without applying migrations.

- FR04–05 — Two accounts created same-name personal categories before joining any family. Income and expense names coexisted. Filtering, retrieval, updates and deletion succeeded. Missing authentication returned 401, invalid type returned 400 and foreign reads, updates and deletes returned 404.
- FR15 — Two families used the same name independently. A member created a category and both roles updated it without changing its author. Membership removal immediately blocked reads and mutations with the original token. Wrong parents and mixed scopes returned 404. Archived reads succeeded and all three write operations returned 409.
- BR09 and BR19 — Concurrent case variants produced one 201 and one 409 in each scope. PostgreSQL reported both scoped name indexes and both composite keys valid, owner checks validated and the identity trigger enabled.
- BR10–11 — Unit tests cover referenced categories in both scopes using simulated usage. V3 has no transaction table. Task 6.4 must replace the temporary reader, add restrictive foreign keys and verify live reference conflicts before transaction writes are enabled.

Manual checks retained two synthetic accounts, two families, membership and invitation history and one category in the archived family. Only categories created during this check were deleted.

| Pending task and objective | Depends on | Scope and deliverable | Unit tests | Manual verification | Acceptance |
|---|---|---|---|---|---|
| [x] 5.1 — Category domain | 4.7 | Define shared scope, type and category invariants | Exclusive owners, trim and length | Review invalid combinations | One model covers both contexts |
| [x] 5.2 — Personal category use cases | 5.1 | Deliver private CRUD and usage ports | Duplicate, foreign, missing and referenced | Trace with no memberships | Private CRUD independent of families |
| [x] 5.3 — Family category use cases | 5.2 | Add family CRUD and access checks | Two families, removed member and archive | Compare permission matrix | Only authorized changes succeed |
| [x] 5.4 — Persistence and database constraints | 5.3 | Migrate owner checks and uniqueness, implement Panache adapters | Mapping and duplicate translation | Race case variants in PostgreSQL | Unique per owner and type |
| [x] 5.5 — REST endpoints | 5.4 | Expose both CRUD sets and type filter | DTOs, path and status mapping | Try private and nested CRUD | Foreign IDs hidden and invalid input rejected |
| [x] 5.6 — Technical acceptance | 5.5 | Record FR04–05 and FR15 checks | Run usage and ownership suite | Verify scope indexes and isolation | Record pending real usage check for 6.4 |

## Phase 6 — Transactions

The owner accepted Phase 5 and authorized Task 6.1 on 2026-12-28.

Task 6.1 verification (2026-12-28) — Clean Maven verification passed 391 tests, including 28 new isolated cases. Manual checks accepted 99999999999999999.99 and an inclusive leap-day range and rejected zero, 0.001 and 100000000000000000. Tests cover BR03–08, BR14 and immutable authorship under BR19. jdeps showed only java.base and shared domain dependencies. Category compatibility uses supplied facts. Trusted lookups and authorization remain pending.

The owner accepted Task 6.1 and authorized Task 6.2 on 2026-12-28.

Task 6.2 verification (2026-12-28) — Clean Maven verification passed 416 tests, including 25 new isolated cases. Tests covered personal CRUD, category ownership and type compatibility, foreign and family records, inclusive AND filters, empty pages, size bounds and all four sort orders. Reviewed defaults of page 0, size 20 and date descending with ascending UUID ties. jdeps confirmed only java.base and transaction and shared core dependencies. Repository and category lookups used mocks. Database ordering and isolation remain to be verified with persistence.

The owner accepted Task 6.2 and authorized Task 6.3 on 2026-12-28.

Task 6.3 verification (2026-12-28) — Clean Maven verification passed 429 tests, including 13 new isolated cases. Reviewed family CRUD, category and parent isolation, filters, page validation and archive restrictions. The departure walkthrough used the family authorization use case with mocked storage. The former author lost access, the current owner could edit without changing the creator or family and could delete the record. Losing ownership revoked override rights. jdeps confirmed transaction core independence. Live database locking, persistence and HTTP verification remain pending.

The owner accepted Task 6.3 and authorized Task 6.4 on 2026-12-28.

Task 6.4 verification (2026-12-28) — Clean Maven verification passed 448 isolated tests, including 19 new cases. Packaged startup applied V4 and validated Hibernate mappings. Restart required no migration. PostgreSQL reported all six transaction indexes valid, including the primary key.

- Rollback-only SQL rejected mixed and foreign owners, cross-scope references, incompatible category types, zero amounts and author changes. Both scopes allowed category renames, rejected referenced deletion and type changes and allowed both after the last reference was removed.
- Manual use-case calls with live adapters inside a rolled-back transaction exercised personal and family creation, filtered paging, updates, deletion and usage checks. Each filtered page counted one match. Usage changed from true to false after deletion. Separate calls returned IN_USE for personal category deletion and family category retyping.
- HTTP routes, concurrent authorization checks and full transaction acceptance remain pending.

The owner accepted Task 6.4 and authorized Task 6.5 on 2026-12-28.

Task 6.5 verification (2026-12-28) — Clean Maven verification passed all 473 isolated tests, including 25 new HTTP adapter cases. Packaged Quarkus against PostgreSQL verified both collections, creation with Location, detail, update, deletion, combined inclusive filters, amount ordering, stable date ties across pages, empty pages and out-of-range page totals. Invalid requests returned 400, missing authentication 401, missing categories and deleted entries 404, and referenced category deletion 409. The test transactions and categories were removed through the API. One synthetic account and family remain. Task 6.6 is pending.

The owner accepted Task 6.5 and authorized Task 6.6 on 2026-12-28.

Task 6.6 verification (2026-12-28) — Clean Maven verification passed 479 isolated tests, including six new cases for forged identity fields and author access through a mismatched parent. The review confirmed that membership is reread under the family lock and the same transaction covers authorization and mutation.

- Packaged HTTP checks returned 400 for forged ownership fields, 403 for unauthorized mutations by current members and 404 for inaccessible personal entries, wrong parents and cross-scope categories. Query parameters could not grant owner privileges.
- PostgreSQL confirmed both requests queued behind the same family row lock. Removal first returned 204 and the waiting edit returned 404 without changing the record. Edit first returned 200 and removal returned 204. Only the authorized edit persisted. After each removal the original token received 404 for read, edit and delete.
- An owner edit retained the departed author, family and category. After transfer the former owner received 403 and the new owner could edit and delete. Archived reads returned 200 and writes returned 409.
- An interrupted manual run and the completed retry retained six synthetic accounts, four families, four categories and three transactions in the development database, plus membership and invitation history. No pre-existing records were changed.

The owner accepted Task 6.6 and authorized Task 6.7 on 2026-12-28.

### Task 6.7 — Technical acceptance (2026-12-28)

Clean Maven verification passed all 479 isolated tests with zero failures, errors or skips. jdeps confirmed that the transaction core depends only on java.base and transaction and shared core packages. Packaged startup validated V1–V4 without applying migrations. PostgreSQL reported all six transaction indexes valid.

- FR06–07 — Two synthetic users kept independent personal records. Income and expense creation, listing, retrieval, updates and deletion passed. Foreign reads, mutations and category associations returned 404. Malformed input, invalid amounts and mismatched types returned 400 without changing the original entry.
- FR08 and FR16 — Personal and family lists combined category, type and inclusive date filters, included both month boundaries and sorted amounts in both directions. Three single-item pages preserved ascending UUID order for tied dates. An out-of-range page retained the totals and an empty month returned zero totals.
- FR16 — An active member created an entry and could not edit another author's entry (403). An owner edit preserved the member's authorship. Task 6.6 records both orderings of the removal and edit race, immediate revocation, transfer and archive checks.
- BR10–11 — Both scopes permitted renaming a used category and rejected retyping and deletion (409). Deletion stayed blocked with one remaining reference. After the last reference was removed, retyping and deletion succeeded.
- Rollback — In each scope a forced category type violation rolled back the preceding description edit in the same PostgreSQL subtransaction. All SQL fixtures were rolled back. HTTP checks removed only the categories and transactions created for this run. Two synthetic accounts, one family and associated membership and invitation history remain.

No blocking defects were found. Phase 6 owner acceptance remains pending.

| Pending task and objective | Depends on | Scope and deliverable | Unit tests | Manual verification | Acceptance |
|---|---|---|---|---|---|
| [x] 6.1 — Transaction domain | 5.6 | Deliver transaction, Money and DateRange | Precision, limits, description, dates and immutable author | Trace boundary examples | BR03–08 and BR14 modeled |
| [x] 6.2 — Personal transaction use cases | 6.1 | Implement CRUD, category lookup, AND filters and stable paging | Foreign category, mismatch, sort and bounds | Review defaults and tie breaker | Private scope propagated on every call |
| [x] 6.3 — Family transaction use cases | 6.2 | Implement scoped CRUD with author checks | Owner override, former author, archive | Walk through departed author's record | History retained and scope fixed |
| [x] 6.4 — Persistence and database constraints | 6.3 | Migrate transactions, paired FKs and indexes, wire real category usage before writes | Mapper and conflict translation | Try mismatched FKs, referenced deletion and type change | Database rejects incompatible and in-use changes |
| [x] 6.5 — REST endpoints | 6.4 | Deliver private and family CRUD and pages | Filters and error mappings | Check both paths and empty pages | Stable results match contract |
| [x] 6.6 — Authorization and ownership validation | 6.5 | Audit nested scope and atomic permission checks | Forged author and wrong parent | Race removal against edit | No unauthorized mutation |
| [x] 6.7 — Technical acceptance | 6.6 | Record FR06–08 and FR16 evidence | Run CRUD regressions | Recheck category use, rollback and pagination | Both contexts and usage constraints verified |

## Phase 7 — Saving Pots

The owner accepted Phase 6 and authorized Task 7.1 on 2026-12-28.

Task 7.1 verification (2026-12-28) — Clean Maven verification passed all 511 isolated tests, including 32 new domain cases. Manual Java checks confirmed that BRL 0.00 opens without a movement and BRL 100.00 produces a single movement from zero with a +100.00 delta. Tests covered identity, timestamps, names, nonnegative balances, optional positive targets, precision, magnitude, unchanged balances and signed changes. jdeps showed only java.base and the shared domain. Family authorization, name uniqueness, management operations and persistence remain pending.

The owner accepted Task 7.1 and authorized Task 7.2 on 2026-12-28.

Task 7.2 verification (2026-12-28) — Clean Maven verification passed 526 isolated tests, including 15 new cases. Both current roles managed active pots. Tests covered membership revocation, family boundaries, archived reads, rejected writes, reserved names, stale versions and preservation of balances, goals and authorship. Creation passes the pot and optional opening movement together. jdeps confirmed only java.base and saving pot and shared domain dependencies. Storage was mocked. Database uniqueness, atomic writes and optimistic locking remain pending.

The owner accepted Task 7.2 and authorized Tasks 7.3–7.8 in sequence on 2026-12-28.

Task 7.3 verification (2026-12-28) — Clean Maven verification passed 532 isolated tests. The opening, 100 → 150 → 120 trace and a subsequent correction preserved signed history. Unchanged balances skipped persistence. Tests covered stale versions, invalid amounts, archive, history isolation and backdating.

Task 7.4 verification (2026-12-28) — Clean Maven verification passed 536 isolated tests. Set, change, clear and combined rename checks passed. BRL 100 against targets of 300, 100 and 80 yielded 33.33%, 100.00% and 125.00%. Goal-only changes preserved balances and did not append movements.

Task 7.5 verification (2026-12-28) — Clean Maven verification passed 541 isolated tests. Packaged startup migrated to V5. Rollback-only checks using a temporary non-superuser with table DML privileges rejected movement edits and deletes, unpaired changes, invalid balances, goals, deltas, reactivation and reuse of archived names. The role and fixtures were rolled back.

Task 7.6 verification (2026-12-28) — Clean Maven verification passed 545 isolated tests. Manual CDI calls with unused-bean removal disabled raced two writers against version 1. One produced version 2, the other returned STALE_VERSION. A forced duplicate movement ID rolled back a flushed balance change. Balance 150.00, version 2 and both history rows remained intact. One synthetic account, family and pot remain.

Task 7.7 verification (2026-12-28) — Clean Maven verification passed 562 isolated tests. All seven packaged routes ran against V5. The 100 → 150 → 120 trace returned +50 and −30. Unchanged balance returned 204, stale and archived writes returned 409 and malformed input returned 400. Combined PATCH, goal omission and clearing preserved three movements. One synthetic account, family and archived pot remain.

Task 7.8 verification (2026-12-28) — Clean Maven verification passed 562 isolated tests. FR17–19 passed. Two synthetic users in two families exercised parent isolation, rename, optional goals, removal and both archive states. An equal-version HTTP race returned one 201 and one 409. The zero opening had empty history. Signed movements +100, +50, −30 and +5 reconciled to 125.00. Goals reached 100% and 250% before clearing. Unchanged and goal-only writes appended nothing. All four stored pots reconciled against nine movements with no broken links. The transaction count stayed at three. This check retained two accounts, two families, two pots and four movements. V1–V5 validated. jdeps found only java.base and saving pot and shared domain dependencies in the core.

| Pending task and objective | Depends on | Scope and deliverable | Unit tests | Manual verification | Acceptance |
|---|---|---|---|---|---|
| [x] 7.1 — Saving pot domain | 6.7 | Define reserve and immutable movement models | Zero, negative, precision and name | Trace opening examples | Only valid balances accepted |
| [x] 7.2 — Saving pot management use cases | 7.1 | Implement create, list, detail, rename and archive | Archived names and family boundaries | Inspect role scenarios | Both roles manage active pots only |
| [x] 7.3 — Balance update and movement use cases | 7.2 | Calculate signed changes and expose history | Opening, increases, withdrawals, corrections and no-op | Trace 100 to 150 to 120 | Only +50 and −30 follow opening |
| [x] 7.4 — Optional financial goals | 7.3 | Set, change, remove and compute goals | Absent, invalid, reached and exceeded | Check uncapped examples | Goal changes never append movements |
| [x] 7.5 — Persistence and Flyway migrations | 7.4 | Map versioned pots and append-only movements | Mapping and constraint errors | Migrate and attempt invalid balances and history edits | Constraints and history protection verified |
| [x] 7.6 — Transaction and concurrency control | 7.5 | Wrap version checks and paired writes atomically | Mock stale and append failures | Race writers and force rollback | One winner and no partial writes |
| [x] 7.7 — REST endpoints | 7.6 | Expose seven pot operations and signed receipts | Version, input and error mapping | Check history, archive and stale responses | Correct deltas and 409 conflicts |
| [x] 7.8 — Technical acceptance | 7.7 | Record FR17–19 findings | Run pot regressions | Reconcile history and transaction counts | Balances traceable without cash-flow effects |

## Phase 8 — Reports

Task 8.7 — Technical acceptance passed on 2026-12-29 with 596 isolated tests. FR09–11 and FR20–22 were checked against packaged Quarkus and PostgreSQL. Personal income 4500 and expenses 1850 yielded 2650. Two authors contributed 60 and 40 to family expenses of 100. The departing member retained 55 in personal expenses including 40 restricted and 15 visible. All five family routes returned 404 with the original token. Remaining members could read archived history. A 100 increase and 30 withdrawal reconciled to 70. An archived pot worth 15 contributed zero active balance. December and January separated 0.30 and 0.29 correctly. Synthetic data was retained.

Task 8.6 — 596 tests passed. Split controller paths after manual checks detected route shadowing. All seven authenticated routes returned expected empty and populated values after correction. Invalid and missing months returned 400 and missing authentication returned 401.

Task 8.5 — 593 tests passed. Independent SQL matched both personal expense groups (20 and 10) and all five pot balances. PostgreSQL used saving_pot_history and scanned three transactions. Existing V2–V5 indexes cover scope and time filters.

Task 8.4 — Clean verification passed 590 isolated tests. Reconciled the 100 → 150 → 120 fixture with 50 in increases and 30 in withdrawals. Reviewed active-only totals, archived history, UTC bounds and denied access. All Tasks 8.2–8.4 checks used application projections. No SQL or HTTP verification was performed.

Task 8.3 — Clean verification passed 583 tests. Compared mocked family balances of 9.00 and −10.00. Both category types require current access and exclude personal subtotals. Multi-author selection and private row exclusion remain database checks.

Task 8.2 — Clean verification passed 578 tests. Traced one consolidated monthly read per actor and a 10.00 expense total with 1.00 visible and 9.00 restricted. Duplicate groups and unreconciled totals fail closed. Row ownership and membership filtering require later SQL verification.

On 2026-12-28 the owner accepted Phase 7 and authorized Task 8.1. Clean Maven verification passed 572 isolated tests, including 10 new report tests. jdeps found only java.base and the shared domain in the reporting core. BR26 field review confirmed that the approved restrictedTotal carries only an amount. Visible rows contain category IDs and names, so future queries must exclude restricted rows before projection. Database and HTTP verification belong to later tasks.

| Pending task and objective | Depends on | Scope and deliverable | Unit tests | Manual verification | Acceptance |
|---|---|---|---|---|---|
| [x] 8.1 — Reporting application contracts | 7.8 | Define query ports and exact result models | Month bounds, empty and negative totals | Review BR26 disclosure fields | No persistence types in core |
| [x] 8.2 — Personal financial reports | 8.1 | Combine private and authored family aggregates | Former member and duplicate prevention | Trace overlapping activity | No restricted metadata or foreign rows |
| [x] 8.3 — Family financial reports | 8.2 | Compute monthly and both category breakdowns | Multiple authors and private exclusion | Compare two family totals | Each selected entry counted once |
| [x] 8.4 — Saving pot reports | 8.3 | Provide active totals, goals and balance evolution | Increases, withdrawals and archived history | Reconcile sample movements | Reserves separate from cash flow |
| [x] 8.5 — PostgreSQL aggregation queries | 8.4 | Implement bound scoped SQL and indexes | Projection mapping and zero defaults | Compare SQL sums and query plans | Exact totals without join duplication |
| [x] 8.6 — REST endpoints | 8.5 | Expose two individual and five family report routes | Month, range and response validation | Exercise empty and populated reports | All seven contracts verified |
| [x] 8.7 — Authorization and technical acceptance | 8.6 | Record FR09–11 and FR20–22 checks | Run isolation regressions | Revoke membership with live token | Only permitted historical aggregates survive |

## Phase 9 — Quality and Documentation

Task 9.7 (2026-12-30) — MVP technical acceptance passed. Clean Maven verification ran 599 unit tests with zero failures, errors or skips. jdeps confirmed inward core dependencies. Manual evidence follows below. The owner subsequently granted acceptance on 2026-12-30.

Task 9.6 (2026-12-30) — Updated setup, schema inspection, Swagger usage and implementation status without changing business rules. Ran the PowerShell examples on an alternate local port with synthetic data. Registration returned 201, login returned 200 with no-store and 1800 seconds, the profile matched the new UUID and an empty month returned zero. The current full suite contains 599 tests.

Task 9.5 (2026-12-30) — 122 controller, reader and mapper tests passed. Development Swagger returned 200. The document contained 50 operations, 48 bearer requirements, five required month parameters and Problem Details schemas for all documented errors. Fixed six action statuses, scalar filters and the saving pot PATCH schema. Clean packaging restored missing resources after dev mode. Both documentation routes returned 404 in the packaged application.

Task 9.4 (2026-12-30) — Clean verification passed 599 isolated tests in 58 classes. Added controller assertions for restricted totals, authenticated family selection and signed withdrawal mapping. No skipped cases. The mapping below describes behavioral evidence, not measured line coverage. SQL, CDI, HTTP routing, token enforcement and races also require manual checks.

Task 9.3 (2026-12-30) — 414 targeted tests passed. Reviewed ownership constraints, partial unique indexes, category foreign keys and version guards. Existing V1–V5 and all indexes were valid. No owner or movement reconciliation failures. In a separate database, duplicate invitation and equal-version balance races each produced 201 and 409. An inconsistent append rolled back its preceding update to 30.00 at version 2 with two movements. Movement edits failed.

Task 9.1 architectural review (2026-12-30) — Clean Maven verification passed all 596 tests, including 209 in application.usecase packages. Class-level jdeps analysis of 14 application and domain directories found only java.base and project core dependencies. ADR 001 package boundaries hold. All 49 controller use case contracts have CDI producers. Family authorization is assembled separately for consuming features. Reviewed ADRs 002–004 against scoped ownership, family access ports and the atomic saving pot balance and movement write. Write boundaries remain in infrastructure. No blocking finding.

The saving pot PATCH route uses the transactional UpdateSavingPot contract. The separate RenameSavingPot wrapper currently serves tests only. The architecture table now lists the production contract and the previously omitted FamilyReportAccess port.

Task 9.2 security review (2026-12-30) — Clean verification passed 596 tests including rejection and redaction cases. Reviewed BCrypt input limits, dummy verification, external HS256 keys, issuer and audience checks, UUID subjects, strict expiration, default-deny routes and current family permissions. No blocking disclosure was observed.

With two synthetic users and two families, packaged HTTP checks returned identical 401 problems for unknown users and incorrect passwords, Bearer challenges for missing and invalid tokens, 400 for oversized input, 403 for member archive and 409 for an archived write. Four mismatched parent references returned 404. The same token received 200 on five family reads before leaving and 404 afterward. The local application log contained no sampled passwords, tokens, signing key or BCrypt hash patterns. This check excluded external logging systems. Synthetic records remain in PostgreSQL. The temporary signing key was removed.

| Pending task and objective | Depends on | Scope and deliverable | Unit tests | Manual verification | Acceptance |
|---|---|---|---|---|---|
| [x] 9.1 — Architectural review | 8.7 | Audit ADRs, CDI and transaction boundaries | Run use-case regressions | Inspect jdeps and wiring | Core remains independent |
| [x] 9.2 — Security review | 9.1 | Audit credentials, JWT, permissions and Problem Details | Run rejection and redaction cases | Check revocation, nested IDs and logs | No unauthorized disclosures |
| [x] 9.3 — Data integrity review | 9.2 | Audit constraints, indexes and versions | Run conflict and rollback cases | Check migrations, races and rollback | History and ownership remain consistent |
| [x] 9.4 — Unit test quality review | 9.3 | Map tests to requirements and close gaps | Run clean verification | Review assertions and count | Record passing count and coverage limits |
| [x] 9.5 — OpenAPI documentation | 9.4 | Document bearer scheme, operations and errors | Run controller tests | Compare dev Swagger and packaged exposure | Docs match implemented API and remain dev-only |
| [x] 9.6 — Final documentation | 9.5 | Refresh README, contracts and evidence | Check recorded suite results | Follow setup with synthetic data | Examples reproducible and accurate |
| [x] 9.7 — MVP acceptance | 9.6 | Publish final acceptance record | Run full unit suite | Execute complete manual checklist | Definition of Done met and blockers resolved |

## Manual MVP acceptance script
V1–V5 applied on an empty database in the existing Compose volume. Restart validated five rows and preserved A's 4500 income and 1850 expenses. B's 100 expense remained separate. All seven cross-account attempts returned 404. CRUD deletion used only a disposable synthetic entry and category.

A joined two families. Duplicate invitations returned 201 and 409. A member edited their own entry but received 403 on the owner's. After departure the same token received 404. A retained 1865 in expenses including 15 restricted. Family expenses remained 45. Transfer, removal, cancellation and archived reads passed.

The reserve trace was 100 → 120 → 90. Goal changes added no movements. Equal-version writes returned 201 and 409. An inconsistent SQL append rolled back the preceding update in a PostgreSQL subtransaction, preserving version 5, balance 90 and three movements. Archive excluded 90 from active reserves and kept the name reserved. Family expenses stayed at 45. Both review databases retain synthetic records.

Use two distinct synthetic accounts A/B (never real financial data).

- [x] Start PostgreSQL and the application on a clean development database; confirm Flyway succeeds.
- [x] Register A/B; duplicate normalized email returns 409.
- [x] Login successfully; invalid password and absent/expired token return 401.
- [x] A and B each create categories with the same name; duplicates within A/type return 409.
- [x] A creates income 4500.00 and expenses 250.00 and 1600.00 in the same month; B creates different transactions.
- [x] Verify A's monthly totals (4500.00, 1850.00, 2650.00) and category report; verify B's entries never appear.
- [x] Verify filters, pagination, sorting, empty month and date boundaries.
- [x] Verify invalid amounts, malformed inputs and mismatched category type return 400.
- [x] B attempts to get, update, delete and associate A's category/transaction IDs; expect 404 and no data changes.
- [x] A attempts to delete/change type of a used category; expect 409; after deleting referencing transactions, confirm allowed operation.
- [x] Restart application with preserved volume and verify data persists.
- [x] Confirm OpenAPI, errors, logs and responses reveal no secrets.

- [x] Add synthetic C. Join A to two families, race duplicate invites, accept and decline, transfer ownership, remove and leave. Retry with existing tokens and mismatched nested IDs.
- [x] Exercise member and owner edits, category isolation, archive cancellation and read-only history. Reconcile overlapping individual and family reports before and after departure.
- [x] Verify pot opening, corrections, optional goals, immutable history and archived names. Race equal versions and force a failed append. Check rollback, active totals and unchanged cash flow.

## Unit test coverage checklist
| Requirements | Representative unit evidence |
|---|---|
| FR01–03, BR01–02 | RegisterUserTest, LoginTest, UserControllerTest, SmallRyeAccessTokenIssuerTest |
| FR04–05, FR15, BR09–12 | PersonalCategoryUseCasesTest, FamilyCategoryUseCasesTest, CategoryPersistenceAdapterTest |
| FR06–08, FR16, BR03–08, BR14, BR19–20 | MoneyTest, TransactionQueryTest, PersonalTransactionUseCasesTest, FamilyTransactionUseCasesTest |
| FR11–14, BR15–18 | AuthorizeFamilyAccessTest, FamilyInvitationUseCasesTest, FamilyMembershipUseCasesTest, FamilyGroupAccessTest |
| FR17–19, BR21–25 | SavingPotBalanceTest, SavingPotGoalTest, SavingPotConcurrencyTest, SavingPotPersistenceTest |
| FR09–10, FR20–22, BR13, BR26–27 | PersonalReportsTest, FamilyReportsTest, SavingPotReportsTest, ReportControllerTest, PostgresReportQueryTest |

- [x] User and email validation, normalization and equality.
- [x] Duplicate email detection during registration.
- [x] Login use-case success and failure with mocked output ports.
- [x] Issued token signature, claims and expiration metadata.
- [x] Inbound token expiry and claim validation as isolated tests permit.
- [x] Money precision, positivity, magnitude; date range ordering.
- [x] Category uniqueness, ownership and in-use conflicts.
- [x] Personal transaction CRUD, type/owner compatibility, filtering and pagination validation.
- [x] Family transaction CRUD, type/owner compatibility, filtering and pagination validation.
- [x] Reports: month boundaries, zero totals, negative net result, exact decimals and acting user forwarding.

No automated integration tests are planned. Manual results do not replace production security assessment.

## Definition of Done
- [x] All FRs and BRs implemented and traceable to unit tests/manual checks.
- [x] Core layers independent of frameworks; dependencies point inward.
- [x] Unit suite passes and manual acceptance checks recorded.
- [x] Data ownership enforced at every entry point and appropriate database constraints.
- [x] Migrations work on an empty development database.
- [x] README and API documentation reflect actual behavior.
- [x] No secrets or personal test data committed.
