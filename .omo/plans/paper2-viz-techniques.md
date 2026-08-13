# Paper 2 Visualization Techniques Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Apply 3 visualization techniques from the Constraint Graph Visualization paper: generalized node size mapping, incremental centroid layout, and online hierarchical clustering for large graphs.

**Architecture:** Extend the existing Cytoscape.js visualization layer with a generic metric→visual mapping system, add centroid-based placement for manual graph creation, and add a backend clustering service with frontend cluster rendering.

**Tech Stack:** React, Cytoscape.js, Spring Boot, JGraphT, Java 17

## Global Constraints

- No new npm dependencies (Cytoscape.js already has everything needed)
- No new Maven dependencies (use existing JGraphT + Spring)
- All changes must be backward-compatible (existing algorithms still work)
- Node size range: 20-70px (current range is 30-60px, expand slightly)
- Clustering threshold: activate when graph > 500 nodes

---

## Task 1: Generalize Node Size Mapping

**Files:**
- Modify: `frontend/src/utils/pagerank.js` — extract generic metric helpers
- Modify: `frontend/src/components/GraphCanvas.jsx` — use generic metric for node size
- Modify: `frontend/src/pages/User/GraphViewer.jsx` — build `nodeMetric` map from any result

**Interfaces:**
- Consumes: existing `nodeScores` (PageRank), `nodeColors` (coloring/Louvain), `constraintData` (CP)
- Produces: new `nodeMetric` prop (`{label: number} | null`) passed to GraphCanvas

- [x] **Step 1: Create generic metric helpers in `frontend/src/utils/pagerank.js`**

Add these exports after the existing `pagerankColor`/`pagerankNodeSize`:

```javascript
// Generic metric → node size (20-70px)
export const metricNodeSize = (metric, min, max) => {
  if (max === min) return 40;
  return 20 + ((metric - min) / (max - min)) * 50;
};

// Generic metric → color (orange ramp, same as PageRank)
export const metricColor = pagerankColor; // reuse existing

// Extract per-node numeric metric from any algorithm result
export const extractNodeMetric = (algorithmName, result, steps, currentStep) => {
  if (!result) return null;

  // PageRank: score
  if (algorithmName === 'pagerank' && Array.isArray(result)) {
    const map = {};
    result.forEach(r => { map[r.vertex] = r.score; });
    return map;
  }

  // Graph Coloring: color number (proxy for "complexity")
  if (algorithmName === 'graph-coloring' && Array.isArray(result)) {
    const map = {};
    result.forEach(r => { map[r.vertex] = r.color; });
    return map;
  }

  // Louvain: community ID (proxy for "group membership")
  if (algorithmName === 'louvain-community' && Array.isArray(result)) {
    const map = {};
    result.forEach(r => { map[r.vertex] = r.community; });
    return map;
  }

  // CP Solver: assignment value
  if (algorithmName === 'cp-solver' && result.assignment) {
    const map = {};
    Object.entries(result.assignment).forEach(([k, v]) => { map[k] = v; });
    return map;
  }

  // Bron-Kerbosch: 1 for clique members, 0 for others
  if (algorithmName === 'max-clique' && Array.isArray(result)) {
    const map = {};
    result.forEach(v => { map[v] = 1; });
    return map;
  }

  return null;
};
```

- [x] **Step 2: Update GraphCanvas.jsx to use generic metric for node size**

In `GraphCanvas.jsx`, find the `applyHighlights` function. The current logic has a priority chain for node styling. Modify the node size logic:

Find where `pagerankNodeSize` is used (around line 280-290). Replace the PageRank-specific sizing with generic metric sizing:

```javascript
// Before (hardcoded PageRank):
// const size = pagerankNodeSize(nodeScores[label]?.score, ...);

// After (generic):
const metricValue = nodeMetric?.[label];
const size = metricValue != null
  ? 20 + ((metricValue - metricMin) / (metricMax - metricMin)) * 50
  : 40; // default size when no metric
```

Add `nodeMetric`, `metricMin`, `metricMax` to the component props. Add `useMemo` to compute `metricMin`/`metricMax` from `nodeMetric`.

- [x] **Step 3: Update GraphViewer.jsx to build `nodeMetric` from any result**

In `GraphViewer.jsx`, find where `nodeScores` is built (around line 288-302). Add a new `useMemo` that calls `extractNodeMetric`:

```javascript
const nodeMetric = useMemo(() => {
  return extractNodeMetric(
    algorithmResult?.algorithmName,
    algorithmResult?.result,
    steps,
    currentStep
  );
}, [algorithmResult, steps, currentStep]);
```

Pass `nodeMetric` as a prop to `GraphCanvas`.

- [ ] **Step 4: Test manually**

> ⚠️ **Manual QA blocked (environment):** No MySQL/Docker on this machine — backend cannot boot, so live browser verification (node sizes after PageRank/Coloring/Louvain) is deferred. Code is verified via `npm run build` + `npm run lint` (0 warnings) + code review. Manual check required on a machine with the full stack.

- [x] **Step 5: Commit** — done in `3a18fd4`

```bash
git add frontend/src/utils/pagerank.js frontend/src/components/GraphCanvas.jsx frontend/src/pages/User/GraphViewer.jsx
git commit -m "feat: generalize node size mapping to any algorithm metric"
```

---

## Task 2: Incremental Centroid Layout

**Files:**
- Modify: `frontend/src/pages/User/GraphBuilder.jsx` (or equivalent manual graph page) — centroid placement for new nodes
- Modify: `frontend/src/components/GraphCanvas.jsx` — expose `addNodeAtCentroid` method

**Interfaces:**
- Consumes: existing graph elements (nodes with positions)
- Produces: new node positioned at centroid of neighbors

- [x] **Step 1: Find the manual graph creation code**

Read `frontend/src/pages/User/GraphBuilder.jsx` (or similar) to find where new nodes are added. Look for `addVertex`, `handleAddNode`, or similar functions.

- [x] **Step 2: Add centroid calculation logic**

In the function that adds a new node, after the node is created but before it's added to the graph, compute position:

```javascript
// Get current nodes and their positions
const nodes = cyRef.current.nodes();
const edges = cyRef.current.edges();

// Find neighbors of the new node (if edges already defined)
const neighborPositions = [];
edges.forEach(edge => {
  const src = edge.source().id();
  const tgt = edge.target().id();
  if (src === newNodeId || tgt === newNodeId) {
    const neighborId = src === newNodeId ? tgt : src;
    const neighbor = nodes.getElementById(neighborId);
    if (neighbor.length > 0) {
      neighborPositions.push({
        x: neighbor.position('x'),
        y: neighbor.position('y')
      });
    }
  }
});

// Place at centroid if neighbors exist, otherwise center
if (neighborPositions.length > 0) {
  const cx = neighborPositions.reduce((s, p) => s + p.x, 0) / neighborPositions.length;
  const cy = neighborPositions.reduce((s, p) => s + p.y, 0) / neighborPositions.length;
  newNode.position = { x: cx, y: cy };
} else {
  // Default: center of viewport
  const bb = cyRef.current.elements().boundingBox();
  newNode.position = { x: bb.x1 + bb.w / 2, y: bb.y1 + bb.h / 2 };
}
```

- [ ] **Step 3: Test manually**

> ⚠️ **Manual QA blocked (environment):** No MySQL/Docker on this machine — backend cannot boot, so live browser verification (centroid placement in ManualGraphEditor) is deferred. Code is verified via `npm run build` + `npm run lint` (0 warnings) + code review. Manual check required on a machine with the full stack.

- [x] **Step 4: Commit** — done in `3a18fd4`

```bash
git add frontend/src/pages/User/GraphBuilder.jsx
git commit -m "feat: place new manual nodes at centroid of neighbors"
```

---

## Task 3: Backend Clustering Service

**Files:**
- Create: `src/main/java/com/graphapp/service/ClusteringService.java`
- Modify: `src/main/java/com/graphapp/controller/GraphController.java` — add endpoint
- Create: `src/main/java/com/graphapp/dto/ClusterResult.java`

**Interfaces:**
- Consumes: `GraphRepository`, `Graph` entity with vertices/edges
- Produces: `ClusterResult` with `Map<Long, Integer>` (nodeId → clusterId) + cluster metadata

- [x] **Step 1: Create ClusterResult DTO**

Create `src/main/java/com/graphapp/dto/ClusterResult.java`:

```java
package com.graphapp.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClusterResult {
    private Long graphId;
    private int clusterCount;
    private Map<Long, Integer> nodeClusters; // nodeId → clusterId
    private Map<Integer, Integer> clusterSizes; // clusterId → nodeCount
}
```

- [x] **Step 2: Create ClusteringService**

Create `src/main/java/com/graphapp/service/ClusteringService.java`:

```java
package com.graphapp.service;

import com.graphapp.dto.ClusterResult;
import com.graphapp.model.Edge;
import com.graphapp.model.Graph;
import com.graphapp.model.Vertex;
import com.graphapp.repository.GraphRepository;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class ClusteringService {

    private final GraphRepository graphRepository;

    public ClusteringService(GraphRepository graphRepository) {
        this.graphRepository = graphRepository;
    }

    public ClusterResult cluster(Long graphId) {
        Graph graph = graphRepository.findById(graphId)
                .orElseThrow(() -> new RuntimeException("Graph not found: " + graphId));

        List<Vertex> vertices = graph.getVertices();
        List<Edge> edges = graph.getEdges();

        // Build adjacency with weights
        Map<Long, Map<Long, Double>> adj = new HashMap<>();
        for (Vertex v : vertices) {
            adj.put(v.getId(), new HashMap<>());
        }
        for (Edge e : edges) {
            long src = e.getSource().getId();
            long tgt = e.getTarget().getId();
            double weight = e.getWeight() != null ? e.getWeight() : 1.0;
            adj.get(src).put(tgt, weight);
            adj.get(tgt).put(src, weight);
        }

        // Agglomerative clustering using single-linkage distance
        // Distance = 1/weight (higher weight = closer)
        Map<Long, Integer> nodeClusters = new HashMap<>();
        int clusterCount = vertices.size();

        // Initialize: each node is its own cluster
        for (int i = 0; i < vertices.size(); i++) {
            nodeClusters.put(vertices.get(i).getId(), i);
        }

        // Merge closest clusters until we have ~sqrt(N) clusters
        int targetClusters = (int) Math.ceil(Math.sqrt(vertices.size()));
        while (clusterCount > targetClusters) {
            // Find closest pair of clusters
            double minDist = Double.MAX_VALUE;
            int mergeA = -1, mergeB = -1;

            Set<Integer> clusterIds = new HashSet<>(nodeClusters.values());
            List<Integer> clusterList = new ArrayList<>(clusterIds);

            for (int i = 0; i < clusterList.size(); i++) {
                for (int j = i + 1; j < clusterList.size(); j++) {
                    double dist = clusterDistance(clusterList.get(i), clusterList.get(j), nodeClusters, adj);
                    if (dist < minDist) {
                        minDist = dist;
                        mergeA = clusterList.get(i);
                        mergeB = clusterList.get(j);
                    }
                }
            }

            if (mergeA == -1) break;

            // Merge cluster B into A
            for (Map.Entry<Long, Integer> entry : nodeClusters.entrySet()) {
                if (entry.getValue() == mergeB) {
                    entry.setValue(mergeA);
                }
            }
            clusterCount--;
        }

        // Compute cluster sizes
        Map<Integer, Integer> clusterSizes = new HashMap<>();
        for (int cid : nodeClusters.values()) {
            clusterSizes.merge(cid, 1, Integer::sum);
        }

        return ClusterResult.builder()
                .graphId(graphId)
                .clusterCount(clusterCount)
                .nodeClusters(nodeClusters)
                .clusterSizes(clusterSizes)
                .build();
    }

    private double clusterDistance(int c1, int c2, Map<Long, Integer> nodeClusters,
                                   Map<Long, Map<Long, Double>> adj) {
        // Single-linkage: min distance between any node in c1 and any node in c2
        double minDist = Double.MAX_VALUE;
        for (Map.Entry<Long, Integer> e1 : nodeClusters.entrySet()) {
            if (e1.getValue() != c1) continue;
            Map<Long, Double> neighbors = adj.get(e1.getKey());
            if (neighbors == null) continue;
            for (Map.Entry<Long, Integer> e2 : nodeClusters.entrySet()) {
                if (e2.getValue() != c2) continue;
                Double w = neighbors.get(e2.getKey());
                if (w != null && w > 0) {
                    double dist = 1.0 / w;
                    if (dist < minDist) minDist = dist;
                }
            }
        }
        return minDist;
    }
}
```

- [x] **Step 3: Add endpoint to GraphController**

In `GraphController.java`, add:

```java
@PostMapping("/graphs/{id}/cluster")
public ResponseEntity<ClusterResult> clusterGraph(@PathVariable Long id) {
    ClusterResult result = clusteringService.cluster(id);
    return ResponseEntity.ok(result);
}
```

Inject `ClusteringService` in the controller constructor.

- [ ] **Step 4: Test the endpoint**

> ⚠️ **Blocked (environment):** No MySQL/Docker on this machine — `mvn spring-boot:run` cannot boot, so live curl verification is deferred. Code is verified via `mvnw.cmd test` (compiles; 97 tests run) + code review. Endpoint test required on a machine with the full stack.

- [x] **Step 5: Commit** — done in `705c708`

```bash
git add src/main/java/com/graphapp/service/ClusteringService.java src/main/java/com/graphapp/dto/ClusterResult.java src/main/java/com/graphapp/controller/GraphController.java
git commit -m "feat: add backend clustering service with agglomerative algorithm"
```

---

## Task 4: Frontend Cluster Rendering

**Files:**
- Modify: `frontend/src/components/GraphCanvas.jsx` — cluster visualization
- Modify: `frontend/src/pages/User/GraphViewer.jsx` — cluster toggle + API call
- Modify: `frontend/src/store/graphStore.js` — cluster state

**Interfaces:**
- Consumes: `ClusterResult` from backend
- Produces: cluster group rendering, expand/collapse interaction

- [x] **Step 1: Add cluster API call to graphStore.js**

In `graphStore.js`, add:

```javascript
clusterGraph: async (graphId) => {
  const response = await api.post(`/graphs/${graphId}/cluster`);
  set({ clusterResult: response.data });
  return response.data;
},
clearClusters: () => set({ clusterResult: null }),
```

Add `clusterResult: null` to initial state.

- [x] **Step 2: Add cluster toggle UI to GraphViewer.jsx**

In `GraphViewer.jsx`, add a toggle button in the toolbar area (near the layout dropdown):

```jsx
<button
  onClick={() => {
    if (clusterResult) {
      clearClusters();
    } else {
      clusterGraph(currentGraph.id);
    }
  }}
  className={`px-3 py-1 rounded text-sm ${clusterResult ? 'bg-purple-500 text-white' : 'bg-gray-700 text-gray-300'}`}
>
  {clusterResult ? 'Ungroup' : 'Cluster'}
</button>
```

- [x] **Step 3: Render clusters in GraphCanvas.jsx**

In `GraphCanvas.jsx`, when `clusterResult` is provided, modify the elements to show cluster grouping:

- Add a `clusterId` data field to each node element
- Style clustered nodes: add a colored border based on cluster ID
- Add cluster label overlays (compound nodes or background shapes)
- When a cluster has >5 nodes, show only the cluster representative (highest degree) and hide others

```javascript
// In elements useMemo, add clusterId to nodes:
if (clusterResult?.nodeClusters) {
  elements = elements.map(el => {
    if (el.data && clusterResult.nodeClusters[el.data.id]) {
      return { ...el, data: { ...el.data, clusterId: clusterResult.nodeClusters[el.data.id] } };
    }
    return el;
  });
}

// In stylesheet, add cluster border:
{
  selector: 'node[clusterId]',
  style: {
    'border-width': 3,
    'border-color': (ele) => CLUSTER_COLORS[ele.data('clusterId') % CLUSTER_COLORS.length],
  }
}
```

Define `CLUSTER_COLORS` as a palette of 10-15 distinct colors.

- [ ] **Step 4: Test manually**

> ⚠️ **Manual QA blocked (environment):** No MySQL/Docker on this machine — backend cannot boot, so live browser verification (cluster borders on 100+ node graphs) is deferred. Code is verified via `npm run build` + `npm run lint` (0 warnings) + code review. Manual check required on a machine with the full stack.

- [x] **Step 5: Commit** — done in `3a18fd4`

```bash
git add frontend/src/store/graphStore.js frontend/src/pages/User/GraphViewer.jsx frontend/src/components/GraphCanvas.jsx
git commit -m "feat: add frontend cluster visualization with toggle"
```

---

## Task 5: Integration Test + Final Verification

**Files:**
- Test: all modified files together

**Interfaces:**
- All tasks above must work together

- [x] **Step 1: Backend compile + test**

```bash
cd D:\graphappbackup\graphapp && mvnw.cmd test
```
Expected: All tests pass

- [x] **Step 2: Frontend build**

```bash
cd D:\graphappbackup\graphapp\frontend && npm run build
```
Expected: Build succeeds

- [ ] **Step 3: Full integration test**

> ⚠️ **Blocked (environment):** No MySQL/Docker on this machine — backend cannot boot, so the full-stack browser walkthrough (steps 3-8) is deferred. What WAS verified: `mvnw.cmd test` compiles + runs 97 tests (3 pre-existing env failures), `npm run build` ✅, `npm run lint` ✅ 0 warnings, every changed file reviewed line-by-line. Full integration walkthrough required on a machine with the full stack.

- [x] **Step 4: Commit final** — done in `705c708` (backend) + `3a18fd4` (frontend) + `da8fd9a` (plan/session state)

```bash
git add -A
git commit -m "feat: apply Paper 2 visualization techniques (metric sizing, centroid layout, clustering)"
```
