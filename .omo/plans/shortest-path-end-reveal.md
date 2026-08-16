# Shortest Path — Progressive Exploration + End Reveal

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Show the shortest-path algorithm's exploration process step-by-step, then reveal the final path at the last step.

**Architecture:** Modify the highlight computation in `GraphViewer.jsx` to be step-aware for `kind='path'`. During exploration (non-final steps), accumulate visited nodes from the steps array. At the final step, switch to the full shortest path highlight. Also change the reset behavior to start at step 0 with no auto-play.

**Tech Stack:** React 18, Zustand, Cytoscape.js (frontend only — no backend changes)

## Global Constraints

- Single file change: `frontend/src/pages/User/GraphViewer.jsx`
- No backend changes (steps + path data already sufficient)
- No new dependencies
- No changes to GraphCanvas, PlaybackControlPanel, or other components
- Follow existing code patterns (useMemo, edgeKey helper, Set-based accumulation)

---

## TODOs

- [x] 1. **Modify reset effect** — In `GraphViewer.jsx`, change the reset `useEffect` (line ~152-157) to always start at step 0 instead of jumping to the last step for path algorithms. Change `setCurrentStep(isColoring ? 0 : totalSteps > 0 ? totalSteps - 1 : 0)` to `setCurrentStep(0)`. Keep `setIsPlaying(isColoring)` unchanged (coloring/community still auto-play).

- [x] 2. **Modify highlight useMemo `case 'path'`** — Replace the static path highlight (lines ~200-206) with step-aware logic: if `currentStep < totalSteps - 1` and `steps.length > 0`, accumulate visited nodes/edges from steps (same pattern as `case 'steps'`). If at the last step, show the full shortest path. The exploration accumulation uses `s.nodeId`, `s.fromNodeId`, `s.toNodeId` with the same `pushNode`/`pushEdge` pattern from the `case 'steps'` branch.

- [x] 3. **Verify** — Run `npm run build` and `npm run lint` in `frontend/` to confirm no regressions. Manual verification: run Dijkstra on a graph, confirm step 0 shows starting node, stepping through shows progressive exploration, final step shows full path with edges.

## Verification

```bash
cd frontend
npm run build    # expect: exit 0
npm run lint     # expect: 0 warnings, 0 errors
```

Manual: Run Dijkstra → step through → confirm exploration nodes accumulate → final step shows full path.
