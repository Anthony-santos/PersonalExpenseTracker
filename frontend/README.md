# Personal Expense Tracker frontend

This directory contains approved planning documents only. No Angular workspace, dependencies, npm scripts or development server exist yet.

Read the [working agreement](AGENTS.md), [Frontend Specification 1.0](SPECIFICATION.md), [ADRs 005–008](ARCHITECTURE.md) and [roadmap](BACKLOG.md).

After FE0 acceptance and explicit FE1.1 authorization, verify compatible Node.js and npm versions before scaffolding a strict standalone Angular application here. Use TypeScript, Router, SCSS and pt-BR. Record the chosen versions, lockfile, startup and production build commands after verification. Do not create another Git repository.

Future client commands will run in this directory. The [backend guide](../backend/README.md) and [root environment instructions](../README.md#local-environment) describe the API. The browser will use relative `/api/v1` routes through the FE1.4 development proxy. Never copy the root environment file or signing key into the frontend.
