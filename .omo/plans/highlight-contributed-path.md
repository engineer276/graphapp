# highlight-contributed-path - Work Plan

## TL;DR (For humans)

**What you'll get:** Contributed algorithms that return a `path` field will now highlight edges on the Cytoscape graph and display path information in the result panel.

**Why this approach:** The GraphViewer/GraphCanvas already handle `algorithmResult.path` — only 2 files need changes: backend extracts `path` from stdout, frontend displays it.

**What it will NOT do:** No changes to builtin algorithms, no new API endpoints, no schema changes.

**Effort:** Short
**Risk:** Low — try/catch fallback, no existing code paths broken
**Decisions to sanity-check:** None — minimal surgical change

Your next move: Run `$start-work` to execute.

---

> TL;DR (machine): Short effort, low risk. Backend parses contributed stdout JSON to extract `path`; frontend adds PathResult display component. 2 files changed.

## Scope
### Must have
- Backend extracts `path` field from contributed algorithm stdout JSON
- Frontend displays path information in result panel (PathResult component)
- Cytoscape graph highlights edges along the path
- Graceful degradation when stdout is not JSON or has no `path` field
- Sample algorithm code + test case provided for admin form
### Must NOT have (guardrails, anti-slop, scope boundaries)
- No changes to builtin algorithm execution paths
- No new API endpoints
- No database schema changes
- No new npm dependencies
- No modifications to GraphViewer.jsx or GraphCanvas.jsx (they already work)
- No modifications to AlgorithmResult.java (already has `path` field)

## Verification strategy
> Zero human intervention - all verification is agent-executed.
- Test decision: tests-after + manual verification
- Evidence: `.omo/evidence/ulw/highlight-contributed-path/a1/task-<N>.txt`

## Execution strategy
### Parallel execution waves
> Wave 1: Backend only (task 1). Wave 2: Frontend only (task 2, blocked by 1). Wave 3: Full-stack verification (task 3, blocked by 1+2).

### Dependency matrix
| Todo | Depends on | Blocks | Can parallelize with |
| --- | --- | --- | --- |
| 1. Backend extract path | none | 2, 3 | — |
| 2. Frontend PathResult | 1 | 3 | — |
| 3. Full-stack E2E | 1, 2 | none | — |

## Todos

- [x] 1. Backend: Extract `path` from contributed algorithm stdout
  What to do / Must NOT do: In `AlgorithmExecutionDispatcher.executeContributed()`, after getting `codeResult.getStdout()`, try to parse it as JSON using Jackson ObjectMapper. If the parsed object has a `"path"` array field, extract it as `List<String>` and set `.path(extractedPath)` on the `AlgorithmResult` builder. Wrap in try/catch — if stdout is not JSON or has no `path`, leave `.path(null)`. Do NOT change any other method signatures or add new public methods.
  Parallelization: Wave 1 | Blocked by: none | Blocks: 2
  References: `src/main/java/com/graphapp/service/execution/AlgorithmExecutionDispatcher.java:131` (executeContributed method), `src/main/java/com/graphapp/dto/AlgorithmResult.java:20` (path field)
  Acceptance criteria (agent-executed): `docker compose build backend` succeeds; POST `/api/user/algorithms/execute` with a contributed algorithm that returns `{"path":["A","B"]}` in stdout → response includes `"path":["A","B"]`
  QA scenarios: happy path (JSON with path), failure path (non-JSON stdout), missing path field. Evidence .omo/evidence/ulw/highlight-contributed-path/a1/task-1-backend-extract-path.txt
  Commit: Y | feat(algorithm): extract path from contributed stdout JSON

- [x] 2. Frontend: Add PathResult component to ResultsViewer
  What to do / Must NOT do: In `frontend/src/components/ResultsViewer.jsx`, add a `PathResult` component that renders when `result.path` is a non-empty array and `result.algorithmName` is not a handled builtin (BFS/DFS/MST/coloring/community/PageRank). Display path vertices as a horizontal chain with arrows. If `result.result` is a JSON string parseable as object with `totalWeight`, show it. If `distances` key exists, show a simple distances table. Do NOT modify existing components — only add the new one and wire it into the main render.
  Parallelization: Wave 2 | Blocked by: 1 | Blocks: 3
  References: `frontend/src/components/ResultsViewer.jsx:14-640` (full component), `frontend/src/pages/User/GraphViewer.jsx:124-134` (already handles algorithmResult.path)
  Acceptance criteria (agent-executed): `cd frontend && npm run lint` exits 0 with zero warnings; `npm run build` succeeds; PathResult renders when result.path exists
  QA scenarios: happy path (path array present), no path (null/empty), builtin algorithm (should not show PathResult). Evidence .omo/evidence/ulw/highlight-contributed-path/a1/task-2-frontend-path-result.txt
  Commit: Y | feat(results): add PathResult display for contributed algorithms

- [ ] 3. Backend + Frontend: Full-stack verification with sample algorithm
  What to do / Must NOT do: Update the DB id=47 algorithm code to the sample Dijkstra that returns `{"distances":..., "path":[...], "source":..., "target":..., "totalWeight":...}`. Rebuild backend. Execute via API and verify `path` field is present in response. Run browser E2E: login as USER, navigate to graph, run contributed Dijkstra, verify edges highlighted on Cytoscape and PathResult displayed in result panel. Take screenshot as evidence.
  Parallelization: Wave 3 | Blocked by: 1, 2 | Blocks: none
  References: `AlgorithmExecutionDispatcher.java:131`, `ResultsViewer.jsx`, `GraphViewer.jsx:124-134`, `GraphCanvas.jsx:189-260`
  Acceptance criteria (agent-executed): API response includes `"path":["A","B","C","D","E"]`; browser E2E shows highlighted edges + PathResult panel; screenshot saved
  QA scenarios: API verify (curl/Invoke-RestMethod), browser E2E (Playwright). Evidence .omo/evidence/ulw/highlight-contributed-path/a1/task-3-e2e-verification.txt
  Commit: N (DB data change, not code)

## Final verification wave
> Runs in parallel after ALL todos. ALL must APPROVE. Surface results and wait for the user's explicit okay before declaring complete.
- [ ] F1. Plan compliance audit — all 3 tasks completed, no scope creep
- [ ] F2. Code quality review — no lint warnings, no unused imports, CLAUDE.md guidelines followed
- [ ] F3. Real manual QA — API returns path field, browser shows highlighted edges + PathResult panel
- [ ] F4. Scope fidelity — only 2 files changed (AlgorithmExecutionDispatcher.java, ResultsViewer.jsx), no builtin algorithms affected

## Commit strategy

## Success criteria
1. Backend: `docker compose build backend` succeeds
2. API: POST `/api/user/algorithms/execute` with contributed algorithm returning `{"path":["A","B"]}` → response includes `"path":["A","B"]`
3. Frontend: `cd frontend && npm run lint` exits 0, `npm run build` succeeds
4. E2E: Browser test shows highlighted edges on Cytoscape + PathResult panel in results
5. Graceful: Non-JSON stdout or missing `path` field → no crash, path=null
