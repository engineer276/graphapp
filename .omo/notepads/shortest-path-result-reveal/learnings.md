# Shortest Path Result Reveal — Learnings

## Task 1: ShortestPathResult component (2026-08-16)

### What was done
- Added ShortestPathResult component to ResultsViewer.jsx (after TraversalStepsViewer, before PathResult)
- Component renders when isShortestPathSteps(result) && result.path && result.path.length > 0
- UI: header "Đường đi ngắn nhất" + Route icon (cyan-600), path nodes as cyan chips (bg-cyan-100 text-cyan-700) with ArrowRight separators (text-cyan-400), total weight badge (bg-cyan-600 text-white)
- Inserted <ShortestPathResult result={result} /> in single-result render block after TraversalStepsViewer

### Key decisions
- Reused existing isShortestPathSteps helper (line ~224) — no redefinition needed
- Copied PathResult's exact class patterns for visual consistency (cyan theme)
- Used esult.totalWeight.toFixed(2) matching stats row format (line 910), not raw value like PathResult
- Used React.Fragment with key={i} for path node map, matching PathResult pattern
- Route and ArrowRight already imported from lucide-react (line 5) — no import changes needed

### Verification
- 
pm run build exit 0
- 
pm run lint exit 0 (0 errors, 0 warnings)
## [2026-08-16] Task 3: GraphCanvas.jsx reveal-step highlight polish — COMPLETE

### Change (frontend/src/components/GraphCanvas.jsx only)
- Added isPathReveal = visualizationType === 'FINAL_PATH' && steps.length > 0 && currentStep === steps.length computed ONCE in component body (before applyHighlights), used by both applyHighlights and drawRef. Consistent with GraphViewer's totalSteps = steps.length + 1 contract.
- applyHighlights node loop: base 
.style({opacity: isPathReveal && !hlNodes.has(id) ? 0.35 : 1}) for EVERY node (restores opacity when leaving reveal — important: node branches don't set opacity otherwise, so a base line prevents stuck 0.35); reveal path nodes get colors.primary fill, white 6px border ring, opacity 1.
- applyHighlights edge loop: reveal branch top → path edges width 7 / opacity 1 / line-style solid; non-path edges opacity 0.3. All other edge branches already set opacity so restore is automatic.
- drawRef: added hlNodes set (mirrors applyHighlights); reveal block pulses a glow ring (r 22 fill-opacity 0.35 → r 30 / 0.05, colors.primary) on every path node — copied the coloring pulse pattern; edge glow stroke-width isPathReveal ? 8 : 5, stroke-opacity 0.9 vs 0.8.
- TRAVERSAL_TRAIL early return untouched; non-FINAL_PATH viz types untouched (isPathReveal false → all branches inert). onEdgeOver (line ~590 now) untouched.
- Added isPathReveal to applyHighlights deps (eslint react-hooks/exhaustive-deps is warn under .eslintrc.json react-hooks/recommended; lint must stay 0-warning).

### Verification
- npm run build: exit 0 (6.33s, only pre-existing chunk-size warning)
- npm run lint: 0 errors, 0 warnings

### Gotchas for future tasks
- Cytoscape inline styles persist until overwritten — any dimming (opacity) must be restored in the same loop. Nodes lacked an opacity restore path before; base-line pattern solves it.
- drawRef does NOT receive hlNodes — it only built hlEdgeKeys. Rebuild hlNodes from highlightPath there (at reveal, highlightPath = full path per GraphViewer case 'path').
- CSS .traversal-glow (index.css) already has drop-shadow + glow-pulse animation — reveal edge glow inherits it for free; attribute stroke-opacity multiplies with CSS opacity pulse.
- Known pre-existing bug (out of scope): onEdgeOver uses evt.target() which throws on edge hover.

## [2026-08-16] Task 5: QA Browser Testing — COMPLETE

### Environment
- Dev server: Vite on localhost:3000 (proxies /api → localhost:8080)
- Login: msttest@test.com / test123 (role=user, owner of graph id=66)
- Graph 66: "QA Test Graph", 7 vertices (A-G), 10 edges, weighted undirected
- Backend: localhost:8080, verified reachable

### Test 1: Valid Path Reveal (Dijkstra A→G, graph 66) — PASS ✅
- Playback counter: "Bước 1/6" at start (totalSteps = 5 exploration + 1 reveal = 6)
- Stepped through to step 6/6 (reveal step)
- "Bước sau" button disabled at final step ✅
- Cytoscape node styles verified via React fiber→_cy inspection:
  - Path nodes (A,C,G): background-color rgb(59,130,246) (blue), border-width 6px, opacity 1 ✅
  - Non-path nodes (B,D,E,F): background-color rgb(99,102,241) (indigo default), border-width 2px, opacity 0.35 ✅
- Cytoscape edge styles:
  - Path edges (A--C, C--G): line-width 7px, opacity 1, blue ✅
  - Non-path edges: opacity 0.3 ✅
- ResultsViewer: "Đường đi ngắn nhất" card with A → C → G chips, "Tổng trọng số: 8.55" (toFixed(2)) ✅
- Evidence: step1.png, step3.png, reveal-step6.png, reveal-results.png

### Test 2: Disconnected Graph (Dijkstra A→Y, graph 67) — PASS ✅
- Created graph 67: 5 vertices (A,B,C,X,Y), components {A-B-C} and {X-Y}
- "No path exists between A and Y" displayed ✅
- No crash ✅
- No playback counter visible (no extra +1 reveal step) ✅
- Evidence: disconnected-final.png

### Test 3: No Regression — PASS ✅
- **BFS (A→G)**: 7 traversal steps, "Bước 1/7" counter, NO reveal styling leaked
  - Node styles: no dimmed nodes (opacity ≥ 1), no white ring borders ✅
  - Evidence: bfs-step.png
- **Graph Coloring (m=3)**: 7 steps, 3 colors used, "Tô màu được" = Yes
  - 3 distinct colors: rgb(225,29,72), rgb(217,119,6), rgb(5,150,105) ✅
  - Evidence: coloring-step.png
- **Kruskal MST**: 6 MST edges, total weight 23.12
  - No playback counter (SUBGRAPH visualization type) ✅
  - Evidence: kruskal-final.png

### Console Errors
- 0 JS errors across all tests ✅
- 2 pre-existing React Router future-flag warnings (expected, acceptable)

### Verdict: ALL 3 TEST SCENARIOS PASS
- Reveal step works correctly for valid shortest-path results
- No extra reveal step for disconnected/empty paths
- No regression in BFS, Graph Coloring, or Kruskal algorithms
- No JS errors introduced

### Evidence Files
- .playwright-mcp/qa-shortest-path-reveal/step1.png
- .playwright-mcp/qa-shortest-path-reveal/step3.png
- .playwright-mcp/qa-shortest-path-reveal/reveal-step6.png
- .playwright-mcp/qa-shortest-path-reveal/reveal-results.png
- .playwright-mcp/qa-shortest-path-reveal/disconnected-final.png
- .playwright-mcp/qa-shortest-path-reveal/bfs-step.png
- .playwright-mcp/qa-shortest-path-reveal/coloring-step.png
- .playwright-mcp/qa-shortest-path-reveal/kruskal-final.png
