# Frontend implementation backlog

[Frontend Specification 1.0](SPECIFICATION.md) and [ADRs 005–008](ARCHITECTURE.md) are approved. The owner accepted FE1.2 and authorized completion of FE1. FE1 awaits owner acceptance. The remaining 43 implementation tasks are pending. Backend completion is recorded in the [backend backlog](../backend/BACKLOG.md).

## FE0 — Full-Stack Repository Reorganization

- [x] Relocate the backend, preserve infrastructure and verify both Quarkus launch modes. FE0 is separate from the 48 implementation tasks.

**Technical verification passed on 2026-12-30. FE0 accepted by the project owner.** Both builds passed 599 unit tests. The relocated wrapper completed clean verification and packaging. SHA-256 comparisons matched all 342 relocated source, resource and Maven files. Development OpenAPI documents matched after sorting object keys, covering 50 operations. Development and packaged starts passed Hibernate validation. Flyway validated V1–V5 without applying migrations.

The same healthy Compose container and volume retained the original table fingerprints and migration checksums. One synthetic registration remains. Registration returned 201. Login, matching profile, category and transaction lists, monthly report and family list returned 200. The sandbox denied optional Docker discovery in both development runs. Direct PostgreSQL access worked. Local documentation links and Git whitespace checks passed.

Work in order. Reread the project documents before each task. Run applicable isolated unit tests and manual checks before advancing. Record the evidence, changed files and limitations. Keep checks pending until verified and wait for owner acceptance before starting the next task. Use synthetic data only.

## FE1 — Foundation and Architecture

- [x] FE1.1 — **Angular Project Initialization**. Generate the independent strict standalone Angular CLI app with Router, SCSS, npm lockfile and pt-BR locale. Record versions, installation, dev startup and production build. Verify no nested Git or backend changes.

  **Technically complete.** Installed 293 packages with npm 10.9.9 on Node.js 22.24.0. Angular 22.3.4, CLI 22.3.2 and TypeScript 6.0.3. Production compilation passed. Both isolated tests passed. Independent `npm start` returned HTTP 200 for the pt-BR page and main script. No nested Git repository or backend changes. The owner authorized FE1.2.

- [x] FE1.2 — **Dependencies and Development Configuration**. Install compatible Angular Material and Apache ECharts versions. Verify dependency resolution and local development settings.

  **Technically complete.** Angular Material and CDK 22.3.6 and Apache ECharts 6.1.0 installed with Angular 22.3.4. A clean npm install from the lockfile resolved 299 packages with strict peer checks. The dependency tree, module imports, Material Sass entry point, two isolated tests and production build passed. The development server returned 200 for the pt-BR page and main script. No feature integration was added.

- [x] FE1.3 — **Package Structure and Architectural Boundaries**. Establish populated feature-first boundaries, standalone routing and lazy loading. Review dependency direction.

  Three isolated tests passed. Production output contained separate dashboard and not-found chunks. The layout owns the outlet. The dashboard retains only the existing title. Shared code imports no feature or session implementation.

- [x] FE1.4 — **HTTP Configuration and Development Proxy**. Configure HttpClient and the local API proxy. Verify an API request without changing backend configuration.

  Four isolated tests and production compilation passed. HttpClient uses relative API paths. The development proxy forwarded GET /api/v1/users/me to local Quarkus. Both responses were identical 401 Problem Details with the Bearer challenge. No credentials or records were created.

- [x] FE1.5 — **Unit-testing Setup and Foundation Acceptance**. Run isolated tests and a production build. Verify independent startup and record foundation evidence.

  The noninteractive Vitest suite passed all four tests across two files. The production build passed with a 228.58 kB initial bundle and separate lazy chunks. With Quarkus stopped, npm start served HTTP 200. Manually inspected the home page at 390 × 844 and the unknown route at 1280 × 720 in Edge. FE1 awaits owner acceptance.


## FE2 — Design System and Layout

- [ ] FE2.1 — **Theme and Typography**. Apply light Material styling with semantic SCSS tokens prepared for dark mode.
- [ ] FE2.2 — **Responsive Application Shell**. Verify desktop navigation and mobile drawer behavior at narrow widths.
- [ ] FE2.3 — **Shared Controls and Formatting**. Check reusable form controls, pt-BR dates and BRL formatting.
- [ ] FE2.4 — **Feedback and Accessibility**. Verify loading, empty, error and confirmation states with keyboard navigation.
- [ ] FE2.5 — **Layout Acceptance**. Check focus, contrast, touch targets and resizing on desktop and mobile.

## FE3 — Authentication and Profile

- [ ] FE3.1 — **Session Service**. Test in-memory token lifetime and session reset on reload.
- [ ] FE3.2 — **Registration**. Verify valid registration, field feedback and duplicate handling.
- [ ] FE3.3 — **Login**. Check successful sign-in and indistinguishable invalid credentials.
- [ ] FE3.4 — **Bearer Requests and Route Guards**. Test API-only token forwarding, public exceptions and protected navigation.
- [ ] FE3.5 — **Current Profile and Sign-out**. Verify profile retrieval and clearing all private state on sign-out.
- [ ] FE3.6 — **Session Acceptance**. Exercise expiry, protected 401 responses, account switching and credential redaction.

## FE4 — Family Groups

- [ ] FE4.1 — **Family List and Creation**. Verify creation and list access across multiple memberships.
- [ ] FE4.2 — **Group Details and Administration**. Verify detail, rename, archive and historical read-only views.
- [ ] FE4.3 — **Financial Context Switching**. Switch personal and family views and reject stale responses.
- [ ] FE4.4 — **Invitations**. Exercise send, inbox, accept, decline and pending invitation conflicts.
- [ ] FE4.5 — **Member Management**. Verify roster, transfer, removal, leave and owner restrictions.
- [ ] FE4.6 — **Family Acceptance**. Recheck access after revocation with a live token and mismatched parent IDs.

## FE5 — Categories

- [ ] FE5.1 — **Scoped Lists and Details**. Load personal and selected family categories independently.
- [ ] FE5.2 — **Create and Edit**. Verify forms, type matching and duplicate feedback in both scopes.
- [ ] FE5.3 — **Deletion and Conflicts**. Confirm unused deletion and explain in-use and archive restrictions.
- [ ] FE5.4 — **Category Acceptance**. Check all ten operations and cross-context isolation.

## FE6 — Transactions

- [ ] FE6.1 — **Lists and Details**. Verify personal and family lists, details and authorship display.
- [ ] FE6.2 — **Filters and Pagination**. Check combined filters, sorting, pagination and empty results.
- [ ] FE6.3 — **Transaction Creation**. Verify amount, date and compatible category selection in each scope.
- [ ] FE6.4 — **Editing and Deletion**. Verify confirmation, owner and author permissions and immutable scope.
- [ ] FE6.5 — **Transaction Acceptance**. Check all ten operations, nested IDs and archived history.

## FE7 — Saving Pots

- [ ] FE7.1 — **Reserve List and Details**. Verify family-only balances, details and archived visibility.
- [ ] FE7.2 — **Creation and Goals**. Check opening amounts, rename, target setting, clearing and overfunding.
- [ ] FE7.3 — **Balance Changes**. Submit absolute balances and verify unchanged and stale responses.
- [ ] FE7.4 — **History and Archive**. Check signed movements, corrections, archive confirmation and read-only state.
- [ ] FE7.5 — **Saving Pot Acceptance**. Verify all seven operations and separation from income and expenses.

## FE8 — Dashboard and Reports

- [ ] FE8.1 — **Report Services and Month Selection**. Verify scoped requests, calendar bounds and cancellation on changes.
- [ ] FE8.2 — **Dashboard Summary**. Show monthly income, expenses and balance including negative and empty results.
- [ ] FE8.3 — **Personal Category Breakdown**. Verify anonymous restricted totals without double counting.
- [ ] FE8.4 — **Family Breakdowns**. Use ECharts and accessible equivalents for family income and expenses.
- [ ] FE8.5 — **Reserve Reports**. Show active balances and evolution with inclusive dates and withdrawals.
- [ ] FE8.6 — **Dashboard Acceptance**. Reconcile all seven API reports and verify responsive charts and former-member privacy.

## FE9 — Quality and Documentation

- [ ] FE9.1 — **Architecture Review**. Audit lazy boundaries, services and dependencies against ADRs 005–008.
- [ ] FE9.2 — **Security and Privacy Review**. Check memory-only credentials, redaction, expiry, membership loss and account isolation.
- [ ] FE9.3 — **Unit Test Quality**. Map requirements to meaningful isolated tests and record actual results.
- [ ] FE9.4 — **Responsive and Accessibility Review**. Verify desktop, mobile, keyboard, contrast and pt-BR consistency.
- [ ] FE9.5 — **Setup and Usage Documentation**. Reproduce installation, configuration, tests and builds using the written instructions.
- [ ] FE9.6 — **Frontend Acceptance**. Manually verify all 50 operations with synthetic accounts. Record production build, test results, limitations and owner decision.
