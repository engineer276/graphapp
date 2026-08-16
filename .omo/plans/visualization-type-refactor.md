# Visualization Type Refactor — Split GraphCanvas by Display Pattern

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace algorithmName string-matching in GraphCanvas/GraphViewer with a `visualizationType` enum (6 values) stored on `AlgorithmDefinition` (source of truth) and forwarded on `AlgorithmResult` (frontend convenience). Each display pattern gets its own rendering branch — no guessing from data shape.

**Root cause being fixed:** All Shortest Path algorithms show identical edge-highlight because GraphViewer's `kind='steps'` branch discards `algorithmResult.path` and highlights accumulated visited edges instead of the final reconstructed path. Bellman-Ford shows zero edges because its ITERATION steps carry no edge data.

---

## Architecture Decisions (resolved via grilling)

| # | Decision | Choice |
|---|----------|--------|
| 1 | Split by | **Display pattern** (not algorithm category) |
| 2 | Patterns | 6: `traversal-trail`, `final-path`, `final-subgraph`, `value-heatmap`, `coloring-assignment`, `community-cluster` |
| 3 | `visualizationType` lives on | **Both** `AlgorithmDefinition` (source of truth) + `AlgorithmResult` (forwarded) |
| 4 | Contributed algorithms | Contributor declares via **dropdown** (6 values), admin validates shape at approval |
| 5 | Compare (`compare-shortest-path`) | **No visualizationType** — ComparisonResult wrapper, each inner result has its own |
| 6 | Fallback when `visualizationType` null | **Log warning + show error state** — do NOT fall back to old steps/path guessing |
| 7 | Mapping constant | Single `VISUALIZATION_TYPE` constant map, not scattered if/else |
| 8 | Bron-Kerbosch | Gộp vào `final-subgraph` (khác biệt chỉ màu → field `highlightColor`) |

---

## Pattern → Algorithm Mapping

| visualizationType | Data shape | Algorithms |
|---|---|---|
| `traversal-trail` | ordered visited sequence | BFS, DFS |
| `final-path` | ordered edge list | Dijkstra, Bellman-Ford, A* |
| `final-subgraph` | unordered edge/node set + optional highlightColor | Kruskal, Prim, Bron-Kerbosch |
| `value-heatmap` | Map\<nodeId, score\> | PageRank |
| `coloring-assignment` | ordered steps \{nodeId, colorId, status: assigned\|backtracked\} | M-Coloring, Bounded-Degree |
| `community-cluster` | Map\<nodeId, clusterId\>, dynamic cluster count | Louvain |

---

## Global Constraints

- Java 17, Spring Boot 3.2, Maven, `ddl-auto=update` (no manual DDL)
- React 18 + Vite, Zustand, Cytoscape.js, Tailwind CSS
- No new dependencies
- Match existing code style (Lombok-heavy backend, functional React frontend)
- **Do NOT modify:** TestCaseVisualizer, ResultsViewer, AlgorithmPanel dropdown logic, graphStore `runAlgorithm` switch (only add `visualizationType` forwarding)
- **Do NOT break:** BFS/DFS playback, coloring playback, Louvain clustering, PageRank heatmap, MST highlighting, Bron-Kerbosch clique highlighting

---

## File Structure

### Backend Changes
| File | Change |
|------|--------|
| `src/main/java/com/graphapp/model/VisualizationType.java` | **Create** — enum with 6 values |
| `src/main/java/com/graphapp/model/AlgorithmDefinition.java` | Add `visualizationType` field (Enumerated STRING) |
| `src/main/java/com/graphapp/dto/AlgorithmResult.java` | Add `visualizationType` field |
| `src/main/java/com/graphapp/config/DataSeeder.java` | Seed `visualizationType` for each builtin algorithm |
| `src/main/java/com/graphapp/service/execution/AlgorithmExecutionDispatcher.java` | Forward `visualizationType` from definition to result |
| `src/main/java/com/graphapp/service/AlgorithmContributionServiceImpl.java` | Validate `visualizationType` at approval (reject if output shape doesn't match) |

### Frontend Changes
| File | Change |
|------|--------|
| `frontend/src/constants/visualizationPatterns.js` | **Create** — single source of truth: `VISUALIZATION_TYPES` enum + `VISUALIZATION_KIND_MAP` |
| `frontend/src/pages/User/GraphViewer.jsx` | Replace `kind` auto-detection with `visualizationType` from response; per-pattern highlight logic |
| `frontend/src/components/GraphCanvas.jsx` | Replace `algorithmName` string-matching with `visualizationType` switch in `applyHighlights` |

---

## TODOs

- [x] 1. **Create `VisualizationType` enum** — `src/main/java/com/graphapp/model/VisualizationType.java`, 6 values: `TRAVERSAL_TRAIL`, `FINAL_PATH`, `FINAL_SUBGRAPH`, `VALUE_HEATMAP`, `COLORING_ASSIGNMENT`, `COMMUNITY_CLUSTER` (package `com.graphapp.model`).
- [x] 2. **Add field to `AlgorithmDefinition`** — `src/main/java/com/graphapp/model/AlgorithmDefinition.java`: `@Enumerated(EnumType.STRING) @Column(name = "visualization_type") private VisualizationType visualizationType;` after `category`. No DDL needed (`ddl-auto=update`).
- [x] 3. **Add field to `AlgorithmResult` DTO** — `src/main/java/com/graphapp/dto/AlgorithmResult.java`: `private VisualizationType visualizationType;` + import.
- [x] 4. **Seed visualizationType in DataSeeder** — `src/main/java/com/graphapp/config/DataSeeder.java`: `builtin()` helper accepts `VisualizationType`; mapping: dijkstra/bellman-ford/astar→FINAL_PATH, kruskal/prim/maxclique→FINAL_SUBGRAPH, bfs/dfs→TRAVERSAL_TRAIL, pagerank→VALUE_HEATMAP, graphcoloring→COLORING_ASSIGNMENT, louvain→COMMUNITY_CLUSTER.
- [x] 5. **Migration guard in DataSeeder** — when `findByBuiltinServiceName` returns an existing row with `visualizationType == null`, update it (set + save) so existing DB rows migrate without manual DDL.
- [x] 6. **Forward in Dispatcher (built-in)** — `src/main/java/com/graphapp/service/execution/AlgorithmExecutionDispatcher.java` `execute()`: set `.visualizationType(...)` on `AlgorithmResult` from the builtin definition lookup.
- [x] 7. **Forward in Dispatcher (contributed)** — `executeContributed()`: look up `AlgorithmDefinition` (id/slug) and set `visualizationType` on the contributed result.
- [x] 8. **Validate at admin approval** — `src/main/java/com/graphapp/service/AlgorithmContributionServiceImpl.java` approve path: run on sample graph, check output shape matches declared type (FINAL_PATH→`"path"` ordered array; FINAL_SUBGRAPH→`"edges"`; TRAVERSAL_TRAIL→`"steps"`/`"visited"`; VALUE_HEATMAP→node→score map; COLORING_ASSIGNMENT→`"colors"`/`"coloring"`; COMMUNITY_CLUSTER→`"clusters"`/`"communities"`); mismatch → reject with `reviewFeedback`.
- [x] 9. **Create frontend constants** — `frontend/src/constants/visualizationPatterns.js`: `VISUALIZATION_TYPES` (6 string constants) + `VISUALIZATION_KIND_MAP` (TRAVERSAL_TRAIL→steps, FINAL_PATH→path, FINAL_SUBGRAPH→subgraph, VALUE_HEATMAP→heatmap, COLORING_ASSIGNMENT→coloring, COMMUNITY_CLUSTER→cluster, none→none).
- [x] 10. **GraphViewer: replace kind auto-detection** — `frontend/src/pages/User/GraphViewer.jsx`: `vizType = algorithmResult?.visualizationType || null`; null → `console.warn` + `kind='none'` (NO fallback to steps/path guessing); else `kind = VISUALIZATION_KIND_MAP[vizType] || 'none'`. Do NOT discard `path`.
- [x] 11. **GraphViewer: per-kind highlight switch** — replace single walk-accumulation branch with `switch(kind)`: `path` → highlightPath = response path, highlightEdges = consecutive path edges; `subgraph` → mstEdges from result.mstEdges/edges/cliqueEdges + node set; `heatmap` → no edge highlight; `steps`/`coloring`/`cluster` → keep existing behavior; `default` → empty sets.
- [x] 12. **GraphViewer: remove dead branches** — remove old `kind='path'` branch + old steps-walk accumulation branch. Bellman-Ford now shows path edges at final step.
- [x] 13. **GraphCanvas: add visualizationType prop** — `frontend/src/components/GraphCanvas.jsx`: new prop; GraphViewer JSX passes `visualizationType={algorithmResult?.visualizationType}`; TestCaseVisualizer (no prop) → undefined → default behavior unchanged.
- [x] 14. **GraphCanvas: traversal check** — replace `isTraversal = algorithmName === 'BFS' || algorithmName === 'DFS'` with `visualizationType === 'TRAVERSAL_TRAIL'`.
- [x] 15. **GraphCanvas: coloring/louvain check** — line ~238 condition becomes `visualizationType === 'COLORING_ASSIGNMENT' || visualizationType === 'COMMUNITY_CLUSTER'`.
- [x] 16. **GraphCanvas: Bron-Kerbosch check** — `algorithmName === 'Bron-Kerbosch Max Clique'` (node ~314, edge ~374) → `visualizationType === 'FINAL_SUBGRAPH'`.
- [x] 17. **GraphCanvas: verify no remaining string-match** — keep `algorithmName` only for `ALGORITHM_COLORS` lookup; confirm no other branch logic uses algorithmName string-match.
- [x] 18. **GraphViewer: fallback banner** — visible yellow banner when `algorithmResult` exists but `visualizationType` is null: "Algorithm X has no visualizationType configured. Contact admin to re-approve." No crash, no silent wrong highlight.
- [x] 19. **Wire visualizationType in contribution backend** (amendment - Decision #4 backend half) - `AlgorithmSubmitRequest` + `AlgorithmDefinitionDTO` gain `VisualizationType visualizationType`; `toEntity()`/`update()`/`toDto()` in `AlgorithmContributionServiceImpl` set/map it; approve path runs `validateVisualizationShape` for contributed algorithms with declared type. Tests: 9 new (toDto round-trip, update persist/null, shape match/mismatch reject per type).
- [x] 20. **Contributor dropdown** (amendment - Decision #4 frontend half) - `frontend/src/pages/Contributor/AlgorithmEditor.jsx`: import `VISUALIZATION_TYPES`, `VISUALIZATION_OPTIONS` (6 labels via constant values), `visualizationType` in form state + edit-load + `buildPayload` (null when unset), dropdown after Category with `Not specified` default + hint.
- [x] 21. **Populate visualizationType on dedicated builtin endpoints** (amendment - F3 REJECT fix) - `AlgorithmController`: add private `withVisualizationType(result, builtinServiceName)` helper (mirrors Dispatcher.executeBuiltin forwarding via `algorithmDefinitionRepository.findByBuiltinServiceName`), wrap all 13 dedicated builtin endpoints (dijkstra/bellman-ford/astar/kruskal/prim/maxclique×2/pagerank×2/graphcoloring/louvain/bfs/dfs) with DataSeeder-matching service names. cc++ left null (not seeded → fallback banner, decision #6). Compare endpoints untouched (ComparisonResult wrapper, decision #4). Tests: 4 new in AlgorithmControllerTest (populate/stays-null/no-overwrite/null-safe).

---

## Verification

After implementation, verify ALL of these:

- [ ] **Shortest Path:** Dijkstra, Bellman-Ford, A* each show their OWN final path at final step (different edges, not identical tree)
- [ ] **Bellman-Ford:** Shows path edges at final step (currently shows zero edges)
- [ ] **MST:** Kruskal, Prim, Bron-Kerbosch show their own MST/clique edges
- [ ] **BFS/DFS:** Traversal trail still works (accumulated visited, current step highlight)
- [ ] **Graph Coloring:** Progressive color assignment still works
- [ ] **Louvain:** Community cluster still works
- [ ] **PageRank:** Node color/size heatmap still works
- [ ] **Compare:** ResultsViewer shows comparison table (no graph highlight — unchanged)
- [ ] **Fallback:** Algorithm without visualizationType shows warning message, not crash or silent wrong highlight
- [ ] **Contributed:** New contributed algorithm with visualizationType set renders correctly
- [ ] **Admin approval:** Rejects algorithm with mismatched visualizationType + output shape

---

## Final Verification Wave

Each reviewer produces a VERDICT: APPROVE or REJECT. All must be APPROVE to complete.

- [x] F1. **Backend reviewer:** VisualizationType enum + entity/DTO fields + DataSeeder mapping + Dispatcher forwarding + approval validation are correct, compile, and `mvn test` (excluding DB-dependent context test) passes.
- [x] F2. **Frontend reviewer:** GraphViewer per-pattern refactor + GraphCanvas visualizationType switch + constants file are correct, `npm run build` + `npm run lint` pass, no string-match regression.
- [x] F3. **Integration reviewer:** Dijkstra/Bellman-Ford/A* each show own final path; BFS/DFS, coloring, Louvain, PageRank, MST, Bron-Kerbosch behavior unchanged; TestCaseVisualizer unaffected; fallback banner shows for missing visualizationType.
- [x] F4. **Security/code-quality reviewer:** No new dependencies, no injection of unsafe output, no dead code left, edge cases (empty path, directed/undirected, missing visualizationType) handled.
