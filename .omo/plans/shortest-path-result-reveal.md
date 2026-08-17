# Shortest Path — Result Display + Playback Reveal Step

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Show the shortest path result in ResultsViewer and add a dedicated "reveal" step at the end of playback that highlights the full path on the graph — with a **clear, easy-to-see, beautiful highlight** (user requirement).

**Architecture:** Three frontend-only changes:
1. Add `ShortestPathResult` component to `ResultsViewer.jsx` — displays path (A → C → G) with arrows and total weight
2. Add 1 to `totalSteps` in `GraphViewer.jsx` when `kind === 'path'` — creates a reveal step at the end of playback
3. **Polish the reveal-step highlight in `GraphCanvas.jsx`** — the final path reveal must be visually distinct: brighter/thicker edges, glowing path nodes, dimmed non-path elements (user requirement: "highlight rõ ràng dễ nhìn và đẹp")

**Tech Stack:** React 18, Zustand, Cytoscape.js (frontend only — no backend changes)

## Global Constraints

- Three files: `frontend/src/components/ResultsViewer.jsx` + `frontend/src/pages/User/GraphViewer.jsx` + `frontend/src/components/GraphCanvas.jsx`
- No backend changes (API already returns `path`, `totalWeight`, `visualizationType`)
- No new dependencies
- No changes to PlaybackControlPanel or other components
- Follow existing code patterns (lucide icons, Tailwind classes, existing `isShortestPathSteps` helper, existing Cytoscape style patterns in GraphCanvas)

---

## Spec

### Problem

Shortest path algorithms (Dijkstra, Bellman-Ford, A*) show exploration steps but no path result. The user sees "Duyệt A → C" but never sees "Đường đi: A → C → G = 6.73". The playback also lacks a dedicated final step that reveals the full shortest path on the graph.

### Solution

#### 1. ResultsViewer — Add `ShortestPathResult` component

**File:** `frontend/src/components/ResultsViewer.jsx`
**Location:** After `TraversalStepsViewer` (line ~914), before `PathResult`

Add a new component that displays:
- Header: "Đường đi ngắn nhất" with `Route` icon (cyan)
- Path: `A → C → G` with `ArrowRight` icons between nodes (same style as contributed `PathResult`)
- Total weight badge: `Tổng trọng số: 6.73` (cyan bg)

**Render condition:** `isShortestPathSteps(result) && result.path && result.path.length > 0`

**Existing code context:**
- `isShortestPathSteps` (line 224) already identifies Dijkstra/Bellman-Ford/A*
- `PathResult` (line 738) returns null for builtins via `isHandledBuiltin` check — no conflict
- The conditional block at line 918 (`isHandledBuiltin && !isTraversalResult && !isShortestPathSteps`) already excludes shortest path — no conflict

#### 2. GraphViewer — Add 1 to totalSteps for reveal step

**File:** `frontend/src/pages/User/GraphViewer.jsx`
**Location:** `useMemo` return (line ~128-129)

Change `totalSteps` calculation:
```javascript
// Before:
totalSteps: stepCount || (algorithmResult.path || []).length || 0,

// After:
const hasPath = algorithmResult.path && algorithmResult.path.length > 0;
totalSteps: (derivedKind === 'path' && stepCount > 0 && hasPath)
  ? stepCount + 1  // +1 for the path reveal step
  : stepCount || (algorithmResult.path || []).length || 0,
```

**Edge cases handled:**
1. **Empty path (disconnected graph):** `hasPath` is false → no +1 reveal step → no empty reveal step
2. **stepCount = 0 but path exists (source=target or adjacent):** `stepCount > 0` is false → falls back to `path.length` → no reveal step (correct: nothing to explore, path shown directly)
3. **Weight format:** Use `result.totalWeight.toFixed(2)` to match the stats row (line 910)

**Why this works:** The existing `case 'path'` logic (line 201-234) already handles the extra step:
- Steps 0..stepCount-1: `currentStep < totalSteps - 1` → accumulate visited nodes from steps
- Step stepCount (reveal): `currentStep === totalSteps - 1` → show full path A→C→G with edges

**Auto-pause:** The existing auto-advance effect (line 172-174) already stops at `totalSteps - 1`. No change needed.

#### 3. GraphCanvas — Beautiful reveal-step highlight (user requirement)

**File:** `frontend/src/components/GraphCanvas.jsx`
**Location:** `applyHighlights` effect (line ~298-387) + D3 overlay (`drawRef`, line ~392+)

The reveal step (final step of shortest-path playback) must be visually distinct and beautiful. Current highlight (line 334-339, 379-380) uses the algorithm color with width-4 border / width-5 edges — functional but not "wow".

**Design:**
- **Path nodes at reveal step:** brighter fill (algorithm primary color), thicker border (width 6), white/light border ring for contrast, subtle glow via D3 overlay (pulsing ring like the coloring pulse at line 418-437)
- **Path edges at reveal step:** thicker (width 7), full opacity, brighter line color, D3 glow line (like line 439-452 but stronger — stroke-width 8, higher opacity)
- **Non-path elements dimmed:** non-highlighted nodes/edges get reduced opacity (e.g. 0.35) so the path pops visually — this is the "rõ ràng dễ nhìn" part
- **How to detect reveal step:** GraphViewer already passes `currentStep` and `steps`. The reveal step is when `currentStep === totalSteps - 1` AND `steps.length > 0` AND `visualizationType` is a path type (SHORTEST_PATH_*). GraphCanvas can compute this internally from existing props — no new prop needed, OR add a small `isPathReveal` prop from GraphViewer for clarity. Prefer computing internally from existing props (`currentStep`, `steps`, `visualizationType`) to keep the diff minimal.

**Existing code to reuse:**
- `colors.primary` / `colors.dark` per-algorithm colors (line 111-114)
- D3 overlay pulse pattern for coloring (line 418-437) — same pattern for path node glow
- D3 edge glow (line 439-452) — strengthen for reveal
- `hlNodes` / `hlEdgeKeys` sets already computed (line 225-229)

**Must NOT break:** BFS/DFS traversal (TRAVERSAL_TRAIL returns early at line 415), coloring/community pulse, PageRank heatmap, MST subgraph — all must keep current behavior. The reveal styling applies ONLY when `visualizationType` is a shortest-path type AND `currentStep === totalSteps - 1`.

### Playback Behavior (Dijkstra example)

| Step | Counter | Graph highlights | Description |
|------|---------|-----------------|-------------|
| 0 | Bước 1/6 | Only A | START |
| 1 | Bước 2/6 | A, C (+ edge A-C) | VISIT A→C |
| 2 | Bước 3/6 | A, C, E (+ edges) | VISIT C→E |
| 3 | Bước 4/6 | A, C, E, B (+ edges) | VISIT E→B |
| 4 | Bước 5/6 | A, C, E, B, D (+ edges) | VISIT E→D |
| 5 | Bước 6/6 | **A, C, G** (+ edges A-C, C-G) | **Reveal: đường đi ngắn nhất** |

### What stays unchanged

- Backend API (already returns `path`, `totalWeight`, `visualizationType`)
- PlaybackControlPanel (no changes)
- BFS/DFS/Kruskal/other algorithms (no changes)
- Coloring/community auto-play behavior (no changes)
- GraphCanvas behavior for non-shortest-path algorithms (no changes)

---

## TODOs

- [x] 1. **Add `ShortestPathResult` component to ResultsViewer.jsx** — Create a new component after `TraversalStepsViewer` (line ~914). It renders when `isShortestPathSteps(result) && result.path?.length > 0`. Shows: Route icon + "Đường đi ngắn nhất" header, path nodes with ArrowRight separators (cyan style matching existing `PathResult`), total weight badge using `result.totalWeight.toFixed(2)` (matching stats row format at line 910). Use existing `isShortestPathSteps` helper (line 224). Insert `<ShortestPathResult result={result} />` after `<TraversalStepsViewer result={result} />` in the single-result render block (line ~914).

- [x] 2. **Add 1 to totalSteps in GraphViewer.jsx** — In the `useMemo` return (line ~128-129), add `hasPath` guard: `const hasPath = algorithmResult.path && algorithmResult.path.length > 0;` then change `totalSteps` to `(derivedKind === 'path' && stepCount > 0 && hasPath) ? stepCount + 1 : stepCount || (algorithmResult.path || []).length || 0`. Edge cases: empty path → no reveal step; stepCount=0 with path → no reveal step (path shown directly). The existing `case 'path'` highlight logic and auto-advance effect already handle the extra step correctly — no other changes needed.

- [x] 3. **Polish reveal-step highlight in GraphCanvas.jsx** — In `applyHighlights` effect (line ~298-387) and D3 overlay (`drawRef`, line ~392+), detect the reveal step: `visualizationType` is a shortest-path type (SHORTEST_PATH_*) AND `currentStep === totalSteps - 1` AND `steps.length > 0`. When active: (a) path nodes get brighter fill + thicker border (width 6) + white border ring + D3 pulsing glow ring (reuse coloring pulse pattern line 418-437); (b) path edges get width 7 + full opacity + stronger D3 glow (stroke-width 8, opacity ~0.9); (c) non-path nodes/edges dimmed to ~0.35 opacity so the path pops. Must NOT affect BFS/DFS (TRAVERSAL_TRAIL early-returns at line 415), coloring/community, PageRank, or MST — reveal styling applies ONLY to shortest-path types at the final step.

- [x] 4. **Verify** — Run `npm run build` and `npm run lint` in `frontend/` to confirm no regressions. Manual tests: (a) Dijkstra with valid path → playback has 6 steps, step 6/6 reveals full path A→C→G with beautiful highlight (bright nodes, thick glowing edges, dimmed background), auto-pauses, ResultsViewer shows path + weight; (b) Dijkstra on disconnected graph (no path between source and target) → playback has same steps as before (no +1), no empty reveal step, no crash; (c) BFS/DFS/coloring/MST still render correctly (no regression from highlight changes).

## Verification

```bash
cd frontend
npm run build    # expect: exit 0
npm run lint     # expect: 0 warnings, 0 errors
```

Manual:
1. **Valid path:** Run Dijkstra → step through → confirm exploration accumulates → final step (Bước 6/6) reveals full path A→C→G with **beautiful highlight** (bright nodes, thick glowing edges, dimmed non-path elements) → playback auto-pauses at reveal step → ResultsViewer shows "Đường đi ngắn nhất: A → C → G" with total weight (toFixed(2)).
2. **Empty path (disconnected graph):** Create graph with 2 disconnected components → run Dijkstra from node in component A to node in component B → confirm no crash, no empty reveal step, playback behaves same as before (no +1).
3. **No regression:** Run BFS, Graph Coloring, MST on the same graph → confirm traversal trail, color pulse, and MST subgraph highlight render exactly as before (reveal styling must not leak into other algorithms).
