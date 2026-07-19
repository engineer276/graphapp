# Remaining Work — Post Phase 4c

Scan-based follow-up to `implementation_plan.md`. Items below are NOT yet implemented or deviate from the plan. Each item traces to a plan section.

> [!NOTE]
> Phases 1–4c, Phase 2 services, and all role-based pages are confirmed present. This file covers only the gaps.

## Open Questions (need user decision)

- **Q1**: Fix graph ownership scoping (#1)? It is a real authz gap (any USER can read/delete another USER's graph).
- **Q2**: Create `ExportToolbar.jsx` as a separate component (plan-named) or keep export inline in `GraphViewer`/`GraphList`?
- **Q3**: Delete stale duplicate files (#4)? CLAUDE.md says don't delete pre-existing dead code unless asked — confirming.
- **Q4**: Keep `DataSeeder.java` instead of `data.sql` (deviation, functionally equivalent)?

---

## 1. [HIGH] Graph ownership scoping (Phase 1 — GraphController)

Plan ref: Phase 1 → GraphController "All graph operations scoped to current user (from JWT)", "verify ownership".

### Current state
- `GraphController` mapped at `/api/user/graphs` with `@PreAuthorize("hasRole('USER')")` but does NOT inject the authenticated user.
- `GraphService.getAllGraphs()` → `graphRepository.findAllOrderByCreatedAtDesc()` returns **all** graphs, not the current user's.
- `getGraph`/`deleteGraph` operate by `id` with no owner check → cross-user access.

### Changes
- [MODIFY] `src/main/java/com/graphapp/controller/GraphController.java`
  - Inject current user: `@AuthenticationPrincipal` or `SecurityContextHolder.getContext().getAuthentication()` → resolve `userId`.
  - Pass `userId` into service calls.
- [MODIFY] `src/main/java/com/graphapp/service/GraphService.java`
  - `getAllGraphs(userId)` → `graphRepository.findByUserIdOrderByCreatedAtDesc(userId)`.
  - `generateGraph`/`createManualGraph` → set `graph.userId` from current user.
  - `getGraph(id, userId)` / `deleteGraph(id, userId)` → load, assert `graph.userId == userId` else 403.
- [MODIFY] `src/main/java/com/graphapp/repository/GraphRepository.java`
  - Add `findByUserIdOrderByCreatedAtDesc(Long userId)`.

### Verify
- As USER-A, `GET /api/user/graphs` returns only A's graphs.
- As USER-A, `GET /api/user/graphs/{B-id}` → 403.
- Existing tests (`mvn test`) still pass.

---

## 2. [HIGH] ExportToolbar component + PNG/SVG (Phase 5)

Plan ref: Phase 5 → [NEW] `ExportToolbar.jsx`, GraphCanvas "Highlight system" + PNG/SVG via `cy.png()`/`cy.svg()`.

### Current state
- `components/ExportToolbar.jsx` — MISSING.
- JSON/CSV export inline in `GraphList.jsx` / `GraphViewer.jsx`.
- No PNG/SVG export anywhere (`cy.png()` / `cy.svg()` unused).

### Changes
- [NEW] `frontend/src/components/ExportToolbar.jsx`
  - Props: `graphId`, `cy` (cytoscape instance ref).
  - Buttons: Export JSON, Export CSV, Export PNG, Export SVG.
  - JSON/CSV → call `exportAPI` (`/user/graphs/{id}/export/...`), trigger download.
  - PNG/SVG → `cy.png({...})` / `cy.svg({...})` → Blob → download.
- [MODIFY] `frontend/src/components/GraphCanvas.jsx`
  - Expose `cy` instance (forwardRef or callback) so ExportToolbar can call `cy.png()`/`cy.svg()`.
- [MODIFY] `frontend/src/pages/User/GraphViewer.jsx`
  - Replace inline JSON/CSV buttons with `<ExportToolbar graphId={id} cy={cy} />`.

### Verify
- `npm run lint` clean.
- Manual: open a graph → Export PNG downloads an image, SVG downloads vector, JSON/CSV download.

---

## 3. [MEDIUM] Docker sandbox images (Phase 5)

Plan ref: Phase 5 → [NEW] `docker/sandbox/Dockerfile.java|.python|.cpp`; [MODIFY] `Dockerfile` install docker CLI.

### Current state
- `docker/sandbox/*` — MISSING. `CodeExecutionService` uses public images directly (`python:3.11-slim`, `openjdk:21-jdk-slim`, `gcc:13`).
- Backend `Dockerfile` does NOT install docker CLI.

### Changes
- [NEW] `docker/sandbox/Dockerfile.java` — minimal `openjdk:21-slim` build, no network, resource limits, stdin/stdout JSON protocol.
- [NEW] `docker/sandbox/Dockerfile.python` — minimal `python:3.11-slim`, no network.
- [NEW] `docker/sandbox/Dockerfile.cpp` — `gcc:13-slim` compile+run, no network.
- [MODIFY] `Dockerfile` — install docker CLI (`apt-get install -y docker.io` or copy static binary) so backend can spawn sandbox containers via mounted socket.
- [MODIFY] `docker-compose.yml` — replace public image references with built sandbox images; keep `/var/run/docker.sock` mount + isolated `code-sandbox` network.

### Verify
- `docker compose build` succeeds.
- Contributor "Run Tests" executes in isolated container.

---

## 4. [LOW] Remove stale duplicate files

Plan ref: Phase 4 restructure moved/renamed several pages.

### Files to delete (confirm with user — CLAUDE.md: don't delete pre-existing dead code unless asked)
- `frontend/src/pages/HomePage.jsx` — superseded by `PublicLanding.jsx`.
- `frontend/src/pages/Contribute/` (entire folder) — old `Contribute` naming, superseded by `pages/Contributor/`.
  - `ContributeLayout.jsx`, `BasicInfoStep.jsx`, `DefineInputStep.jsx`, `ProcessingLogicStep.jsx`, `VisualizationScriptStep.jsx`, `sampleGraph.js`
- `frontend/src/pages/User/Dashboard.jsx` — placeholder, not in any route.

### Verify
- `npm run build` succeeds after removal.

---

## 5. [OPTIONAL] DataSeeder vs data.sql (deviation)

Plan ref: Phase 1 → [NEW] `data.sql`.

### Current state
- Seeding implemented via `src/main/java/com/graphapp/config/DataSeeder.java` (CommandLineRunner) instead of `data.sql`. Seeds admin `admin@graphapp.com` / `Admin@123` + 11 builtin algorithms. Functionally equivalent.

### Decision
- Keep `DataSeeder.java` (no change) unless literal `data.sql` is required.

---

## Implementation Order

| Order | Item | Testable via |
|-------|------|--------------|
| 1 | #1 Graph ownership scoping | Postman/Swagger — cross-user 403 |
| 2 | #2 ExportToolbar + PNG/SVG | Browser — graph viewer export |
| 3 | #3 Docker sandbox images | `docker compose build` + contributor run-tests |
| 4 | #4 Delete stale files | `npm run build` |
| 5 | #5 DataSeeder (no-op) | — |
