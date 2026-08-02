# Anchored Summary

## What was tested — Account `msttest@test.com`

| Action | Result |
|--------|--------|
| Login (msttest@test.com / test123) | ✅ Redirected to /user/graphs |
| Graph list page (2 graphs) | ✅ Shows MST Test + Directed Test |
| Graph 38 (MST Test, undirected) | ✅ Canvas renders, all controls work |
| **Kruskal on graph 38** | **✅ Works** — total weight 19.37 |
| **Prim on graph 38** | **✅ Works** — total weight 19.37 (correct) |
| Graph 39 (Directed Test) | ✅ Canvas renders |
| **Dijkstra on graph 39 (A→F)** | **✅ Works** — path found |

## Bugs Found & Fixed

### Bug 1: Blank page at `/user/graphs/37` — not a code bug
- Graph 37 is owned by a **different user**, not `msttest@test.com`
- `GraphService.assertOwner()` returns 400 → frontend shows blank
- **Fix**: Navigate to `/user/graphs/38` instead

### Bug 2: `ResultsViewer.jsx` crash on MST results ✅ FIXED
- **File**: `frontend/src/components/ResultsViewer.jsx` lines 110-112, 148-150
- **Symptom**: `TypeError: Cannot use 'in' operator to search for 'vertex' in F-B (2.91)` when running any MST algorithm
- **Root cause**: `isColoringResult()` and `isCommunityResult()` use `'vertex' in item` on **string values** (MST edge strings like `"F-B (2.91)"`). The `in` operator throws `TypeError` on primitives.
- **Fix**: Added `typeof item === 'object'` guard before using `in`:
  ```js
  data.every(item => item && typeof item === 'object' && 'vertex' in item && 'color' in item)
  ```

### Bug 3: DFS compilation error — `DepthFirstIterator.getParent()` doesn't exist ✅ FIXED
- **File**: `src/main/java/com/graphapp/service/algorithm/TraversalService.java`
- **Root cause**: `DepthFirstIterator` from JGraphT does not expose a `getParent()` method (unlike `BreadthFirstIterator`).
- **Fix**: Replaced call to `iterator.getParent()` with a manual `parentMap` that tracks parent relationships as the iterator visits vertices:
  ```java
  Map<String, String> parentMap = new HashMap<>();
  // For each vertex, iterate outgoing edges and record parents
  for (var edge : jgraph.outgoingEdgesOf(vertex)) {
      String target = jgraph.getEdgeTarget(edge);
      if (!parentMap.containsKey(target) && !target.equals(start)) {
          parentMap.put(target, vertex);
      }
  }
  ```

### Bug 4: TraversalService wildcard type mismatch — `Graph<String, ?>` vs `Graph<String, DefaultEdge>` ✅ FIXED
- **File**: `src/main/java/com/graphapp/service/algorithm/TraversalService.java`
- **Root cause**: `JGraphTConverter.toSimpleGraph()` returns `Graph<String, DefaultEdge>`, but the BFS/DFS methods declared the variable as `Graph<String, ?>`. Wildcard `?` prevents calling methods like `outgoingEdgesOf()`.
- **Fix**: Changed the variable type to `Graph<String, DefaultEdge>`.

### Bug 5: Frontend Docker healthcheck — BusyBox `wget` resolves `localhost` to IPv6 `::1` ❌ FIXED
- **File**: `docker-compose.yml`
- **Root cause**: BusyBox `wget` resolves `localhost` → `[::1]` (IPv6), but nginx listens on `0.0.0.0:80` (IPv4 only). Java backend listens on dual-stack `:::8080` so it was unaffected.
- **Fix**: Changed `http://localhost:80` → `http://127.0.0.1:80` in the frontend healthcheck.

## What's Been Built — BFS/DFS Traversal (Session)
- **Backend**: `TraversalService.java` with BFS (JGraphT `BreadthFirstIterator`) and DFS (JGraphT `DepthFirstIterator` + manual parent tracking)
- **Controller endpoints**: `POST /api/user/algorithms/traversal/bfs`, `POST /api/user/algorithms/traversal/dfs`
- **Dispatcher routing**: `AlgorithmExecutionDispatcher` routes `"bfs"/"dfs"` → `TraversalService`
- **Registry**: `BuiltinAlgorithmRegistry` registers both as category `TRAVERSAL`
- **Frontend API**: `api.js` has `algorithmAPI.bfs()` and `algorithmAPI.dfs()`
- **AlgorithmPanel**: TRAVERSAL category with Users icon — already wired in `AlgorithmPanel.jsx`
- **GraphViewer**: handles traversal results (steps, path, playback animation)
- **Test**: `AlgorithmExecutionDispatcherTest` updated with `TraversalService`
- **Docker**: All 3 containers healthy

## Remaining Observations
- Graph 39 ("Directed Test") has MST algorithms (Kruskal/Prim) available in the panel — MST algorithms on directed graphs may produce unexpected results
- Coloring/Community detection algorithms haven't been tested yet
- ResultsViewer unconditionally renders `MSTTree`/`MSTSteps` even for non-MST results (harmless — they return null when edges array is empty)
