# Plan: Add CP (Constraint Programming) Support

> **Goal:** Enable contributors to submit CP algorithms, generate constraint graphs, and let users run CP algorithms — using the existing contributed algorithm infrastructure.
> **Scope:** Backend (3 modified + 1 new), Frontend (3 modified), Templates (2 new). No new dependencies.

## TL;DR (For humans)

The project already has a contributed algorithm system (submit → approve → sandbox execute). CP support is just adding a new category (`CONSTRAINT_PROGRAMMING`), a constraint graph generator, and frontend wiring. No new execution engine needed — CP solving runs in the user's sandbox code.

## Context

- `AlgorithmExecutionDispatcher.execute()` routes to `executeBuiltin()` or `executeContributed()` based on `AlgorithmSource`
- `executeContributed()` serializes graph as JSON → runs user's Python/Java/C++ in Docker sandbox → parses stdout JSON
- `BuiltinAlgorithmRegistry` defines categories with standard input parameters
- `AlgorithmLibrary.jsx` currently has hardcoded algorithm list (needs to fetch from API)
- `GraphGenerator` creates random graphs but has no constraint-aware generation

## Todos

### Phase 1: Backend — Add CONSTRAINT_PROGRAMMING Category

- [ ] 1. `src/main/java/com/graphapp/service/BuiltinAlgorithmRegistry.java`: Add `CONSTRAINT_PROGRAMMING` category to `categoryParams` map with input parameters: `variableCount` (number, default 10), `constraintTypes` (string, default "all-diff,less-than,greater-than"). Add entry for a placeholder CP builtin slug `"cp-solver"` with name `"CP Solver"`, category `"CONSTRAINT_PROGRAMMING"`, complexity `"O(d^n) (worst case)"`, needsSource=false, needsTarget=false. → verify: `getBuiltins()` returns CP entry, `getCategoryInputParameters("CONSTRAINT_PROGRAMMING")` returns 2 params

- [ ] 2. `src/main/java/com/graphapp/service/execution/AlgorithmExecutionDispatcher.java`: In `executeBuiltin()` switch, add case `"cp-solver"` that calls a new `CPSolverService.solve()` method (created in step 3). → verify: switch compiles, no duplicate case labels

- [ ] 3. `src/main/java/com/graphapp/service/algorithm/CPSolverService.java` (NEW FILE): Create service with method `solve(Long graphId, Map<String, Object> params)` that returns `AlgorithmResult`. Implementation: load graph, extract vertices as variables, extract edges as constraints, run a simple backtracking CSP solver (all-diff constraint on vertex labels, edge weight constraints). Return assignment mapping + steps. → verify: service compiles, `@Service` annotation present, injected into `AlgorithmExecutionDispatcher`

### Phase 2: Backend — Constraint Graph Generation

- [ ] 4. `src/main/java/com/graphapp/util/GraphGenerator.java`: Add method `generateConstraintGraph(int variableCount, List<String> constraintTypes)` that creates a graph where vertices represent CSP variables and edges represent constraints. Each vertex gets `constraintData` JSON with `domain: [1..N]`. Each edge gets `constraintData` with `type: "all-diff|less-than|greater-than"`. Return as `Graph` entity (saved to DB). → verify: generated graph has `variableCount` vertices, edges connect variables with constraint metadata

- [ ] 5. `src/main/java/com/graphapp/service/GraphService.java`: Add method `generateConstraintGraph(GraphGenerationRequest request)` that calls `graphGenerator.generateConstraintGraph()` and saves to DB. Wire to existing `generateGraph()` flow by checking if request has `constraintProgramming: true` flag. → verify: calling endpoint creates graph with constraint metadata on vertices/edges

- [ ] 6. `src/main/java/com/graphapp/dto/GraphGenerationRequest.java`: Add optional field `private Boolean constraintProgramming;` (default false). Add optional field `private List<String> constraintTypes;`. → verify: DTO serializes/deserializes correctly

### Phase 3: Frontend — Wire AlgorithmLibrary to API

- [ ] 7. `frontend/src/pages/AlgorithmLibrary.jsx`: Replace hardcoded `ALGORITHMS` array with API fetch from `/user/algorithms/available`. Add `CONSTRAINT_PROGRAMMING` to the `FILTERS` array. Update `AlgorithmCard` to use API response fields (`slug`, `name`, `category`, `source`, `timeComplexity`). → verify: page loads algorithms from API, CP category filter works

- [ ] 8. `frontend/src/pages/GraphGenerator.jsx` (or equivalent graph creation page): Add "Constraint Graph" toggle/option when generating graphs. When enabled, show constraint type multi-select (all-diff, less-than, greater-than) and variable count input. Pass `constraintProgramming: true` + `constraintTypes` to API. → verify: generating with CP option creates graph with constraint metadata

### Phase 4: Frontend — CP Visualization Hints

- [ ] 9. `frontend/src/components/GraphCanvas.jsx`: In node tooltip, check for `constraintData.domain` and display domain range. In edge tooltip, check for `constraintData.type` and display constraint type. Use distinct node color for CP graphs (e.g., `#A78BFA` purple). → verify: hovering CP graph nodes shows domain, edges shows constraint type

### Phase 5: CP Algorithm Templates

- [ ] 10. `frontend/src/data/templates/python/cp_solver.py` (NEW FILE): Create Python template for a basic CSP solver that reads graph JSON from stdin, extracts variables (vertices) and constraints (edges), runs backtracking with all-diff + binary constraints, outputs assignment JSON with steps. → verify: script runs standalone with sample input

- [ ] 11. `frontend/src/data/templates/python/graph_coloring_cp.py` (NEW FILE): Create Python template that models graph coloring as a CSP (variables = vertices, domain = colors, constraints = adjacent vertices must differ). Uses backtracking. → verify: script runs on sample graph

### Phase 6: Tests

- [ ] 12. `src/test/java/com/graphapp/service/algorithm/CPSolverServiceTest.java` (NEW FILE): Unit test for `CPSolverService.solve()` — test with small graph (3 vertices, 2 edges), verify assignment is valid (no constraint violations). → verify: test passes

- [ ] 13. `src/test/java/com/graphapp/service/BuiltinAlgorithmRegistryTest.java`: Add test that `getCategoryInputParameters("CONSTRAINT_PROGRAMMING")` returns 2 parameters. → verify: test passes

## Final verification wave

- [ ] F1. `mvn test` from project root → verify: all tests pass including new CP tests
- [ ] F2. `npm run build` from `frontend/` → verify: build succeeds
- [ ] F3. Manual: Start app → Generate constraint graph → Verify vertices have domain data, edges have constraint type
- [ ] F4. Manual: Contributor submits CP algorithm (Python) → Admin approves → User runs on constraint graph → Verify execution succeeds
- [ ] F5. Manual: AlgorithmLibrary page shows CP category filter → Clicking it shows CP algorithms → verify: no hardcoded data

## Dependencies

- Steps 1-3 (backend category + service) must complete before step 7 (frontend wiring)
- Steps 4-6 (constraint graph generation) must complete before step 8 (frontend generator)
- Steps 10-11 (templates) are independent, can run in parallel with anything
- Steps 12-13 (tests) should run after steps 1-3

## Must NOT Have

- No new Maven dependencies (Choco, etc.) — CP solving runs in sandbox
- No changes to existing algorithm execution flow (only add new case)
- No changes to existing entity schemas (use JSON columns for constraint metadata)
- No new database tables
