# Frontend architecture

The owner approved the following decisions for [Frontend Specification 1.0](SPECIFICATION.md). They extend [backend ADRs 001–004](../backend/ARCHITECTURE.md) without changing backend boundaries.

## ADR 005 — Angular Frontend and Repository Organization

**Accepted.** Keep two independently built and executed applications in one Git repository. FE0 supersedes the original root-level Java layout. Keep Java sources, Maven configuration and wrapper in `backend/`, and the Angular application in `frontend/`. Keep Compose, the ignored environment file and Git metadata at the repository root. Run each build in its application directory. Use Angular CLI, strict TypeScript, Angular Router, standalone components, SCSS, npm and a package-lock.json inside `frontend/`. No nested Git repository, SSR or Maven dependency on the client.

Use HttpClient with a relative `/api/v1` base and a local development proxy. Configure the proxy separately from scaffolding. The client imports no Java models. Shared API contracts enable independent builds but require checking DTOs against backend changes.

## ADR 006 — Feature-First Frontend Architecture

**Accepted.** Organize the client around workflows. The target structure is shown below. Create each directory when its first implementation is approved.

```text
frontend/src/app/
├── core/
├── shared/
├── layout/
└── features/
    ├── auth/
    ├── profile/
    ├── dashboard/
    ├── family/
    ├── category/
    ├── transaction/
    ├── savingpot/
    └── report/
```

- Core owns application-wide session and context services, route guards, request interceptors and HTTP configuration.
- Shared owns reusable presentation components, formatters and form helpers. Keep it independent of features and session state.
- Layout owns responsive navigation, the context selector and the routed content outlet. It consumes core services and shared controls.
- Each lazy-loaded feature owns its standalone pages, Reactive Forms, typed request and response models, API services and view state. Keep dependencies on other features limited to explicit public service contracts. For example, the dashboard can consume report data without importing report page internals.

Lazy routes limit initial loading. Explicit service boundaries require care to avoid duplicate requests and competing caches.

## ADR 007 — Frontend State Management and Authentication

**Accepted.** Use Angular Signals for synchronous state and derived presentation values, RxJS for HTTP streams and cancellation, and injectable services to own state. Keep form edits local. Do not add NgRx initially.

Keep the JWT private to the in-memory session service. Expose session state and profile without exposing the token to templates. Attach bearer credentials only to protected requests to the configured API. Registration and login are public. Never persist credentials in Web Storage, IndexedDB, cookies, URLs or logs. Reload requires login. Route guards improve navigation while the server enforces access.

Key reads by session, scope, family ID where applicable and filters. Cancel obsolete reads on changes and discard late results, including failures from a previous session. Invalidate affected views after writes. Never replay a financial write automatically. On sign-out or expiry clear identity, context and private state. A stale request must never overwrite a newer user's view.

## ADR 008 — Angular Material Design System and Responsive UI

**Accepted.** Use Angular Material and SCSS for accessible controls, layout and typography. Start with a light theme. Use semantic color and spacing tokens so dark mode can be added later. No dark theme switch is required initially.

Use Apache ECharts for report visualizations with text equivalents, clear units and accessible summaries. Resize charts with their containers and dispose of them when a view closes. Preserve exact API values for displayed amounts. Chart coordinates are for rendering only.

Use a persistent desktop navigation area and a mobile drawer. Keep the active financial context visible in both. Prefer shared controls and readable financial tables over per-feature styling. Check focus management, keyboard navigation, touch targets, contrast and narrow layouts manually.
