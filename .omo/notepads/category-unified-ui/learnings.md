# learnings.md - category-unified-ui

## 2026-08-04 Session start
- Backend has InputParameter (name/type/label/defaultValue) already wired through entity -> DTO -> submit request.
- BuiltinAlgorithmRegistry does NOT include inputParameters; AlgorithmController.getAvailableAlgorithms() does not return it.
- Frontend AlgorithmPanel.jsx has hardcoded per-slug blocks (source/target/mColors) + hardcoded pagerank/graph-coloring params in handleRun.
- Docker stack is RUNNING: backend :8080, frontend :80 (nginx), mysql :3306.
- Toolchain: Java 21, Node 24, mvnw present, npm 11.

## Task 3 — CategoryParameterUI.jsx created
- Created `frontend/src/components/RunAlgorithmPanel/CategoryParameterUI.jsx` (purely presentational, controlled).
- Props: `inputParameters` (array of {name, type, label, defaultValue, options?}), `vertices` (array of {label}), `values` (name→value map), `onChange` (name, value) => void.
- Handles 5 types: vertex (select), number (input[type=number]), select (input[type=select]), text (input[type=text]), boolean (input[type=checkbox]).
- Null/undefined/empty inputParameters → renders null.
- Reuses `input-field` CSS class and `<label className="block text-sm font-medium mb-1">` from AlgorithmPanel patterns.
- `npm run lint` = 0 warnings, `npm run build` = exit 0.
- Task 4 will wire this into AlgorithmPanel.jsx replacing the hardcoded per-slug parameter blocks.

## 2026-08-04 Task 4: AlgorithmPanel wired to CategoryParameterUI
- AlgorithmPanel.jsx now imports CategoryParameterUI; replaces 3 useState (sourceVertex/targetVertex/mColors) with single `paramValues` object.
- `handleRun` iterates `currentAlgo.inputParameters` and maps vertex→params.sourceVertex/targetVertex, number/boolean/text/select→params.parameters[name].
- CategoryParameterUI renders when currentAlgo exists; null/empty inputParameters → renders nothing.
- `paramValues` resets on algorithm slug change (onSelect clears it).
- Button disabled logic simplified: just `loading` (no per-slug vertex checks).
- Lint = 0 warnings, build = exit 0.
- runAlgorithm call signature unchanged: { graphId, sourceVertex?, targetVertex?, parameters? }.

## 2026-08-04 Task 2: inputParameters in /api/algorithms/available response
- Added `item.put("inputParameters", def.getInputParameters() != null ? def.getInputParameters() : List.of())` to contributed algorithm loop in AlgorithmController.getAvailableAlgorithms().
- Builtin pass-through works unchanged: registry map already contains `inputParameters` key (task 1), just flows through List.copyOf().
- Null inputParameters on contributed algo → empty List.of(), not null (QA requirement).
- needsSourceVertex/needsTargetVertex inference logic untouched.
- inputParameters in response are InputParameter objects (not Maps); Jackson serializes via Lombok @Getter.
- AlgorithmControllerTest.java: 3 new tests added (contributed with params, contributed with null→empty, builtin passthrough). 4/4 pass.
- Full suite: 87/87 green (was 84, +3 new).

## 2026-08-04 Task 1: inputParameters in BuiltinAlgorithmRegistry
- Added overloaded entry() with List<InputParameter> inputParameters param; old 7-arg delegates with List.of().
- Per-category mapping: SHORTEST_PATH=[source,target], TRAVERSAL=[source], CENTRALITY=[dampingFactor,maxIterations], GRAPH_COLORING=[m], MST/CLIQUE/COMMUNITY_DETECTION=[].
- All 11 entries now carry inputParameters key (List<InputParameter>, never null).
- BuiltinAlgorithmRegistryTest.java created: 13 tests, all pass.
- init() is package-private @PostConstruct; test in same package calls it directly.
- Compile + single-test-class pass confirmed. No other files modified.

## 2026-08-04 Task 4 Fix: Three bugs in AlgorithmPanel handleRun
- **ISSUE 1 (CRITICAL):** Vertex param names in registry are "source"/"target" (not "sourceVertex"/"targetVertex"). Fixed handleRun to accept both: `p.name === 'source' || p.name === 'sourceVertex'`.
- **ISSUE 2:** Boolean params were added even when false. Fixed: only `if (val === true)` adds to params.parameters.
- **ISSUE 3:** pagerank defaults no longer sent after Task 4. Fixed: `onSelect` now seeds paramValues from each inputParameter's `defaultValue` (pagerank→{dampingFactor:"0.85", maxIterations:"100"}, graph-coloring→{m:"0"}).
- bfs now correctly sends sourceVertex (old code only sent it for dijkstra etc — was a latent bug).
- Lint = 0, build = exit 0. No commit per instructions.
