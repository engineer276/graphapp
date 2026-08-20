# Decisions — graph-layout-overlap-fix

## [2026-08-19] Session start
- Keep `curve-style: 'bezier'` + add `control-point-step-size: 60`. Fallback `unbundled-bezier` + per-edge `data.cpDist` ONLY if QA (todo 4) shows parallel edges still overlapping.
- Tuned params share a consistent base: `{ padding: 50, animate: false, fit: true }` — `fit:true` auto-fits viewport after layout.
- Re-layout `useEffect` keyed on `[graph, cyReady, cyLayout]`; `cy.fit(undefined, 50)` on `layoutstop`. No cleanup needed (synchronous layout run, Cytoscape-managed).
- Execution order per dependency matrix: 1 ? 2 ? 3 ? F1 ? 4 ? F2. Todos 1-3 touch the SAME file ? one worker session, sequential edits.
