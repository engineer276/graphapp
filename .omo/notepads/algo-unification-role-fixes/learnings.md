# Learnings — algo-unification-role-fixes

Conventions, patterns, and successful approaches discovered during work on this plan.

_Auto-scaffolded by /start-work. Append new entries below - never overwrite._

---

## 2026-08-18 � serializeGraph ADR-002 vertices

- Changed only `AlgorithmExecutionDispatcher.serializeGraph`: vertices now `{""id"",""label""}` objects (label used for both), not bare strings.
- Edges already used `from`/`to`; kept that. Null weight defaults to `1.0` (field is `Double`, column default 1.0).
- `source`/`target` stay bare vertex-id strings.
- No test asserted the old vertex array format (contributed tests mock empty graph); none updated. `mvn test -Dtest=AlgorithmExecutionDispatcherTest` ? 15/15 green.

## 2026-08-18 � ADR-002 docs: code-vs-spec verification

- No code-vs-spec contradictions found. All spec line references match actual code: serializeGraph vertices are bare strings (line 303), executeContributed sets .result(exec.getStdout()) raw string (line 218), GraphViewer reads Array.isArray(result) at 308/338, result[0]?.cluster at 342 (CC++ only), item.score at 314.
- ADR-001 has no standalone Alternatives section (alternatives are inline Rejected alternative notes within Decision). ADR-002 adds an explicit Alternatives section per task instruction.
- Task says 11 categories but lists 10 bullets with 2 slash-pairs (pagerank/centrality, cp_solver/constrained_clustering). Split cp_solver/constrained_clustering into separate rows to reach 11; kept pagerank/centrality as one row since pagerank IS a centrality measure.
- AlgorithmResult.statistics field exists (line 21) but executeContributed never populates it � confirms spec's (new) tag.

## 2026-08-18 — Python templates ADR-002 I/O rewrite (todo 3)

- All 12 files under `frontend/src/data/templates/python/` rewritten for object vertices + hybrid `success` schema.
- Vertex pattern: `verts = [v["id"] if isinstance(v, dict) else v for v in d.get("vertices", [])]` — bare-string backward-compat kept despite ADR rejecting dual format as input contract (templates still tolerate old contributor code).
- `cp_solver` / `graph_coloring_cp`: edge keys `from`/`to` (fallback `source`/`target`); `constraintData` via `.get(..., {})` — no crash when absent (serializeGraph never sends it).
- `mst`: top-level key renamed `mst` → `edges`; `edgesInMST` moved under `statistics`.
- Empty graph `{"vertices":[],"edges":[]}`: all 12 exit 0 with `success: true` + empty payload. Malformed stdin: Python exits non-zero (JSONDecodeError) — intentional, no partial JSON.
- Smoke: sample A→B weight 1 → shortest_path `path:["A","B"], totalWeight:1`; cp_solver assigns all-diff values 1/2.

## 2026-08-18 — Templates README (todo 4)

- Wrote `frontend/src/data/templates/README.md` standalone, no source code touched. Per-category table copied verbatim from ADR-002 (11 rows, pagerank/centrality kept as one row per ADR).
- 8 step types listed: START, VISIT, END, ITERATION, ADD_EDGE, ASSIGN_COLOR, ASSIGN_COMMUNITY, BACKTRACK. Step object shape `{type, nodeId?, fromNodeId?, toNodeId?, weight?, data?, description?}` matches ADR-002 section 2.
- Examples table links all 12 Python templates (graph_coloring_cp.py listed as the CP variant of coloring, since it shares the coloring category).
- Java/C++ gap note included per ADR-002 Consequences: those templates still expect bare-string vertices and will break; contributors must adapt vertex reading.
- `AlgorithmEditor.jsx` has NO help/info panel that links docs. The only `help`/`info`/`README`/`doc` matches are Docker sandbox error text (lines 243, 244, 468, 469). README is standalone docs; no editor wiring needed this plan.

## 2026-08-18 � bellmanFord undirected reverse-relax (todo 5)

- Bug: BF only relaxed `dist(u)+w < dist(v)`; JGraphT undirected edges still have a fixed source/target, so reverse direction was skipped (e.g. C?A via B missed, took direct C-A=5).
- Fix: after forward relax, if `jgraph.getType().isUndirected()` also relax `dist(v)+w < dist(u)` (same parent/updatedVerts/discoveredOrder updates). `anyEdgeRelaxable` mirrors for neg-cycle detect.
- Directed unchanged. No new tests here (todo 7). `mvn compile` + `AlgorithmServiceImplTest` used for verify.

## todo 6 � executeContributed
- Wire .result(parsed JsonNode) (not raw stdout), executionTimeMs, optional 	otalWeight/statistics, contributor steps with path/edges synthesis fallback. Non-JSON stays null root + raw stdout; parse already catch-degrades.


## todo 6 fix � non-JSON success semantics
- executeContributed: .success(root != null && exec.isSuccess()) � non-JSON/blank stdout forces success=false even if sandbox OK; JSON parse keeps sandbox flag.


## 2026-08-18 09:33 todo 8 - UserLayout nav fix + Become Contributor
- Changed broken 
avigate('/profile') ? 
avigate('/user/profile') (profile route lives under /user/ prefix).
- Added ArrowUpCircle to lucide-react import.
- 
avFor('user') now returns BASE_NAV + Become Contributor item linking to /user/change-role (route already guarded in App.jsx).
- contributor/admin nav unchanged.
- Lint passes with 0 warnings.

## 2026-08-18 — GraphViewer subgraph array handling (todo 9)

- `GraphViewer.jsx` subgraph case (kind==='subgraph') previously only read object-key results (`result.mstEdges/.edges/.cliqueEdges`). Now also handles `Array.isArray(result)`:
  - Edge strings `["A-B (1.50)"]` → regex `^(.+?)\s*-\s*(.+?)\s*\(` parses from/to (Kruskal/Prim built-in `List<String>`)
  - Object arrays `[{from:"A",to:"B",weight:1}]` → direct from/to extraction (contributor MST)
  - Plain vertex strings `["A","B","C"]` → all-pairs complete subgraph (MaxClique built-in)
  - Non-array, non-object (e.g. raw string) → falls to object-key path → empty edgeList → no highlight, no crash
- Existing object-key path preserved unchanged in else branch.
- `npm run lint --max-warnings 0` passes clean.

## 2026-08-18 - todo 7 JUnit tests

- Created ShortestPathServiceBellmanFordTest (4 tests): undirected reverse-relax, directed single-direction, negative cycle detection, disconnected no-path. All use mock GraphRepository/JGraphTConverter returning real JGraphT graphs. Cross-check oracle: dijkstra returns identical path+weight for undirected case.
- Extended AlgorithmExecutionDispatcherTest (+7 tests): 2 serializeGraph (object vertices ADR-002 + empty graph), 5 executeContributed (JSON parsing, contributor steps, synthesized steps, non-JSON graceful degradation, totalWeight/statistics forwarding). serializeGraph tested via reflection (private method).
- Gotcha: com.graphapp.model.Graph vs org.jgrapht.Graph name clash in BellmanFord test - used FQCN for domain Graph. Gotcha: PowerShell Set-Content defaults to Windows-1252; em-dash got garbled. Used UTF8Encoding for write.
- Full suite: 153 tests, 0 failures, BUILD SUCCESS.