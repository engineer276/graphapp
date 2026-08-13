---
slug: paper-viz-enhancements
status: awaiting-approval
intent: clear
review_required: false
pending-action: write .omo/plans/paper-viz-enhancements.md
approach: Frontend-only changes to GraphCanvas.jsx — map edge weight to visual thickness, extend node size to degree-based for non-PageRank algorithms. No backend changes. Follows CLAUDE.md: surgical, minimal, goal-driven.
---

# Draft: paper-viz-enhancements

## Components (topology ledger)

| ID | Outcome | Status | Evidence |
|----|---------|--------|----------|
| C1 | Edge weight → visual thickness | active | GraphCanvas.jsx:149 (hardcoded `width: 2`) |
| C2 | Node size ↔ degree for non-PageRank | active | GraphCanvas.jsx:262-316 (only PageRank gets size) |

## Open assumptions (announced defaults)

| Assumption | Default | Rationale | Reversible? |
|------------|---------|-----------|-------------|
| Edge thickness range | 1–8px (linear scale from min→max weight) | Matches Cytoscape defaults, readable at all sizes | Yes — adjust constants |
| Node size range for degree | 30–60px (linear from min→max degree) | Slightly larger than PageRank range (36–54) to accommodate degree variance | Yes — adjust constants |
| Only modify GraphCanvas.jsx + pagerank.js | Yes | All visualization logic lives there, no backend changes needed | Yes |

## Findings (cited - path:lines)

- `frontend/src/components/GraphCanvas.jsx:149` — edge width hardcoded to `2`
- `frontend/src/components/GraphCanvas.jsx:117` — edge `weight` data already passed to Cytoscape
- `frontend/src/components/GraphCanvas.jsx:269-276` — PageRank node size already works via `pagerankNodeSize()`
- `frontend/src/components/GraphCanvas.jsx:262-316` — `applyHighlights` only sizes nodes when `nodeScores` exists (PageRank only)
- `frontend/src/utils/pagerank.js:24-30` — `pagerankNodeSize()` already does linear scale mapping
- `frontend/src/components/GraphCanvas.jsx:318-331` — edge highlighting overrides width to 3.5 or 5 for highlighted edges

## Decisions (with rationale)

1. **Edge thickness: use `mapData()` in Cytoscape stylesheet** — Cytoscape's `mapData('weight', min, max, 1, 8)` is the idiomatic way to map data to visual. One line in stylesheet, no manual loop needed. Override only for highlighted edges (already handled in applyHighlights).
2. **Node size: compute degree in `elements` useMemo, add `degree` to node data** — Then use `mapData('degree', min, max, 30, 60)` in stylesheet. This gives all algorithms size-mapped nodes without per-algorithm code.
3. **Keep PageRank size as-is** — PageRank already has its own size ramp (36–54px) in applyHighlights. The degree-based stylesheet mapping will be overridden by applyHighlights when nodeScores exists. No conflict.

## Scope IN

- Map edge `weight` → visual `width` in Cytoscape stylesheet (1–8px range)
- Compute vertex degree in `elements` useMemo, add `degree` field to node data
- Map node `degree` → visual `width`/`height` in Cytoscape stylesheet (30–60px range)
- Add degree to node tooltip (already shows degree for non-PageRank nodes)

## Scope OUT (Must NOT have)

- No backend changes (no new API endpoints, no DTO changes)
- No new npm dependencies
- No changes to algorithm services
- No changes to GraphViewer.jsx (only GraphCanvas.jsx)
- No clustering, filtering, minimap, or incremental positioning (separate features)

## Open questions

None — all decisions are reversible defaults.

## Approval gate
status: awaiting-approval
<!-- Plan ready. Awaiting explicit okay to write .omo/plans/paper-viz-enhancements.md -->
