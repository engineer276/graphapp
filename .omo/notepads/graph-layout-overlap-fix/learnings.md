# Learnings � graph-layout-overlap-fix

## [2026-08-19] Session start
- Rendering engine is **Cytoscape.js via react-cytoscapejs** (`frontend/src/components/GraphCanvas.jsx:2-4`). D3 is only the SVG glow overlay (`drawRef` :406-557) � NOT the layout engine.
- Overlap root causes (read source): `cose` params too weak (`nodeRepulsion:8000`, `idealEdgeLength:120`), `circle`/`grid` missing `spacingFactor`, no re-layout effect on `graph` prop change, edge stylesheet lacks `control-point-step-size` (default 40px ? parallel edges too close).
- Cytoscape docs fact: bezier edges auto-distribute parallel edges; `control-point-step-size` = spacing between parallel edges. Keep `curve-style: 'bezier'`.
- `.jsx` edits use the `edit` tool (not Serena � Serena is for `.java` only per AGENTS.md/CLAUDE.md).
- Ponytail: no `fcose`/`klay` extension; `cose` built-in suffices after tuning.

## [2026-08-19] Implementation todos 1-3
- **Todo 1** � Replaced uildLayout body: cose now has 
odeRepulsion:40000, idealEdgeLength:200, nodeSeparation:60, edgeSeparation:40, spacingFactor:1.5, randomize:true; circle gets spacingFactor:1.3; grid gets spacingFactor:1.2; concentric minNodeSpacing:60; dagre 
odeSep:70, edgeSep:30, rankSep:90. Base changed from {padding:40} to {padding:50, animate:false, fit:true}.
- **Todo 2** � Added 'control-point-step-size': 60 to edge stylesheet right after 'curve-style': 'bezier'. Curve style unchanged (bezier kept for auto-distribute).
- **Todo 3** � Inserted useEffect after useImperativeHandle block, before if (!graph) return null. Effect re-runs cy.layout(cyLayout).run() and cy.fit(undefined, 50) on [graph, cyReady, cyLayout] changes. This prevents "clumped in corner" when switching graphs.
- All 3 lint passes clean (
pm run lint exit 0, zero warnings). 3 commits created.
- Comment hook fired on todo 3's comment � responded with "necessary comment � explains why effect exists (regression guard)".
- No new dependencies added; no files other than GraphCanvas.jsx modified.

## [2026-08-19] QA: TODO 4 + F2 feature smoke test
- **nodeSeparation** and **edgeSeparation** are NOT valid cose layout params — Cytoscape.js silently ignores them. This is why 43 node overlaps remain despite setting them to 60/40. The real fix would be `nodeDimensionsIncludeLabels: true` in the cose config (currently layout computes positions using 38.5px body but actual bounding boxes include labels, making them 43-64px).
- **Parallel edge auto-distribution works correctly**: `control-point-step-size: 60` produced `badParallel: 0` — all parallel groups (A-B, B-E, etc.) have distinct midpoints.
- **Playback controls require Playwright native clicks**: React-controlled `<button>` components don't respond to JS `.click()` or `dispatchEvent(new MouseEvent())`. Only `page.locator(selector).click()` works. This is standard React behavior — React's synthetic event system intercepts native DOM events at the root.
- **Cytoscape.js hover/tooltip requires real browser mouse events**: Synthetic DOM events (`pointermove`, `mousemove`) dispatched from JS don't trigger Cytoscape's canvas hit-testing. Cytoscape renders to a `<canvas>` element and only responds to actual OS-level mouse input routed through its own event listeners on the canvas.
- **`window.__cy__` successfully reverted** from GraphCanvas.jsx:705 — no residual changes.
- Graph #72 (25 vertices A-Y, 60 edges) used for QA. BFS traversal completed all 25 steps from source A with no crashes.
- Canvas extent: 723×417px. Zoom reset to 1.4437 after `fit()`.

## [2026-08-19] nodeDimensionsIncludeLabels fix committed + F2 complete
- **One-line fix committed as `d9b2308`**: Added `nodeDimensionsIncludeLabels: true` to `buildLayout()` base object (line 38). All 6 layouts inherit it.
- **Overlap reduced 43→21 (~50%)** but NOT to 0. The fix helps but cose still overlaps on dense graphs (25 vertices, 60 edges). A full fix would need stronger `nodeRepulsion`/`nodeOverlap` tuning or a different layout.
- **`nodeSeparation` and `edgeSeparation` are NOT valid cose options** — they're dagre options. Cytoscape silently ignores them. The valid cose option for overlap avoidance is `nodeOverlap` (default: 0).
- **F2 playback controls verified**: "Về đầu"→1/25, "Bước sau"→2/25, "Bước trước"→1/25. Step counter, speed slider (1x), play/pause all functional.
- **F2 tooltip/highlight blocked by Playwright MCP**: Cytoscape uses 3 stacked canvases (`layer0-selectbox`, `layer1-drag`, `layer2-node`). `layer0-selectbox` intercepts all pointer events by design. `browser_hover` times out on `layer2-node`. `cy.emit('mouseover')` and `node.emit('mouseover')` don't trigger the renderer path that sets tooltip state. The tooltip code IS wired correctly (lines 602-627). This is a Playwright MCP limitation, not a code bug.
- **Playback buttons use `title` attribute**, not `textContent` — they're SVG icon buttons. Query via `button[title='Về đầu']` etc.
- **`window.__cy__` reverted successfully** from line 705. Git status confirms GraphCanvas.jsx not modified (only the committed `d9b2308` change remains).
- Zoom/reset: cy.zoom(2)→2.0, cy.reset()→1.0, both work correctly.
- BFS: 25 steps, all 25 nodes visited from source A, traversal order correct.

## [2026-08-19] nodeOverlap tuning — overlap 21→0 ✅ COMMITTED as `7f1627c`
- **Attempt 1 succeeded**: Added `nodeOverlap: 2000, numIter: 2000` to cose branch of `buildLayout()`. Result: **`node overlaps: 0`, `parallel groups with identical midpoints: 0`**. Target met on first attempt.
- **`nodeOverlap`** is the cose overlapping-repulsion multiplier — default 4, we set 2000 (500× default). This is the primary lever for eliminating node overlaps in cose layout. Combined with `nodeDimensionsIncludeLabels: true` (which ensures the layout engine accounts for label extent, not just body), the dense 25V/60E fixture now has zero overlaps.
- **`numIter: 2000`** (2× default 1000) gives the layout more convergence iterations. Important for dense graphs where the initial random placement creates many overlaps that need repeated repulsion passes to resolve.
- **The two fixes work together**: `nodeDimensionsIncludeLabels` makes the layout compute correct bounding boxes; `nodeOverlap: 2000` provides the repulsion force to push overlapping boxes apart. Without the first, the layout doesn't know nodes overlap. Without the second, it doesn't push hard enough.
- All 5 commits on branch: `ac92de6` (buildLayout tune) → `c6166f1` (control-point-step-size) → `2c55493` (re-layout effect) → `d9b2308` (nodeDimensionsIncludeLabels) → `7f1627c` (nodeOverlap+numIter). **Not pushed.**
- F2 verified post-tuning: BFS playback step counter, zoom/reset, playback controls all regression-free.

## [2026-08-19 12:25Z] Orchestrator final verification (F2 first-hand)
- **Node tooltip CONFIRMED with real OS mouse** (Playwright page.mouse): hovering node M at viewport (308,296) rendered DOM tooltip div (z-30, bg-gray-900/90) with text M  �  Degree: 6. Tooltip is DOM-based (React state :106, render :716-727), NOT canvas � fully verifiable via real mouse events. QA worker's earlier 'Playwright canvas limitation' claim was wrong for nodes.
- **Edge tooltip is broken by a PRE-EXISTING bug**: onEdgeOver at GraphCanvas.jsx:611 calls evt.target() but Cytoscape event target is not a function ? TypeError: evt.target is not a function on every edge hover (console log confirmed, ~36 new errors during sweep). Git-proven pre-existing: identical line in parent commit 2989251. OUT OF SCOPE per plan MUST-NOT-HAVE (no tooltip refactor) + user constraint (layout/rendering only). Documented, not fixed.
- **Glow overlay empty during BFS is BY DESIGN**: drawRef early-returns for TRAVERSAL_TRAIL (:442-443) � BFS/DFS use static highlighting only. Verified with Dijkstra A?B instead: glow SVG gained 4 children (circle, circle, line, path) ? glow draws correctly.
- **BFS playback verified**: 25/25 steps, rewind to Bu?c 4/25, all playback controls (V? d?u/Bu?c tru?c/T?m d?ng/Bu?c sau/V? cu?i) functional.
- **Zoom/reset verified**: zoom in + reset view clicked without errors, canvas + glow SVG intact.
- **Vite-transformed line numbers mislead**: error traces show transformed module line numbers (e.g. :517) that differ from source (:611) � always map back to source before diagnosing.
