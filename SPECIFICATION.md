# Personal Expense Tracker — Implementation Specification

Status: planned Quarkus MVP; implementation restarts at Phase 1. This document specifies the target behavior, not an implemented API.

## 1. Scope

A REST API where registered users record income and expenses, manage personal categories, filter transactions and view monthly reports. Each user's data is private to that user. The MVP uses one currency (BRL) and has no graphical frontend.

Out of scope: refresh tokens, password recovery, email verification, account deletion, budgets, goals, recurring transactions, credit cards, wallets, bank integration, CSV import/export and multi-currency conversion.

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
| FR11 | Isolate all financial data by authenticated user. |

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

## 4. Domain model

Identifiers are UUIDs; timestamps are UTC Instants; transaction dates are LocalDate values.

| Entity | Fields |
|---|---|
| User | id, name, email (normalized), passwordHash, createdAt |
| Category | id, userId, name, type (INCOME or EXPENSE), createdAt |
| Transaction | id, userId, categoryId, description, amount (BigDecimal), type, date, createdAt, updatedAt |

Each User has zero or more Categories and Transactions. Each Transaction belongs to exactly one User and one Category owned by that same User. A Category may be associated with many Transactions.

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
| BR12 | A user cannot read or modify another user's resources. |
| BR13 | Reports include only the authenticated owner's transactions. |
| BR14 | A start date cannot be after the end date. |

Additional proposed MVP validation: name 1–100 characters; email up to 254 characters with valid format; password minimum 12 characters and maximum 72 UTF-8 bytes; category name 1–100 characters; transaction description 1–255 characters after trimming. Date is mandatory; future dates are allowed as recorded entries. Zero amounts are rejected, but report totals may be zero or negative (net balance).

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

PUT replaces all mutable fields. Creation responses include a Location header pointing to the retrievable resource (registration may point to /users/me, accessible after login). No client-supplied owner IDs. Reject malformed UUIDs and invalid enum/date values. DELETE returns no body.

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

Transaction filters: optional type, categoryId, startDate and endDate (ISO dates, inclusive); combine with AND. A supplied categoryId must belong to the user, else 404. Page defaults to 0; size defaults to 20 and must be 1–100. Sort supports date or amount with asc/desc, defaults to date,desc; use id as a deterministic tie-breaker.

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

## 7. Errors and authorization

Use application/problem+json with type, title, status, detail, instance and optional field errors. Do not expose sensitive values.

| Status | Meaning |
|---|---|
| 400 | Invalid input, dates, type mismatch or filter. |
| 401 | Invalid credentials, missing/invalid/expired token. |
| 403 | An authenticated request is denied by a general access policy (if applicable). |
| 404 | Resource missing or not owned by the caller. |
| 409 | Duplicate email/category or prohibited category deletion/type change. |
| 500 | Unexpected server error, generic detail. |

Use a generic login failure for unknown email and wrong password. Tokens expire after 30 minutes and have no refresh endpoint in the MVP.

## 8. Acceptance criteria
- Two registered users can independently manage categories and transactions.
- All cross-user resource accesses, including by direct UUID, are rejected.
- All BR01–BR14 rules have corresponding unit tests.
- Monthly and category totals are exact and filter by owner and month.
- Invalid input and authentication failures match the documented contract.
- Flyway initializes an empty PostgreSQL database; Maven unit tests pass.
- OpenAPI documents routes and bearer authentication; manual smoke checks are recorded.
- No secrets or real financial data in source control.

Unit tests do not prove actual SQL, migration, HTTP or security-filter correctness; exercise those paths manually before acceptance.
