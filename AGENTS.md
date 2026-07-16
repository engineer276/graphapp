# AGENTS.md

Compact guidance for agents working in this repo. Verify against code before acting; the README is partly stale (see below).

## Layout

Two separate builds, not a monorepo with a shared toolchain:
- **Backend** — Spring Boot 3.2 / Java 17 / Maven, at repo root (`pom.xml`, `src/`). This is the primary app.
- **Frontend** — Vite + React 18, in `frontend/` (own `package.json`). Served on port 3000, proxies `/api` → `localhost:8080`.

The root `package.json` is NOT the frontend build file and is effectively unused — ignore it; the real one is `frontend/package.json`.

## Backend commands

- Build/run: `mvn clean install` then `mvn spring-boot:run` (or `java -jar target/*.jar`).
- All tests: `mvn test`. Single test class: `mvn test -Dtest=<ClassName>`.
- Integration tests (if any): `mvn verify`.
- Full stack (recommended): `run.sh` (Linux) / `run.bat` (Windows) → builds via `docker-compose up -d --build`. Requires Docker.

Local (non-Docker) runs need a running MySQL 8.0 with DB `graph_db`, user `graphuser`/`graphpass` (defaults in `src/main/resources/application.properties`).

## Facts that are easy to get wrong

- **Entry point is `com.graphapp.GraphappApplication`**, not `GraphAlgorithmSystemApplication` as the README claims.
- **Lombok is in use** (`@Getter/@Setter/@Builder` etc. on entities/DTOs). The compiler plugin is configured with the Lombok annotation processor; keep using Lombok rather than hand-writing getters/setters.
- **JPA `ddl-auto=update`** — schema is auto-generated/migrated from `@Entity` classes. There are no Flyway/Liquibase migrations; do not add manual DDL unless intentional. (`init-mysql.sql` is informational.)
- **The README structure section is stale.** Real controllers: `GraphController`, `AlgorithmController`, `ExportController`, `UserController`, `AdminDashboardController`, `ContributionController`. Algorithm services also include `GraphColoringService` and `LouvainCommunityService` beyond the README's list. The README's example test class `GraphServiceTest` does not exist; current tests are `AlgorithmServiceImplTest` and `AlgorithmContributionServiceImplTest`.
- Algorithm execution is bounded by config: `app.algorithm.max-vertices=10000`, `max-edges=50000`, `timeout-seconds=60`.
- API base path is `/api`. Swagger UI at `/swagger-ui.html`, OpenAPI docs at `/api-docs`. Docker healthcheck hits `/actuator/health`.

## Frontend commands (run from `frontend/`)

- `npm install` → `npm run dev` (port 3000, proxies `/api`).
- `npm run build` (Vite build), `npm run preview`.
- `npm run lint` runs ESLint with `--max-warnings 0` (fails on any warning). There is no separate typecheck step.

## Conventions

- Package root is `com.graphapp`; layers are `controller / service / repository / model / dto / util / config`.
- Graph algorithms use the **JGraphT** library; `util/JGraphTConverter` and `util/GraphGenerator` bridge domain models to JGraphT.
- Match existing code style (Lombok-heavy, layered). Behavioral guidance lives in `CLAUDE.md` (kept separate, not duplicated here).

<!-- CODEGRAPH_START -->
## CodeGraph

In repositories indexed by CodeGraph (a `.codegraph/` directory exists at the repo root), reach for it BEFORE grep/find or reading files when you need to understand or locate code:

- **MCP tool** (when available): `codegraph_explore` answers most code questions in one call — the relevant symbols' verbatim source plus the call paths between them, including dynamic-dispatch hops grep can't follow. Name a file or symbol in the query to read its current line-numbered source. If it's listed but deferred, load it by name via tool search.
- **Shell** (always works): `codegraph explore "<symbol names or question>"` prints the same output.

If there is no `.codegraph/` directory, skip CodeGraph entirely — indexing is the user's decision.
<!-- CODEGRAPH_END -->
