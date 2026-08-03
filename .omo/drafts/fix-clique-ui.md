---
slug: fix-clique-ui
status: awaiting-approval
intent: clear
review_required: false
pending-action: start-work
approach: Pass clique vertices + pairwise edges from GraphViewer → GraphCanvas, add red highlight style for nodes and edges
---

# Draft: fix-clique-ui

## Components (topology ledger)
| id | outcome | status | evidence path |
|---|---|---|---|
| GraphViewer.jsx | Extract clique vertices + compute pairwise edges, pass as highlightPath/highlightEdges | active | frontend/src/pages/User/GraphViewer.jsx |
| GraphCanvas.jsx | Add red highlight style for clique nodes + edges in applyHighlights | active | frontend/src/components/GraphCanvas.jsx |

## Open assumptions (announced defaults)
| assumption | adopted default | rationale | reversible? |
|---|---|---|---|
| Clique edges = all pairwise combinations | Yes | Clique is complete subgraph — every pair connected | Yes |

## Findings (cited - path:lines)
- `algorithmResult.result` for Max Clique is `["A","B","C"]` (array of vertex-name strings)
- `edgeKey(a, b, directed)` helper already imported in GraphViewer.jsx
- `highlightPath` + `highlightEdges` props already exist on GraphCanvas
- `applyHighlights` has node style cascade (line ~270) and edge style cascade (line ~312)

## Decisions (with rationale)
- Reuse existing `highlightPath`/`highlightEdges` props — no new API needed
- Compute pairwise edges in GraphViewer useMemo — keeps GraphCanvas pure

## Scope IN
- GraphViewer.jsx: extract clique vertices + compute pairwise edges
- GraphCanvas.jsx: add red highlight for clique nodes + edges

## Scope OUT (Must NOT have)
- No backend changes
- No ResultsViewer changes
- No new props on GraphCanvas
- No playback logic

## Open questions
None — intent clear, pattern established.

## Approval gate
status: awaiting-approval
