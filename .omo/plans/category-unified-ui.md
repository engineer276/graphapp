# category-unified-ui - Work Plan

## TL;DR (For humans)

**What you'll get:** The "Run Algorithm" panel renders category-specific input forms (vertex selectors for shortest path, number inputs for coloring, etc.) that both builtin and contributed algorithms share automatically.

**Why this approach:** The backend already has `InputParameter` wired through entity → DTO. The gap was only: (1) builtins didn't declare their parameters, (2) the API didn't return them, (3) the frontend ignored them. Surgical fix on all three layers.

**What it will NOT do:** Will not change the InputParameter model, AlgorithmDefinition entity, or DB schema. Will not add custom React component types. Will not refactor AlgorithmCategorySection.

**Effort:** Short
**Risk:** Low - additive changes only, existing fields preserved
**Decisions to sanity-check:** Category→parameter mapping (e.g. TRAVERSAL gets source only, not source+target)

Your next move: approve, or ask questions. Full execution detail follows below.

---

> TL;DR (machine): Short effort, low risk — wire existing InputParameter through API + new CategoryParameterUI component

## Scope
### Must have
- BuiltinAlgorithmRegistry includes inputParameters per category
- /api/algorithms/available returns inputParameters for all algorithms
- New CategoryParameterUI component renders inputs from inputParameters array
- AlgorithmPanel uses CategoryParameterUI instead of hardcoded blocks
- handleRun builds params dynamically from paramValues

### Must NOT have (guardrails, anti-slop, scope boundaries)
- No changes to InputParameter model, AlgorithmDefinition, DTOs, or submit request
- No DB migrations
- No new npm dependencies
- No custom React component type in inputParameters
- No changes to AlgorithmCategorySection.jsx
- No changes to contributed algorithm submission flow

## Verification strategy
> Zero human intervention - all verification is agent-executed.
- Test decision: tests-after + framework: JUnit (backend), npm run lint + npm run build (frontend)
- Evidence: .omo/evidence/ulw/category-unified-ui/a1/ (wave 1), .omo/evidence/ulw/category-unified-ui/a2/ (wave 2)

## Execution strategy
### Parallel execution waves
> Target 5-8 todos per wave. Fewer than 3 (except the final) means you under-split.
- Wave 1: Backend tasks (1, 2) — sequential (2 depends on 1)
- Wave 2: Frontend tasks (3, 4) — 3 first, then 4 depends on 3

### Dependency matrix
| Todo | Depends on | Blocks | Can parallelize with |
| --- | --- | --- | --- |
| 1 | none | 2 | — |
| 2 | 1 | 3, 4 | — |
| 3 | none | 4 | 1, 2 |
| 4 | 3 | F1-F4 | — |

## Todos
> Implementation + Test = ONE todo. Never separate.
<!-- APPEND TASK BATCHES BELOW THIS LINE WITH edit/apply_patch - never rewrite the headers above. -->

### Wave 1: Backend — wire inputParameters through API

- [x] 1. Add inputParameters to BuiltinAlgorithmRegistry entries
  What to do / Must NOT do: In `BuiltinAlgorithmRegistry.java`, add `inputParameters` (List<InputParameter>) to each builtin entry via the `entry()` helper. Auto-generate per category: SHORTEST_PATH → [{name:"source",type:"vertex",label:"Source Vertex"},{name:"target",type:"vertex",label:"Target Vertex"}]; TRAVERSAL → [{name:"source",type:"vertex",label:"Source Vertex"}]; GRAPH_COLORING → [{name:"m",type:"number",label:"Number of Colors (m)",defaultValue:"0"}]; CENTRALITY (pagerank) → [{name:"dampingFactor",type:"number",label:"Damping Factor",defaultValue:"0.85"},{name:"maxIterations",type:"number",label:"Max Iterations",defaultValue:"100"}]; MINIMUM_SPANNING_TREE, CLIQUE, COMMUNITY_DETECTION → [] (no inputs). Must NOT change the existing entry() signature — add a new overload or extend inline. Must NOT modify any other file.
  Parallelization: Wave 1 | Blocked by: none | Blocks: 2
  References: src/main/java/com/graphapp/service/BuiltinAlgorithmRegistry.java:26-64, src/main/java/com/graphapp/model/InputParameter.java:16-24
  Acceptance criteria (agent-executable): `mvn test -Dtest=BuiltinAlgorithmRegistryTest` passes (create if needed); each builtin entry's inputParameters list matches the category mapping above
  QA scenarios: happy — inspect builtins list via test, verify SHORTEST_PATH entry has 2 vertex params; failure — verify MST/CLIQUE entries have empty list. Evidence .omo/evidence/ulw/category-unified-ui/a1/task-1-category-unified-ui.txt
  Commit: Y | feat(algorithm): add inputParameters to builtin algorithm registry

- [x] 2. Include inputParameters in /api/algorithms/available response
  What to do / Must NOT do: In `AlgorithmController.getAvailableAlgorithms()` (line 207), add `item.put("inputParameters", ...)` for both builtin entries (from the registry map) and contributed entries (from `def.getInputParameters()`). For builtins, the inputParameters is already in the map from task 1. For contributed, pass through directly. Must NOT change the inference logic for needsSourceVertex/needsTargetVertex (keep for backward compat). Must NOT change the method signature or return type.
  Parallelization: Wave 1 | Blocked by: 1 | Blocks: 3, 4
  References: src/main/java/com/graphapp/controller/AlgorithmController.java:207-259, src/main/java/com/graphapp/service/BuiltinAlgorithmRegistry.java:51-63
  Acceptance criteria (agent-executable): `mvn test -Dtest=AlgorithmControllerTest` passes; curl http://localhost:8080/api/algorithms/available | jq '.[].inputParameters' returns non-null for all entries
  QA scenarios: happy — API response includes inputParameters array for dijkstra (2 vertex params) and graph-coloring (1 number param); failure — contributed algorithm with null inputParameters returns empty array not null. Evidence .omo/evidence/ulw/category-unified-ui/a1/task-2-category-unified-ui.txt
  Commit: Y | feat(api): include inputParameters in available algorithms response

### Wave 2: Frontend — dynamic parameter UI

- [x] 3. Create CategoryParameterUI component
  What to do / Must NOT do: Create `frontend/src/components/RunAlgorithmPanel/CategoryParameterUI.jsx`. Props: `{ inputParameters, vertices, values, onChange }`. Renders each param by type: vertex → <select> with vertex options; number → <input type="number"> with min/placeholder from defaultValue; select → <select> with options; text → <input type="text">; boolean → <input type="checkbox">. Use existing `input-field` CSS class. Must NOT create new CSS classes. Must NOT add new npm dependencies. Must NOT modify any existing file.
  Parallelization: Wave 2 | Blocked by: none | Blocks: 4
  References: frontend/src/components/AlgorithmPanel.jsx:150-198 (current hardcoded blocks to replace), frontend/src/components/ui/Input.jsx (existing input component pattern)
  Acceptance criteria (agent-executed): Component renders without errors; `npm run lint` passes with 0 warnings; `npm run build` exits 0
  QA scenarios: happy — render with sample inputParameters [{name:"source",type:"vertex"},{name:"target",type:"vertex"}] + vertices array, verify 2 selects appear; failure — render with empty inputParameters, verify nothing renders. Evidence .omo/evidence/ulw/category-unified-ui/a2/task-3-category-unified-ui.txt
  Commit: Y | feat(ui): add CategoryParameterUI component for dynamic algorithm inputs

- [x] 4. Replace hardcoded blocks in AlgorithmPanel with CategoryParameterUI
  What to do / Must NOT do: In `AlgorithmPanel.jsx`: (a) Import CategoryParameterUI. (b) Add state object `paramValues` to replace individual sourceVertex/targetVertex/mColors states. (c) Replace the three hardcoded blocks (lines 150-198: source selector, target selector, m-colors input) with `<CategoryParameterUI inputParameters={currentAlgo?.inputParameters || []} vertices={vertices} values={paramValues} onChange={setParamValues} />`. (d) Update `handleRun` to build params from `paramValues` dynamically: for each inputParameter, if type is 'vertex' and value exists, add to params as sourceVertex/targetVertex (map name→key); if type is 'number' and value exists, add to params.parameters; if type is 'boolean' and value is true, add to params.parameters. (e) Remove unused state variables (sourceVertex, targetVertex, mColors) and the hardcoded `currentAlgo.slug === 'pagerank'` / `currentAlgo.slug === 'graph-coloring'` blocks. Must NOT change AlgorithmCategorySection.jsx. Must NOT change the runAlgorithm call signature.
  Parallelization: Wave 2 | Blocked by: 3 | Blocks: F1-F4
  References: frontend/src/components/AlgorithmPanel.jsx:33-211, frontend/src/components/RunAlgorithmPanel/CategoryParameterUI.jsx (from task 3)
  Acceptance criteria (agent-executed): `npm run lint` passes with 0 warnings; `npm run build` exits 0; selecting dijkstra shows source+target vertex selects; selecting pagerank shows damping factor + max iterations inputs; selecting kruskal shows no extra inputs (just run button)
  QA scenarios: happy — select dijkstra → 2 vertex selects appear; select pagerank → 2 number inputs appear; select kruskal → no extra inputs; select contributed algo in SHORTEST_PATH → 2 vertex selects appear; failure — select algo with null inputParameters → no crash, just run button. Evidence .omo/evidence/ulw/category-unified-ui/a2/task-4-category-unified-ui.txt
  Commit: Y | feat(ui): replace hardcoded algorithm inputs with dynamic CategoryParameterUI

## Final verification wave
> Runs in parallel after ALL todos. ALL must APPROVE. Surface results and wait for the user's explicit okay before declaring complete.
- [x] F1. Plan compliance audit
- [x] F2. Code quality review
- [x] F3. Real manual QA
- [x] F4. Scope fidelity

## Commit strategy

## Success criteria
