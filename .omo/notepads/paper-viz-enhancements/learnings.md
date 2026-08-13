# Learnings — paper-viz-enhancements

## [2026-08-13] Plan analysis (Atlas)
- All 5 todos touch ONE file: `frontend/src/components/GraphCanvas.jsx` → serialize in one worker.
- **Gotcha 1**: `applyHighlights` edge else-branch (line ~328-330) sets `'width': 2` explicitly → would clobber stylesheet `mapData('weight',...)` width. The else-branch must stop setting width so the mapped thickness survives.
- **Gotcha 2**: Node else-branch (line ~309-314) sets only background/border colors — width/height NOT overridden → stylesheet `mapData('degree',...)` survives. PageRank overrides size at runtime via `pagerankNodeSize` (line ~269) → no regression for F3.
- Edge weights default to 1 (`e.weight ?? 1`, line 117) → unweighted graphs have all weights = 1 → equal-domain guard needed for mapData (maxWeight <= 1 → static 2px width).
- Degree must count incident edges per vertex by label id (source===id || target===id), matching Cytoscape `connectedEdges().length` semantics (in+out for directed).
- Tooltip (line ~486-497): currently score branch OR degree branch; plan wants degree ALWAYS + score/rank when available.
- Env: backend live (HTTP 200 /api-docs), Docker stack running (graph-backend/frontend/mysql), Node v24.18.0, npm 11.16.0.
- Frontend container serves old prod build → visual QA must use dev server on port 5173 (CORS allowed) or rebuild container.

## [2026-08-13] Implementation (Atlas)
- **Changes made to GraphCanvas.jsx only:**
  1. Added data.degree to every node in elements useMemo — computed after building edges by counting incident edges per vertex label (both endpoints, matching Cytoscape connectedEdges() semantics for directed graphs).
  2. Added maxWeight useMemo — Math.max(...graph.edges.map(e => e.weight ?? 1)). Guard: if maxWeight <= 1 (unweighted), static width: 2 instead of mapData.
  3. Added degreeRange useMemo — {min, max} from node degrees. Guard: if min === max, static width/height: 36 instead of mapData.
  4. Updated tooltip: degree = node.connectedEdges().length computed once before the score branch; both branches now include Degree: N.
  5. **Critical fix:** Removed 'width': 2 from pplyHighlights edge else-branch (line ~329). Non-highlighted edges now fall back to stylesheet's mapData(weight,...) mapped width instead of being clobbered to 2px.
- **Guard rationale:** Cytoscape mapData(field, domainMin, domainMax, rangeMin, rangeMax) with equal domain min/max is undefined/ambiguous. Explicit guards ensure unweighted graphs and regular/complete graphs (where all degrees are equal) render correctly with static values.
- **PageRank regression safe:** Node else-branch in pplyHighlights (line ~309-314) was already untouched — it only sets colors/border, not width/height. PageRank runtime overrides via pagerankNodeSize (line ~269) continue to drive node size. F3 check should pass.
- Lint: zero warnings with --max-warnings 0.

## [2026-08-13] QA session — findings
- **Critical bug found & fixed**: `stylesheet` prop in `CytoscapeComponent` was not memoized. Every React render created a new stylesheet object → Cytoscape reapplied it on each render → overrode inline styles set by `applyHighlights` (PageRank sizing, BFS highlighting). Fix: `useMemo([degreeRange, maxWeight])` + removed `width, height` from `transition-property`.
- **Cytoscape access**: `document.querySelectorAll('div')` → find `d._cyreg.cy` for runtime inspection of node/edge widths, weights, scores.
- **Edge width mapping**: `mapData('weight', 1, maxWeight, 1, 8)` produces 15 unique widths on graph 56 (1.15px–8.00px). Confirmed strictly increasing with weight.
- **PageRank sizing**: `pagerankNodeSize(score, 0, 1, 36, 54)` → range 36–54px. Verified stable across re-renders after fix.
- **Degree sizing on unweighted graphs**: `mapData('degree', min, max, 30, 60)` → deg 2→30px, deg 3→45px, deg 4→60px. BFS highlight edge widths (3.5px/5px) correctly override the stylesheet 2px default for visited/current edges.
- **Tooltip**: Degree shown always; Score+Rank added when algorithm is PageRank (score ≥ 0).
- **Playwright quirks**: `browser_evaluate` uses `function` param (not `fn` or `expression`). Auth token in `sessionStorage` key `graphgen_token`.
