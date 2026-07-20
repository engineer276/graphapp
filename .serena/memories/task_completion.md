# Task Completion — verification commands

Run BEFORE declaring a task done. Order matters: lint/typecheck, then build, then tests.

## Backend (repo root)
1. `./mvnw test -Dtest=<ChangedTestClass>` — run the affected test(s) first.
2. `./mvnw test` — full unit suite (note: `GraphappApplicationTests` needs a reachable MySQL to pass; in CI that's provided).
3. `./mvnw clean install` — ensure it compiles/packages.
- No separate lint/format step for Java (Maven + Spotless absent). Rely on `mvn` compile + tests.

## Frontend (`frontend/`)
1. `npm run lint` — ESLint with `--max-warnings 0` (FAILS on any warning). This is the gate.
2. `npm run build` — must succeed (Vite build; also catches import errors).
- No separate typecheck (plain JS/JSX, not TS).

## General
- After backend changes touching config or JPA entities, confirm app context loads (`GraphappApplicationTests`).
- Keep AGENTS.md/CLAUDE.md accurate if you changed structure; don't leave stale claims.
- User can run `serena memories check` from project root to validate memory reference graph.
