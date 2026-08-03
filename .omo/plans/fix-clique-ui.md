# fix-clique-ui - Work Plan

## TL;DR (For humans)

**What you'll get:** Max Clique results highlight both clique vertices AND the edges between them on the Cytoscape graph with a distinct red/rose style, matching the red badges in the results panel.

**Why this approach:** Reuse existing `highlightPath` + `highlightEdges` props — extract clique vertices from `algorithmResult.result` in `GraphViewer.jsx`, compute all pairwise edges between clique members, and pass both to `GraphCanvas.jsx`. Add clique-specific highlight styles in `GraphCanvas.jsx` `applyHighlights`. Minimal change, follows established patterns.

**What it will NOT do:** No changes to backend, no changes to ResultsViewer (it already renders correctly), no new props needed.

**Effort:** Short
**Risk:** Low — 2 files, ~25 lines total
**Decisions to sanity-check:** None — intent is clear, pattern established by PageRank node coloring

Your next move: Run `$start-work` to execute this plan.

---

> TL;DR (machine): Short effort, low risk. Pass clique vertices + pairwise edges as `highlightPath`/`highlightEdges` from GraphViewer → GraphCanvas, add red highlight style for both nodes and edges.

## Scope
### Must have
- Extract clique vertices from `algorithmResult.result` (array of vertex-name strings) in `GraphViewer.jsx`
- Compute all pairwise edges between clique members (every pair in a clique is connected)
- Pass both `highlightPath` (clique vertices) and `highlightEdges` (clique edges) to `GraphCanvas`
- Add clique-specific node styling in `GraphCanvas.jsx` `applyHighlights` — red/rose fill, thick border
- Add clique-specific edge styling in `GraphCanvas.jsx` `applyHighlights` — red/rose line, thick width

### Must NOT have (guardrails, anti-slop, scope boundaries)
- No changes to backend (MaxCliqueService, controller, DTO)
- No changes to `ResultsViewer.jsx` (already renders correctly)
- No new props on `GraphCanvas` (reuse existing `highlightPath` + `highlightEdges`)
- No playback/step-through for Max Clique (it's a static result, not step-by-step)
- No changes to other algorithm highlights

## Verification strategy
> Zero human intervention - all verification is agent-executed.
- Test decision: none (frontend visual change, no unit-testable logic; QA via `npm run build`)
- Evidence: .omo/evidence/ulw/<session>/<goalId>/a<attempt>/task-<N>-fix-clique-ui.<ext>

## Execution strategy
### Parallel execution waves
> Target 5-8 todos per wave. Fewer than 3 (except the final) means you under-split.

### Dependency matrix
| Todo | Depends on | Blocks | Can parallelize with |
| --- | --- | --- | --- |
| 1 | None | 2 | None |
| 2 | 1 | F1-F3 | None |

## Todos
> Implementation + Test = ONE todo. Never separate.

- [x] 1. Pass clique vertices + pairwise edges in GraphViewer.jsx
  What to do / Must NOT do: In `GraphViewer.jsx`, in the `highlightPath` useMemo (around line 200), add a case for Max Clique: when `algorithmResult?.algorithmName === 'Bron-Kerbosch Max Clique'` and `Array.isArray(algorithmResult.result)`, extract clique vertices as `cliqueVertices = algorithmResult.result.map(String)`, then compute all pairwise edges: `cliqueEdges = []` — for every pair `(a, b)` where `a < b`, push `edgeKey(a, b, isDirected)` into `cliqueEdges`. Return `{ highlightPath: cliqueVertices, highlightEdges: cliqueEdges, mstEdges: [] }`. The `edgeKey` helper is already imported in `GraphViewer.jsx`. Do NOT add playback logic, do NOT touch other algorithm branches.
  Parallelization: Wave 1 | Blocked by: None | Blocks: 2
  References (executor has NO interview context - be exhaustive): frontend/src/pages/User/GraphViewer.jsx:200-225 (highlightPath useMemo), frontend/src/pages/User/GraphViewer.jsx:14-17 (edgeKey helper), frontend/src/pages/User/GraphViewer.jsx:65-78 (algorithmResult.result structure for Max Clique is `["A","B","C"]`), frontend/src/components/ResultsViewer.jsx:282-309 (MaxCliqueResult renders `data` as array of vertex-name strings)
  Acceptance criteria (agent-executed): `npm run build` succeeds; when Max Clique runs, clique vertices + edges appear in `highlightPath`/`highlightEdges`
  QA scenarios (name the exact tool + invocation): happy: `npm run build` in `frontend/`, failure: check no JSX errors
  Commit: Y | feat(ui): pass clique vertices and pairwise edges for highlighting

- [x] 2. Add clique-specific highlight style in GraphCanvas.jsx
  What to do / Must NOT do: In `GraphCanvas.jsx`, TWO changes in `applyHighlights`:
  (A) Inside `cy.nodes().forEach` (around line 270), add a branch BEFORE the generic `hlNodes` check: if `algorithmName === 'Bron-Kerbosch Max Clique'` and `hlNodes.has(id)`, style the node with `background-color: '#e11d48'` (rose-600), `border-color: '#9f1239'` (rose-800), `border-width: 5`.
  (B) Inside `cy.edges().forEach` (around line 310), add a branch BEFORE the generic `hlEdgeKeys` check: if `algorithmName === 'Bron-Kerbosch Max Clique'` and `hlEdgeKeys.has(id)`, style the edge with `line-color: '#e11d48'` (rose-600), `width: 5`, `opacity: 1`, `line-style: 'solid'`.
  Do NOT change PageRank, coloring, or traversal styles.
  Parallelization: Wave 2 | Blocked by: 1 | Blocks: F1-F3
  References (executor has NO interview context - be exhaustive): frontend/src/components/GraphCanvas.jsx:270-310 (cy.nodes().forEach in applyHighlights — the style cascade), frontend/src/components/GraphCanvas.jsx:312-330 (cy.edges().forEach — edge style cascade), frontend/src/components/ResultsViewer.jsx:282-309 (MaxCliqueResult uses red-100/red-700/red-200 palette)
  Acceptance criteria (agent-executed): `npm run build` succeeds; clique nodes render with red fill, clique edges render with red line
  QA scenarios (name the exact tool + invocation): happy: `npm run build` in `frontend/`, failure: check no build errors
  Commit: Y | feat(ui): add red highlight style for Max Clique vertices and edges

## Final verification wave
> Runs in parallel after ALL todos. ALL must APPROVE. Surface results and wait for the user's explicit okay before declaring complete.
- [x] F1. Plan compliance audit — verify all changes match scope IN, no scope OUT violations
- [x] F2. Code quality review — verify code follows existing patterns (no new props, no new imports beyond what exists)
- [x] F3. Real manual QA — run `npm run build` in `frontend/` to verify no build errors

## Commit strategy
1. feat(ui): pass clique vertices and pairwise edges for highlighting
2. feat(ui): add red highlight style for Max Clique vertices and edges

## Success criteria
- `npm run build` passes in `frontend/`
- Max Clique results highlight clique vertices with red/rose styling
- Max Clique results highlight ALL edges between clique members with red/rose styling
- No changes to backend or other algorithm highlights
