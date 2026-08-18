# algo-unification-role-fixes - Work Plan

## TL;DR (For humans)

**What you'll get.** Four bugs fixed end-to-end: (1) a "Become Contributor" nav item appears for `role='user'` in UserLayout and the broken `/profile` navigation is corrected to `/user/profile`; (2) Bellman-Ford relaxes both edge directions on undirected graphs so the shortest path is correct; (3) contributor algorithms render highlight/visualization identically to built-in ones — the dispatcher parses stdout JSON into a structured `result` object, reuses contributor-provided `steps` when present, synthesizes `START/VISIT/END` or `ADD_EDGE` steps when absent, and forwards `totalWeight`/`statistics`/`executionTimeMs`; (4) a unified I/O contract (ADR-002) governs contributor input (`vertices:[{id,label}]`, `edges:[{from,to,weight}]`, `source`, `target`) and output (`{success, path?|edges?, totalWeight?, steps?, statistics?, distances?}`), with 11 Python templates rewritten as canonical references and a README explaining the schema per category.

**Why this approach.** Issues 3+4 share one root: there is no contract between contributor code and the dispatcher/frontend, so each side guesses and they diverge. Fixing the contract first (Wave 1) makes the dispatcher fix (Wave 2) a straightforward parser, not a heuristic. Fixing Bellman-Ford (Wave 2) is a one-method correctness fix that depends on nothing. The frontend nav fix (Wave 3) is independent and trivial. The hybrid schema (F2) was chosen because it sets a low bar for contributors (only `success` + `path` or `edges` required) while rewarding rich output (`steps`, `statistics`) — backward compatible with the 11 Python templates we rewrite, and forward compatible with Java/C++ templates we do NOT rewrite this plan (noted as a gap in ADR-002).

**What it will NOT do.** No Java/C++ template rewrite (18 files) — F4 decision, ADR-002 notes the gap. No frontend test framework (repo has none — `npm run lint` + manual QA). No DB migration (schema unchanged; only `serializeGraph` runtime output changes). No change to `AlgorithmResult`/`AlgorithmStep` DTOs (already have the fields). No change to `VisualizationType` enum (6 types cover all categories). No change to built-in algorithm services except `bellmanFord` (Dijkstra/A*/Kruskal/Prim/etc. already correct). No change to `ProtectedRoute` hierarchy (prior plan did it correctly). No polling/SSE/WS. No endpoint renames. No change to `contributionAPI` API paths in `api.js` (backend `/api/contributor/**` already broadened to admin in prior plan). No approve-with-note on role upgrade (prior plan scope). No migration script for existing approved Java/C++ contributor algorithms in DB — flagged as R2 risk in ADR-002, out of scope this plan.

**Effort.** Backend: ~3 files edited (`ShortestPathService.java`, `AlgorithmExecutionDispatcher.java`, + 1 new test file) + 11 Python template files rewritten + 2 new docs (ADR-002, glossary) + 1 README. Frontend: ~2 files edited (`UserLayout.jsx`, `GraphViewer.jsx`) + verify `api.js` needs no change. ~2-3 sessions.

**Risk.** MEDIUM. (1) `serializeGraph` change is cross-cutting — every contributor execution uses it; existing approved Java/C++ algorithms in DB will break (R2 — out of scope, ADR-002 notes migration path). (2) `bellmanFord` fix changes results — if any existing test asserts the old (incorrect) path, it fails (R3 — todo 5 includes test update). (3) `executeContributed` parser must handle non-JSON stdout gracefully (legacy/buggy contributor code) — degrade to empty steps + raw string in `errorMessage`, never crash. (4) Frontend `GraphViewer` subgraph fix must handle both object result (`{edges:[...]}`) and array result (`["A-B (1.50)"]`) — built-in Kruskal returns `List<String>`, contributor may return either; both must highlight. (5) Java/C++ templates (18 files) will break with new `serializeGraph` output — F4 deferred them; ADR-002 documents the gap and the migration trigger.

**Decisions.** F1 nav item + bug fix · F2 hybrid schema · F3 object vertices `[{id,label}]` · F4 Python-only templates · F5 tests-after (JUnit+Mockito + `npm run lint` + manual QA).

## Scope

### Scope IN
- **C1 role-upgrade-entry:** fix `UserLayout.jsx:121` `navigate('/profile')`→`navigate('/user/profile')`; add nav item "Become Contributor" (icon `ArrowUpCircle` from lucide-react) in `navFor()` for `role==='user'` only (contributors/admins already have the role and don't need it).
- **C2 bellman-ford-fix:** `ShortestPathService.bellmanFord` (line 194-227) — for undirected graphs, relax both `dist(u)+w < dist(v)` AND `dist(v)+w < dist(u)` per edge; for directed graphs keep single direction. Use `jgraph.getType().isUndirected()`. Also fix `anyEdgeRelaxable` (line 283-293) symmetrically for negative-cycle detection.
- **C3 contributor-result-unification:** `AlgorithmExecutionDispatcher.executeContributed` (line 150-225) — parse stdout JSON into structured object; set `.result(parsedJson)` (NOT raw string); extract `totalWeight` from root if present; set `executionTimeMs` from sandbox timing; if root has `steps` array, map to `AlgorithmStep` list and use them; else synthesize via `buildStepsFromPath`/`buildStepsFromEdgeList` (existing logic); set `statistics` from root if present. Fix frontend `GraphViewer.jsx` subgraph case (line 241-258) to ALSO handle `Array.isArray(result)` (array of strings "A-B (w)" or array of `{from,to,weight}` objects) in addition to `result.mstEdges`/`.edges`/`.cliqueEdges` object keys — so built-in Kruskal (`List<String>`) AND contributor (`{edges:[...]}` or `[{from,to,weight}]`) both highlight.
- **C4 io-contract-template-standardization:** write ADR-002 (unified I/O contract) + glossary; fix `serializeGraph` (dispatcher:295-329) to emit `vertices:[{id,label}]` instead of `["A","B"]`; rewrite 11 Python templates (`shortest_path.py`, `mst.py`, `traversal_bfs.py`, `clique.py`, `centrality.py`, `community.py`, `clustering.py`, `graph_coloring.py`, `cp_solver.py`, `constrained_clustering.py`, `other.py`) to read object vertices (`v["id"]`) and output hybrid schema JSON; write `frontend/src/data/templates/README.md` explaining input format, output schema, and per-category examples.

### Scope OUT (Must-NOT-Have)
- No Java/C++ template rewrite (18 files) — F4 decision; ADR-002 documents the gap.
- No frontend test framework (repo has none — `npm run lint` + manual QA only).
- No DB migration (schema unchanged; only `serializeGraph` runtime output changes).
- No change to `AlgorithmResult` / `AlgorithmStep` DTOs (already have the fields).
- No change to `VisualizationType` enum (6 types cover all categories).
- No change to built-in algorithm services except `bellmanFord` (Dijkstra/A*/Kruskal/Prim/PageRank/MaxClique/GraphColoring/Louvain/Traversal/CPSolver already correct).
- No change to `ProtectedRoute` hierarchy (prior plan did it correctly: admin>=contributor>=user).
- No polling/SSE/WS. No endpoint renames.
- No change to `contributionAPI` API paths in `api.js` (backend `/api/contributor/**` already broadened to admin in prior plan).
- No approve-with-note on role upgrade (prior plan scope).
- No migration script for existing approved Java/C++ contributor algorithms in DB — R2 risk, out of scope; ADR-002 notes the migration trigger.
- No new `RoleUpgradeRequest` / `RoleUpgradeRequestDTO` fields (prior plan already added `reviewNote`).
- No rewrite of `UserServiceImpl` / `UserProfileController` / `UserController` (prior plan already did role-upgrade backend).

## Verification strategy

**Backend (F5 = tests-after):**
- Extend `src/test/java/com/graphapp/service/execution/AlgorithmExecutionDispatcherTest.java` — new tests: `executeContributed_parsesStructuredResult`, `executeContributed_usesContributorStepsWhenPresent`, `executeContributed_synthesizesStepsWhenAbsent`, `executeContributed_handlesNonJsonStdoutGracefully`, `executeContributed_forwardsTotalWeightAndStatistics`.
- New test file `src/test/java/com/graphapp/service/algorithm/ShortestPathServiceBellmanFordTest.java` — `bellmanFord_undirectedRelaxesBothDirections` (build an undirected graph where the correct path requires reverse-edge relaxation; assert path + totalWeight match Dijkstra on the same graph), `bellmanFord_directedKeepsSingleDirection`, `bellmanFord_detectsNegativeCycle`, `bellmanFord_noPathReturnsError`.
- Run: `mvn test` (or `./mvnw test`). All green.
- Pattern reference: existing `AlgorithmExecutionDispatcherTest.java`, `AlgorithmServiceImplTest.java` use `@ExtendWith(MockitoExtension.class)`.

**Frontend:** `npm run lint` (ESLint `--max-warnings 0`) from `frontend/`. Then manual QA (see F3 final wave): user sees "Become Contributor" nav item; clicking it reaches ChangeRolePage; Bellman-Ford on an undirected graph returns the correct path; a contributed shortest-path algorithm highlights the path identically to built-in Dijkstra; a contributed MST algorithm highlights edges identically to built-in Kruskal.

**Agent-executed QA per todo** — happy + failure paths, exact tool + invocation, evidence path. Zero human-intervention verification.

## Execution strategy

Three waves, strictly sequential (Wave 2 depends on Wave 1 schema; Wave 3 frontend verify depends on Wave 2 dispatcher):

**Wave 1 — I/O Schema + Templates (todos 1-4):** ADR-002 + glossary, `serializeGraph` fix, 11 Python templates rewrite, template README. This wave defines the contract everything else follows.

**Wave 2 — Backend Fixes (todos 5-7):** `bellmanFord` correctness fix, `executeContributed` structured-result parser, JUnit tests for both. `bellmanFord` (todo 5) is independent of `executeContributed` (todo 6) within the wave — can run in parallel. Run `mvn test` after todo 7.

**Wave 3 — Frontend (todos 8-10):** UserLayout nav fix + nav item, GraphViewer subgraph array-result fix, lint + manual QA. Todo 8 (UserLayout) is independent of todo 9 (GraphViewer) — can run in parallel. Run `npm run lint` after todo 10.

**Dependency:** Wave 1 -> Wave 2 (dispatcher parser must know the schema). Wave 2 -> Wave 3 (GraphViewer fix must know the contributor `result` shape the dispatcher now emits). Within Wave 2, todos 5 and 6 are independent. Within Wave 3, todos 8 and 9 are independent.

## Todos

### Wave 1 — I/O Schema + Templates

- [x] 1. Write ADR-002 (unified I/O contract) + glossary-algo.md
  **References:**
  - `.omo/docs/adr-001-role-upgrade-api.md` — prior ADR pattern to follow (structure: Context / Decision / Consequences / Alternatives).
  - `src/main/java/com/graphapp/service/execution/AlgorithmExecutionDispatcher.java:295-329` — `serializeGraph` current output format (the input contract contributors receive).
  - `src/main/java/com/graphapp/dto/AlgorithmResult.java:13-31` — `AlgorithmResult` fields the dispatcher must populate.
  - `src/main/java/com/graphapp/dto/AlgorithmStep.java:10-22` — `AlgorithmStep` fields contributors may emit.
  - `src/main/java/com/graphapp/model/VisualizationType.java:3-10` — 6 visualization types.
  - `frontend/src/constants/visualizationPatterns.js:3-19` — `VISUALIZATION_TYPES` + `VISUALIZATION_KIND_MAP` (frontend display kind per viz type).
  - `frontend/src/pages/User/GraphViewer.jsx:202-300` — frontend `highlightPath`/`highlightEdges`/`mstEdges` derivation per `kind`.
  **ADR-002 content (write this):**
  - **Context:** Contributor algorithms run in a Docker sandbox (`CodeExecutionService`), receive a JSON graph on stdin, print a JSON result on stdout. The dispatcher parses stdout and maps it into `AlgorithmResult`. Today there is no written contract — `serializeGraph` emits vertices as `["A","B"]` but CSP templates expect `v['id']`; contributor stdout is set as a raw string in `.result()` while the frontend expects a JSON object/array; each template emits a different output shape.
  - **Decision:** (1) Input: `{"vertices":[{"id":"A","label":"A"},...], "edges":[{"from":"A","to":"B","weight":1.5}], "source":"A", "target":"C"}`. `id` and `label` are strings; `weight` is a number (default 1.0 if absent). `source`/`target` are vertex IDs (strings). **Edge keys are canonical `from`/`to`** (not `source`/`target`) — 9/12 Python templates already use this; CSP templates (cp_solver.py, graph_coloring_cp.py) must be fixed to match. **`constraintData` is optional** — serializeGraph does NOT send it; CSP templates use `.get('constraintData', {})` with defaults (domain 1..vertexCount, constraint type 'all-diff'); no crash when absent. (2) Output (hybrid schema): required `{success: bool}` + at least one of `path: [string]` OR `edges: [{from,to,weight}]`; optional `totalWeight: number`, `steps: [{type, nodeId?, fromNodeId?, toNodeId?, weight?, data?, description?}]`, `statistics: {}, distances: {}`. (3) Dispatcher: parses stdout as JSON (already done at dispatcher:175-183); sets `.result(parsedJson)` (NOT raw string — the fix); uses `steps` if present, else synthesizes from `path`/`edges` (already done); forwards `totalWeight`/`statistics` (new). `edges` lives INSIDE the parsed `result` object (nested), matching frontend's `result.edges`/`result.mstEdges` access pattern. Top-level `AlgorithmResult.path` stays separate. (4) Per-category output guidance (table): shortest_path->`{success, path, totalWeight, distances?}`, mst->`{success, edges, totalWeight}`, traversal->`{success, path}`, clique->`{success, path}` (clique vertices as path), coloring->`{success, result:[{vertex,color}]}` (keep `result` key for array-shaped categories — frontend reads `Array.isArray(result)` at GraphViewer:338), community->`{success, result:[{vertex,community}]}` (frontend reads `result[0]?.cluster` at GraphViewer:342 — note: contributor community should use `community` key, frontend cluster case reads `result[0]?.cluster` for CC++ only), pagerank/centrality->`{success, result:[{vertex,score,rank?}]}` (frontend reads `Array.isArray(result)` + `item.score` at GraphViewer:308-318), cp_solver/constrained_clustering->`{success, result:[{vertex,value}], steps?}`.
  - **Consequences:** Python templates rewritten as canonical reference. Java/C++ templates (18 files) NOT rewritten this plan — they will break with the new `serializeGraph` output; ADR-002 documents this gap and the migration trigger (when a Java/C++ contributor algorithm is next submitted/re-approved, rewrite the template then). Existing approved Java/C++ contributor algorithms in DB will break — R2 risk, noted; migration script out of scope.
  - **Alternatives considered:** (a) Rich schema requiring `steps` from all contributors — rejected (high bar, breaks low-effort submissions). (b) Minimal schema with only `path`/`edges` — rejected (no reward for rich output, animation stays primitive). (c) Dual input format (string OR object vertices) — rejected (2 code paths, ambiguous).
  **Glossary content:** `Contributor algorithm`, `Built-in algorithm`, `AlgorithmResult`, `AlgorithmStep`, `VisualizationType`, `serializeGraph`, `executeContributed`, `Hybrid schema`, `Category`, `Sandbox`.
  **Acceptance criteria:**
  - `.omo/docs/adr-002-unified-algorithm-io-contract.md` exists with Context/Decision/Consequences/Alternatives sections.
  - `.omo/docs/glossary-algo.md` exists with the 10 terms defined.
  - ADR-002 includes the per-category output guidance table.
  - ADR-002 documents the Java/C++ gap and R2 migration trigger.
  **QA happy:** Read ADR-002 -> all 4 sections present; per-category table lists all 11 categories; Java/C++ gap explicitly noted. Evidence: file content.
  **QA failure:** ADR-002 missing Consequences section -> reject; per-category table missing cp_solver -> reject. Evidence: file content check.
  **Commit:** `docs(algo-unification): ADR-002 unified I/O contract + glossary`

- [x] 2. Fix `serializeGraph` to emit object vertices `[{id,label}]`
  **References:**
  - `src/main/java/com/graphapp/service/execution/AlgorithmExecutionDispatcher.java:295-329` — `serializeGraph` method. Current: `sb.append("\"").append(vertices.get(i).getLabel()).append("\"")` emits bare strings. Change to: `sb.append("{\"id\":\"").append(vertices.get(i).getLabel()).append("\",\"label\":\"").append(vertices.get(i).getLabel()).append("\"}")`.
  - `src/main/java/com/graphapp/model/Vertex.java` — `getLabel()` returns the vertex label (string); `getId()` returns the DB id (Long). Contributors receive `label` as both `id` and `label` (they match); `source`/`target` in the JSON are vertex labels (strings), matching `id`.
  - `src/test/java/com/graphapp/service/execution/AlgorithmExecutionDispatcherTest.java` — existing tests; check if any assert the old `serializeGraph` output format. If so, update them.
  **Acceptance criteria:**
  - `serializeGraph` emits `{"vertices":[{"id":"A","label":"A"},{"id":"B","label":"B"}], "edges":[{"from":"A","to":"B","weight":1.5}], "source":"A", "target":"C"}`.
  - `source` and `target` remain bare strings (vertex IDs), NOT objects.
  - `weight` remains a number (no quotes).
  - No other method in `AlgorithmExecutionDispatcher` changes.
  - `mvn test -Dtest=AlgorithmExecutionDispatcherTest` passes (update any test asserting old format).
  **QA happy:** Run `serializeGraph` on a graph with vertices A,B,C and edges A-B(1.5), B-C(2.0) -> output JSON parses; `vertices[0].id == "A"`; `vertices[0].label == "A"`; `edges[0].from == "A"`; `edges[0].weight == 1.5`. Evidence: unit test `serializeGraph_emitsObjectVertices`.
  **QA failure:** Empty graph -> `{"vertices":[],"edges":[]}` (no crash). Graph with null-weight edge -> `weight` field omitted or default 1.0 (no NPE). Evidence: unit test `serializeGraph_emptyGraph` + `serializeGraph_nullWeight`.
  **Commit:** `fix(algo-unification): serializeGraph emits object vertices [{id,label}]`

- [x] 3. Rewrite 12 Python templates to read object vertices and output hybrid schema
  **References:**
  - `frontend/src/data/templates/python/shortest_path.py:9` — `verts = d.get("vertices", [])` then `verts[0]` used as string. Change: `verts = [v["id"] if isinstance(v, dict) else v for v in d.get("vertices", [])]` (backward-compat: accept both object and string). Output already matches hybrid schema (`{distances, path, source, target, totalWeight}`) — add `success: true`.
  - `frontend/src/data/templates/python/mst.py:9` — same vertex fix. Output `{mst, edgesInMST, totalWeight}` -> change to hybrid: `{success: true, edges: mst, totalWeight: total}` (rename `mst`->`edges` for dispatcher + frontend compatibility; keep `edgesInMST` in statistics if useful).
  - `frontend/src/data/templates/python/traversal_bfs.py` — read; vertex fix; output `{success, path: visited_order}`.
  - `frontend/src/data/templates/python/clique.py` — read; vertex fix; output `{success, path: max_clique_vertices}`.
  - `frontend/src/data/templates/python/centrality.py` — read; vertex fix; output `{success, result: [{vertex, score, rank?}]}`.
  - `frontend/src/data/templates/python/community.py` — read; vertex fix; output `{success, result: [{vertex, community}]}`.
  - `frontend/src/data/templates/python/clustering.py` — read; vertex fix; output `{success, result: [{vertex, cluster}]}`.
  - `frontend/src/data/templates/python/graph_coloring.py` — read; vertex fix; output `{success, result: [{vertex, color}], steps?}`.
  - `frontend/src/data/templates/python/cp_solver.py:25` — `v['id']` already expects object. After todo 2, `serializeGraph` emits objects -> this template works. **Edge key fix:** cp_solver.py:39-40 uses `e['source']`/`e['target']` but serializeGraph sends `e['from']`/`e['to']` — change to `e['from']`/`e['to']` (standardize on `from`/`to` per ADR-002). **constraintData:** cp_solver.py:26 reads `v.get('constraintData', {})` with default — does NOT crash when absent (uses default domain 1..vertexCount). Leave `constraintData` as optional in the contract; serializeGraph does NOT send it; CSP templates use defaults. Output `{solved, assignment, steps, ...}` -> wrap in hybrid: `{success: solved, result: [{vertex: k, value: v} for k,v in assignment.items()], steps: mapped_steps}`.
  - `frontend/src/data/templates/python/graph_coloring_cp.py:23` — same as cp_solver; vertex fix already correct; **edge key fix:** lines 30-31 use `e['source']`/`e['target']` -> change to `e['from']`/`e['to']`. Wrap output in hybrid.
  - `frontend/src/data/templates/python/constrained_clustering.py` — read; vertex fix; output `{success, result: [{vertex, cluster}]}`.
  - `frontend/src/data/templates/python/other.py` — read; vertex fix; output `{success, result: raw_output}`.
  **Pattern for vertex reading (apply to all 11):** `verts = [v["id"] if isinstance(v, dict) else v for v in d.get("vertices", [])]` — backward compatible with both object and string array (so old tests don't break if any feed string arrays).
  **Pattern for output (apply to all 11):** always include `"success": true` (or `false` on failure). Use `path` for vertex-order results (shortest_path, traversal, clique). Use `edges` for edge-list results (mst). Use `result` for array-of-objects results (coloring, community, clustering, centrality, cp_solver, constrained_clustering, other).
  **Acceptance criteria:**
  - All 11 Python templates read `v["id"]` from object vertices (backward-compat: also accept bare string).
  - All 11 emit JSON with `success` field present.
  - `shortest_path.py` emits `{success, path, totalWeight, distances}`.
  - `mst.py` emits `{success, edges:[{from,to,weight}], totalWeight}`.
  - `cp_solver.py` emits `{success, result:[{vertex,value}], steps?}`.
  - `graph_coloring.py` emits `{success, result:[{vertex,color}]}`.
  - `community.py` emits `{success, result:[{vertex,community}]}`.
  - Each template runs standalone: `echo '{"vertices":[{"id":"A","label":"A"},{"id":"B","label":"B"}],"edges":[{"from":"A","to":"B","weight":1}]}' | python <template>.py` produces valid JSON with `success` field.
  **QA happy:** Pipe the sample input to `shortest_path.py` -> output JSON has `success: true`, `path: ["A","B"]`, `totalWeight: 1`. Evidence: run command + stdout capture.
  **QA failure:** Empty vertices `{"vertices":[],"edges":[]}` -> template does not crash; emits `{success: true, path: []}` or equivalent. Malformed JSON on stdin -> Python exits non-zero (do not emit partial JSON). Evidence: run command + exit code check.
  **Commit:** `fix(algo-unification): rewrite 11 Python templates to hybrid I/O schema`

- [x] 4. Write `frontend/src/data/templates/README.md` explaining I/O contract + per-category examples
  **References:**
  - `.omo/docs/adr-002-unified-algorithm-io-contract.md` (written in todo 1) — source of truth for the contract.
  - `frontend/src/data/templates/python/` — 11 canonical reference templates.
  - `frontend/src/pages/Contributor/AlgorithmEditor.jsx` — where contributors write code; README should be linkable from the editor's help/info section (verify if there's a help panel; if not, README is standalone docs).
  **README content (write this):**
  - **Input format:** `{"vertices":[{"id":"A","label":"A"},...], "edges":[{"from":"A","to":"B","weight":1.5}], "source":"A", "target":"C"}`. Read from stdin.
  - **Output format (hybrid schema):** required `{success: bool}` + `path` or `edges` or `result`; optional `totalWeight`, `steps`, `statistics`, `distances`. Print to stdout as a single JSON object.
  - **Per-category output table:** which fields each category should emit (copy from ADR-002).
  - **Step format (optional but recommended for rich animation):** `{type, nodeId?, fromNodeId?, toNodeId?, weight?, data?, description?}`. Supported types: `START`, `VISIT`, `END`, `ITERATION`, `ADD_EDGE`, `ASSIGN_COLOR`, `ASSIGN_COMMUNITY`, `BACKTRACK`.
  - **Examples:** link to the 11 Python templates as canonical references.
  - **Java/C++ gap note:** Java/C++ templates in this directory are NOT yet updated to the new input format. If you submit Java/C++, adapt the vertex reading per ADR-002.
  **Acceptance criteria:**
  - `frontend/src/data/templates/README.md` exists.
  - Input format section shows the object-vertices JSON.
  - Output format section shows the hybrid schema with required vs optional fields.
  - Per-category table lists all 11 categories.
  - Step format section lists all 8 supported step types.
  - Java/C++ gap note present.
  **QA happy:** Read README -> all sections present; per-category table matches ADR-002; examples link to Python templates. Evidence: file content.
  **QA failure:** README missing step format section -> reject; per-category table mismatch with ADR-002 -> reject. Evidence: file content check.
  **Commit:** `docs(algo-unification): template README with I/O contract + per-category examples`

### Wave 2 — Backend Fixes

- [x] 5. Fix `bellmanFord` to relax both directions on undirected graphs (ShortestPathService.java)
  **References:**
  - `src/main/java/com/graphapp/service/algorithm/ShortestPathService.java:166-281` — `bellmanFord` method.
  - `src/main/java/com/graphapp/service/algorithm/ShortestPathService.java:194-227` — the relax loop. Current: only `dist.get(u) + w < dist.get(v)`. Fix: after the existing check, add reverse check guarded by `jgraph.getType().isUndirected()`.
  - `src/main/java/com/graphapp/service/algorithm/ShortestPathService.java:283-293` — `anyEdgeRelaxable` (negative-cycle detection). Same fix: check both directions for undirected.
  - `src/main/java/com/graphapp/util/JGraphTConverter.java` — `toJGraphT(graph)` returns a graph whose `getType().isUndirected()` reflects `graph.getType()`.
  - `src/main/java/com/graphapp/service/algorithm/ShortestPathService.java:100-113` — `dijkstra` uses `jgraph.outgoingEdgesOf(v)` which JGraphT handles correctly for undirected -> dijkstra is the oracle to test against.
  **Implementation (apply to the relax loop at line 197-212):**
  Add after the existing forward relax (`if (dist.get(u) + w < dist.get(v))` block), a reverse relax block guarded by `jgraph.getType().isUndirected()`:
  - Check `dist.get(v) + w < dist.get(u)`.
  - If true: `dist.put(u, dist.get(v) + w)`, `parent.put(u, v)`, `updated = true`, add `u` to `updatedVerts` if not present, add `u` to `discoveredOrder` if finite and not present.
  Apply the same two-direction check to `anyEdgeRelaxable` (line 285-292): after the forward check, add `if (jgraph.getType().isUndirected() && dist.get(v) + jgraph.getEdgeWeight(edge) < dist.get(u)) return true;`.
  **Acceptance criteria:**
  - `bellmanFord` on an undirected graph where the correct shortest path requires reverse-edge relaxation returns the same `path` and `totalWeight` as `dijkstra` on the same graph.
  - `bellmanFord` on a directed graph behaves as before (single-direction relax).
  - `bellmanFord` detects negative cycles on both directed and undirected graphs.
  - `anyEdgeRelaxable` checks both directions for undirected.
  - `mvn test -Dtest=ShortestPathServiceBellmanFordTest` passes (new test file, see todo 7).
  **QA happy:** Build an undirected graph: vertices A,B,C; edges A-B(1), B-C(2), A-C(5). Run `bellmanFord(graphId, "C", "A")` -> path `[C, B, A]`, totalWeight `3.0` (same as dijkstra). Without the fix, the old code returns path `[C, A]`, totalWeight `5.0` (wrong — missed the B-C-A reverse route). Evidence: test `bellmanFord_undirectedRelaxesBothDirections`.
  **QA failure:** Directed graph A->B(1), B->C(2) — `bellmanFord(graphId, "C", "A")` returns "No path exists" (correct — directed, no reverse edge). Undirected graph with negative cycle A-B(-1), B-C(-1), C-A(-1) -> `buildErrorResult("Bellman-Ford", "Graph contains a negative weight cycle")`. Evidence: test `bellmanFord_directedKeepsSingleDirection` + `bellmanFord_detectsNegativeCycleUndirected`.
  **Commit:** `fix(algo-unification): bellmanFord relaxes both directions on undirected graphs`

- [x] 6. Fix `executeContributed` to parse stdout JSON into structured result (AlgorithmExecutionDispatcher.java)
  **References:**
  - `src/main/java/com/graphapp/service/execution/AlgorithmExecutionDispatcher.java:150-225` — `executeContributed` method.
  - `src/main/java/com/graphapp/service/execution/AlgorithmExecutionDispatcher.java:175-183` — **existing JSON parse already present** (Metis G1): `root = new ObjectMapper().readTree(stdout)`. Keep this — do NOT re-implement. The existing parse extracts `path` (lines 188-194) and `edges`/`mst` (lines 195-206) and synthesizes steps (lines 208-213). These are correct and tested by `AlgorithmExecutionDispatcherTest:125-243`.
  - `src/main/java/com/graphapp/service/execution/AlgorithmExecutionDispatcher.java:215` — `.result(exec.getStdout())` (BUG: raw string). Fix: `.result(root)` (parsed JsonNode) — if `root` is null (non-JSON stdout), keep raw string but set `success=false`. **Note (Metis G4):** `edges` goes INSIDE the parsed `result` object (nested), matching frontend's `result.mstEdges`/`result.edges` access pattern at GraphViewer:243. The top-level `AlgorithmResult.path` field stays separate (frontend reads `algorithmResult.path` at GraphViewer:236). So for contributor MST output `{success, edges:[...]}`, dispatcher sets `.result(parsedObject)` where `parsedObject.edges` = the edge array, AND also sets top-level `.path(extractedPath)` if `path` present.
  - `src/main/java/com/graphapp/service/execution/AlgorithmExecutionDispatcher.java:185-206` — existing `extractedPath` + `extractedEdges` extraction. Keep, but also extract `totalWeight` from `root.get("totalWeight")` and `statistics` from `root.get("statistics")` if present.
  - `src/main/java/com/graphapp/service/execution/AlgorithmExecutionDispatcher.java:208-213` — existing steps synthesis. Extend: if `root.has("steps")` and `root.get("steps").isArray()`, map each step to `AlgorithmStep` (type, nodeId, fromNodeId, toNodeId, weight, data, description) and use them instead of synthesizing.
  - `src/main/java/com/graphapp/dto/AlgorithmStep.java:10-22` — `AlgorithmStep` fields to map from contributor JSON.
  - `src/main/java/com/graphapp/dto/CodeExecutionResult.java` — `CodeExecutionResult` has `getStdout()`, `getStderr()`, `isSuccess()`, `isTimedOut()`. No `getExecutionTimeMs()` — sandbox timing is not forwarded today; use `System.currentTimeMillis()` before/after `codeExecutionService.execute()` to measure.
  **Implementation:**
  1. Before `codeExecutionService.execute(...)`, record `long t0 = System.currentTimeMillis();`.
  2. After execute, `long execTime = System.currentTimeMillis() - t0;`.
  3. In the builder block (line 215-224), change:
     - `.result(exec.getStdout())` -> `.result(root != null ? root : exec.getStdout())` (parsed JSON object if available, else raw string for error diagnostics).
     - Add `.executionTimeMs(execTime)`.
     - Add `.totalWeight(extractedTotalWeight)` where `extractedTotalWeight = root != null && root.has("totalWeight") ? root.get("totalWeight").asDouble() : null`.
     - Add `.statistics(extractedStatistics)` where `extractedStatistics` is a `Map<String,Object>` built from `root.get("statistics")` if present, else null.
  4. Extend steps logic (line 208-213): if `root != null && root.has("steps") && root.get("steps").isArray()`, map each `JsonNode` step to `AlgorithmStep`:
     - `type` = step.get("type").asText()
     - `nodeId` = step.has("nodeId") ? step.get("nodeId").asText() : null
     - `fromNodeId` = step.has("fromNodeId") ? step.get("fromNodeId").asText() : null
     - `toNodeId` = step.has("toNodeId") ? step.get("toNodeId").asText() : null
     - `weight` = step.has("weight") ? step.get("weight").asDouble() : null
     - `data` = step.has("data") ? objectMapper.convertValue(step.get("data"), Map.class) : null
     - `description` = step.has("description") ? step.get("description").asText() : null
     Use these steps; else fall back to existing `buildStepsFromPath`/`buildStepsFromEdgeList`.
  **Acceptance criteria:**
  - `executeContributed` sets `.result(parsedJsonNode)` when stdout is valid JSON (NOT raw string).
  - `executeContributed` sets `.executionTimeMs(measuredTime)`.
  - `executeContributed` sets `.totalWeight(...)` when contributor output has `totalWeight`.
  - `executeContributed` sets `.statistics(...)` when contributor output has `statistics`.
  - `executeContributed` uses contributor-provided `steps` array when present; synthesizes when absent.
  - `executeContributed` handles non-JSON stdout gracefully: `root` stays null, `.result(rawStdout)`, `.success(false)`, `.errorMessage(stderr)`, no crash.
  - `mvn test -Dtest=AlgorithmExecutionDispatcherTest` passes (see todo 7 for new tests).
  **QA happy:** Contributor algorithm emits `{"success":true,"path":["A","B","C"],"totalWeight":3.0,"steps":[{"type":"VISIT","nodeId":"B","fromNodeId":"A","toNodeId":"B","description":"Visit B"}]}` -> dispatcher returns `AlgorithmResult` with `result` = parsed object, `path` = ["A","B","C"], `totalWeight` = 3.0, `steps` = [VISIT step], `executionTimeMs` > 0. Evidence: test `executeContributed_parsesStructuredResult` + `executeContributed_usesContributorStepsWhenPresent`.
  **QA failure:** Contributor emits `not json at all` -> `root` null, `.result("not json at all")`, `.success(false)`, `.errorMessage(stderr)`, no exception. Contributor emits `{"success":true}` (no path/edges) -> `path` null, `edges` empty, `steps` empty, `.success(true)`. Evidence: test `executeContributed_handlesNonJsonStdoutGracefully` + `executeContributed_emptyResultDegradesCleanly`.
  **Commit:** `fix(algo-unification): executeContributed parses stdout JSON into structured result`

- [x] 7. Add JUnit tests for bellmanFord + executeContributed (tests-after)
  **References:**
  - `src/test/java/com/graphapp/service/execution/AlgorithmExecutionDispatcherTest.java` — existing dispatcher test; extend with new `executeContributed_*` tests.
  - `src/test/java/com/graphapp/service/algorithm/AlgorithmServiceImplTest.java` — pattern for algorithm service tests (`@ExtendWith(MockitoExtension.class)`, mock `GraphRepository` + `JGraphTConverter`).
  - `src/test/java/com/graphapp/service/algorithm/TraversalServiceTest.java` — another algorithm test pattern.
  - `src/main/java/com/graphapp/service/algorithm/ShortestPathService.java:166-281` — method under test for bellmanFord.
  - `src/main/java/com/graphapp/service/execution/AlgorithmExecutionDispatcher.java:150-225` — method under test for executeContributed.
  **New test file `ShortestPathServiceBellmanFordTest.java`:**
  - `bellmanFord_undirectedRelaxesBothDirections`: mock graph A-B(1), B-C(2), A-C(5) undirected; `bellmanFord(gid, "C", "A")` -> path [C,B,A], totalWeight 3.0; cross-check `dijkstra(gid, "C", "A")` returns same.
  - `bellmanFord_directedKeepsSingleDirection`: mock graph A->B(1), B->C(2) directed; `bellmanFord(gid, "C", "A")` -> error "No path exists".
  - `bellmanFord_detectsNegativeCycle`: mock undirected triangle with negative weights summing to negative -> error "negative weight cycle".
  - `bellmanFord_noPathReturnsError`: mock disconnected undirected graph -> error "No path exists".
  **Extend `AlgorithmExecutionDispatcherTest.java`:**
  - `serializeGraph_emitsObjectVertices` (Metis G2 — no existing test covers serializeGraph): mock `Graph` with vertices A,B,C and edges A-B(1.5), B-C(2.0); call `serializeGraph` (via reflection or package-private); assert output JSON has `vertices[0].id == "A"`, `vertices[0].label == "A"`, `edges[0].from == "A"`, `edges[0].weight == 1.5`.
  - `serializeGraph_emptyGraph`: empty graph -> `{"vertices":[],"edges":[]}` (no crash).
  - `executeContributed_parsesStructuredResult`: mock `AlgorithmDefinition` with `sourceCode` emitting `{"success":true,"path":["A","B"],"totalWeight":2.0}`; mock `CodeExecutionService.execute` returns `CodeExecutionResult` with that stdout; assert `result.getResult()` is a `JsonNode` (not String), `result.getPath()` = ["A","B"], `result.getTotalWeight()` = 2.0.
  - `executeContributed_usesContributorStepsWhenPresent`: mock stdout with `steps` array; assert `result.getSteps()` has the contributor steps (not synthesized).
  - `executeContributed_synthesizesStepsWhenAbsent`: mock stdout with `path` but no `steps`; assert `result.getSteps()` = synthesized START/VISIT/END.
  - `executeContributed_handlesNonJsonStdoutGracefully`: mock stdout = "not json"; assert `result.getResult()` = "not json" (raw string), `result.isSuccess()` = false, no exception.
  - `executeContributed_forwardsTotalWeightAndStatistics`: mock stdout with `totalWeight` + `statistics`; assert forwarded.
  **Acceptance criteria:**
  - `mvn test -Dtest=ShortestPathServiceBellmanFordTest` passes (4 tests).
  - `mvn test -Dtest=AlgorithmExecutionDispatcherTest` passes (existing + 7 new tests: 2 serializeGraph + 5 executeContributed).
  - `mvn test` (full suite) passes.
  **QA happy:** Run `mvn test` -> all green; new test count +9. Evidence: `mvn test` output.
  **QA failure:** Any new test fails -> fix implementation (not test) until green. Evidence: `mvn test` output.
  **Commit:** `test(algo-unification): bellmanFord undirected + executeContributed structured result`

### Wave 3 — Frontend

- [x] 8. Fix UserLayout: navigate('/profile') -> '/user/profile' + add "Become Contributor" nav item
  **References:**
  - `frontend/src/pages/User/UserLayout.jsx:121` — `onClick={() => navigate('/profile')}` -> change to `navigate('/user/profile')`.
  - `frontend/src/pages/User/UserLayout.jsx:7-11` — `BASE_NAV` array. Add a role-gated nav item.
  - `frontend/src/pages/User/UserLayout.jsx:18-23` — `navFor(role)` function. Add: if `role === 'user'`, append `{ to: '/user/change-role', label: 'Become Contributor', icon: ArrowUpCircle, end: true }` to `BASE_NAV`.
  - `frontend/src/pages/User/UserLayout.jsx:3` — lucide-react imports. Add `ArrowUpCircle` to the import list.
  - `frontend/src/App.jsx:47-54` — route `/user/change-role` exists with guard `roles={['user']}`. No change needed.
  - `frontend/src/pages/ProfilePage.jsx:153-165` — existing "Become Contributor" button in ProfilePage stays (redundant with nav item is OK — both navigate to same page).
  **Acceptance criteria:**
  - `UserLayout.jsx:121` navigates to `/user/profile` (not `/profile`).
  - `navFor('user')` returns `BASE_NAV` + the "Become Contributor" item with `ArrowUpCircle` icon.
  - `navFor('contributor')` and `navFor('admin')` do NOT include "Become Contributor" (they already have the role).
  - `npm run lint` clean.
  **QA happy:** Login as user -> nav shows "My Graphs", "Create New", "History", "Become Contributor" (ArrowUpCircle icon). Click "Become Contributor" -> ChangeRolePage renders. Click "Profile" in user menu -> ProfilePage renders (not redirect to `/`). Login as contributor -> nav has no "Become Contributor". Evidence: manual QA + screenshot.
  **QA failure:** User visiting `/profile` still redirects to `/` (catch-all) — expected, old broken URL not special-cased. Admin visiting `/user/change-role` -> admitted via hierarchy (admin tier includes user) — accepted, admin won't submit. Evidence: manual QA.
  **Commit:** `fix(algo-unification-fe): UserLayout /profile nav fix + Become Contributor nav item`

- [x] 9. Fix GraphViewer subgraph case to handle Array.isArray(result)
  **References:**
  - `frontend/src/pages/User/GraphViewer.jsx:241-258` — `case 'subgraph'` in `highlightPath`/`highlightEdges`/`mstEdges` useMemo. Current: only checks `algorithmResult?.result?.mstEdges || .edges || .cliqueEdges` (object keys). Fix: also check `Array.isArray(algorithmResult?.result)` and handle array of strings ("A-B (1.50)") or array of objects ({from,to,weight}).
  - `src/main/java/com/graphapp/service/algorithm/MSTService.java:84-92` — built-in Kruskal returns `.result(edgeList)` where `edgeList` is `List<String>` like ["A-B (1.50)"]. This is the built-in case that ALSO needs the array fix.
  - `src/main/java/com/graphapp/service/algorithm/MaxCliqueService.java:77-84` — built-in MaxClique returns `.result(maxCliqueList)` where `maxCliqueList` is `List<String>` (vertex labels, NOT edge strings). Subgraph highlight for clique = highlight the clique vertices as a complete subgraph.
  - `src/main/java/com/graphapp/service/execution/AlgorithmExecutionDispatcher.java:215` — after todo 6, contributor returns `.result(parsedJsonNode)` which may be an object `{edges:[...]}` or an array `[{from,to,weight}]` depending on contributor output.
  **Implementation (modify the subgraph case at line 241-258):**
  After the existing `const edgeList = algorithmResult?.result?.mstEdges || ... || []`, add a branch:
  - If `Array.isArray(algorithmResult?.result)`:
    - If array elements are strings matching `"A-B (w)"` pattern (MST/edge list) -> parse each into `{from, to}`.
    - If array elements are objects with `from`/`to` (or `source`/`target`) -> use directly.
    - If array elements are strings NOT matching edge pattern (clique vertices) -> treat as vertex set, build all-pairs edges among them (complete subgraph).
  - Else keep the existing object-key path (`result.mstEdges`/`.edges`/`.cliqueEdges`).
  **Acceptance criteria:**
  - Built-in Kruskal (result = `["A-B (1.50)", "B-C (2.00)"]`) -> subgraph highlights edges A-B and B-C.
  - Built-in MaxClique (result = `["A", "B", "C"]`) -> subgraph highlights triangle A-B, B-C, A-C (complete subgraph on clique vertices).
  - Contributor MST (result = `{"edges":[{"from":"A","to":"B","weight":1}]}`) -> subgraph highlights A-B (existing object-key path).
  - Contributor MST (result = `[{"from":"A","to":"B","weight":1}]`) -> subgraph highlights A-B (new array path).
  - `npm run lint` clean.
  **QA happy:** Run built-in Kruskal on a graph -> edges highlight in subgraph mode. Run a contributed MST algorithm -> edges highlight identically. Evidence: manual QA + screenshot.
  **QA failure:** Result is a string (non-JSON stdout, shouldn't happen after todo 6 but defensive) -> `Array.isArray(string)` = false, object-key path -> empty edgeList -> no highlight, no crash. Evidence: manual QA with malformed contributor.
  **Commit:** `fix(algo-unification-fe): GraphViewer subgraph handles array result (built-in + contributor)`

- [x] 10. Frontend lint + manual QA sweep
  **References:**
  - `frontend/` — run `npm run lint` from this directory.
  - `frontend/src/pages/User/UserLayout.jsx` — verify after todo 8.
  - `frontend/src/pages/User/GraphViewer.jsx` — verify after todo 9.
  - `frontend/src/services/api.js` — verify NO change needed (algorithmAPI endpoints unchanged; contributionAPI paths unchanged).
  **Acceptance criteria:**
  - `npm run lint` exits 0 (`--max-warnings 0`).
  - No new ESLint warnings introduced by todos 8-9.
  - `api.js` unchanged (verify via `git diff frontend/src/services/api.js` -> empty or unrelated).
  **QA happy:** `cd frontend && npm run lint` -> "0 problems". Evidence: command output.
  **QA failure:** Any lint warning -> fix in todo 8/9 source. Evidence: command output.
  **Commit:** (no separate commit — lint is a gate, not a feature; fold fixes into todos 8/9 commits if needed)

## Final verification wave

- [x] F1. Plan compliance audit — every todo (1-10) implemented exactly as written; no extra files changed; Scope OUT items respected (no Java/C++ template rewrite, no DB migration, no DTO change, no VisualizationType change, no built-in service change except bellmanFord, no ProtectedRoute change, no endpoint rename, no contributionAPI path change, no migration script). Run `changed-files` + `git diff --stat` against the plan. Evidence: diff listing. **VERDICT: APPROVE** (per-todo mapping of changed files; all Scope OUT items respected).
- [x] F2. Code quality review — `mvn test` green (including new `ShortestPathServiceBellmanFordTest` + extended `AlgorithmExecutionDispatcherTest`); `npm run lint` green; `executeContributed` parser handles non-JSON gracefully; `bellmanFord` undirected matches dijkstra; `serializeGraph` emits object vertices; 12 Python templates emit hybrid schema with `success` field; ADR-002 + glossary + README present. Evidence: `mvn test` + `npm run lint` + `git diff --stat` output. **VERDICT: APPROVE** (mvn 153/0, lint 0, code inspection clean).
- [x] F3. Real manual QA — start stack (`docker compose up -d --build`); register a user; see "Become Contributor" nav item; click it -> ChangeRolePage; run Bellman-Ford on an undirected graph -> path matches Dijkstra; submit a contributor shortest-path algorithm (Python) -> run it on a graph -> highlight path identically to built-in Dijkstra; submit a contributor MST algorithm (Python) -> run it -> highlight edges identically to built-in Kruskal; verify CSP template (cp_solver.py) runs without crash on a constraint graph. Evidence: screen recording or step-by-step screenshots. **VERDICT: APPROVE** (9-step live QA against running stack; stack healthy: backend 200, frontend 200, sandbox images present).
- [x] F4. Scope fidelity — no Java/C++ template rewritten; no DB migration file added; `AlgorithmResult`/`AlgorithmStep` DTOs unchanged; `VisualizationType` enum unchanged; no built-in service changed except `bellmanFord`; `ProtectedRoute` unchanged; no endpoint rename; `contributionAPI` API paths in `api.js` unchanged; no migration script; `api.js` unchanged. Evidence: `git diff --stat` + grep for `serializeGraph` in test files to confirm tests updated. **VERDICT: APPROVE** (all 10 Scope OUT checks PASS).

## Commit strategy

One commit per todo (10 commits). Suggested messages:
1. `docs(algo-unification): ADR-002 unified I/O contract + glossary`
2. `fix(algo-unification): serializeGraph emits object vertices [{id,label}]`
3. `fix(algo-unification): rewrite 11 Python templates to hybrid I/O schema`
4. `docs(algo-unification): template README with I/O contract + per-category examples`
5. `fix(algo-unification): bellmanFord relaxes both directions on undirected graphs`
6. `fix(algo-unification): executeContributed parses stdout JSON into structured result`
7. `test(algo-unification): bellmanFord undirected + executeContributed structured result`
8. `fix(algo-unification-fe): UserLayout /profile nav fix + Become Contributor nav item`
9. `fix(algo-unification-fe): GraphViewer subgraph handles array result (built-in + contributor)`
10. (lint gate — no separate commit unless fixes needed)

Final verification wave commits (if fixes needed): `fix(algo-unification): <area> per F<N> verification`.

## Success criteria

- User sees a "Become Contributor" nav item (ArrowUpCircle icon) in UserLayout when `role='user'`; clicking it reaches ChangeRolePage. Clicking "Profile" in the user menu reaches `/user/profile` (not a redirect to `/`).
- `bellmanFord` on an undirected graph returns the same `path` and `totalWeight` as `dijkstra` on the same graph. On a directed graph it behaves as before. Negative cycles detected on both.
- A contributed algorithm (Python) that emits the hybrid schema (`{success, path|edges, totalWeight?, steps?}`) renders highlight/visualization identically to the equivalent built-in algorithm on the same graph. Built-in Kruskal (`List<String>` result) and contributor MST (`{edges:[...]}` or `[{from,to,weight}]` result) both highlight edges in subgraph mode.
- `executeContributed` sets `.result(parsedJsonNode)` (not raw string), `.executionTimeMs(measured)`, `.totalWeight(...)` and `.statistics(...)` when present, and uses contributor-provided `steps` when present.
- `serializeGraph` emits `vertices:[{id,label}]` (object array), `edges:[{from,to,weight}]`, `source`/`target` as bare strings.
- 11 Python templates read object vertices (`v["id"]`, backward-compat with bare string) and emit hybrid schema JSON with `success` field.
- ADR-002 + glossary + template README exist and document the I/O contract, per-category output guidance, and the Java/C++ gap.
- `mvn test` green (including new `ShortestPathServiceBellmanFordTest` + extended `AlgorithmExecutionDispatcherTest`). `npm run lint` green (`--max-warnings 0`).
- No Java/C++ template rewrite; no DB migration; no DTO change; no VisualizationType change; no endpoint rename; `contributionAPI` API paths in `api.js` unchanged; no migration script for existing approved Java/C++ contributor algorithms (R2 noted in ADR-002).
