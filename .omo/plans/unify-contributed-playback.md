# unify-contributed-playback - Work Plan

## TL;DR (For humans)

**What you'll get:** Admin-approved contributed algorithms (e.g. Python "Dijkstra") get the *same* Run Algorithm experience as builtin ones — step playback, edge/vertex highlight, animation — not just a static path/graph dump. Works for every category, driven by whatever the contributed stdout JSON contains (`path` → START/VISIT/END steps; `edges`/`mst` → ADD_EDGE steps).

**Why this approach:** Both halves of the blocker sit in shallow, already-recognized spots:
- Backend `executeContributed()` hardcodes `steps = []` even after extracting `path`, while `executeBuiltin()` synthesizes steps from `path`/edge list.
- Frontend `GraphViewer.jsx` only renders the playback panel when `source === 'BUILTIN'`, but the result viewer/canvas are already data-driven on `steps.length`.

**What it will NOT do:** No new algorithm business logic, no schema changes, no new endpoints, no new npm deps, no touching builtin service internals.

**Effort:** Short
**Risk:** Low — the backend change is additive (fill `steps` only when present); the frontend change is one gate widening.

**Upstream of this plan:** `highlight-contributed-path` (completed) extracted `path` from said stdout and added `PathResult`. This plan reuses that extraction and adds the missing playback layer.

Your next move: Run `$start-work` to execute.

---

> TL;DR (machine): Short effort, low risk. Backend `executeContributed()` synthesizes playback steps (path→START/VISIT/END, edges/mst→ADD_EDGE) mirroring `executeBuiltin()`. Frontend `GraphViewer` playback gate widens from `source === 'BUILTIN'` to data-driven `steps.length > 0`. 2 files + tests.

## Scope
### Must have
- Backend: `executeContributed()` fills result `steps` when contributed stdout JSON yields a `path` array (via existing `buildStepsFromPath`) or an `edges`/`mst` array (via existing `buildStepsFromEdgeList`); JSON `steps`/`traversalOrder` arrays passed through/mapped when present.
- Frontend: `GraphViewer.jsx` renders `PlaybackControlPanel` when the result has steps (`totalSteps > 0`), no longer keyed on `source === 'BUILTIN'`.
- Regression: builtin algorithm playback unaffected; contributed result with no stps degrades gracefully (no panel, static result as today).
- Unit tests: `AlgorithmExecutionDispatcherTest` gains cases asserting contributed Dijkstra-style path → steps synthesized; contributed no-path → steps empty (no crash).
### Must NOT have (guardrails, anti-slop, scope boundaries)
- No changes to builtin execution paths / service internals (only the shared `buildStepsFromPath`/`buildStepsFromEdgeList` are reused as-is).
- No new API endpoints.
- No database schema changes; no `AlgorithmResult` DTO field addition (already has `steps`, `path`, `algorithmName`).
- No new npm dependencies.
- No changes to `GraphCanvas.jsx` (already animates from `steps`).
- No commit conflicts: do not alter `executeBuiltin()` or `buildStepsFrom*`.

## Verification strategy
> Zero human intervention - all verification is agent-executed.
- Test decision: tests-first for backend synthesis (new test methods), then manual/API verification.
- Evidence: `.omo/evidence/ulw/unify-contributed-playback/a1/task-<N>.txt`

## Execution strategy
### Parallel execution waves
> Wave 1: Backend (task 1) + Frontend (task 2) are independent (no shared file) — run in parallel. Wave 2: verification (task 3, blocked by 1+2).

### Dependency matrix
| Todo | Depends on | Blocks | Can parallelize with |
| --- | --- | --- | --- |
| 1. Backend synthesise steps | none | 3 | 2 |
| 2. Frontend gate | none | 3 | 1 |
| 3. Verify (API + tests) | 1, 2 | none | — |

## Todos

- [x] 1. Backend: `executeContributed()` synthesises playback steps
  What to do / Must NOT do: In `AlgorithmExecutionDispatcher.executeContributed()` (currently ends by building a result with `.steps(new ArrayList<>())`), after the existing `extractedPath` parsing block, also parse `edges`/`mst` (array of "A-B (w)" strings or {from,to} objects) and `steps`/`traversalOrder` arrays from the contributed stdout JSON. Build steps in this priority: explicit steps/traversalOrder array → `buildStepsFromPath(extractedPath)` → `buildStepsFromEdgeList(edges)`. Set `.steps(steps)` on the result. Do NOT modify `executeBuiltin()`, `buildStepsFromPath`, or `buildStepsFromEdgeList`. Keep `path` and `result` fields as today. Add unit tests in `src/test/java/com/graphapp/service/execution/AlgorithmExecutionDispatcherTest.java` (add new test methods; the class already has a `contributed` helper — extend it): (a) contributed Dijkstra stdout with `path:["A","B","C","D","E"]` → result steps non-empty, first step type START nodeId A, last type END nodeId E; (b) contributed stdout with `mst:["A-B (1.00)","B-C (2.00)"]` → steps non-empty, ADD_EDGE with fromNodeId A toNodeId B; (c) contributed stdout JSON with no path/edges/steps → steps empty, success true, no exception.
  Parallelization: Wave 1 | Blocked by: none | Blocks: 3
  References: `src/main/java/com/graphapp/service/execution/AlgorithmExecutionDispatcher.java:133-182` (executeContributed), `:184-208` (buildStepsFromPath), `:211-233` (buildStepsFromEdgeList), `src/test/java/com/graphapp/service/execution/AlgorithmExecutionDispatcherTest.java`
  Acceptance criteria (agent-executed): `mvn test -Dtest=AlgorithmExecutionDispatcherTest` passes with new cases; no compile errors.
  QA scenarios: happy (path→steps), MST edges→ADD_EDGE, no-path (empty steps, success), non-JSON stdout (no crash).
  Evidence .omo/evidence/ulw/unify-contributed-playback/a1/task-1-backend-steps.txt
  Commit: Y | feat(algo): synthesise playback steps for contributed algorithms

- [x] 2. Frontend: `GraphViewer.jsx` shows playback for contributed results
  What to do / Must NOT do: In `frontend/src/pages/User/GraphViewer.jsx`, change the playback-panel gate at line ~394 from `algorithmResult.source === 'BUILTIN'` to a data-driven conditional driven by existing derived state — i.e. render when `algorithmResult && totalSteps > 0`. There is already a `useMemo` computing `totalSteps` (line ~67) from steps/path/mst. Do NOT change `GraphCanvas.jsx`, `PlaybackControlPanel.jsx`, `ResultsViewer.jsx`, or the store. Verify `npm run lint` (zero warnings) and `npm run build` pass.
  Parallelization: Wave 1 | Blocked by: none | Blocks: 3
  References: `frontend/src/pages/User/GraphViewer.jsx:67-158` (totalSteps useMemo), `:394-423` (playback panel gate), `frontend/src/components/GraphCanvas.jsx:203,232,349,401,451` (already steps-driven)
  Acceptance criteria (agent-executed): `cd frontend && npm run lint` exits 0; `npm run build` succeeds.
  QA scenarios: contributed result with steps → panel visible; builtin still works; contributed with no steps → panel hidden, no crash.
  Evidence .omo/evidence/ulw/unify-contributed-playback/a1/task-2-frontend-gate.txt
  Commit: Y | feat(ui): show playback panel for contributed algorithm steps

- [ ] 3. Verify: contributed Dijkstra end-to-end has working playback
  What to do / Must NOT do: Update DB algorithm (the "Dijkstra" contributed Python algorithm, id=47 if unchanged) code/stdout to return a JSON with `path` and/or `edges`. Rebuild backend, run the full unit-test class, then execute via API (`POST /api/user/algorithms/execute` with graphId+source+target) and assert the response carries non-empty `steps`. Optionally Playwright E2E as USER: run contributed Dijkstra, assert playback panel appears and edges animate. Do NOT alter builtin algorithm registration/definitions.
  Parallelization: Wave 2 | Blocked by: 1, 2 | Blocks: none
  References: `AlgorithmExecutionDispatcher.java:133-182`, `GraphViewer.jsx:394`
  Acceptance criteria (agent-executed): `mvn test -Dtest=AlgorithmExecutionDispatcherTest` green; API response for contributed Dijkstra includes `steps` array non-empty; browser (if E2E) shows playback panel.
  QA scenarios: API steps present; panel shows; builtin regression (dijkstra builtin still plays).
  Evidence .omo/evidence/ulw/unify-contributed-playback/a1/task-3-verify.txt
  Commit: N (verification + optional DB data change)

## Final verification wave
> Runs in parallel after ALL todos. ALL must APPROVE. Surface results and wait for the user's explicit okay before declaring complete.
- [ ] F1. Plan compliance audit — todos 1-3 done, scope not exceeded
- [ ] F2. Code quality review — lint 0 warnings, no unused imports, CLAUDE.md followed
- [ ] F3. Real execution — contributed Dijkstra API returns non-empty steps; playback panel visible
- [ ] F4. Scope fidelity — only `AlgorithmExecutionDispatcher.java`, `GraphViewer.jsx`, test file changed; builtin paths untouched

## Commit strategy
Single feature commit per backend and frontend change (todo 1, todo 2). Verification (todo 3) not committed.

## Success criteria
1. `mvn test -Dtest=AlgorithmExecutionDispatcherTest` passes with new contributed-step cases.
2. API: contributed Dijkstra response includes non-empty `steps` array (START/VISIT/END from path).
3. Frontend: `npm run lint` exits 0, `npm run build` succeeds.
4. E2E/browser: playback panel appears and animates for contributed Dijkstra.
5. Graceful: contributed result with no path/edges/steps → steps empty, no crash, static result as today.
6. Regression: builtin algorithm playback unchanged.