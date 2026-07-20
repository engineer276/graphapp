# Graph Algorithm System — Core Map

Web app for graph generation + algorithm execution. Two separate builds, NOT a shared-toolchain monorepo.

## Source map
- **Backend (primary app):** Maven/Spring Boot at repo root (`pom.xml`, `src/`). Package root `com.graphapp`. Entry point `com.graphapp.GraphappApplication` (NOT `GraphAlgorithmSystemApplication` as stale README claims).
- **Frontend:** Vite + React 18 in `frontend/` (own `package.json`). Served on :3000, proxies `/api` → `localhost:8080`.
- Root `package.json` is unused — always use `frontend/package.json`.

## Module references
- Backend details: `mem:backend/core`
- Frontend details: `mem:frontend/core`

## Cross-cutting memories
- Tech stack + versions: `mem:tech_stack`
- Commands to run: `mem:suggested_commands`
- Style/conventions: `mem:conventions`
- Task-done verification: `mem:task_completion`

## Gotchas (verified)
- README.md is stale AND partly Vietnamese — trust code over it.
- CLAUDE.md holds behavioral guidance (duplicated block + agent skills); GEMINI.md and AGENTS.md hold a CodeGraph block.
- CodeGraph MCP is configured in `opencode.jsonc` but no `.codegraph/` index exists locally; treat CodeGraph as optional.
- Full-stack via `run.sh`/`run.bat` (Docker). Code-execution sandbox images are NOT built by normal `up` — see `mem:backend/core`.
