# Personal Expense Tracker frontend

The standalone Angular SPA uses strict TypeScript and template checks, Angular Router, SCSS and Brazilian Portuguese (pt-BR). The startup page runs independently of Quarkus and PostgreSQL. No feature routes or API calls are implemented.

Read the [working agreement](AGENTS.md), [Frontend Specification 1.0](SPECIFICATION.md), [ADRs 005–008](ARCHITECTURE.md) and [roadmap](BACKLOG.md).

## Local setup

Use the [Angular compatibility table](https://angular.dev/reference/versions) when changing Node.js or TypeScript. FE1.1 was verified with Node.js 22.24.0, npm 10.9.9, Angular 22.3.4, Angular CLI 22.3.2 and TypeScript 6.0.3. The npm scripts use the local CLI.

From `frontend/`, install the locked dependencies and start the development server.

```sh
npm ci
npm start
```

In PowerShell use `npm.cmd` if script execution is restricted. Open [the development page](http://localhost:4200/) and expect “Controle de despesas pessoais”. Stop the server with Ctrl+C.

## Verification

```sh
npm test -- --watch=false
npm run build -- --configuration production
```

The production files are written to `dist/personal-expense-tracker/browser/`. Keep the lockfile under version control. Dependencies, Angular caches and build output are ignored.

The [backend guide](../backend/README.md) and [root environment instructions](../README.md#local-environment) describe the API. The browser will use relative `/api/v1` routes through the FE1.4 development proxy. Never copy the root environment file or signing key into the frontend.
