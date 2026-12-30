# Frontend working agreement

Read the [repository instructions](../AGENTS.md), [backend specification](../backend/SPECIFICATION.md), [frontend specification](SPECIFICATION.md), [architecture](ARCHITECTURE.md) and [backlog](BACKLOG.md) before each task. Review the Git working tree and relevant existing code. Flag contract conflicts before changing behavior.

- Work only on the authorized task. FE1.1 needs explicit approval. Complete its checks and wait for owner acceptance before advancing.
- Keep the client inside `frontend/` with independent npm tooling and the repository's existing Git history. Do not move backend files or change Maven, Compose, migrations or API behavior as a side effect.
- Use strict TypeScript, standalone Angular components, lazy feature routes and the dependency rules in ADRs 005–008. Add directories only when populated.
- Write code, identifiers and technical documentation in English. Use Brazilian Portuguese for visible text, accessible labels, validation and errors.
- Keep JWTs in memory only. Never print credentials, tokens, authorization headers or raw server diagnostics. Use synthetic accounts and financial data.
- Keep server results authoritative. Test account and context changes including late responses, denied access and archived history.
- Run isolated unit tests and the production build when available. Manually verify the affected workflows at desktop and mobile sizes. Record commands, results and limitations. No automated E2E suite, SSR or NgRx initially.
- Update documentation and check off only completed tasks. Never commit or push without authorization.
