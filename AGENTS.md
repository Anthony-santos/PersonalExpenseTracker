# Repository working agreement

Read the root [scope](SPECIFICATION.md), [architecture](ARCHITECTURE.md), [roadmap](BACKLOG.md) and [setup](README.md) before work. Follow [backend instructions](backend/AGENTS.md) and [frontend instructions](frontend/AGENTS.md) for the affected applications. Read both sets for cross-application changes.

- Inspect the working tree first. Preserve unrelated work, existing records, migrations, secrets and acceptance history. Never commit or push without authorization.
- One Git repository contains independent builds. Run Maven in `backend/`, future npm commands in `frontend/` and Compose at the root. Never move generated build output between applications.
- Work on the authorized task only. Stop for owner acceptance before the next task. Frontend planning does not authorize Angular initialization.
- Keep business rules and access checks on the server. Use only documented contracts across the boundary. Report conflicts before changing behavior.
- Use English for identifiers and documentation and Brazilian Portuguese for the client interface. Use synthetic verification data and keep secrets out of logs and source control.
- Use isolated unit tests and manual verification. Record evidence, limitations and actual completion status in the appropriate backlog. Check links and run `git diff --check`.
