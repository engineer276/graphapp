# fix-live-403 — algorithm execution & category normalization (Aug 2026)

## Fixes verified live
- `SecurityConfig`: `/api/user/algorithms/**` → `hasAnyRole("USER","CONTRIBUTOR")` (was execute-only rule + `/api/user/**` USER-only, blocking CONTRIBUTOR on `/available` and legacy builtin endpoints).
- `AlgorithmExecutionDispatcher.executeContributed`: sourceCode null/blank → fallback `getProcessingLogic()`; both null → clean failure result (no NPE).
- `BuiltinAlgorithmRegistry` + `AlgorithmContributionServiceImpl`: category values normalized to enum-style (`SHORTEST_PATH`, `MINIMUM_SPANNING_TREE`, `TRAVERSAL`, `CENTRALITY`, `CLIQUE`, `GRAPH_COLORING`, `COMMUNITY_DETECTION`).
- Frontend: `AlgorithmPanel.jsx` added `MINIMUM_SPANNING_TREE` icon/label + `category || 'OTHER'`; `graphStore.runAlgorithm(algorithm, params)` now dispatches by `algorithm.slug`, default case → `algorithmAPI.execute({algorithmId, graphId, sourceVertex, targetVertex, parameters})`; `api.js` added `execute`; `AlgorithmEditor.jsx` reverse-maps category for edit form.

## Known architecture facts (easy to get wrong)
- `/available` returns BUILTIN rows with **null id** — frontend dispatches builtins by `slug` to legacy endpoints (`/user/algorithms/shortest-path/dijkstra`, `/mst/kruskal`, `/traversal/bfs`...); only CONTRIBUTED rows carry an `id` for `/user/algorithms/execute`.
- Contributed `source_code` is **never persisted**: `AlgorithmSubmitRequest` has no sourceCode field; `toEntity()`/`update()` hardcode `sourceCode(null)`. Code only exists transiently in `runTests`. If persistence of contributed code is ever needed, add the field to the DTO + service.
- Docker stack: backend spawns sandboxes via mounted `/var/run/docker.sock`; sandbox images built with `docker compose --profile sandbox build`.
- Frontend is nginx-served static build in Docker (no volume mount) — frontend code changes require `docker compose build frontend && up -d`.

## Probing on Windows PowerShell 5.1
- `curl.exe -d` with inline JSON mangles quotes → backend logs `HttpMessageNotReadableException`. Use body files (`Set-Content -Encoding ASCII`) + `--data-binary "@file"`.
- Token round-trip through files adds trailing newline → auth failures. Keep tokens in PS memory.
- Live stack: backend :8080, frontend :3000, mysql `graph-mysql` (graphuser/graphpass, db graph_db).
- Probe user: `probe1785831749@test.local` / `Probe123!` (CONTRIBUTOR). E2E user: `e2e1785831806@test.local` / `E2ePass123!` (USER, owns graph 47).
