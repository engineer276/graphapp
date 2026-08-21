# algorithm-compare - Work Plan (DRAFT)

> ulw-plan durable resume point. State recorded as exploration progresses.
> Final plan target: `.omo/plans/algorithm-compare.md` (canonical ulw-plan location).
> User suggested `COMPARE_FEATURE_PLAN.md` at root — canonical path used; can mirror if requested.

## State

- intent: **clear**
- review_required: **false** (no high-accuracy modifier in request)
- classification: Standard→Architecture (feature spans ~10 files across backend + frontend, well-bounded)
- status: **awaiting-approval**
- pending-action: await user approval of approach + open-fork defaults; then write `.omo/plans/algorithm-compare.md`

## Approach (working)

Generalize the existing hardcoded `/shortest-path/compare` + `/mst/compare` into ONE category-agnostic
`POST /api/algorithms/compare` endpoint backed by a new `AlgorithmComparisonService` that:
1. lists candidate algorithms in one category (builtins from `BuiltinAlgorithmRegistry.getBuiltins()`
   + APPROVED contributed from `AlgorithmDefinitionRepository.findByStatus(APPROVED)` filtered by category),
2. validates same-category + graph-compatibility + ≥2 selected,
3. runs each selected algorithm sequentially via the existing `AlgorithmExecutionDispatcher.execute()`
   (NO dispatcher change — it already returns per-algo `AlgorithmResult` with success/error/timeout),
4. enriches each result with Big-O + category + a normalized step count + a per-category quality metric
   via a `ComparisonMetricExtractor` (normalizes the inconsistent output shapes: CPSolver stashes steps
   in `result` Map; others use `AlgorithmResult.steps`; quality metric lives variously in
   `totalWeight` / `statistics.*` / `result` list),
5. returns a `ComparisonResult` (reused) carrying enriched per-algorithm rows + a summary.

Frontend: new `pages/User/AlgorithmCompare.jsx` (+ small components) reusing `useAlgorithmCompatibility`,
Recharts (already installed), Zustand graph store. Category selector constrains algorithm list to
same-category + compatible algorithms only.

## Backend findings (verified)

| Item | Path | Shape / Note |
|---|---|---|
| Dispatch entry | `service/execution/AlgorithmExecutionDispatcher.java:71` `execute(AlgorithmExecuteRequest)` | BUILTIN via slug (DB bypass) / CONTRIBUTED via algorithmId; try/catch → `success=false`+errorMessage per algo. **No change needed.** |
| Result DTO | `dto/AlgorithmResult.java` | `executionTimeMs, steps(List<AlgorithmStep>), totalWeight, statistics(Map), success, errorMessage, algorithmName, result, complexity(unused), source, visualizationType` |
| Compare container DTO | `dto/ComparisonResult.java` | `{results: List<AlgorithmResult>, summary: Map, recommendation: String}` — reusable |
| Exec request DTO | `dto/AlgorithmExecuteRequest.java` | `{algorithmId, graphId, slug, sourceVertex, targetVertex, parameters}` — compare request will carry a list |
| Algorithm definition | `model/AlgorithmDefinition.java` | has `category(String), timeComplexity, spaceComplexity, source, status, builtinServiceName, supportedGraphTypes` |
| Defs repo | `repository/AlgorithmDefinitionRepository.java` | **NO findByCategory** — has `findByStatus, findBySource, findByBuiltinServiceName`. Filter in-memory (N tiny) or add query. |
| Builtin registry (source of truth) | `service/BuiltinAlgorithmRegistry.java` | `getBuiltins()` → List<Map{slug,name,category,timeComplexity,spaceComplexity,source,needsSourceVertex,needsTargetVertex,inputParameters}>; `getBuiltinSlugs()`; `getCategoryInputParameters(cat)`. `app.seed-data.enabled=false` ⇒ builtins NOT in DB; registry is live. |
| Existing compare | `controller/AlgorithmController.java` `buildComparison()` + `/shortest-path/compare` + `/mst/compare` | Hardcoded 2 categories; private `buildComparison` builds summary (fastest/avg/counts). Generalize. |
| History entity | `model/AlgorithmExecution.java` + repo | Single-execution history only — NO comparison history table exists. |
| ComparisonUtils | `util/ComparisonUtils.java` | JSON-equality `matches()` for test cases — NOT a compare-metrics util. Misconception in brief; compare needs own extractor. |
| Limits | `application.properties` | `timeout-seconds=60, max-vertices=10000, max-edges=50000, sandbox.timeout-seconds=30, sandbox.memory-limit=256m` |

## Per-category quality-metric source (success_criteria #4)

| Category | Quality metric | Source in code | Status |
|---|---|---|---|
| SHORTEST_PATH | path total weight | `AlgorithmResult.totalWeight` | ✅ confirmed |
| MINIMUM_SPANNING_TREE | MST total weight | `AlgorithmResult.totalWeight` | ✅ confirmed |
| TRAVERSAL | vertices visited | `statistics.visitedCount` | ✅ confirmed |
| CENTRALITY | top centrality score | `statistics.highestScore` | ✅ confirmed |
| GRAPH_COLORING | colors used / chromatic number | `statistics.colorCount` / `statistics.chromaticNumber` | ✅ confirmed |
| COMMUNITY_DETECTION | community count | `statistics.communityCount` | ✅ confirmed — **modularity NOT computed** by current simplified Louvain; fallback = communityCount. Computing real modularity = optional add-on (out of scope unless user wants). |
| CLIQUE | max clique size | `result` list size (vertex list) | ⚠️ exact statistics key verify in normalization task |
| CONSTRAINT_PROGRAMMING | solved + backtrack count | `result.solved` (bool) + `result.steps` (raw list, NOT AlgorithmResult.steps) | ⚠️ normalization needed (steps in result Map) |
| CONSTRAINED_CLUSTERING | cluster count / cannot-link violations | `ConstrainedClusteringService` → `ClusterResult` adapted | ⚠️ exact shape verify in normalization task |

## Open forks (owner-decisions to surface in approval brief)

1. **DTO strategy**: (A) add new `ComparisonEntry` DTO (surgical, AlgorithmResult untouched) vs (B) enrich AlgorithmResult.statistics in-place (max reuse, no new DTO). Recommend A.
2. **Comparison history persistence**: add a `comparison_runs` table/entity for history, OR compute on-demand with no persistence. Recommend NO new table (CLAUDE.md simplicity) unless user wants history.
3. **Max algorithms per compare**: cap (recommend 6) to bound wall-clock under 60s×N. Open — needs user number.
4. **Modularity for Community Detection**: compute real modularity (extra work, out of scope) or use communityCount proxy. Recommend proxy.
5. **Execution model**: sequential (safe, simple, wall-clock = sum) vs parallel (faster but heavier). Recommend sequential.

## Frontend findings (verified — bg_5fcf2640)

| Item | Path | Note |
|---|---|---|
| User pages | `frontend/src/pages/User/{UserLayout,GraphList,GraphBuilder,GraphViewer,GraphHistory}.jsx` | 5 pages; **AlgorithmLibrary.jsx is an orphan** (defined, never routed; `/library` → `*` → `/`). |
| Mount point | `frontend/src/App.jsx` (React Router v6) + `UserLayout.jsx` `BASE_NAV` | New Compare = child route `/user/compare` + nav item. User pages use **light** theme (`primary`/`surface`/`bg-gray-50`); dark `night`/`accent` lives only in orphan AlgorithmLibrary. |
| Compatibility hook | `frontend/src/hooks/useAlgorithmCompatibility.js` | **MISNOMER** — just fetches `GET /user/algorithms/available` (unfiltered); applies NO compatibility rules. `getCompatibility(graphId)` endpoint (`api.js:78`) is **dead code** (never called). → Reuse hook only as the algorithm-list source; do real compatibility check server-side in the new compare endpoint. |
| Compare renderer (REUSE) | `frontend/src/components/ResultsViewer.jsx` lines 858–933 | Already has a `Array.isArray(result.results)` branch: header + `result.recommendation` + 2 BarCharts (time/weight) + per-algo cards. **Extend, don't rebuild.** |
| Compare dispatch (REUSE) | `frontend/src/store/graphStore.js` `runAlgorithm` + `frontend/src/services/api.js` | Store switches on `compare-shortest-path`/`compare-mst` slugs → `algorithmAPI.compareShortestPath/compareMST`. Generalize: add `compareAlgorithms` action + `algorithmAPI.compare` (`POST /user/algorithms/compare`). |
| Recharts | `ResultsViewer.jsx`, `Admin/Dashboard.jsx` | `BarChart/Bar/XAxis/YAxis/CartesianGrid/Tooltip/ResponsiveContainer` (^2.10.3). Only BarChart used. |
| Execution flow | `GraphViewer → AlgorithmPanel → graphStore.runAlgorithm → algorithmAPI.* → algorithmResult → ResultsViewer` | Payload `{ graphId, sourceVertex?, targetVertex?, parameters?, algorithmInput:{...} }` via `types/graphSchema.js toAlgorithmInput`. |
| Zustand stores | `frontend/src/store/{authStore,graphStore,notificationStore}.js` | Algorithm state (`algorithmResult`, `currentAlgorithmCategory`, `runAlgorithm`) lives in `graphStore`. Extend it (no new store). |
| Controller (backend home) | `controller/AlgorithmController.java` `@RequestMapping("/api/user/algorithms")` | Houses `/shortest-path/compare`, `/mst/compare`, `/execute`, `/available`, `/compatibility/{graphId}`. New endpoint = `@PostMapping("/compare")`. |
| Tokens/alias | `frontend/tailwind.config.js` (`night`/`accent`/`ink` + light `primary`/`surface`); `frontend/vite.config.js` `@`→`./src` | Confirmed. |
