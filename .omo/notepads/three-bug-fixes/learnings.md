# Learnings

## 2025-07-30: Bug Fixes Complete

### Bug 1: Algorithm API 403
- Root cause: AlgorithmController.java at /api/user/algorithms but frontend called /api/algorithms/...
- Fix: Changed all 13 algorithmAPI endpoints + 1 algorithmRegistryAPI endpoint in pi.js to use /user/algorithms/... prefix

### Bug 2: Rejected Data Cleanup
- 12 REJECTED entries found and deleted from lgorithm_definitions table
- Simple SQL: DELETE FROM algorithm_definitions WHERE status = 'REJECTED'

### Bug 3: Edge Weight Labels Missing
- Root cause: edgeKey sorted source/target alphabetically, causing A→B and B→A to share ID "A--B"
- Cytoscape deduplicates edges with same ID, so one direction disappeared
- Fix: edgeKey now accepts directed=true/false parameter
- Updated all 7 edgeKey call sites in the component

### Bug 4: Algorithm Playback Zoom Too Close
- Issue: nimatePath in GraphCanvas.jsx forced zoom to Math.max(cy.zoom(), 1.5) on each step
- This zoomed IN so close that the full graph traversal was invisible
- Fix: Removed the zoom property from cy.animate() — now playback just pans to center on each node at the current zoom level
- File: rontend/src/components/GraphCanvas.jsx line 422 removed

### Bug 5: PlaybackControlPanel too large, covering graph
- Issue: Panel had 7 sections (title, progress, controls, counter+speed, description, stats, traversal order) — ~350px tall
- This covered a big portion of the graph canvas below
- Fix: Redesigned to a single compact bar (~55px) with thin progress bar + controls + step counter + speed
- Removed: title, step description, stats grid, traversal order badges
- Reduced: button sizes (w-9→w-7, w-11→w-8), speed slider (w-24→w-16)
- File: rontend/src/components/PlaybackControlPanel.jsx (138→100 lines)
