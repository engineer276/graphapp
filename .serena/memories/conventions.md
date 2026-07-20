# Conventions (repo-specific, non-obvious)

## Backend
- **Lombok-heavy.** Entities/DTOs use `@Getter/@Setter/@Builder` etc. Do NOT hand-write getters/setters — extend Lombok.
- Layered architecture: controller → service → repository. Match existing style even if you'd do it differently (see CLAUDE.md surgical-change rule).
- Domain models ↔ JGraphT via `util/JGraphTConverter` and `util/GraphGenerator`. New algorithm work should reuse these bridges.
- JPA `ddl-auto=update`: schema derives from `@Entity` classes. Do not add Flyway/Liquibase migrations or manual DDL unless explicitly intended.
- Auth is implemented (JWT via `AuthController`/`UserController` + `app.jwt.*`). Don't treat auth as TODO.

## Frontend
- Imports use `@` alias → `frontend/src`. Don't use relative `../../../` paths.
- Tailwind utility classes for styling (no CSS-in-JS framework).
- zustand stores under `store/`; API calls under `services/`.

## Docs/behavior
- CLAUDE.md = behavioral LLM guidance (think-first, simplicity, surgical edits, goal-driven). Apply it.
- README.md is stale + Vietnamese — do not trust it for structure/facts.
- AGENTS.md is the accurate agent quick-reference; keep it in sync with code.
