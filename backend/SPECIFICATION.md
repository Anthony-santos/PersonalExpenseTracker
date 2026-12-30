# Personal Expense Tracker — Specification 2.0

Specification 2.0 defines the MVP contracts. See BACKLOG.md for implementation and verification status.

## 1. Scope

The owner accepted backend Phase 9 and the completed backend MVP on 2026-12-30. This document remains the authority for the 50 API operations and all business rules. [Frontend Specification 1.0](../frontend/SPECIFICATION.md) governs a separate client and does not change these contracts.

Users can manage private BRL finances independently of any family. They can also join multiple families, explicitly record shared activity and maintain shared reserves with optional financial goals. Individual reporting includes the user's own contributions to family transaction activity.

Outside the backend MVP are a frontend, refresh tokens, password recovery, email verification, account deletion, personal or family budgets, standalone goals, automatic recurring transactions, scheduled contributions, automatic expense splitting, credit cards, wallets, banking integrations, real transfers, CSV import/export, multiple currencies, exchange conversion, individual stakes in pots, mandatory goal deadlines, email or push notifications, reactivation, microservices and event-driven infrastructure.

## 2. Functional requirements

| ID | Requirement |
|---|---|
| FR01 | Register a user with name, email and password. |
| FR02 | Log in using email and password; receive a JWT access token. |
| FR03 | Retrieve the authenticated user's own profile. |
| FR04 | Create a personal income or expense category. |
| FR05 | List, retrieve, update and delete personal categories. |
| FR06 | Create an income or expense associated with a personal category. |
| FR07 | List, retrieve, update and delete personal transactions. |
| FR08 | Filter transactions by date range, category and type; paginate the list. |
| FR09 | Retrieve a monthly financial summary. |
| FR10 | Retrieve monthly expenses grouped by category. |
| FR11 | Isolate personal and family data by validated identity and authorized scope. |
| FR12 | Create, list, retrieve, update and archive families. |
| FR13 | Invite registered users, list received invitations and accept or decline them. |
| FR14 | List members, remove members, leave and transfer ownership. |
| FR15 | Manage family income and expense categories. |
| FR16 | Create, read, filter, paginate, update and delete family transactions. |
| FR17 | Create, list, retrieve, rename and archive shared saving pots. |
| FR18 | Set, change or clear an optional goal and compute progress and remaining amount. |
| FR19 | Set balances and retrieve immutable signed movement history. |
| FR20 | Consolidate family monthly results and both income and expenses by category. |
| FR21 | Report on family reserves, movements, goals and balance evolution. |
| FR22 | Include authored family activity in individual aggregates even after departure. |

## 3. Non-functional requirements

- NFR01: Java 21, Quarkus (imperative JVM application), Clean Architecture and framework-independent domain/application layers.
- NFR02: BCrypt password hashing; signed HS256 JWT access tokens issued and validated through SmallRye JWT in outer adapters.
- NFR03: Authenticated financial endpoints with resource-level authorization.
- NFR04: Exact decimal arithmetic and database constraints.
- NFR05: Standardized Problem Details errors without secrets or stack traces.
- NFR06: Unit tests for business rules and use cases; manual end-to-end API verification.
- NFR07: Versioned Flyway migrations, PostgreSQL and local Docker Compose.
- NFR08: OpenAPI/Swagger documentation.
- NFR09: Externalized credentials and secrets; HTTPS required outside local development.

- NFR10 — Enforce current access on every scoped operation, including nested and aggregate queries.
- NFR11 — Preserve authorship and history, enforce optimistic pot concurrency and roll back failed writes atomically.
- NFR12 — Aggregate in PostgreSQL with bound parameters and indexed scope filters. Use BigDecimal and NUMERIC(19,2) for BRL amounts.

## 4. Domain model

Identifiers are UUIDs; timestamps are UTC Instants; transaction dates are LocalDate values.

| Entity | Fields |
|---|---|
| User | id, name, email (normalized), passwordHash, createdAt |
| FamilyGroup | id, name, createdBy, createdAt, updatedAt, status (active or archived) |
| FamilyMember | id, familyGroupId, userId, role (OWNER or MEMBER), joinedAt, optional leftAt |
| FamilyInvitation | id, familyGroupId, invitedUserId, invitedBy, status (pending, accepted, declined or cancelled), createdAt, optional respondedAt |
| Category | id, scope, userId, familyGroupId, name, type (INCOME or EXPENSE), createdBy, createdAt |
| Transaction | id, scope, userId, familyGroupId, categoryId, description, amount (BigDecimal), type, date, createdBy, createdAt, updatedAt |
| SavingPot | id, familyGroupId, name (String), currentBalance (BigDecimal), optional targetAmount (BigDecimal), createdBy, createdAt, updatedAt, status (SavingPotStatus, active or archived) |
| SavingPotMovement | id, savingPotId, previousBalance, newBalance, amountChanged (all BigDecimal), optional description (String), createdBy, createdAt |

Identifiers including authors and inviters are UUIDs. One category model and one transaction model share a financial scope. PERSONAL requires only userId and FAMILY requires only familyGroupId as owner. A family owner is a member with administrative rights. The family itself owns shared records. Persistence tracks a pot version separately from domain annotations.

Value objects: Money (positive, at most two fractional digits, within NUMERIC(19,2)); Email (normalized with trim and Locale.ROOT lowercase); DateRange (optional inclusive bounds, ordered when both provided).

## 5. Business rules

| ID | Rule |
|---|---|
| BR01 | Normalized emails are unique. |
| BR02 | Passwords are never stored in plaintext or returned. |
| BR03 | Every transaction has exactly one owner. |
| BR04 | Its category must belong to its owner. |
| BR05 | Transaction amounts must be strictly positive. |
| BR06 | Amounts must have at most two fractional digits and fit NUMERIC(19,2). |
| BR07 | Valid types are INCOME and EXPENSE. |
| BR08 | Transaction and category types must match. |
| BR09 | Trimmed category names are case-insensitively unique per owner and type. |
| BR10 | A category referenced by transactions cannot be deleted. |
| BR11 | A referenced category cannot change type. |
| BR12 | A user cannot read or modify another user's private resources. |
| BR13 | Individual reports include private entries and authored family entries. Family reports include only that family's transactions. |
| BR14 | A start date cannot be after the end date. |
| BR15 | A user may belong to multiple families. Each active family has one or more members and exactly one owner, initially its creator. Transfer ownership to another active member before leaving as owner. |
| BR16 | Other members join only by accepting their own pending invitation. For each family and user allow at most one active membership and one pending invitation. |
| BR17 | Departure or removal immediately revokes family access. Preserve membership history, records and original authors. Only the aggregate exception in BR26 survives. |
| BR18 | Archiving a family cancels pending invitations atomically and freezes all modifications. Remaining authorized members retain historical read access. No reactivation. |
| BR19 | Sharing requires explicit family creation of the record. Scope, owner and original author are immutable. Category and transaction must match in scope, specific owner and type. |
| BR20 | Apply the permission matrix below to current membership and resource state on every operation. |
| BR21 | Pots belong to one family. Require a nonblank name unique case-insensitively across all its pots, including archived ones. Archived pots are read-only forever. |
| BR22 | Initial and subsequent balances are nonnegative. A positive opening balance records a movement from zero. A zero opening, unchanged balance or goal change alone records none. |
| BR23 | Derive signed amountChanged as newBalance minus previousBalance. Allow decreases. Store both balances, optional description, actor and server time. No backdating, editing or deleting movements. Corrections require a new movement. |
| BR24 | Reject stale versions. Commit pot changes and any movement together or neither. No automatic income, expense or transfer results. |
| BR25 | An optional target must be positive. Allow overfunding. Progress is currentBalance / targetAmount × 100 without capping. Remaining amount is max(targetAmount − currentBalance, 0). Both are inapplicable without a target. |
| BR26 | After leaving, only personal aggregates of the caller's authored activity remain accessible. Exclude family details, restricted category metadata, other members' records, family reports and pots. |
| BR27 | Count each transaction once per report. Individual and family views overlap and cannot be summed as independent records. Keep reserves separate. |

Registration requires a trimmed name of 1–100 Unicode code points, a valid email of at most 254 characters and a nonblank password of at least 12 Unicode code points and at most 72 UTF-8 bytes. Login preserves password whitespace and omits the registration minimum. Require category names of 1–100 characters and trimmed transaction descriptions of 1–255 characters. Date is mandatory; future dates are allowed as recorded entries. Zero transaction amounts are rejected, but report totals may be zero or negative (net balance).

### Family permission matrix

| Operation in an active family | Authorized actor |
|---|---|
| Read family, members, categories, transactions, reports, pots and history | Active MEMBER or OWNER |
| Create and update categories, delete unused categories | Active MEMBER or OWNER subject to BR09–BR11 |
| Create transactions | Active MEMBER or OWNER |
| Edit or delete transactions | Active original author or current OWNER, including owner action on departed authors' entries |
| Create, rename, set goals, update balances or archive active pots | Active MEMBER or OWNER |
| Change family information, invite, remove members, transfer ownership or archive family | OWNER only |
| Leave | Active MEMBER after any necessary transfer |
| List received invitations and respond to pending invitations | Invited user only |

Any authenticated user can create a group and list their own groups. Archived state overrides write permissions. Private CRUD is restricted to the personal owner.

## 6. REST API contract

Base path: `/api/v1`. JSON request and response bodies. All routes except registration and login require `Authorization: Bearer <token>`.

| Method | Path (relative to base) | Request / query | Success |
|---|---|---|---|
| POST | /auth/register | name, email, password | 201 UserResponse |
| POST | /auth/login | email, password | 200 TokenResponse |
| GET | /users/me | — | 200 UserResponse |
| POST | /categories | name, type | 201 CategoryResponse |
| GET | /categories | optional type | 200 array |
| GET | /categories/{id} | UUID path | 200 CategoryResponse |
| PUT | /categories/{id} | name, type | 200 CategoryResponse |
| DELETE | /categories/{id} | UUID path | 204 |
| POST | /transactions | description, amount, type, categoryId, date | 201 TransactionResponse |
| GET | /transactions | filters and pagination below | 200 TransactionPage |
| GET | /transactions/{id} | UUID path | 200 TransactionResponse |
| PUT | /transactions/{id} | description, amount, type, categoryId, date | 200 TransactionResponse |
| DELETE | /transactions/{id} | UUID path | 204 |
| GET | /reports/monthly | required month (YYYY-MM) | 200 MonthlySummary |
| GET | /reports/categories | required month (YYYY-MM) | 200 CategoryReport |

PUT replaces all mutable fields. Resource creation responses with a detail route include a Location header pointing to the retrievable resource (registration may point to /users/me, accessible after login). Never accept owner or author fields. Path IDs select resources subject to authorization. Login and profile return Cache-Control: no-store. Reject malformed UUIDs and invalid enum/date values. DELETE returns no body.

### Payload examples

Registration:
```json
{"name":"Demo User","email":"demo@example.com","password":"example-password-only"}
```

UserResponse: id, name, email, createdAt. Never include passwordHash.

TokenResponse:
```json
{"accessToken":"<signed JWT>","tokenType":"Bearer","expiresIn":1800}
```

Category request:
```json
{"name":"Groceries","type":"EXPENSE"}
```
CategoryResponse: id, name, type, createdAt.

Transaction request:
```json
{
  "description":"Grocery shopping",
  "amount":250.00,
  "type":"EXPENSE",
  "categoryId":"c00e7f60-6f9a-4b92-aad0-214738cdb120",
  "date":"2026-12-23"
}
```
TransactionResponse adds id, createdAt, updatedAt.

Transaction filters: optional type, categoryId, startDate and endDate (ISO dates, inclusive); combine with AND. A supplied categoryId must belong to the selected owner and scope, else 404. Page defaults to 0; size defaults to 20 and must be 1–100. Sort supports date or amount with asc/desc, defaults to date,desc; use id as a deterministic tie-breaker.

```http
GET /api/v1/transactions?type=EXPENSE&startDate=2026-12-01&endDate=2026-12-31&page=0&size=20&sort=date,desc
```

TransactionPage: items (array of TransactionResponse), page, size, totalElements, totalPages. Empty result is a successful empty page.

### Reports

```http
GET /api/v1/reports/monthly?month=2026-12
```
```json
{"month":"2026-12","currency":"BRL","totalIncome":4500.00,"totalExpenses":1850.00,"balance":2650.00}
```

Balance = income minus expenses within that month; not an accumulated bank balance. Use a half-open date interval from the first day of the month to the first day of the following month. For no transactions return zero totals.

```http
GET /api/v1/reports/categories?month=2026-12
```
```json
{"month":"2026-12","currency":"BRL","totalExpenses":250.00,"categories":[{"categoryId":"c00e7f60-6f9a-4b92-aad0-214738cdb120","categoryName":"Groceries","amount":250.00}]}
```
Include only expense categories with matching transactions; order by amount descending, then categoryId. Empty results return zero and an empty array.

### Family API

All paths below are relative to `/api/v1`. Apply the matrix in section 5 and errors in section 7. The routes and rules are approved. The family group, membership and invitation routes use the fields and success codes below. Use JSON, UUID identifiers, ISO dates and UTC timestamps. Validate required fields, existing registered invitees, current membership targets and permitted transitions. PATCH changes only supplied mutable fields.

| Method | Path | Input | Success |
|---|---|---|---|
| POST | /families | name | 201 FamilyGroup |
| GET | /families | — | 200 caller's FamilyGroup array |
| GET | /families/{id} | — | 200 FamilyGroup |
| PATCH | /families/{id} | name | 200 FamilyGroup |
| POST | /families/{id}/archive | — | 204 |
| GET | /families/{id}/members | — | 200 FamilyMember array |
| POST | /families/{id}/invitations | invitedUserId | 201 FamilyInvitation |
| GET | /users/me/invitations | — | 200 caller's FamilyInvitation array |
| POST | /family-invitations/{id}/accept | — | 204 with membership created |
| POST | /family-invitations/{id}/decline | — | 204 |
| DELETE | /families/{id}/members/{userId} | member path identifier | 204 |
| POST | /families/{id}/leave | — | 204 |
| POST | /families/{id}/transfer-ownership | member userId | 204 |

Named responses use the public fields in section 4 subject to visibility rules. Invitation and transfer targets identify other users and never establish the caller's identity.

### Family categories and transactions

Use the same request bodies, filters, pagination, validation and responses as personal CRUD above. Family responses also identify familyGroupId and createdBy. Verify the parent before accessing any child. Reject personal/family mixing, foreign category IDs and parent mismatches. The personal collection routes remain private even when individual reports include authored shared activity.

| Method | Path | Success |
|---|---|---|
| POST | /families/{familyId}/categories | 201 CategoryResponse |
| GET | /families/{familyId}/categories | 200 array |
| GET | /families/{familyId}/categories/{id} | 200 CategoryResponse |
| PUT | /families/{familyId}/categories/{id} | 200 CategoryResponse |
| DELETE | /families/{familyId}/categories/{id} | 204 |
| POST | /families/{familyId}/transactions | 201 TransactionResponse |
| GET | /families/{familyId}/transactions | 200 TransactionPage |
| GET | /families/{familyId}/transactions/{id} | 200 TransactionResponse |
| PUT | /families/{familyId}/transactions/{id} | 200 TransactionResponse |
| DELETE | /families/{familyId}/transactions/{id} | 204 |

### Saving pots

| Method | Path | Input | Success |
|---|---|---|---|
| POST | /families/{id}/saving-pots | name, initialBalance, optional targetAmount | 201 Pot |
| GET | /families/{id}/saving-pots | — | 200 Pot array |
| GET | /families/{id}/saving-pots/{potId} | — | 200 Pot |
| PATCH | /families/{id}/saving-pots/{potId} | version and name and/or targetAmount (null clears goal) | 200 Pot |
| POST | /families/{id}/saving-pots/{potId}/archive | version | 204 |
| POST | /families/{id}/saving-pots/{potId}/movements | newBalance, version, optional description | 201 movement receipt for a change, proposed 204 for no change |
| GET | /families/{id}/saving-pots/{potId}/movements | — | 200 SavingPotMovement array |

Pot includes the SavingPot fields, version, progress and remainingAmount. Enforce BR06 and BR21–BR25. Use the last returned version. A May 20 opening of BRL 100.00 followed by this June 20 request produces a +50.00 movement.

```json
{"newBalance":150.00,"description":"Monthly contribution","version":1}
```

```json
{"movementId":"movement-uuid","amountChanged":50.00,"currentBalance":150.00,"description":"Monthly contribution","createdBy":"user-uuid","createdAt":"2026-06-20T15:00:00Z","version":2}
```

A subsequent balance of BRL 120.00 produces −30.00. Present the signed difference prominently and retain both balances for audit.

### Reporting semantics

Both individual routes above aggregate PERSONAL entries owned by the caller plus FAMILY entries authored by the caller across families. Use the same monthly boundaries and category grouping. BR26 overrides the ordinary category response after departure. Combine all such authored expenses into a single restrictedTotal included once in totalExpenses. Omit these entries from category rows and disclose no family identifiers. Never expose a restricted category ID or name.

| Method | Path | Query | 200 response |
|---|---|---|---|
| GET | /families/{id}/reports/monthly-summary | month | MonthlySummary for this family |
| GET | /families/{id}/reports/expenses-by-category | month | CategoryReport for family expenses |
| GET | /families/{id}/reports/income-by-category | month | Equivalent family income groups with totalIncome |
| GET | /families/{id}/reports/saving-pots | — | BRL, pot summaries with balances, goals, progress, remaining amounts and total active balance |
| GET | /families/{id}/saving-pots/{potId}/reports/balance-evolution | optional inclusive startDate and endDate | Ordered timestamped balances and signed changes with increases and withdrawals |

Require YYYY-MM wherever month is listed. Aggregate all and only selected family transactions regardless of author. Never include private transactions. Include authorized archived history while excluding archived pots from the active total. Apply BR14 and BR27 and retain exact decimal precision.

## 7. Errors and authorization

Use application/problem+json with type, title, status, detail, instance and optional field errors. Do not expose sensitive values.

| Status | Meaning |
|---|---|
| 400 | Invalid input, dates, type mismatch or filter. |
| 401 | Invalid credentials, missing/invalid/expired token. |
| 403 | Insufficient permission on an accessible resource. |
| 404 | Missing or inaccessible resource, including a mismatched parent or revoked access. |
| 409 | Conflicting writes, duplicates, stale versions, prohibited category changes, archived writes or invalid transitions. |
| 500 | Unexpected server error, generic detail. |

Default-deny unannotated endpoints. Derive identity exclusively from validated JWTs. Resolve current family permissions via persistence-backed application contracts on every request. Family roles or membership claims in tokens cannot grant access. Use a generic login failure for unknown email and wrong password. Tokens expire after 30 minutes and have no refresh endpoint in the MVP.

## 8. Acceptance criteria
- Two registered users can independently manage categories and transactions.
- All unauthorized private and cross-family accesses, including by direct UUID, are rejected.
- All BR01–BR27 rules have corresponding unit tests.
- Monthly and category totals are exact and filter by authorized context and month.
- Verify FR01–FR22 including independent personal use, simultaneous memberships, invitation races, single-owner transfer, removal, departure, archive cancellation and read-only history.
- Verify author and owner edits, parent isolation, matching category constraints and immediate revocation with a still-valid token.
- Reconcile private, authored and family aggregates without duplicate counting or restricted metadata after departure.
- Verify signed increases and withdrawals, zero and unchanged balances, optional and exceeded goals, immutable history, corrections, stale conflicts and atomic rollback against PostgreSQL.
- Invalid input and authentication failures match the documented contract.
- Flyway initializes an empty PostgreSQL database; Maven unit tests pass.
- OpenAPI documents routes and bearer authentication; manual smoke checks are recorded.
- No secrets or real financial data in source control.

Unit tests do not prove actual SQL, migration, HTTP or security-filter correctness; exercise those paths manually before acceptance.
