# Plan: Paper Visualization Enhancements

> **Source:** Mapping from Anthony Mak's *Constraint Graph Visualization* paper → Graph Algorithm Platform
> **Scope:** Frontend-only, 2 files, ~30 lines total. Follows CLAUDE.md: surgical, minimal, goal-driven.

## Context

The paper proposes encoding algorithm metrics into visual properties (node size, edge thickness). The project already implements node color and step-by-step animation. Two visual channels remain unmapped:

1. **Edge weight → thickness** — `Edge.weight` data exists in Cytoscape elements but edge width is hardcoded to `2px`
2. **Node degree → size** — Only PageRank gets size mapping; all other algorithms show uniform 36px nodes

## Todos

- [x] 1. `frontend/src/components/GraphCanvas.jsx`: Add `degree` field to node data in `elements` useMemo (~line 109-113). Compute degree by counting connected edges per vertex. → verify: node data includes `degree` integer for every node

- [x] 2. `frontend/src/components/GraphCanvas.jsx`: Update `stylesheet` edge selector (~line 148-149) to use `mapData('weight', 1, maxWeight, 1, 8)` for `width`. Compute `maxWeight` from `graph.edges` in a useMemo. → verify: edges with weight=1 are thin (1px), edges with max weight are thick (8px)

- [x] 3. `frontend/src/components/GraphCanvas.jsx`: Update `stylesheet` node selector (~line 135-136) to use `mapData('degree', minDeg, maxDeg, 30, 60)` for `width` and `height`. Compute min/max degree from `elements` in a useMemo. → verify: high-degree nodes are visibly larger than low-degree nodes

- [x] 4. `frontend/src/components/GraphCanvas.jsx`: Update node tooltip (~line 494-496) to always show degree alongside score when available. → verify: hovering any node shows "Degree: N"

- [x] 5. `npm run lint` from `frontend/` → verify: zero warnings (ESLint configured with `--max-warnings 0`)

## Final verification wave

- [x] F1. Run `npm run build` from `frontend/` → verify: build succeeds with no errors
- [x] F2. Visual check: load any weighted graph → edges with different weights have different thickness
- [x] F3. Visual check: run PageRank → node size still driven by score (not degree), no regression
- [x] F4. Visual check: run BFS/DFS on unweighted graph → all edges same thickness (weight=1), nodes sized by degree
