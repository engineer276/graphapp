# Graph Clustering Service Design

## Goal
Add agglomerative hierarchical clustering for large graphs (>500 nodes). Groups nodes into clusters using edge weights as distance, returning cluster assignments per node.

## Approach
Single-linkage agglomerative clustering. Each node starts as its own cluster. Iteratively merge the two closest clusters (minimum inter-cluster distance) until target cluster count is reached.

## Components

### 1. ClusterResult DTO
`src/main/java/com/graphapp/dto/ClusterResult.java`
- `graphId` (Long) — source graph
- `clusterCount` (int) — final number of clusters
- `nodeClusters` (Map<Long, Integer>) — node ID → cluster ID
- `clusterSizes` (Map<Integer, Integer>) — cluster ID → member count

### 2. ClusteringService
`src/main/java/com/graphapp/service/ClusteringService.java`
- Injects `GraphRepository`
- Builds adjacency map from edges: `Map<Long, Map<Long, Double>>`
- Distance metric: `1.0 / weight` (inverse of edge weight)
- Target clusters: `ceil(sqrt(N))` where N = vertex count
- Merges closest cluster pair each iteration until target reached
- Weight=0 edges treated as disconnected (infinite distance, skipped)

### 3. Controller Endpoint
Added to existing `GraphController`:
- `POST /api/user/graphs/{id}/cluster` — returns `ClusterResult`
- Inherits `@PreAuthorize("hasRole('USER')")` from controller class

## Edge Cases
- Graph not found: throws `RuntimeException("Graph not found: " + graphId)`
- Disconnected nodes: no edge → infinite distance, each stays in own cluster until forced merge
- Weight=0 edges: skipped (would cause division by zero)
- Graph with <2 vertices: returns single cluster
- Already has ≤√N clusters: returns as-is

## Complexity
- O(N²) per merge iteration × O(N) iterations = O(N³) worst case
- Acceptable for graphs up to ~5000 nodes; beyond that consider optimized implementations (e.g., JGraphT's built-in clustering)
