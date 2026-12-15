# Repository Guidelines

Practical guidance for AI assistants working in this repo. Read with `CLAUDE.md` (behavioral rules: think-first, simplicity, surgical changes, goal-driven execution).

## Project Overview

**graphapp** — a web app for creating, visualizing, and running graph algorithms (learning / teaching / research). Users generate graphs (random/complete/grid/tree/BA/WS/bipartite), run built-in **and** user-contributed algorithms (Dijkstra, Bellman-Ford, A*, MST, PageRank, graph coloring, Louvain clustering…), compare execution results, and import/export (JSON/CSV).

Two separate builds, not a monomonorepo toolchain:
- **Backend** — Spring Boot 3.2.1 / Java 17 / Maven, at repo root (`pom.xml`, `src/`). Primary app.
- **Frontend** — Vite 5 + React 18 + Tailwind, in `frontend/` (`frontend/package.json`). Dev port 3000, proxies `/api` → `localhost:8080`.

## Architecture & Data Flow

**Backend (layered):** `controller → service → repository (JPA) / util (JGraphT)`. Package root `com.graphapp`; layers `controller / service / repository / model / dto / util / config`. 11 controllers under `/api`.

- **Graph lifecycle:** `GraphController` (`/api/user/graphs`) → service → JPA persist (`Graph` entity, `@OneToMany` vertices/edges, `Cascade.ALL` + `orphanRemoval`). Domain `Graph` ⇄ JGraphT via `util/JGraphTConverter` (by `GraphType`/weighted).
- **Algorithm run:** `AlgorithmController` (per-algorithm POST + shared `/execute`) → `service/execution/AlgorithmExecutionDispatcher` → built-in service **or** `CodeExecutionService` (contributed code). Contributed/untrusted code runs in an **isolated Docker sandbox** (`graph-sandbox-java/python/cpp`), spawned via the mounted `/var/run/docker.sock`, `network_mode: none`, bounded by `app.sandbox.timeout-seconds=30` / `memory-limit=256m`.
- **Auth:** stateless JWT. `config/SecurityConfig` filter chain; role matchers `/api/admin|contributor|user`. `service/JwtService` (HS256, claims `userId,role,displayName`); config `app.jwt.secret` / `app.jwt.expiration-ms`.

**Frontend:** `pages/` (role layouts `User/`, `Admin/`, `Contributor/`) → `components/` (shared + `components/ui/` primitives `Button`/`Input`/`Checkbox`) → `store/` (Zustand: `authStore`, `graphStore`, `notificationStore`) → `services/api.js` (axios + interceptors that attach Bearer token and redirect on 401/403). `graphStore.runAlgorithm()` switches over algorithm slugs; contributed algos call `/execute`.

**Theming (light/dark):** design tokens are **CSS variables** (`--c-*` in `frontend/src/index.css`) under `:root` (dark default) and `[data-theme='light']`. `frontend/tailwind.config.js` colors resolve from those vars (`night`/`accent`/`ink`/`edge`/`success`/`danger`/`warning`). `theme.js` + `ThemeToggle` flip `data-theme` on `<html>` and persist to `localStorage`. **One `data-theme` flip re-themes the whole app** — never hardcode per-screen hex.

## Key Directories

| Path | Purpose |
|---|---|
| `src/main/java/com/graphapp/{controller,service,repository,model,dto,util,config}` | Backend source |
| `src/main/resources/application.properties` | Backend config (db, jwt, limits) |
| `src/test/java/com/graphapp` | Backend tests (23 classes) |
| `frontend/src/{pages,components,components/ui,store,services,types,hooks,utils,data}` | Frontend source |
| `frontend/src/index.css`, `frontend/tailwind.config.js` | Design system + theme tokens |
| `docker/sandbox/Dockerfile.*`, `docker-compose.yml`, `Dockerfile` | Sandbox images + deploy |
| `docs/` | PRD, ARCHITECTURE, specs, `agents/` (issue-tracker, triage-labels, domain) |

## Development Commands

**Backend** (use the Maven wrapper):
```bash
./mvnw clean install            # build
./mvnw spring-boot:run         # run on :8080 (needs MySQL 8 + user graphuser/graphpass + db graph_db)
./mvnw test                    # all tests
./mvnw test -Dtest=ClassName   # single test class
```
Full stack: `run.bat` / `run.sh` → `docker compose up -d --build`. Sandbox images are **not** built by run scripts — build once with `docker compose --profile sandbox build`.

**Frontend** (Node 18, npm — no Bun):
```bash
cd frontend && npm install
npm run dev      # :3000, proxies /api → :8080
npm run build    # production build
npm run preview  # serve build
npm run lint     # eslint . --ext .js,.jsx --report-unused-disable-directives
```
⚠️ **`npm run lint` fails on ANY warning (`--max-warnings 0`).** Keep imports tidy and avoid unused vars.

## Code Conventions & Common Patterns

- **Java:** package `com.graphapp`; Lombok `@Getter/@Setter/@Builder` on entities/DTOs — keep using Lombok, do **not** hand-write getters/setters. JPA `ddl-auto=update` (schema auto-migrated; no Flyway/Liquibase — don't add manual DDL unless intentional). Service layer is inconsistently interface+impl vs direct class — **match the specific module's existing pattern**.
- **Algorithms** use JGraphT; convert domain↔JGraphT via `util/JGraphTConverter` and generate via `util/GraphGenerator`.
- **Untrusted contributed code** must always go through `CodeExecutionService`/`SandboxExecutionEngine` (Docker) — never execute inline. Respect `app.algorithm.*` (max-vertices 10000, max-edges 50000, timeout 60s) and `app.sandbox.*` limits.
- **Frontend:** functional React + hooks; Zustand for state; axios via `services/api.js`; Tailwind utilities. Use the **design-system component classes** (`card`, `panel`, `btn-primary/secondary/danger/ghost`, `input-field`, `badge badge-*`) and **semantic tokens** (`night`/`accent`/`ink`/`edge`) — do not hardcode colors; respect dark/light theming via CSS vars. `components/ui/` primitives are the canonical dark-themed controls.
- **Icons:** `lucide-react` (the ui-ux skill recommends Phosphor; repo uses lucide — stay consistent).
- **Error handling:** backend returns structured errors; frontend surfaces via `react-hot-toast` + inline `ui/Input` `error` prop. Don't swallow errors silently.
- **Async:** backend Spring async where needed; frontend `async/await` + Zustand actions; `api.js` attaches Bearer token and redirects on 401/403.

## Important Files

- **Entry point:** `src/main/java/com/graphapp/GraphappApplication.java` — **not** `GraphAlgorithmSystemApplication` (README is stale/wrong).
- **Backend config:** `src/main/resources/application.properties`.
- **Sandbox:** `service/execution/{AlgorithmExecutionDispatcher,CodeExecutionService,SandboxExecutionEngine}.java`, `docker/sandbox/Dockerfile.*`, `docker-compose.yml`.
- **Frontend design system:** `frontend/src/index.css`, `frontend/tailwind.config.js`, `frontend/src/theme.js`, `frontend/src/components/ThemeToggle.jsx`.
- **Frontend state/API:** `frontend/src/store/{authStore,graphStore,notificationStore}.js`, `frontend/src/services/api.js`.
- **Behavioral rules:** `CLAUDE.md`.

## Runtime / Tooling Preferences

- Backend: Java 17, Maven (`./mvnw`), Spring Boot 3.2.1, Docker + Docker socket, MySQL 8.0.
- Frontend: Node 18, **npm** (no Bun), Vite 5, React 18, Tailwind 3.3.6, PostCSS, ESLint (0-warning gate).
- No CI workflows, no coverage tooling present.

## Testing & QA

- **Backend:** JUnit5 + Mockito + Spring Boot Test. 23 test classes under `src/test/java/com/graphapp` (`GraphappApplicationTests` context-loads smoke, `@WebMvcTest` controller slices, pure Mockito service units). Run `./mvnw test`. `@SpringBootTest` paths need a **live MySQL** (`jdbc:mysql://localhost:3306/graph_db`) — no test profile, no H2/Testcontainers, no JaCoCo, no coverage gate.
- **Frontend:** **no automated unit/component tests** — no vitest/jest, `package.json` has no `test` script, `__tests__/` is empty. `@playwright/test` is a dep but there is **no config/specs** — only ad-hoc manual smoke scripts (`verify-*.mjs`, `test-bug.mjs`) that drive headless Chromium against a running server.
- **Missing:** frontend tests, backend test profile/embedded DB, coverage, CI.

## Agent Tooling & Workflow (operational — REQUIRED)

This project uses **one** MCP server: **CodeGraph** (`codegraph_explore`) — a local SQLite knowledge graph of symbols/edges/files that returns verbatim source plus call paths and a blast-radius summary in one call. **Serena and GitNexus have been removed** from this project's MCP config, skills and memories (their CLIs are uninstalled too); do not attempt `mcp__serena_*` / `mcp__gitnexus_*`.

- Registered in `.mcp.json`, `.omp/mcp.json`, `.gemini/settings.json`, `opencode.jsonc` — launched as `codegraph serve --mcp` (stdio) by the harness, never by hand.
- Install: `npm i -g @colbymchenry/codegraph`.
- Index lives in `.codegraph/` (machine-local, gitignored). If it is missing, ask the user to run `codegraph init` — agents must **not** index on their own.

Per-task workflow:
1. **Understand before editing:** call `codegraph_explore` instead of reading whole files with `read`/`grep`.
2. **Before editing a symbol:** check its call paths/blast radius via `codegraph_explore` and report the affected scope; stop and warn if the change is wide-reaching.
3. **Exceptions — use native `read`/`grep`:** non-text files (images/PDF/binary), logs/build output, and files CodeGraph does not index (`.md`, `.sql`); also small scope (<5 files with known paths), where index over-fetch costs ~30% more than a direct read.
4. **Before committing:** `git status` + `git diff` to confirm only the intended files changed.

All shell commands (build/test/git/npm/mvn/docker) go through the harness `bash` tool.

## Shell Command Permissions (bash)

The harness's `bash` tool runs under an **allow-by-default** policy with an explicit denylist for destructive/irreversible commands. This is enforced by config, not just convention — do not attempt these commands even if a task seems to justify them; ask the user to run them manually instead.

```json
"permission": {
  "external_directory": "allow",
  "bash": {
    "*": "allow",
    "format *": "deny",
    "diskpart*": "deny",
    "fdisk*": "deny",
    "mkfs*": "deny",
    "bcdedit*": "deny",
    "reg delete*": "deny",
    "net user *": "deny",
    "net localgroup *": "deny",
    "cipher /w*": "deny",
    "git push --force*": "deny",
    "iwr * | iex*": "deny"
  }
}
```

- **`external_directory: allow`** — the agent may read/write outside the project root when a task genuinely requires it (e.g. shared libs, system config). Still prefer staying within the repo unless there's a clear reason not to.
- **`bash: "*": allow`** — all shell commands are permitted by default (build, test, git, npm, mvn, docker, etc.), **except** the explicit denies below.
- **Denied, always** (disk/partition/boot-critical, unrecoverable, or account/security-destructive):
  - `format *`, `diskpart*`, `fdisk*`, `mkfs*` — disk formatting/partitioning.
  - `bcdedit*` — Windows boot configuration.
  - `reg delete*` — registry key deletion.
  - `net user *`, `net localgroup *` — Windows account/group management.
  - `cipher /w*` — secure-wipe of free disk space.
  - `git push --force*` — force push (history-destructive on shared branches).
  - `iwr * | iex*` — download-and-execute pattern (arbitrary remote code execution via PowerShell).
- If a task appears to require one of these, **stop and explain to the user why**, then ask them to run the command manually — don't look for an equivalent workaround command that bypasses the pattern match (e.g. don't substitute `Remove-Item` loops for `format`, or `git push -f` variants for `--force`).