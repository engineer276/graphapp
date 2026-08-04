
## [2026-08-04 09:25] Task: backend-id-and-mapping
- (A) Added item.put("id", def.getId()) after slug put in getAvailableAlgorithms() — frontend can now call /execute with the DB PK.
- (B) Restored @GetMapping("/available") + @Operation + section comment (deleted by previous work → endpoint 404'd). Before: only bare method sig at line 205; after: comment@205, annotation@207, @Operation@208, method@209.
- Test-first: extended brokenContributedAlgorithmDoesNotHideHealthyOnes with assertNotNull(item) + assertEquals(1L, item.get("id")). RED: expected <1> but was <null> (line 70). GREEN after fix.
- Results: AlgorithmControllerTest 1/1 green; full suite 65 tests, 0 failures, BUILD SUCCESS.

## [2026-08-04 09:55:57] Task: frontend-execute-wiring
- Step 2+3+4: api.js execute / graphStore.js runAlgorithm(algorithm,params)+switch(algorithm.slug)+new default / AlgorithmPanel.jsx runAlgorithm(currentAlgo,params)
- FINDING (stale-state): all 3 changes were ALREADY present in working tree on arrival (prior session applied them). Verified byte-for-byte vs plan spec via git diff — only difference: unrelated pre-existing lgo.category || 'OTHER' in AlgorithmPanel (from fix-approved-algorithm-not-appearing plan, left untouched).
- Verified: 13 builtin case labels intact (unique grep), algorithmAPI imported in graphStore.js, only runAlgorithm caller is AlgorithmPanel.jsx:72.
- RED sim (old dispatch keyed on algorithmType, object arg) -> 'Unknown algorithm type' thrown. GREEN sim (new dispatch) -> execute called with {algorithmId:42, graphId:1, sourceVertex:2, targetVertex:5, parameters passthrough} PASS. Adversarial (a): undefined algorithm.id -> algorithmId:undefined (backend error acceptable).
- lint: exit 0, zero warnings. build: exit 0 (~5s, pre-existing chunk-size warning only).
## [2026-08-04 15:10] Task: contributed-execution-fix (KeyError: 'from' + approval gate)
- Root cause 1 (data): id=47 "Dijkstra Python" did `for u, v, w in data["edges"]` but serializeGraph emits edges as dicts {from,to,weight} -> unpack yields keys -> `graph['from']` KeyError at /tmp/solution.py.
- Root cause 2 (contract): executeContributed dropped sourceVertex/targetVertex and serializeGraph never emitted source/target keys - even a correct shortest-path contribution could never receive a source.
- Root cause 3 (gate): review(APPROVE) ran NO tests - broken code sailed through approval.
- Fix dispatcher: executeContributed(definition, request); serializeGraph(graph, sourceVertex, targetVertex) appends "source"/"target" when non-blank. Contributed-code input contract now: {vertices:[labels], edges:[{from,to,weight}], source?, target?}.
- Fix gate: AlgorithmContributionServiceImpl injects CodeExecutionService; APPROVE runs smokeTestCode(def) vs SMOKE_INPUT fixture (3-vertex real-format graph). Code failure -> REJECTED + feedback prefixed "Auto-rejected: ...". Infra failures (Docker unavailable / image not built) do NOT block.
- Fix data: id=47 processing_logic rewritten (dict-edge parse + data.get("source") or vertices[0] fallback) via UPDATE ... SET processing_logic = FROM_BASE64('...') - base64 avoids SQL quoting hell with code/newlines.
- Tests: 3 new in AlgorithmContributionServiceImplTest (approve-on-pass, auto-reject-on-fail REJECTED+"Auto-rejected", infra-missing-still-APPROVED). Constructor gained CodeExecutionService arg. Ran in Docker build stage: docker build --target build -t graphapp-test-builder . && docker run --rm -v ${PWD}:/app -w /app graphapp-test-builder mvn test -Dtest=AlgorithmContributionServiceImplTest,AlgorithmExecutionDispatcherTest (offline -o FAILS - surefire-junit-platform provider not cached; run online). 15/15 pass, BUILD SUCCESS.
- Live: POST /api/user/algorithms/execute {algorithmId:47, graphId:37, sourceVertex:A, targetVertex:J} -> 200 success, J=7.85 matches builtin dijkstra A->J. Without source/target -> still success (first-vertex fallback). Browser E2E (Playwright, USER e2e1785831806@test.local on /user/graphs/47): Run -> POST execute 200 {"result":"{\"A\":0,...}","success":true}; panel sends only algorithmId+graphId (no source/target UI for contributed - fallback covers). Screenshot e2e-dijkstra-python-fixed.png.
- Gotcha: all edited Java files are CRLF - serena regex needles need \r?\n (a \n-only needle silently fails to match). Admin exists admin@graphapp.com, password unknown -> gate verified via unit tests, not live admin click.
- Related: mem:fix-live-403-algorithm-execution (earlier CONTRIBUTOR 403 fix).
