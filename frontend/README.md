# Personal Expense Tracker frontend

The standalone Angular SPA uses strict TypeScript and template checks, Angular Router, SCSS and Brazilian Portuguese (pt-BR). The startup page runs independently of Quarkus and PostgreSQL. The home route lazily loads the dashboard title. Unknown routes display a pt-BR recovery link. Neither page requires API data.

Read the [working agreement](AGENTS.md), [Frontend Specification 1.0](SPECIFICATION.md), [ADRs 005–008](ARCHITECTURE.md) and [roadmap](BACKLOG.md).

## Local setup

Use the [Angular compatibility table](https://angular.dev/reference/versions) when changing Node.js or TypeScript. FE1.1 was verified with Node.js 22.24.0, npm 10.9.9, Angular 22.3.4, Angular CLI 22.3.2 and TypeScript 6.0.3. The npm scripts use the local CLI.

From `frontend/`, install the locked dependencies and start the development server.

```sh
npm ci
npm start
```

In PowerShell use `npm.cmd` if script execution is restricted. Open [the development page](http://localhost:4200/) and expect “Controle de despesas pessoais”. Stop the server with Ctrl+C.

## Development dependencies and settings

Angular Material and its matching CDK are installed at 22.3.6. Apache ECharts 6.1.0 is available directly without a wrapper. The startup page does not import these libraries. Theming and chart rendering belong to later tasks.

The project-local `.npmrc` enables strict peer dependency resolution. Keep Material and CDK aligned when updating the lockfile. Run `npm ls --all` to check the installed tree. Development builds enable source maps and disable optimization. Production builds use separate optimization and bundle budgets.

## Verification

```sh
npm run test:ci
npm run build -- --configuration production
```

Use `npm test` for watch mode. The noninteractive command runs isolated Vitest tests with jsdom and an HTTP testing backend. No running API or database is needed.

The production files are written to `dist/personal-expense-tracker/browser/`. Keep the lockfile under version control. Dependencies, Angular caches and build output are ignored.

## Routing and local API access

The root layout owns the outlet. Routes in `src/app/app.routes.ts` load standalone pages from `features/dashboard/` and `shared/`. Only populated feature directories are present. The application provides HttpClient and exports the relative API base from `src/app/core/api.ts`.

To check the development proxy, start Quarkus on port 8080 using the [root guide](../README.md#development-backend). Run `npm start` in this directory. The Angular development server forwards `/api/v1/**` to `http://127.0.0.1:8080` without rewriting the path. Restart it after changing `proxy.conf.json`.

```sh
curl -i http://localhost:4200/api/v1/users/me
```

Without a token, expect HTTP 401, a Bearer challenge and a Problem Details response. The production build does not include a proxy. Configure the deployment server to forward API requests before applying the SPA fallback. Keep credentials and signing keys outside the client.
