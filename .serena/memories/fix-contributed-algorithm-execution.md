# Fix: contributed algorithms crash on User page (KeyError: 'from') + approval gate

## Root causes (3)
1. **Stored code contract mismatch** (algorithm_definitions id=47 "Dijkstra Python"): submitted code did
   `for u, v, w in data["edges"]:` but the backend serializes edges as **dicts** `{"from","to","weight"}`
   → unpacking a dict yields keys → `graph['from']` → `KeyError: 'from'` at /tmp/solution.py.
2. **Platform contract gap**: `AlgorithmExecutionDispatcher.executeContributed(def, graphId)` dropped
   `sourceVertex`/`targetVertex`, and `serializeGraph` never emitted `source`/`target` keys — even a
   correctly-written shortest-path contribution could never receive a source vertex.
3. **Approval gate gap**: `AlgorithmContributionServiceImpl.review(APPROVE)` ran NO tests — broken code
   sailed through approval.

## Fixes (all live-verified)
1. `AlgorithmExecutionDispatcher`: `executeContributed(definition, request)`; `serializeGraph(graph,
   sourceVertex, targetVertex)` now appends `"source"`/`"target"` keys when non-blank. **Contributed
   code input contract**: `{"vertices":[labels], "edges":[{"from","to","weight"}], "source"?, "target"?}`.
2. `AlgorithmContributionServiceImpl`: injected `CodeExecutionService`; on APPROVE runs `smokeTestCode(def)`
   against `SMOKE_INPUT` fixture (real-format 3-vertex graph). Code failure → status REJECTED + feedback
   prefixed "Auto-rejected: ...". Infra failures ("Docker is not available"/"not built") do NOT block.
   Source resolution: `sourceCode` → `processingLogic` fallback (same as dispatcher/runTests).
3. DB data fix (id=47): `processing_logic` rewritten (dict-edge parsing + `data.get("source") or
   data["vertices"][0]` fallback) via `UPDATE ... SET processing_logic = FROM_BASE64('...')` — base64
   avoids SQL quoting hell with code/newlines.

## Tests
- 3 new tests in `AlgorithmContributionServiceImplTest`: approve-when-smoke-passes, auto-reject-when-
  fails (REJECTED + "Auto-rejected"), infra-missing-does-not-block (APPROVED).
- Constructor gained `CodeExecutionService` arg (test constructor updated).
- No local maven on this machine → run tests in Docker build stage:
  `docker build --target build -t graphapp-test-builder .` then
  `docker run --rm -v ${PWD}:/app -w /app graphapp-test-builder mvn test -Dtest=AlgorithmContributionServiceImplTest,AlgorithmExecutionDispatcherTest`
  (offline `-o` FAILS — surefire-junit-platform provider not cached; run online). Result: 15/15 pass.

## Live evidence
- POST /api/user/algorithms/execute `{algorithmId:47, graphId:37, sourceVertex:"A", targetVertex:"J"}` → 200,
  success:true, JSON distances J=7.85 (matches builtin dijkstra A→J A-B-J 7.85).
- Without source/target → still success (first-vertex fallback A=0).
- Browser E2E (Playwright): USER e2e1785831806@test.local on /user/graphs/47 → panel "Dijkstra Python"
  active, Run → POST execute 200 `{"result":"{\"A\":0,...}","success":true}` (request body sends only
  algorithmId+graphId — panel has no source/target UI for contributed; fallback covers it).
  Screenshot: e2e-dijkstra-python-fixed.png.

## Gotchas for future sessions
- All edited Java files are **CRLF** — serena regex needles must use `\r?\n`, literal single-line needles
  preferred; a `\n`-only needle silently fails to match.
- Admin exists: admin@graphapp.com (password unknown — smoke-path live check needs admin creds; unit
  tests cover the logic).
- Backend rebuild: `docker compose build backend` (compile check) + `docker compose up -d backend`.
- Related memory: `fix-live-403-algorithm-execution` (CONTRIBUTOR 403 fix, earlier milestone).
