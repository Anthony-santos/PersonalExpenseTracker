# Frontend Specification 1.0

**Approved by the project owner.** This specification covers the independent Angular client. The accepted [backend Specification 2.0](../backend/SPECIFICATION.md) governs payloads, permission rules, business invariants, financial calculations and isolation. The [roadmap](BACKLOG.md) schedules implementation separately.

## User experience

Provide a modern minimalist financial dashboard in Brazilian Portuguese (pt-BR) with a light theme, readable BRL values and responsive desktop and mobile layouts. Keep source and technical documentation in English. Use localized formatting for display and the API's ISO dates, UTC timestamps and decimal payloads for exchange. Preserve date-only values without shifting them across time zones.

Desktop navigation stays visible. Mobile navigation opens on demand and closes after selection. Show the current profile, financial context and relevant destinations. Make loading, empty, validation, denied-access and retry states distinguishable. Keep keyboard focus predictable, label inputs and expose chart data as text.

## Session and financial context

1. Allow registration and login without a token. Registration does not create a session. After login keep the bearer token exclusively in memory and fetch the current profile. The API issues a 1,800-second token. Sign-out clears local state. Reload or expiry requires sign-in again. There is no refresh or logout endpoint.
2. Start in personal context, including for users with no family membership. List current families and allow explicit selection of one at a time. Distinguish personal records from family records in titles, forms and confirmations. Never send an actor ID as a substitute for authentication.
3. On a context change clear previous rows, charts, filters, selections and drafts after resolving unsaved changes. Cancel stale reads and reject responses from a previous context. Preserve an appropriate empty state while loading the new context.
4. Use the selected parent in every nested request. Show actions according to current membership, role, authorship and archive status. Refresh membership after relevant changes. On loss of access clear restricted data and return to personal context. Remaining members can read archived history.
5. Use Signals and services for session, selection and page state. Derive display state locally. Keep authorization, ownership, financial totals, progress and movement history authoritative on the server.

## Workflows

- **Family** — Create, view, rename and archive groups. Show members and invitations. Support invitations by registered user UUID, accept, decline, remove, leave and ownership transfer. Confirm consequential actions. Never assume a user lookup endpoint.
- **Categories and transactions** — Support scoped CRUD, compatible category choices, date and type filters, pagination and sorting. Preserve owner and author. Confirm deletion and explain in-use conflicts. Family editing and deletion follow the backend permission matrix.
- **Saving pots** — Show family balances, optional goals, progress, remaining amounts and immutable history. Submit absolute balances with the current version. Distinguish omitted goals from explicit clearing. Treat unchanged balance responses as success without inventing a movement. On a stale version, reload and require confirmation before another submission.
- **Dashboard and reports** — Read income, expenses and balance for the selected month. Offer category breakdowns, active family reserve totals and inclusive UTC balance evolution. Use server aggregates directly. Personal reports already include the caller's authored family activity. Never add family totals to personal totals or add restrictedTotal again. Show the restricted amount anonymously, without category or family metadata. Keep reserves separate from cash flow.

## HTTP and error handling

Use Reactive Forms for local feedback and preserve server validation. Translate safe Problem Details into pt-BR. Never display raw exceptions or database messages. Keep sensitive data out of logs.

| Condition | Client response |
|---|---|
| 400 | Explain invalid fields or request data and retain safe edits. |
| 401 | Show the same generic login error for unknown users and incorrect passwords. For protected requests clear the current session and return to login. |
| 403 | Explain insufficient permission and refresh available actions. |
| 404 | Show a generic unavailable resource message. Refresh the parent and verify membership before leaving a family context. |
| 409 | Explain the relevant conflict and refresh affected data before retrying. |
| Network or server error | Offer a safe read retry. Check the outcome of writes before resubmission. |

## API coverage

Consume all 50 method and path combinations below, relative to `/api/v1`. Only registration and login are public. The dashboard reuses report services. See the [backend contract](../backend/SPECIFICATION.md) for parameters, response shapes and status codes.

| Feature | Path | Methods |
|---|---|---|
| Auth | `/auth/register` | POST |
| Auth | `/auth/login` | POST |
| Profile | `/users/me` | GET |
| Category | `/categories` | POST, GET |
| Category | `/categories/{id}` | GET, PUT, DELETE |
| Transaction | `/transactions` | POST, GET |
| Transaction | `/transactions/{id}` | GET, PUT, DELETE |
| Report | `/reports/monthly` | GET |
| Report | `/reports/categories` | GET |
| Family | `/families` | POST, GET |
| Family | `/families/{id}` | GET, PATCH |
| Family | `/families/{id}/archive` | POST |
| Family | `/families/{id}/members` | GET |
| Family | `/families/{id}/invitations` | POST |
| Family | `/users/me/invitations` | GET |
| Family | `/family-invitations/{id}/accept` | POST |
| Family | `/family-invitations/{id}/decline` | POST |
| Family | `/families/{id}/members/{userId}` | DELETE |
| Family | `/families/{id}/leave` | POST |
| Family | `/families/{id}/transfer-ownership` | POST |
| Category | `/families/{familyId}/categories` | POST, GET |
| Category | `/families/{familyId}/categories/{id}` | GET, PUT, DELETE |
| Transaction | `/families/{familyId}/transactions` | POST, GET |
| Transaction | `/families/{familyId}/transactions/{id}` | GET, PUT, DELETE |
| Saving pot | `/families/{id}/saving-pots` | POST, GET |
| Saving pot | `/families/{id}/saving-pots/{potId}` | GET, PATCH |
| Saving pot | `/families/{id}/saving-pots/{potId}/archive` | POST |
| Saving pot | `/families/{id}/saving-pots/{potId}/movements` | POST, GET |
| Report | `/families/{id}/reports/monthly-summary` | GET |
| Report | `/families/{id}/reports/expenses-by-category` | GET |
| Report | `/families/{id}/reports/income-by-category` | GET |
| Report | `/families/{id}/reports/saving-pots` | GET |
| Report | `/families/{id}/saving-pots/{potId}/reports/balance-evolution` | GET |

## Acceptance

Verify feature state, services, forms and component behavior with isolated unit tests. Manually exercise the 50 operations using synthetic accounts on desktop and mobile, including denied requests, membership changes and stale responses. Confirm independent production builds, localized output, keyboard access and credential protection. No automated E2E suite is planned initially.
