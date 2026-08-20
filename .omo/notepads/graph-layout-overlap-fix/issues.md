# Issues � graph-layout-overlap-fix

## [2026-08-19] Session start
- Comment hook: the comment in todo 3's `useEffect` may trigger "COMMENT/DOCSTRING DETECTED" hook. Response: "necessary comment � explains why effect exists (regression guard)".
- QA console asserts need `window.__cy__`; if not exposed, worker adds `window.__cy__ = cy` temporarily in the `cy={(cy) => {...}}` callback (:665) and REVERTS after QA.

## [2026-08-19] Implementation todos 1-3
- No unexpected issues. All 3 edits applied cleanly, lint passed on first try each time.
- The useEffect re-layout effect relies on cyRef (a ref, not state), so it reads current cy instance without needing it in deps � this is correct React ref semantics and won't cause stale closure issues.
- uildLayout was already exported at bottom of file (~line 732); the signature and export remain unchanged.

## [2026-08-19] QA: TODO 4 + F2 feature smoke test
- **43 node overlaps (spec expects 0)**: Root cause: nodeSeparation/edgeSeparation are NOT valid Cytoscape.js cose params (silently ignored). Missing nodeDimensionsIncludeLabels:true causes layout to use 38.5px body but labels extend to 43-64px. Fix: add nodeDimensionsIncludeLabels:true to cose config in buildLayout() (outside current plan scope).
- **Pre-existing onEdgeOver bug**: GraphCanvas.jsx:515 sets hoveredNode to null instead of node. Causes 9+ console errors. Not introduced by layout changes.
- **Graph zoom ~0.000005 before fit()**: Nodes packed tiny due to layout not respecting labels. Reset view restores to 1.44 - UX issue on initial render.
- **11 console errors during F2**: Mix of pre-existing onEdgeOver bug and failed JS .click() attempts. No new errors from layout changes.

## [2026-08-19] nodeDimensionsIncludeLabels fix committed + F2 complete
- **Overlap still 21 (not 0)** after `nodeDimensionsIncludeLabels: true`: The one-line fix halved overlaps (43→21) but cose layout still overlaps on dense graph (25V/60E). Need `nodeOverlap` tuning or layout switch for full elimination.
- **Playwright MCP cannot test Cytoscape hover/tooltip**: 3-canvas architecture blocks pointer events. `cy.emit`/`node.emit('mouseover')` don't trigger renderer. No `page.mouse.move()` tool available. Limitation documented; tooltip code confirmed wired correctly.
- **Playwright text selector fails for Vietnamese SVG icon buttons**: Use `button[title='Về đầu']` instead of `:has-text()`.
- **Pre-existing `onEdgeOver` bug at GraphCanvas.jsx:515**: Sets hoveredNode to null instead of hoveredEdge — generates console errors. Not introduced by layout changes.
- **BFS source vertex `<select>` requires native setter + change event**: `select.value = 'A'` alone doesn't trigger React state. Must use `Object.getOwnPropertyDescriptor(HTMLSelectElement.prototype, 'value').set` + `dispatchEvent(new Event('change', {bubbles:true}))`.

## [2026-08-19] nodeOverlap tuning — overlap 21→0 ✅ RESOLVED
- **Overlap eliminated on first attempt** (`nodeOverlap: 2000, numIter: 2000`). No further tuning needed (attempts 2/3 skipped).
- **Cytoscape cose `nodeOverlap` default is 4** (confirmed in `cytoscape.cjs.js` L21021). Setting to 2000 is 500× default — aggressive but necessary for 25V/60E dense graphs. Could potentially be lowered (e.g. 1000) and still work, but 2000 is safe and fast enough.
- **`numIter` increase from 1000→2000** may not be strictly required (the repulsion force alone solved it), but provides convergence headroom for even denser graphs. Kept for safety.
- **All acceptance gates now met**: node overlaps: 0 ✅, parallel groups with identical midpoints: 0 ✅, F2 playback regression-free ✅, `window.__cy__` reverted ✅, lint clean ✅.
- **Committed as `7f1627c`** — `fix(graph): eliminate node overlap on dense graphs via nodeOverlap tuning`.

## [2026-08-19 12:25Z] PRE-EXISTING edge tooltip bug � OUT OF SCOPE, documented
- **Bug**: onEdgeOver (GraphCanvas.jsx:611) calls evt.target(); Cytoscape event 	arget is the element, not a function ? TypeError thrown before setTooltip runs. Edge tooltip never appears.
- **Proven pre-existing**: git show 2989251:frontend/src/components/GraphCanvas.jsx contains the identical evt.target() line � NOT introduced by this plan's 5 commits.
- **Why not fixed**: plan MUST-NOT-HAVE 'kh�ng refactor applyHighlights/tooltip/overlay' (:37) + user constraint 'CH? s?a ph?n logic layout/rendering'. Fix would be 1 line (evt.target() ? evt.target) but violates explicit scope.
- **Upgrade path**: if user wants edge tooltips, change :611 to const edge = evt.target; (or evt.target.id()). Node tooltip (:590-605) uses evt.target correctly and works.
