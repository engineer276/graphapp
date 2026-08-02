# Plan: Fix 3 Bugs — Algorithm URL Mismatch, Rejected Data Cleanup, Edge Weight Rendering

## Context

Three bugs in GraphGen Studio discovered through grilling session:
1. **403 Forbidden** on algorithm execution — frontend calls wrong URL
2. **Rejected data stuck** — admin needs to clear REJECTED algorithms to retest
3. **Missing edge weights** — some edges lose weight labels when switching layout

All root causes confirmed via code exploration and live curl testing.

---

- [x] **Bug 1**: Fix algorithm API URLs in `api.js`

## Bug 1: Frontend Algorithm API URLs Missing `/user/` Prefix

### Root Cause
`AlgorithmController.java` has `@RequestMapping("/api/user/algorithms")` but `frontend/src/services/api.js` calls `/algorithms/...` (missing `/user/`).

### Evidence
- Live test: `POST /api/user/algorithms/shortest-path/dijkstra` → **200 OK**
- Live test: `POST /api/algorithms/shortest-path/dijkstra` → **403 Forbidden**

### Fix

**File: `frontend/src/services/api.js`**

Change all `algorithmAPI` endpoints from `/algorithms/...` to `/user/algorithms/...`:

| Old URL | New URL |
|---------|---------|
| `/algorithms/shortest-path/dijkstra` | `/user/algorithms/shortest-path/dijkstra` |
| `/algorithms/shortest-path/bellman-ford` | `/user/algorithms/shortest-path/bellman-ford` |
| `/algorithms/shortest-path/astar` | `/user/algorithms/shortest-path/astar` |
| `/algorithms/shortest-path/compare` | `/user/algorithms/shortest-path/compare` |
| `/algorithms/mst/kruskal` | `/user/algorithms/mst/kruskal` |
| `/algorithms/mst/prim` | `/user/algorithms/mst/prim` |
| `/algorithms/mst/compare` | `/user/algorithms/mst/compare` |
| `/algorithms/clique/max` | `/user/algorithms/clique/max` |
| `/algorithms/clique/all-maximal` | `/user/algorithms/clique/all-maximal` |
| `/algorithms/pagerank` | `/user/algorithms/pagerank` |
| `/algorithms/pagerank/top` | `/user/algorithms/pagerank/top` |
| `/algorithms/graph-coloring` | `/user/algorithms/graph-coloring` |
| `/algorithms/louvain-community` | `/user/algorithms/louvain-community` |

Also check `algorithmRegistryAPI`:
| Old URL | New URL |
|---------|---------|
| `/algorithms/compatibility/${graphId}` | `/user/algorithms/compatibility/${graphId}` |

### Verification
- Run `npm run lint` in `frontend/` — expect 0 errors
- Manual test: login → generate graph → run Dijkstra → expect 200 OK (not 403)

---

- [x] **Bug 2**: Clear REJECTED algorithm data from DB

## Bug 2: Clear Rejected Algorithm Data

### Root Cause
REJECTED algorithms accumulate in `algorithm_definitions` table. No cleanup mechanism exists.

### Fix

**Option A (Quick — SQL only):**
```sql
DELETE FROM algorithm_definitions WHERE status = 'REJECTED';
```

**Option B (Proper — add to DataCleaner or new endpoint):**
Not needed per user request — just SQL cleanup for now.

### Verification
- Run the DELETE query
- Check admin approval page — REJECTED tab should be empty
- Re-submit a test algorithm → should appear in PENDING_REVIEW

---

- [x] **Bug 3**: Fix edgeKey for directed edges in GraphCanvas.jsx

## Bug 3: Edge Weight Labels Missing in Cytoscape

### Root Cause
`frontend/src/components/GraphCanvas.jsx` line 20:
```javascript
const edgeKey = (a, b) => [String(a), String(b)].sort().join('--');
```

This sorts source/target alphabetically. For **directed graphs**, edge A→B and edge B→A get the **same ID** (`A--B`). Cytoscape requires unique IDs — duplicate IDs cause only one edge to render.

### Evidence
- GRID layout (undirected): works fine (no duplicate edges by design)
- DAGRE layout (directed): some edges disappear because `edgeKey` collides

### Fix

**File: `frontend/src/components/GraphCanvas.jsx`**

1. Pass graph type to element builder (line 96-110):

```javascript
const elements = useMemo(() => {
  if (!graph) return [];
  const isDirected = graph.type === 'DIRECTED';
  const vertexIndexMap = new Map();
  const nodes = graph.vertices.map((v, i) => {
    const id = String(v.label ?? v.id);
    vertexIndexMap.set(id, i);
    return { data: { id, label: id, index: i } };
  });
  const edges = graph.edges.map(e => {
    const s = String(e.source ?? e.from);
    const t = String(e.target ?? e.to);
    // For directed graphs, preserve direction in ID
    const id = isDirected
      ? `${s}-->${t}`
      : [s, t].sort().join('--');
    return {
      data: {
        id,
        source: s,
        target: t,
        weight: e.weight ?? 1,
        sourceIndex: vertexIndexMap.get(s),
        targetIndex: vertexIndexMap.get(t),
      }
    };
  });
  return [...nodes, ...edges];
}, [graph]);
```

2. Update `edgeKey` usage in highlight/overlay code (lines 167-169, 237-240, etc.):

```javascript
const edgeKey = (a, b, directed) => directed
  ? `${String(a)}-->${String(b)}`
  : [String(a), String(b)].sort().join('--');
```

And pass `graph?.type === 'DIRECTED'` wherever `edgeKey` is called.

### Verification
- Generate a DIRECTED graph with grid/dagre layout
- All edges should show weight labels
- Tooltip on edge should show correct weight
- Algorithm highlights (Dijkstra path, MST edges) should still work

---

## Execution Order

1. **Bug 1** (api.js URL fix) — standalone, no dependencies
2. **Bug 2** (SQL cleanup) — standalone, no dependencies  
3. **Bug 3** (edgeKey fix) — standalone, no dependencies

All 3 are independent and can be done in any order or in parallel.

---

## Files Changed

| File | Bug | Change |
|------|-----|--------|
| `frontend/src/services/api.js` | #1 | Add `/user/` prefix to all algorithmAPI URLs |
| `frontend/src/components/GraphCanvas.jsx` | #3 | Fix edgeKey to preserve direction for directed graphs |
| MySQL DB | #2 | DELETE FROM algorithm_definitions WHERE status = 'REJECTED' |

---

## CLAUDE.md Compliance

- **Simplicity First**: Minimal changes — only URL prefix fix and edgeKey logic
- **Surgical Changes**: Touch only api.js and GraphCanvas.jsx, nothing else
- **Goal-Driven Execution**: Each fix has clear verification steps
- **Think Before Coding**: Root causes confirmed by live testing, not assumptions
