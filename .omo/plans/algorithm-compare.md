# algorithm-compare - Work Plan

> Plan artifact (ulw-plan). Canonical location: `.omo/plans/algorithm-compare.md`
> (Prometheus is restricted to `.omo/*.md`; the user's suggested root `COMPARE_FEATURE_PLAN.md`
> is mirrored here. Copy to repo root after `/start-work` if a root copy is still wanted.)
> Durable state: `.omo/drafts/algorithm-compare.md`. Intent: clear · review_required: false.

## TL;DR (For humans)

**What you'll get.** A "Compare" page at `/user/compare` where a user picks ≥2 algorithms in the SAME category (built-in + APPROVED contributed), runs them on one graph, and sees a table + Recharts bar chart comparing, for **all 9 categories** (not just Shortest Path / MST): execution time (ms), time & space Big-O, normalized step count, a per-category quality metric with correct good/bad labeling, and success/error/timeout status. One new backend endpoint `POST /api/user/algorithms/compare` does the work; the two legacy `/shortest-path/compare` + `/mst/compare` endpoints delegate to it.

**Why this approach.** Everything that already works is reused untouched: `AlgorithmExecutionDispatcher.execute()` already returns a per-algorithm `AlgorithmResult` with success/error/time + steps/totalWeight/statistics and already try/catches each run — so compare just calls it N times sequentially and aggregates, with **zero dispatcher/sandbox/service changes**. `ComparisonResult` is reused as the container; `ResultsViewer.jsx`'s existing compare branch is extended, not rebuilt; `graphStore` + `api.js` get one new action/call. A new `ComparisonEntry` DTO (surgical — `AlgorithmResult` stays untouched across its 65 callers) carries the compare-only fields (Big-O, normalized step count, quality metric, status). A `ComparisonMetricExtractor` normalizes the inconsistent service outputs (CPSolver/MaxClique stash steps/clique in `result`, not the `steps` field) — written TDD-first because a wrong key there is a silent wrong number for the user. A `ComparisonRequestValidator` fails fast on wrong-category / <2 / count>6 / projected worst-case-timeout>120s / graph-incompat before any algorithm runs.

**What it will NOT do.** No async job/queue (sync fail-fast only). No new DB table / no comparison-history persistence. No `AlgorithmExecution` tagging (verified dead — no writes today; future note recorded). No real modularity (community-count proxy, labeled descriptive not good/bad). No revive of the orphan `AlgorithmLibrary.jsx`. No client-side compat filtering (server-side only). No edits to the dispatcher body, sandbox, auth, `AlgorithmResult`, or any `service/algorithm/*`.

**Effort.** 9 todos in 2 waves (backend TDD-first, then frontend). ~10 new files + 5 modified. Backend: 5 todos; frontend: 4 todos. Each todo = implementation + agent-executed tests in one commit.

**Risk.** Medium. The fragile part is `ComparisonMetricExtractor` (silent wrong metrics) — mitigated by TDD. Categories with only 1 builtin (6 of 9) are compare-inert until contributed algorithms exist in that category — mitigated by UI disabling them. Sync POST worst-case bounded to 120s by the fail-fast guard. `BuiltinAlgorithmRegistry` needs a small additive `supportedGraphTypes` field for the graph-compat check.

**Decisions locked.** Q1 new DTO (no `AlgorithmResult` mutation) · Q2 no history table · Q3 cap 6 + fail-fast Σ>120s · Q4a per-category descriptive labels (community count = DESCRIPTIVE) · Q4b disable under-populated categories · Q5 sequential · Q6 new light-theme page · Q7 server-side compat · TDD for the extractor, tests-after elsewhere. See `## Scope → Decisions locked` and `## Success criteria → Risks` for the 6 open items to confirm/adjust during execution.

## Scope

### In scope
A generalized "Compare algorithms" feature on the User area: pick **≥2 algorithms in the SAME category** (built-in and/or APPROVED contributed), run them on **one graph**, and show a table + Recharts bar chart comparing performance across **all 9 categories** — not just Shortest Path / MST.

Per-algorithm comparison row (success_criteria) for EVERY category:
- Thời gian thực thi thực tế (ms) — `AlgorithmResult.executionTimeMs`
- Độ phức tạp thời gian & không gian (Big-O) — from `AlgorithmDefinition.timeComplexity`/`spaceComplexity` (builtins: from `BuiltinAlgorithmRegistry`)
- Số bước thực thi — normalized `stepCount` (see `ComparisonMetricExtractor`)
- Chỉ số chất lượng phù hợp theo category — per-category metric + label + `betterIs` sense
- Trạng thái thành công/lỗi/timeout — `AlgorithmResult.success` + `errorMessage`

Backend: one new category-agnostic endpoint `POST /api/user/algorithms/compare` + supporting service/DTOs/validator/extractor. Frontend: new `/user/compare` page + store action + api call + extended compare renderer.

### Must-NOT-Have (scope OUT)
- NO async job/queue for compare — synchronous, fail-fast only.
- NO new DB table / NO comparison-history persistence (decision Q2). `AlgorithmExecution` is currently dead (no writes — verified); leave it untouched.
- NO changes to `AlgorithmExecutionDispatcher` internals, sandbox, auth, or any `service/algorithm/*` service. (Compare calls the dispatcher as-is.)
- NO real modularity computation — use `communityCount` proxy (Q4). Modularity = separate future task.
- NO revive of orphan `frontend/src/pages/AlgorithmLibrary.jsx`.
- NO client-side compatibility filtering — server-side only (Q7).
- NO mutation of the 65-caller `AlgorithmResult` DTO — new `ComparisonEntry` DTO carries compare-only fields (Q1).

### Decisions locked (Q1–Q7 + user refinements)
| # | Decision | Rationale |
|---|---|---|
| Q1 | New `ComparisonEntry` DTO; `AlgorithmResult` untouched | surgical; avoids mutating a 65-caller DTO |
| Q2 | No comparison-history table; no `source=COMPARE` tag now | `AlgorithmExecution` is dead (no writes verified); add tag only when that repo is ever wired (future note) |
| Q3 | Count cap ≤6 **AND** fail-fast total-timeout guard Σ>120s → HTTP 400 | prevents 3-min sync POSTs; user UX + proxy safety |
| Q4a | Per-category `qualityMetricLabel` + `betterIs` (LOWER/HIGHER/DESCRIPTIVE); COMMUNITY_DETECTION = "Số cộng đồng"/DESCRIPTIVE | community count is not good/bad; avoid misleading "quality score" |
| Q4b | Category selector disables categories with <2 selectable algorithms | empty-page UX protection for single-builtin categories |
| Q5 | Sequential execution | shared Docker-socket host; safe + simple |
| Q6 | New `/user/compare` light-theme page | matches User siblings; orphan AlgorithmLibrary stays dead |
| Q7 | Server-side compatibility validation in the endpoint | `useAlgorithmCompatibility` is a misnomer (no filtering); `getCompatibility` endpoint is dead code |
| Test | TDD for `ComparisonMetricExtractor` (3 risky categories first); tests-after for the rest | silent wrong-metric is the highest breakage risk |

## Verification strategy

- **TDD (red first)** for `ComparisonMetricExtractor`: tests for CLIQUE, CONSTRAINT_PROGRAMMING, CONSTRAINED_CLUSTERING (the 3 inconsistently-shaped outputs) written and failing BEFORE wiring into the endpoint; then the 6 confirmed-shape categories.
- **Tests-after** for `AlgorithmComparisonService`, `ComparisonRequestValidator`, `AlgorithmController /compare`, frontend.
- Agent-executed QA per todo (happy + failure paths). Evidence: backend `target/surefire-reports/*.txt` via `mvn test -Dtest=<Class>`; frontend `npm run lint` (max-warnings 0) + manual browser QA with screenshots under `frontend/.qa/`.
- No human-only verification step.

## Execution strategy

Two waves. Wave 1 = backend (extractor TDD-first). Wave 2 = frontend. Each todo is implementation+test=ONE todo, carries exhaustive References (executor has no interview context), agent-executable Acceptance, happy+failure QA, and a Commit line. Priorities: P0=blocker, P1=core, P2=polish.

Dependency: Wave 2 todos depend on Wave 1's endpoint contract (T4) being committed.

## Todos

### Wave 1 — Backend (extractor TDD-first)

- [x] 1. [P0] Create compare DTOs + per-category quality descriptors
  - **Create** `src/main/java/com/graphapp/dto/ComparisonRequest.java`: Lombok `@Data @Builder` with `Long graphId` (@NotNull), `String category` (@NotNull), `List<String> slugs` (builtin slugs to include), `List<Long> algorithmIds` (contributed ids to include), `String sourceVertex`, `String targetVertex`, `Map<String,Object> parameters`. At least one of `slugs`/`algorithmIds` must be non-empty (≥2 total) — validated in T3.
  - **Create** `src/main/java/com/graphapp/dto/ComparisonEntry.java`: Lombok `@Data @Builder` with `String algorithmName`, `String source` (BUILTIN/CONTRIBUTED), `String category`, `String timeComplexity`, `String spaceComplexity`, `Long executionTimeMs`, `Integer stepCount`, `Double qualityMetric`, `String qualityMetricLabel`, `BetterIs betterIs` (enum LOWER/HIGHER/DESCRIPTIVE), `String status` (SUCCESS/ERROR/TIMEOUT), `String errorMessage`, `Object result` (the raw `AlgorithmResult.result` for drill-down).
  - **Create** `src/main/java/com/graphapp/dto/BetterIs.java` enum: `LOWER, HIGHER, DESCRIPTIVE`.
  - **Create** `src/main/java/com/graphapp/dto/ComparisonCandidate.java`: lightweight **pre-execution** metadata (distinct from `ComparisonEntry`, which is post-execution). Lombok `@Data @Builder` with `String slug` (builtin, nullable), `Long algorithmId` (contributed, nullable), `String name`, `String source` (BUILTIN/CONTRIBUTED), `String category`, `String timeComplexity`, `String spaceComplexity`, `List<String> supportedGraphTypes`. Built from registry Maps (builtin) or `AlgorithmDefinition` (contributed). This is what the validator and the run-loop iterate over BEFORE any algorithm executes.
  - **Create** `src/main/java/com/graphapp/service/algorithm/comparison/QualityMetricDescriptor.java`: a small static registry `Map<String, QualityMetricSpec>` keyed by canonical category string, each spec = `{label, betterIs, extractor: Function<AlgorithmResult,Double>}`. Seeds all 9 categories with the source mapping from the findings table (see `## Success criteria` for the source-per-category table). Canonical category strings = the uppercase keys from `BuiltinAlgorithmRegistry` (`SHORTEST_PATH`, `MINIMUM_SPANNING_TREE`, `TRAVERSAL`, `CENTRALITY`, `CLIQUE`, `GRAPH_COLORING`, `COMMUNITY_DETECTION`, `CONSTRAINT_PROGRAMMING`, `CONSTRAINED_CLUSTERING`).
  - **Acceptance**: `mvn -q compile` succeeds; all 4 files compile; `QualityMetricDescriptor.forCategory("COMMUNITY_DETECTION").betterIs == DESCRIPTIVE`.
  - **QA happy**: `mvn test -Dtest=QualityMetricDescriptorTest` (new test asserting all 9 categories present + COMMUNITY_DETECTION=DESCRIPTIVE + SHORTEST_PATH=LOWER) passes; evidence `target/surefire-reports/...QualityMetricDescriptorTest.txt`. **QA failure**: temporarily set a wrong `betterIs` → test fails → revert.
  - **Commit**: `feat(compare): add ComparisonRequest/ComparisonEntry DTOs + quality metric descriptors`

- [x] 2. [P0] `ComparisonMetricExtractor` — TDD (tests FIRST, before wiring)
  - **Create** `src/main/java/com/graphapp/service/algorithm/comparison/ComparisonMetricExtractor.java` with `ComparisonEntry toEntry(AlgorithmResult r, ComparisonCandidate candidate)` (candidate carries Big-O/category/source; category selects the quality descriptor).
  - Normalization rules (the silently-breakable part):
    - `stepCount`: if `r.getSteps()!=null` use `r.getSteps().size()`; ELSE if `r.getResult() instanceof List l` use `l.size()` (CPSolver/MaxClique stash steps/clique as a list in `result`); ELSE if `r.getResult() instanceof Map m && m.get("steps") instanceof List s` use `s.size()`; ELSE 0.
    - `qualityMetric`: delegate to `QualityMetricDescriptor.forCategory(category).extractor.apply(r)`.
    - `status`: `r.isSuccess()` ? SUCCESS : (errorMessage contains "timeout"/"timed out" ? TIMEOUT : ERROR).
    - Big-O + category + source: from `def` (contributed) or `builtinMeta` (builtin registry Map).
  - **Tests FIRST** (red): create `src/test/java/com/graphapp/service/algorithm/comparison/ComparisonMetricExtractorTest.java` with fixtures for the 3 risky categories **before** implementing:
    - CLIQUE: `AlgorithmResult` with `statistics=Map.of("maxCliqueSize",3)`, `result=List.of("A","B","C")`, no `steps` → assert `stepCount==3` (from result list), `qualityMetric==3.0` (from statistics.maxCliqueSize), `status==SUCCESS`.
    - CONSTRAINT_PROGRAMMING: `result = Map.of("solved",true,"steps",List.of(1,2,3))`, `success=true` → assert `stepCount==3` (from result.steps), `qualityMetric==1.0` (solved=1/0), `status==SUCCESS`.
    - CONSTRAINED_CLUSTERING: `statistics=Map.of("clusterCount",2)`, `result=List.of(...)` → assert `qualityMetric==2.0` (from statistics.clusterCount), `status==SUCCESS`.
    - Plus 2 happy: SHORTEST_PATH (`totalWeight=42.0`→qualityMetric=42.0, stepCount from `steps`) and GRAPH_COLORING (`statistics.colorCount=3`→qualityMetric=3.0).
    - Plus 1 failure: `success=false`, `errorMessage="execution timed out"` → `status==TIMEOUT`.
  - Run `mvn test -Dtest=ComparisonMetricExtractorTest` → must FAIL (red, extractor not impl). Then implement `ComparisonMetricExtractor` → re-run → GREEN.
  - **References**: `dto/AlgorithmResult.java` (fields), `service/algorithm/CPSolverService.java:51` (result Map shape), `service/algorithm/GraphColoringServiceImpl.java:73-81` (statistics keys), `service/algorithm/TraversalService.java:107-112` (visitedCount), `service/algorithm/PageRankService.java:66-78` (highestScore), `service/algorithm/LouvainCommunityServiceImpl.java:50-52` (communityCount), `service/algorithm/MaxCliqueService.java:58` (`statistics.maxCliqueSize`), `service/algorithm/ConstrainedClusteringService.java:91` (`statistics.clusterCount`).
  - **Acceptance**: `mvn test -Dtest=ComparisonMetricExtractorTest` GREEN; all 6 fixtures pass.
  - **QA happy**: surefire report shows 6/6. **QA failure**: mutate CPSolver `result.steps` key to `"stepsX"` → CP fixture fails (stepCount!=3) → proves normalization catches it → revert.
  - **Commit**: `feat(compare): ComparisonMetricExtractor with TDD coverage for inconsistent service outputs`

- [x] 3. [P0] `ComparisonRequestValidator` — same-category + count cap + total-timeout fail-fast
  - **Create** `src/main/java/com/graphapp/service/algorithm/comparison/ComparisonRequestValidator.java`.
  - Reads `@Value("${app.algorithm.timeout-seconds:60}") long builtinTimeoutSec` and `@Value("${app.sandbox.timeout-seconds:30}") long sandboxTimeoutSec`. Constant `static final int MAX_TOTAL_TIMEOUT_SECONDS = 120; // ponytail: ceiling; upgrade to async job+pub/sub if a deployment needs more`.
  - Method `ValidationResult validate(ComparisonRequest req, List<ComparisonCandidate> candidates)` (NOTE: candidates are pre-execution metadata, NOT `ComparisonEntry` — validation runs before any algorithm executes):
    - same-category: every candidate's `category` equals `req.category` (else 400 "All algorithms must share category X").
    - ≥2 selected: `slugs.size()+algorithmIds.size() >= 2` (else 400).
    - count cap: `<= 6` (else 400 "Max 6 algorithms per comparison").
    - total-timeout fail-fast: compute `sum = candidates.stream().mapToLong(c -> "BUILTIN".equals(c.source)?builtinTimeoutSec:sandboxTimeoutSec).sum()`; if `sum > MAX_TOTAL_TIMEOUT_SECONDS` → 400 with message listing the candidates and the projected seconds (e.g. "Projected worst-case 150s > 120s limit; remove 1 contributed algorithm"). (Effective caps this implies: ≤2 builtins or ≤4 contributed or any mix summing ≤120s — the count cap 6 is a secondary ceiling that never binds before the time guard; intended.)
    - graph-compat: load `Graph` via `GraphRepository.findById(req.graphId)` (404 if missing); for each candidate, check `supportedGraphTypes` contains the graph's type (DIRECTED/UNDIRECTED); else 400 "Algorithm X does not support <type> graphs".
  - `ValidationResult` = record `(boolean ok, String error, int httpStatus)`.
  - **Acceptance**: `mvn test -Dtest=ComparisonRequestValidatorTest` (new) passes: happy (3 builtins same cat, sum 180>120 → 400), count cap (7 algos → 400), graph-incompat (Dijkstra on DIRECTED-only mismatch → 400), happy pass (2 MST builtins, sum 120, ok).
  - **QA happy**: validator returns ok=true for 2 MST builtins. **QA failure**: 5 contributed (150s) → ok=false, error mentions 150>120 and suggests removing 1.
  - **Commit**: `feat(compare): ComparisonRequestValidator with fail-fast total-timeout guard`

- [x] 4. [P1] `AlgorithmComparisonService` + `@PostMapping("/compare")` endpoint + delegate old endpoints
  - **Create** `src/main/java/com/graphapp/service/algorithm/comparison/AlgorithmComparisonService.java` (`@Service`), constructor-injecting `BuiltinAlgorithmRegistry`, `AlgorithmDefinitionRepository`, `AlgorithmExecutionDispatcher`, `GraphRepository`, `ComparisonRequestValidator`, `ComparisonMetricExtractor`.
  - `ComparisonResult compare(ComparisonRequest req)`:
    1. Build `List<ComparisonCandidate>`: builtins = `registry.getBuiltins().stream().filter(m->req.category.equals(m.get("category")) && (req.slugs==null||req.slugs.contains(m.get("slug")))).map(m->ComparisonCandidate.builder().slug((String)m.get("slug")).name((String)m.get("name")).source("BUILTIN").category((String)m.get("category")).timeComplexity((String)m.get("timeComplexity")).spaceComplexity((String)m.get("spaceComplexity")).supportedGraphTypes((List<String>)m.get("supportedGraphTypes")).build())`; contributed = `defRepo.findByStatus(APPROVED).stream().filter(d->req.category.equals(d.getCategory()) && req.algorithmIds.contains(d.getId())).map(d->ComparisonCandidate.builder().algorithmId(d.getId()).name(d.getName()).source("CONTRIBUTED").category(d.getCategory()).timeComplexity(d.getTimeComplexity()).spaceComplexity(d.getSpaceComplexity()).supportedGraphTypes(d.getSupportedGraphTypes()).build())`. (Note: registry entries carry `supportedGraphTypes`; verify the key name in the Map at impl — `BuiltinAlgorithmRegistry.entry()` does not currently set supportedGraphTypes, so for builtins default to the seeded list in `DataSeeder`/hardcode per-category, OR add supportedGraphTypes to the registry entry — see Risk #6.)
    2. `validator.validate(req, candidates)` → if not ok, throw `ResponseStatusException(HttpStatus.BAD_REQUEST, error)`.
    3. For each `ComparisonCandidate`, build `AlgorithmExecuteRequest` (builtin → set `slug` + graphId + source/target/parameters; contributed → set `algorithmId` + graphId + source/target/parameters) and call `dispatcher.execute(req)` (the dispatcher already try/catches → `success=false`+errorMessage per algo). Wrap each call in its own try/catch as belt-and-suspenders (a thrown exception → `AlgorithmResult.success=false` with the message).
    4. Map each `AlgorithmResult` → `ComparisonEntry` via `extractor.toEntry(result, candidate)` (pass the `ComparisonCandidate` for Big-O/category/source + the category to select the quality descriptor).
    5. Build `ComparisonResult` with `.results(entries)`, `.summary(...)` (reuse the existing summary keys from `AlgorithmController.buildComparison`: category, totalAlgorithms, successfulRuns, fastestAlgorithm, fastestTime, averageExecutionTime), `.recommendation(...)` (fastest algorithm string).
  - **Modify** `src/main/java/com/graphapp/controller/AlgorithmController.java`: add `private final AlgorithmComparisonService comparisonService;` to the constructor; add `@PostMapping("/compare") @PreAuthorize("hasAnyRole('USER','CONTRIBUTOR'))" @Operation(summary="Compare algorithms in one category") public ResponseEntity<ComparisonResult> compare(@Valid @RequestBody ComparisonRequest req){ return ResponseEntity.ok(comparisonService.compare(req)); }`.
  - **Modify** `/shortest-path/compare` and `/mst/compare` handlers to delegate: build a `ComparisonRequest` (category=SHORTEST_PATH/MINIMUM_SPANNING_TREE, slugs=all builtin slugs of that category from registry, sourceVertex/targetVertex from `AlgorithmRequest`) and call `comparisonService.compare(...)`. Keep their existing signatures (backward compat with `AlgorithmRequest`). Remove the now-redundant private `buildComparison` if no other caller (grep first — `MSTService.compareAll` and `ShortestPathService.compareAll` may exist; if so, leave them but have the controller delegate to the new service instead).
  - **Acceptance**: `mvn test -Dtest=AlgorithmComparisonServiceTest` (new) GREEN: happy (2 MST builtins on a small undirected graph → 2 entries, fastest set, recommendation set), per-algo error isolation (one contributed returns success=false → its entry status=ERROR, others SUCCESS, summary successfulRuns=1), fail-fast timeout (5 contributed → 400). Plus `AlgorithmControllerTest` updated: `compare()` returns 200 with `results` size N.
  - **QA happy**: curl `POST /api/user/algorithms/compare` with 2 MST slugs on graph id=1 → 200, `summary.fastestAlgorithm` non-null. **QA failure**: same call with 5 contributed ids → 400 with timeout message; same call with a DIJKSTRA slug + a KRUSKAL slug → 400 "All algorithms must share category".
  - **Commit**: `feat(compare): AlgorithmComparisonService + /compare endpoint; delegate legacy compare endpoints`

- [x] 5. [P1] `BuiltinAlgorithmRegistry` category helper + backend integration test
  - **Modify** `src/main/java/com/graphapp/service/BuiltinAlgorithmRegistry.java`: add `public List<Map<String,Object>> getBuiltinsByCategory(String category){ return getBuiltins().stream().filter(m->category.equals(m.get("category"))).toList(); }` (one small additive method; no change to existing methods).
  - **Create** `src/test/java/com/graphapp/service/algorithm/comparison/AlgorithmCompareIntegrationTest.java` (`@SpringBootTest` or `@WebMvcTest(AlgorithmController.class)` with mocked dispatcher): end-to-end happy (POST /api/user/algorithms/compare 2 TRAVRERSAL builtins → 200, 2 entries, both SUCCESS, stepCount>0), fail-fast (5 contributed → 400), graph-incompat (directed-only algo on undirected graph → 400). Mock `AlgorithmExecutionDispatcher.execute` to return canned `AlgorithmResult`s (keep it fast, no real JGraphT).
  - **Acceptance**: `mvn test -Dtest=AlgorithmCompareIntegrationTest` GREEN.
  - **QA happy**: integration test green, surefire report present. **QA failure**: remove the validator call in service → fail-fast test fails → restore.
  - **Commit**: `feat(compare): registry category helper + integration test`

### Wave 2 — Frontend (depends on T4 endpoint contract)

- [x] 6. [P1] `algorithmAPI.compare` + `graphStore.compareAlgorithms` action
  - **Modify** `frontend/src/services/api.js`: add to `algorithmAPI`: `compare: (data) => api.post('/user/algorithms/compare', data),`.
  - **Modify** `frontend/src/store/graphStore.js`: add action `compareAlgorithms: async (category, slugs, algorithmIds, params) => { const requestParams = { ...params, graphId: get().currentGraph?.id, category, slugs, algorithmIds, algorithmInput: toAlgorithmInput(get().currentGraph) }; set({loading:true}); try { const r = await algorithmAPI.compare(requestParams); if(!r.data?.results?.length){ toast.error('No results'); set({loading:false}); return null; } set({ algorithmResult: r.data, currentAlgorithmCategory: category, loading:false }); return r.data; } catch(e){ const msg=e.response?.data?.message||e.message; toast.error(msg); set({loading:false}); return null; } }`.
  - **Acceptance**: `npm run lint` (max-warnings 0) passes; action callable from a component.
  - **QA happy**: dev console `useGraphStore.getState().compareAlgorithms('MINIMUM_SPANNING_TREE',['kruskal','prim'],[],{})` returns a `ComparisonResult` with 2 entries. **QA failure**: pass 5 contributed ids → toast shows the 400 timeout message, no crash.
  - **Commit**: `feat(compare): api.compare + graphStore.compareAlgorithms action`

- [x] 7. [P1] `AlgorithmCompare.jsx` page + route + nav + category-disable logic
  - **Create** `frontend/src/pages/User/AlgorithmCompare.jsx` (light theme: `bg-gray-50`, `card`, `primary-*` tokens to match `GraphList.jsx`/`GraphViewer.jsx`):
    - On mount: fetch candidates via `useAlgorithmCompatibility(graphId)` (reuse as the list source — it fetches `GET /user/algorithms/available`); also need contributed APPROVED in each category — extend the existing available endpoint OR add `algorithmRegistryAPI.getAvailable()` already returns both builtin+contributed (verify at impl; if it returns only builtins, add a `getApprovedContributed()` call). Group by `algo.category`.
    - Category `<select>`: for each of the 9 categories, count selectable algorithms (builtins + contributed in that category). Disable + tooltip categories with `<2`: "Cần ≥2 thuật toán cùng category (hiện chỉ có N)".
    - Algorithm multi-select (checkboxes) filtered to the selected category + compatible with current graph (graph type check client-side as a UX hint; server re-validates). Reuse `useAlgorithmCompatibility`'s list; do NOT wire the dead `getCompatibility` endpoint.
    - Parameter inputs: reuse `BuiltinAlgorithmRegistry.getCategoryInputParameters` semantics by rendering from the algorithm's `inputParameters` (already in the available payload) — source/target for SHORTEST_PATH, source for TRAVERSAL, m for GRAPH_COLORING, etc.
    - "Compare" button: calls `compareAlgorithms(category, slugs, algorithmIds, params)`; disabled until ≥2 selected AND projected-timeout sane (client-side pre-check: sum slugs×30/60 ≤120 as a UX hint; server is source of truth).
    - On result: render `<ResultsViewer algorithmResult={algorithmResult} />` (reuse + extend in T8).
  - **Modify** `frontend/src/pages/User/UserLayout.jsx`: add nav item `{ name:'Compare', path:'/user/compare' }` to `BASE_NAV`.
  - **Modify** `frontend/src/App.jsx`: add `<Route path="compare" element={<AlgorithmCompare />} />` inside the `/user` parent route.
  - **Acceptance**: `npm run lint` passes; `/user/compare` loads; categories with <2 are disabled with tooltip.
  - **QA happy**: navigate to `/user/compare`, select MINIMUM_SPANNING_TREE, check Kruskal+Prim, click Compare → table+chart appear. **QA failure**: pick COMMUNITY_DETECTION (only Louvain builtin, no contributed) → category disabled with tooltip; cannot proceed.
  - **Commit**: `feat(compare): AlgorithmCompare page + route + category-disable logic`

- [x] 8. [P2] Extend `ResultsViewer.jsx` compare branch for rich metrics
  - **Modify** `frontend/src/components/ResultsViewer.jsx` lines 858–933 (the `Array.isArray(result.results)` branch):
    - Detect enriched entries: if `result.results[0].stepCount !== undefined` (new `ComparisonEntry` shape), render a table with columns: Algorithm | Status (badge SUCCESS green / ERROR red / TIMEOUT amber) | Time (ms) | Time Big-O | Space Big-O | Steps | `<qualityMetricLabel>` (value + ▲/▼ arrow only when `betterIs != DESCRIPTIVE`). For DESCRIPTIVE (community count) show value only, no arrow, with a small "mô tả, không xếp hạng" note.
    - Keep the 2 BarCharts but make the metric bar use the per-category `qualityMetric` + label when `betterIs != DESCRIPTIVE`; for DESCRIPTIVE categories show only the time bar chart (no quality bar — avoids implying good/bad).
    - Keep `result.recommendation` header.
    - Backward compat: if `result.results[0].stepCount === undefined` (old `AlgorithmResult` shape from legacy `/shortest-path/compare`), keep the existing time/weight rendering (so old endpoints still work until their delegating migration in T4 is confirmed).
  - **Acceptance**: `npm run lint` passes; enriched table renders all columns.
  - **QA happy**: run a GRAPH_COLORING compare → table shows "Colors used" column with chromatic number, ▼ arrow (LOWER). Run COMMUNITY_DETECTION → "Số cộng đồng" column, no arrow, "mô tả" note. **QA failure**: set a category's `betterIs` wrong → arrow points wrong way → fix descriptor.
  - **Commit**: `feat(compare): ResultsViewer rich compare table + per-category metric labeling`

- [x] 9. [P2] Frontend lint gate + manual QA flow
  - **Run** `cd frontend && npm run lint` (must be 0 warnings). **Run** manual QA: start backend (`mvn spring-boot:run`) + frontend (`npm run dev`), log in as a user with a graph, open `/user/compare`, exercise 3 flows: (a) MST compare (2 builtins) — verify table+chart+recommendation; (b) SHORTEST_PATH compare with source/target — verify path-weight column; (c) attempt COMMUNITY_DETECTION — verify disabled tooltip. Capture screenshots to `frontend/.qa/compare-{mst,sp,community}.png`.
  - **Acceptance**: lint 0 warnings; 3 screenshots exist showing correct rendering.
  - **QA happy**: all 3 flows render correctly. **QA failure**: any flow crashes or shows wrong metric → fix and re-screenshot.
  - **Commit**: `chore(compare): frontend QA evidence`

## Final verification wave

Runs in parallel after ALL todos. ALL must APPROVE. Surface results and wait for the user's explicit okay before declaring complete.

- [x] F1. Plan-compliance audit: every success_criteria metric (time ms, time Big-O, space Big-O, step count, per-category quality metric, status) is produced for all 9 categories; sources match the findings table. Verify by re-reading `ComparisonMetricExtractor` + `QualityMetricDescriptor` against `## Success criteria` source table.
- [x] F2. Code quality review: `mvn -q clean test` all green; `cd frontend && npm run lint` 0 warnings; no new compiler warnings; Lombok style matches existing DTOs; no unrequested abstraction (one `ComparisonEntry` impl, one extractor, one validator — no factory/interface-for-one).
- [x] F3. Real manual QA: run the 3 flows from T9 end-to-end in a browser; confirm table+chart+status badges+per-category labeling; confirm fail-fast 400 on a 5-contributed attempt; confirm COMMUNITY_DETECTION disabled. Evidence: `frontend/.qa/` screenshots + a `curl` transcript of the 400.
- [x] F4. Scope fidelity: `git diff main` touches only the files listed in Todos 1–8 (+ tests); no edits to `AlgorithmExecutionDispatcher` body, sandbox, auth, `AlgorithmResult.java`, or any `service/algorithm/*` service. `detect_changes` (GitNexus) confirms blast radius is within Compare scope.

## Commit strategy

One commit per todo (9 commits). Squash-merge the branch. Each commit message follows `feat(compare): ...` / `chore(compare): ...`. Final verification wave does not commit (evidence-only) except T9's QA screenshots.

## Success criteria

The comparison table produced by the feature MUST show, for EVERY category (not just Shortest Path / MST):

| Metric | Source in code | Status |
|---|---|---|
| Thời gian thực thi (ms) | `AlgorithmResult.executionTimeMs` (populated by dispatcher + each service) | ✅ existing |
| Time Big-O | `AlgorithmDefinition.timeComplexity` (contributed) / `BuiltinAlgorithmRegistry` entry `timeComplexity` (builtin) | ✅ existing, attached in `ComparisonEntry` |
| Space Big-O | `AlgorithmDefinition.spaceComplexity` / registry `spaceComplexity` | ✅ existing, attached in `ComparisonEntry` |
| Số bước (`stepCount`) | normalized: `AlgorithmResult.steps.size()` if present; else `result` List size (CPSolver/MaxClique); else `result.steps` List size | ⚠️ needs `ComparisonMetricExtractor` (T2) |
| Quality metric per category | SHORTEST_PATH/MST→`totalWeight`; TRAVERSAL→`statistics.visitedCount`; CENTRALITY→`statistics.highestScore`; GRAPH_COLORING→`statistics.colorCount`/`chromaticNumber`; COMMUNITY_DETECTION→`statistics.communityCount` (proxy, DESCRIPTIVE); CLIQUE→`statistics.maxCliqueSize`; CONSTRAINT_PROGRAMMING→`result.solved`(1/0); CONSTRAINED_CLUSTERING→`statistics.clusterCount` | ✅ all 9 keys confirmed against source (`MaxCliqueService.java:58`, `ConstrainedClusteringService.java:91`); `QualityMetricDescriptor` (T1) + extractor (T2) |
| Status (success/error/timeout) | `AlgorithmResult.success` + `errorMessage` (timeout detected by message substring) | ✅ existing, normalized in `ComparisonEntry.status` |

### Risks / open questions for the user (decide before or during execution)

1. **Total-timeout threshold = 120s** — allows max ~4 contributed or ~2 builtin per compare. If you want to allow more, either raise to 180s (riskier sync POST) or build an async job (out of scope). **Current default: 120s.** Tell me to adjust.
2. **Single-builtin categories** (CENTRALITY, CLIQUE, GRAPH_COLORING, COMMUNITY_DETECTION, CONSTRAINT_PROGRAMMING, CONSTRAINED_CLUSTERING) — Compare is only meaningful there once ≥2 APPROVED contributed algorithms exist in that category. The UI disables them until then. Confirm this is the desired UX (vs. e.g. showing a "contribute one" CTA).
3. **`/user/algorithms/available` payload** — T7 assumes it returns both builtin + APPROVED contributed grouped by category. If it returns only builtins, T7 adds a `getApprovedContributed()` call. Verify at impl start; minor scope adjustment possible.
4. **`AlgorithmExecution` logging (future note, NOT a blocker)** — verified dead today (no writes). When that repo is ever wired to persist runs, compare-runs should carry a `source=COMPARE` tag from day one so they don't pollute single-run history. Tracked here, not implemented.
5. **Real modularity for COMMUNITY_DETECTION** — out of scope (proxy = communityCount, DESCRIPTIVE). Separate future task if you want a true clustering-quality metric.
6. **Builtin `supportedGraphTypes` not in registry entries** — `BuiltinAlgorithmRegistry.entry()` sets slug/name/category/timeComplexity/spaceComplexity/source/needsSourceVertex/needsTargetVertex/inputParameters but NOT `supportedGraphTypes` (only `DataSeeder`'s disabled seeding set them). So the graph-compat check in T3 has nothing to read for builtins. **Default fix in T1/T4**: extend `BuiltinAlgorithmRegistry.entry()` to also carry `supportedGraphTypes` (seed from the same values `DataSeeder` used: e.g. dijkstra/bellman-ford/astar/bfs/dfs/pagerank → [UNDIRECTED,DIRECTED]; kruskal/prim/maxclique/graphcoloring/louvain → [UNDIRECTED]). Small additive change to the registry. If you'd rather not touch the registry, the fallback is a hardcoded per-builtin map in the compare service — but the registry is the canonical home, so prefer extending it.
