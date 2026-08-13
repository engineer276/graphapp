// Template and testcase examples for the Contributor "Create New Algorithm" form.
//
// Every template reads ONE canonical graph JSON object from stdin and writes ONE
// JSON line to stdout:
//   input:  {"vertices":[...],"edges":[{"from","to","weight"}],"source"?,"target"?}
// All 27 templates are verified against the admin SMOKE_INPUT graph in the Docker
// sandbox images (graph-sandbox-python/java/cpp). Output keys drive the User-side
// graph renderer: `path`/`order` -> START/VISIT/END steps, `mst`/`edges` -> ADD_EDGE.
//
// NOTE on expectedOutput: comparison is Jackson JsonNode.equals — whitespace is
// ignored, but 1 (IntNode) != 1.0 (DoubleNode). So templates must emit integral
// weights/dists WITHOUT a trailing `.0`. These expected outputs are the EXACT
// bytes produced by all three verified templates for the shared example input.

// --- canonical test-input shared by every category ---
export const EXAMPLE_INPUT = JSON.stringify({
  vertices: ['A', 'B', 'C'],
  edges: [
    { from: 'A', to: 'B', weight: 1 },
    { from: 'B', to: 'C', weight: 2 },
  ],
  source: 'A',
  target: 'C',
});

import shortestPathPy from './templates/python/shortest_path.py?raw';
import mstPy from './templates/python/mst.py?raw';
import traversalPy from './templates/python/traversal_bfs.py?raw';
import centralityPy from './templates/python/centrality.py?raw';
import cliquePy from './templates/python/clique.py?raw';
import graphColoringPy from './templates/python/graph_coloring.py?raw';
import communityPy from './templates/python/community.py?raw';
import clusteringPy from './templates/python/clustering.py?raw';
import otherPy from './templates/python/other.py?raw';
import constrainedClusteringPy from './templates/python/constrained_clustering.py?raw';

import shortestPathJava from './templates/java/shortest_path.java?raw';
import mstJava from './templates/java/mst.java?raw';
import traversalJava from './templates/java/traversal_bfs.java?raw';
import centralityJava from './templates/java/centrality.java?raw';
import cliqueJava from './templates/java/clique.java?raw';
import graphColoringJava from './templates/java/graph_coloring.java?raw';
import communityJava from './templates/java/community.java?raw';
import clusteringJava from './templates/java/clustering.java?raw';
import otherJava from './templates/java/other.java?raw';

import shortestPathCpp from './templates/cpp/shortest_path.cpp?raw';
import mstCpp from './templates/cpp/mst.cpp?raw';
import traversalCpp from './templates/cpp/traversal_bfs.cpp?raw';
import centralityCpp from './templates/cpp/centrality.cpp?raw';
import cliqueCpp from './templates/cpp/clique.cpp?raw';
import graphColoringCpp from './templates/cpp/graph_coloring.cpp?raw';
import communityCpp from './templates/cpp/community.cpp?raw';
import clusteringCpp from './templates/cpp/clustering.cpp?raw';
import otherCpp from './templates/cpp/other.cpp?raw';

export const TEMPLATES = {
  shortestPath: { PYTHON: shortestPathPy, JAVA: shortestPathJava, CPP: shortestPathCpp },
  mst: { PYTHON: mstPy, JAVA: mstJava, CPP: mstCpp },
  traversal: { PYTHON: traversalPy, JAVA: traversalJava, CPP: traversalCpp },
  centrality: { PYTHON: centralityPy, JAVA: centralityJava, CPP: centralityCpp },
  clique: { PYTHON: cliquePy, JAVA: cliqueJava, CPP: cliqueCpp },
  graphColoring: { PYTHON: graphColoringPy, JAVA: graphColoringJava, CPP: graphColoringCpp },
  community: { PYTHON: communityPy, JAVA: communityJava, CPP: communityCpp },
  clustering: { PYTHON: clusteringPy, JAVA: clusteringJava, CPP: clusteringCpp },
  other: { PYTHON: otherPy, JAVA: otherJava, CPP: otherCpp },
  constrainedClustering: { PYTHON: constrainedClusteringPy },
};

// --- per-category testcase: shared input + exact expected output (verified) ---
export const EXAMPLE_TEST_CASES = {
  'Shortest Path': {
    input: EXAMPLE_INPUT,
    expectedOutput: JSON.stringify({
      distances: { A: 0, B: 1, C: 3 },
      path: ['A', 'B', 'C'],
      source: 'A',
      target: 'C',
      totalWeight: 3,
    }),
  },
  'Minimum Spanning Tree': {
    input: EXAMPLE_INPUT,
    expectedOutput: JSON.stringify({
      mst: [
        { from: 'A', to: 'B', weight: 1 },
        { from: 'B', to: 'C', weight: 2 },
      ],
      edgesInMST: 2,
      totalWeight: 3,
    }),
  },
  Traversal: {
    input: EXAMPLE_INPUT,
    expectedOutput: JSON.stringify({
      path: ['A', 'B', 'C'],
      order: ['A', 'B', 'C'],
      levels: { A: 0, B: 1, C: 2 },
      source: 'A',
    }),
  },
  Centrality: {
    input: EXAMPLE_INPUT,
    expectedOutput: JSON.stringify({
      scores: { A: 0.5, B: 1, C: 0.5 },
      degrees: { A: 1, B: 2, C: 1 },
      maxVertex: 'B',
    }),
  },
  Clique: {
    input: EXAMPLE_INPUT,
    expectedOutput: JSON.stringify({
      maxClique: ['A', 'B'],
      size: 2,
      path: ['A', 'B'],
      allMaximalCliques: [['A', 'B'], ['B', 'C']],
    }),
  },
  'Graph Coloring': {
    input: EXAMPLE_INPUT,
    expectedOutput: JSON.stringify({
      colors: { A: 0, B: 1, C: 0 },
      numColors: 2,
    }),
  },
  'Community Detection': {
    input: EXAMPLE_INPUT,
    expectedOutput: JSON.stringify({
      labels: { A: 'B', B: 'B', C: 'B' },
      communities: { B: ['A', 'B', 'C'] },
      numCommunities: 1,
    }),
  },
  Clustering: {
    input: EXAMPLE_INPUT,
    expectedOutput: JSON.stringify({
      clusters: [['A', 'B', 'C']],
      numClusters: 1,
      sizes: [3],
    }),
  },
  'Constrained Clustering': {
    input: JSON.stringify({
      vertices: ['A', 'B', 'C', 'D', 'E'],
      edges: [
        { from: 'A', to: 'B' },
        { from: 'B', to: 'C' },
        { from: 'D', to: 'E' },
      ],
      mustLink: ['A,B'],
      cannotLink: ['A,D'],
    }),
    expectedOutput: JSON.stringify({
      clusters: { A: 'A', B: 'A', C: 'A', D: 'D', E: 'D' },
      numClusters: 2,
    }),
  },
  Other: {
    input: EXAMPLE_INPUT,
    expectedOutput: JSON.stringify({
      vertexCount: 3,
      edgeCount: 2,
      degrees: { A: 1, B: 2, C: 1 },
      maxDegree: 2,
      hubs: ['B'],
      totalWeight: 3,
    }),
  },
};

export const CATEGORY_TEMPLATE_KEY = {
  'Shortest Path': 'shortestPath',
  'Minimum Spanning Tree': 'mst',
  Traversal: 'traversal',
  Centrality: 'centrality',
  Clique: 'clique',
  'Graph Coloring': 'graphColoring',
  'Community Detection': 'community',
  Clustering: 'clustering',
  'Constrained Clustering': 'constrainedClustering',
  Other: 'other',
};