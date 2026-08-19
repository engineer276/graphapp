import React, { useCallback, useEffect, useMemo, useRef, useState, forwardRef, useImperativeHandle } from 'react';
import CytoscapeComponent from 'react-cytoscapejs';
import cytoscape from 'cytoscape';
import cytoscapeDagre from 'cytoscape-dagre';
import * as d3 from 'd3';
import { ZoomIn, ZoomOut, Maximize, Hand } from 'lucide-react';
import { pagerankColor, pagerankNodeSize, PAGERANK_NODE_MIN, PAGERANK_NODE_MAX } from '../utils/pagerank';

/* =======================
   Algorithm Colors
======================= */
const ALGORITHM_COLORS = {
  Dijkstra: { primary: '#3b82f6', light: '#93c5fd', dark: '#1e40af' },
  'Bellman-Ford': { primary: '#10b981', light: '#6ee7b7', dark: '#047857' },
  'A*': { primary: '#8b5cf6', light: '#c4b5fd', dark: '#6d28d9' },
  Kruskal: { primary: '#f59e0b', light: '#fde68a', dark: '#d97706' },
  Prim: { primary: '#ef4444', light: '#fca5a5', dark: '#dc2626' },
  PageRank: { primary: '#ea580c', light: '#fdba74', dark: '#9a3412' },
  default: { primary: '#2563eb', light: '#93c5fd', dark: '#1e3a8a' }
};

// Distinct color for DFS backtracking steps ("quay lui") — matches ResultsViewer purple
const BACKTRACK_COLOR = { primary: '#a855f7', light: '#d8b4fe', dark: '#7e22ce' };

const edgeKey = (a, b, directed = false) => directed
  ? `${String(a)}-->${String(b)}`
  : [String(a), String(b)].sort().join('--');

const LAYOUTS = ['cose', 'breadthfirst', 'circle', 'concentric', 'grid', 'dagre'];

const CLUSTER_COLORS = [
  '#f43f5e', '#8b5cf6', '#3b82f6', '#10b981', '#f59e0b',
  '#ec4899', '#6366f1', '#14b8a6', '#f97316', '#a855f7',
  '#06b6d4', '#84cc16', '#ef4444', '#22d3ee', '#e879f9',
];

const buildLayout = (name) => {
  const base = { padding: 50, animate: false, fit: true, nodeDimensionsIncludeLabels: true };
  switch (name) {
    case 'breadthfirst':
      return { ...base, name: 'breadthfirst', directed: true, spacingFactor: 1.5 };
    case 'circle':
      return { ...base, name: 'circle', spacingFactor: 1.3 };
    case 'concentric':
      return { ...base, name: 'concentric', minNodeSpacing: 60, spacingFactor: 1.5 };
    case 'grid':
      return { ...base, name: 'grid', avoidOverlap: true, spacingFactor: 1.2 };
    case 'dagre':
      return { ...base, name: 'dagre', rankDir: 'TB', spacingFactor: 1.2, nodeSep: 70, edgeSep: 30, rankSep: 90 };
    case 'cose':
    default:
      return {
        ...base,
        name: 'cose',
        nodeRepulsion: 40000,
        idealEdgeLength: 200,
        nodeSeparation: 60,
        edgeSeparation: 40,
        spacingFactor: 1.5,
        randomize: true,
        animate: false,
        nodeOverlap: 2000,
        numIter: 2000,
      };
  }
};

const getDefaultLayout = (graphType) => {
  const map = {
    TREE: 'breadthfirst',
    GRID: 'grid',
    COMPLETE: 'circle',
    RANDOM: 'cose'
  };
  return map[graphType] || 'cose';
};

const GraphCanvas = forwardRef(({
  graph,
  highlightPath = [],
  highlightEdges = [],
  mstEdges = [],
  steps = [],
  currentStep = -1,
  algorithmName,
  visualizationType,
  accentColor,
  layout = 'cose',
  onCyReady,
  isPreview = false,
  nodeScores,
  nodeColors,
  nodeMetric,
  metricMin,
  metricMax,
  clusterResult,
}, ref) => {
  const containerRef = useRef();
  const cyRef = useRef(null);
  const overlayRef = useRef();
  const drawRef = useRef(null);
  const [cyReady, setCyReady] = useState(false);
  const [dragMode, setDragMode] = useState(true);
  const dagreRegistered = useRef(false);
  const indexToIdMapRef = useRef(new Map());
  const [tooltip, setTooltip] = useState({ visible: false, content: '', x: 0, y: 0 });
  useEffect(() => {
    if (!dagreRegistered.current) {
      cytoscape.use(cytoscapeDagre);
      dagreRegistered.current = true;
    }
  }, []);

  // Build index → vertex ID map whenever graph changes
  useEffect(() => {
    if (graph) {
      const map = new Map();
      graph.vertices.forEach((v, i) => map.set(i, String(v.label ?? v.id)));
      indexToIdMapRef.current = map;
    }
  }, [graph]);

  const colors = useMemo(() => accentColor
    ? { primary: accentColor, light: accentColor, dark: accentColor }
    : (ALGORITHM_COLORS[algorithmName] || ALGORITHM_COLORS.default),
  [accentColor, algorithmName]);

  const elements = useMemo(() => {
    if (!graph) return [];
    const isDirected = graph?.type === 'DIRECTED';
    const vertexIndexMap = new Map();
    // Build nodes first (no degree yet)
    const nodes = graph.vertices.map((v, i) => {
      const id = String(v.label ?? v.id);
      vertexIndexMap.set(id, i);
      return { data: { id, label: id, index: i } };
    });
    const edges = graph.edges.map(e => {
      const s = String(e.source ?? e.from);
      const t = String(e.target ?? e.to);
      return { data: { id: edgeKey(s, t, isDirected), source: s, target: t, weight: e.weight ?? 1, sourceIndex: vertexIndexMap.get(s), targetIndex: vertexIndexMap.get(t) } };
    });
    // Compute degree = count of incident edges per vertex (matches Cytoscape connectedEdges() semantics)
    const degreeMap = new Map();
    graph.vertices.forEach(v => degreeMap.set(String(v.label ?? v.id), 0));
    graph.edges.forEach(e => {
      const s = String(e.source ?? e.from);
      const t = String(e.target ?? e.to);
      degreeMap.set(s, (degreeMap.get(s) ?? 0) + 1);
      degreeMap.set(t, (degreeMap.get(t) ?? 0) + 1);
    });
    nodes.forEach(n => { n.data.degree = degreeMap.get(n.data.id) ?? 0; });
    return [...nodes, ...edges];
  }, [graph]);

  const maxWeight = useMemo(() => {
    if (!graph?.edges?.length) return 1;
    return Math.max(...graph.edges.map(e => e.weight ?? 1));
  }, [graph]);

  const degreeRange = useMemo(() => {
    const degs = elements.filter(e => e.data.degree !== undefined).map(e => e.data.degree);
    if (degs.length === 0) return { min: 0, max: 0 };
    return { min: Math.min(...degs), max: Math.max(...degs) };
  }, [elements]);

  // ponytail: memoize stylesheet — plain array caused new reference every render,
  // triggering CytoscapeComponent cy.style().update() which overwrote inline
  // styles set by applyHighlights for transitioned properties.
  const stylesheet = useMemo(() => [
    {
      selector: 'node',
      style: {
        'background-color': '#6366f1',
        'background-gradient-direction': 'to-bottom-right',
        'background-gradient-stop-colors': '#818cf8 #4f46e5',
        'label': 'data(label)',
        'color': '#fff',
        'font-weight': 'bold',
        'font-size': '12px',
        'text-valign': 'center',
        'text-halign': 'center',
        'width': degreeRange.min === degreeRange.max ? 36 : `mapData(degree, ${degreeRange.min}, ${degreeRange.max}, 30, 60)`,
        'height': degreeRange.min === degreeRange.max ? 36 : `mapData(degree, ${degreeRange.min}, ${degreeRange.max}, 30, 60)`,
        'border-width': 2,
        'border-color': '#4338ca',
        'text-outline-width': 2,
        'text-outline-color': '#4f46e5',
        'overlay-padding': '6px',
        'transition-property': 'background-color, border-color',
        'transition-duration': '0.3s'
      }
    },
    {
      selector: 'edge',
      style: {
        'width': maxWeight <= 1 ? 2 : `mapData(weight, 1, ${maxWeight}, 1, 8)`,
        'line-color': '#94a3b8',
        'opacity': 0.7,
        'curve-style': 'bezier',
        'control-point-step-size': 60,
        'label': 'data(weight)',
        'font-size': '11px',
        'font-weight': '500',
        'color': '#475569',
        'text-background-color': '#f8fafc',
        'text-background-opacity': 0.8,
        'text-background-padding': '2px',
        'text-rotation': 'autorotate',
        'transition-property': 'line-color, opacity',
        'transition-duration': '0.3s'
      }
    }
  ], [degreeRange, maxWeight]);

  const cyLayout = useMemo(() => buildLayout(LAYOUTS.includes(layout) ? layout : 'cose'), [layout]);

  /* =======================
      PageRank score domain (shared ramp)
  ======================= */
  const scoreDomain = useMemo(() => {
    if (!nodeScores) return null;
    const values = Object.values(nodeScores)
      .map(s => s?.score)
      .filter(v => typeof v === 'number');
    if (values.length === 0) return null;
    return { min: Math.min(...values), max: Math.max(...values) };
  }, [nodeScores]);

  /* =======================
      Highlight application
  ======================= */
  // FINAL_PATH reveal: extra frame beyond `steps` (GraphViewer totalSteps = steps.length + 1)
  const isPathReveal = visualizationType === 'FINAL_PATH' && steps.length > 0 && currentStep === steps.length;

  const applyHighlights = useCallback(() => {
    const cy = cyRef.current;
    if (!cy || cy.elements().length === 0) return;
    const isDirected = graph?.type === 'DIRECTED';

    const hlNodes = new Set(highlightPath.map(String));
    const hlEdgeKeys = new Set([
      ...highlightEdges.map(String),
      ...mstEdges.map(e => edgeKey(e.from, e.to, isDirected))
    ]);

    const isTraversal = visualizationType === 'TRAVERSAL_TRAIL';
    const visitedNodes = new Set();
    const visitedEdgeKeys = new Set();
    const currentNodeIds = new Set();
    const backtrackNodes = new Set();
    const backtrackEdgeKeys = new Set();

    // BFS/DFS: accumulate visited trail + mark current/backtracking nodes distinctly
    if ((isTraversal || visualizationType === 'COLORING_ASSIGNMENT' || visualizationType === 'COMMUNITY_CLUSTER') && currentStep >= 0 && currentStep < steps.length) {
      for (let i = 0; i <= currentStep; i++) {
        const s = steps[i];
        if (!s) continue;
        const fromId = s.fromNodeId ? String(s.fromNodeId) : null;
        const toId = s.toNodeId ? String(s.toNodeId) : null;
        if (s.type === 'BACKTRACK') {
          if (i === currentStep) {
            if (s.nodeId) backtrackNodes.add(String(s.nodeId));
            if (fromId) backtrackNodes.add(fromId);
            if (toId) backtrackNodes.add(toId);
            if (fromId && toId) {
              backtrackEdgeKeys.add(edgeKey(fromId, toId, isDirected));
              if (isDirected) backtrackEdgeKeys.add(edgeKey(toId, fromId, isDirected));
            }
          }
          continue;
        }
        const visitedId = s.nodeId ? String(s.nodeId) : toId;
        if (visitedId) visitedNodes.add(visitedId);
        if (i === currentStep && visitedId) currentNodeIds.add(visitedId);
        if (fromId && toId) {
          visitedEdgeKeys.add(edgeKey(fromId, toId, isDirected));
          if (isDirected) visitedEdgeKeys.add(edgeKey(toId, fromId, isDirected));
        }
      }
    }

    // Generic step highlighting (AlgorithmStep[])
    if (currentStep >= 0 && currentStep < steps.length) {
      const step = steps[currentStep];
      const nodeId = step.nodeId ? String(step.nodeId) : null;
      const fromId = step.fromNodeId ? String(step.fromNodeId) : null;
      const toId = step.toNodeId ? String(step.toNodeId) : null;
      if (nodeId) hlNodes.add(nodeId);
      if (fromId && toId) hlEdgeKeys.add(edgeKey(fromId, toId, isDirected));
      if (step.data && Array.isArray(step.data.edgeKeys)) {
        step.data.edgeKeys.forEach(k => hlEdgeKeys.add(String(k)));
      }
      if (step.data && Array.isArray(step.data.nodeIds)) {
        step.data.nodeIds.forEach(n => hlNodes.add(String(n)));
      }
      // Index-based highlighting (Task 21)
      const idxMap = indexToIdMapRef.current;
      if (step.data && Array.isArray(step.data.nodeIndices)) {
        step.data.nodeIndices.forEach(idx => {
          const id = idxMap.get(idx);
          if (id) hlNodes.add(id);
        });
      }
      if (step.data && Array.isArray(step.data.edgeIndices)) {
        step.data.edgeIndices.forEach(([srcIdx, tgtIdx]) => {
          const srcId = idxMap.get(srcIdx);
          const tgtId = idxMap.get(tgtIdx);
          if (srcId && tgtId) hlEdgeKeys.add(edgeKey(srcId, tgtId, isDirected));
        });
      }
    }

    cy.nodes().forEach(n => {
      const id = n.id();
      n.style({ 'opacity': isPathReveal && !hlNodes.has(id) ? 0.35 : 1 });
      const isCP = n.data('constraintData')?.domain;
      if (isPathReveal && hlNodes.has(id)) {
        n.style({
          'background-color': colors.primary,
          'border-color': '#ffffff',
          'border-width': 6
        });
      } else if (nodeScores && scoreDomain) {
        const entry = nodeScores[id];
        const score = typeof entry?.score === 'number'
          ? entry.score
          : (scoreDomain.min + scoreDomain.max) / 2; // missing entry → mid-ramp, never indigo
        const size = pagerankNodeSize(score, scoreDomain.min, scoreDomain.max);
        n.style({
          'background-color': pagerankColor(score, scoreDomain.min, scoreDomain.max),
          'border-color': '#9a3412',
          'border-width': 2 + ((size - PAGERANK_NODE_MIN) / (PAGERANK_NODE_MAX - PAGERANK_NODE_MIN)) * 3,
          'width': size,
          'height': size,
          'text-outline-color': '#7c2d12'
        });
      } else if (visualizationType === 'FINAL_SUBGRAPH' && hlNodes.has(id)) {
        n.style({
          'background-color': '#e11d48',
          'border-color': '#9f1239',
          'border-width': 5
        });
      } else if (backtrackNodes.has(id)) {
        n.style({
          'background-color': BACKTRACK_COLOR.primary,
          'border-color': BACKTRACK_COLOR.dark,
          'border-width': 4
        });
      } else if (nodeColors && nodeColors[id]) {
        // Graph Coloring: fill with assigned color; thicker border on the step being applied now
        n.style({
          'background-color': nodeColors[id],
          'border-color': currentNodeIds.has(id) ? '#111827' : '#374151',
          'border-width': currentNodeIds.has(id) ? 5 : 3
        });
      } else if (currentNodeIds.has(id) || hlNodes.has(id)) {
        n.style({
          'background-color': colors.primary,
          'border-color': colors.dark,
          'border-width': 4
        });
      } else if (visitedNodes.has(id)) {
        n.style({
          'background-color': colors.light,
          'border-color': colors.primary,
          'border-width': 3
        });
      } else if (isCP) {
        n.style({
          'background-color': '#A78BFA',
          'border-color': '#7C3AED',
          'border-width': 2
        });
      } else {
        const clusterId = clusterResult?.nodeClusters?.[id];
        n.style({
          'background-color': '#6366f1',
          'border-color': clusterId != null ? CLUSTER_COLORS[clusterId % CLUSTER_COLORS.length] : '#4338ca',
          'border-width': clusterId != null ? 4 : 2
        });
      }
    });

    if (nodeMetric && metricMax !== metricMin) {
      cy.nodes().forEach(n => {
        const label = n.data('label');
        const v = nodeMetric[label];
        if (v != null) {
          const size = 20 + ((v - metricMin) / (metricMax - metricMin)) * 50;
          n.style({ 'width': size, 'height': size });
        }
      });
    }

    cy.edges().forEach(e => {
      const id = e.id();
      if (isPathReveal && hlEdgeKeys.has(id)) {
        e.style({ 'line-color': colors.primary, 'width': 7, 'opacity': 1, 'line-style': 'solid' });
      } else if (isPathReveal) {
        e.style({ 'opacity': 0.3 });
      } else if (visualizationType === 'FINAL_SUBGRAPH' && hlEdgeKeys.has(id)) {
        e.style({ 'line-color': '#e11d48', 'width': 5, 'opacity': 1, 'line-style': 'solid' });
      } else if (backtrackEdgeKeys.has(id)) {
        e.style({ 'line-color': BACKTRACK_COLOR.primary, 'width': 5, 'opacity': 1 });
      } else if (hlEdgeKeys.has(id)) {
        e.style({ 'line-color': colors.primary, 'width': 5, 'opacity': 1 });
      } else if (visitedEdgeKeys.has(id)) {
        e.style({ 'line-color': colors.primary, 'width': 3.5, 'opacity': 0.75 });
      } else {
        e.style({ 'line-color': '#94a3b8', 'opacity': 0.7 });
      }
    });
  }, [highlightPath, highlightEdges, mstEdges, steps, currentStep, isPathReveal, colors, visualizationType, graph, nodeScores, nodeColors, scoreDomain, nodeMetric, metricMin, metricMax, clusterResult]);

  /* =======================
      D3 overlay (glow)
  ======================= */
  drawRef.current = () => {
    const cy = cyRef.current;
    const svg = d3.select(overlayRef.current);
    svg.selectAll('*').remove();
    if (!cy || cy.elements().length === 0) return;
    const isDirected = graph?.type === 'DIRECTED';

    const hlNodes = new Set(highlightPath.map(String));
    const hlEdgeKeys = new Set([
      ...highlightEdges.map(String),
      ...mstEdges.map(e => edgeKey(e.from, e.to, isDirected))
    ]);

    if (currentStep >= 0 && currentStep < steps.length) {
      const step = steps[currentStep];
      const fromId = step.fromNodeId ? String(step.fromNodeId) : null;
      const toId = step.toNodeId ? String(step.toNodeId) : null;
      if (fromId && toId) hlEdgeKeys.add(edgeKey(fromId, toId, isDirected));
      if (step.data && Array.isArray(step.data.edgeKeys)) {
        step.data.edgeKeys.forEach(k => hlEdgeKeys.add(String(k)));
      }
    }

    // BFS/DFS: keep the graph still — static highlighting only, no overlay animation
    if (visualizationType === 'TRAVERSAL_TRAIL') return;

    // Graph Coloring / Louvain: pulse the vertex being assigned / backtracked at the current step
    if ((visualizationType === 'COLORING_ASSIGNMENT' || visualizationType === 'COMMUNITY_CLUSTER') && currentStep >= 0 && currentStep < steps.length) {
      const step = steps[currentStep];
      if (step?.nodeId) {
        const n = cy.getElementById(String(step.nodeId));
        if (n && n.length) {
          const pos = n.renderedPosition();
          const fill = step.type === 'BACKTRACK'
            ? BACKTRACK_COLOR.primary
            : (nodeColors && nodeColors[String(step.nodeId)]) || colors.primary;
          svg.append('circle')
            .attr('cx', pos.x).attr('cy', pos.y)
            .attr('r', 22)
            .attr('fill', fill)
            .attr('fill-opacity', 0.35)
            .transition().duration(400)
            .attr('r', 30)
            .attr('fill-opacity', 0.05);
        }
      }
    }

    // FINAL_PATH reveal: pulse glow ring on every path node
    if (isPathReveal) {
      hlNodes.forEach(nodeId => {
        const n = cy.getElementById(nodeId);
        if (n && n.length) {
          const pos = n.renderedPosition();
          svg.append('circle')
            .attr('cx', pos.x).attr('cy', pos.y)
            .attr('r', 22)
            .attr('fill', colors.primary)
            .attr('fill-opacity', 0.35)
            .transition().duration(400)
            .attr('r', 30)
            .attr('fill-opacity', 0.05);
        }
      });
    }

    cy.edges().forEach(edge => {
      if (!hlEdgeKeys.has(edge.id())) return;
      const p1 = edge.source().renderedPosition();
      const p2 = edge.target().renderedPosition();
      svg.append('line')
        .attr('x1', p1.x).attr('y1', p1.y)
        .attr('x2', p2.x).attr('y2', p2.y)
        .attr('class', 'traversal-glow')
        .attr('stroke', colors.primary)
        .attr('stroke-width', isPathReveal ? 8 : 5)
        .attr('stroke-opacity', 0)
        .transition().duration(400)
        .attr('stroke-opacity', isPathReveal ? 0.9 : 0.8);
    });

    // D3 step-by-step: node indices → glow circles (Task 22)
    const idxMap = indexToIdMapRef.current;
    if (currentStep >= 0 && currentStep < steps.length) {
      const step = steps[currentStep];
      if (step.data && Array.isArray(step.data.nodeIndices)) {
        step.data.nodeIndices.forEach(idx => {
          const nodeId = idxMap.get(idx);
          if (nodeId) {
            const n = cy.getElementById(nodeId);
            if (n && n.length) {
              const pos = n.renderedPosition();
              svg.append('circle')
                .attr('cx', pos.x).attr('cy', pos.y)
                .attr('r', 20)
                .attr('fill', colors.primary)
                .attr('fill-opacity', 0.3)
                .transition().duration(400)
                .attr('r', 25).attr('fill-opacity', 0.1);
            }
          }
        });
      }
      if (step.data && Array.isArray(step.data.edgeIndices)) {
        step.data.edgeIndices.forEach(([srcIdx, tgtIdx]) => {
          const srcId = idxMap.get(srcIdx);
          const tgtId = idxMap.get(tgtIdx);
          if (srcId && tgtId) {
            const srcNode = cy.getElementById(srcId);
            const tgtNode = cy.getElementById(tgtId);
            if (srcNode && srcNode.length && tgtNode && tgtNode.length) {
              const p1 = srcNode.renderedPosition();
              const p2 = tgtNode.renderedPosition();
              svg.append('line')
                .attr('x1', p1.x).attr('y1', p1.y)
                .attr('x2', p2.x).attr('y2', p2.y)
                .attr('class', 'traversal-glow')
                .attr('stroke', colors.primary)
                .attr('stroke-width', 5)
                .attr('stroke-opacity', 0)
                .transition().duration(400)
                .attr('stroke-opacity', 0.8);
            }
          }
        });
      }
    }

    const pts = highlightPath
      .map(id => cy.getElementById(id))
      .filter(n => n && n.length)
      .map(n => n.renderedPosition());

    if (currentStep >= 0 && currentStep < steps.length && steps[currentStep].nodeId) {
      const n = cy.getElementById(String(steps[currentStep].nodeId));
      if (n && n.length) pts.push(n.renderedPosition());
    }

    // Bellman-Ford ITERATION steps carry unrelated vertices — a connecting polyline would zigzag;
    // FINAL_SUBGRAPH tree nodes are already edge-highlighted, the polyline adds nothing
    const isIterationStep = currentStep >= 0 && currentStep < steps.length && steps[currentStep]?.type === 'ITERATION';
    if (pts.length > 1 && !isIterationStep && visualizationType !== 'FINAL_SUBGRAPH') {
      const d = pts
        .map((p, i) => (i === 0 ? `M${p.x},${p.y}` : `L${p.x},${p.y}`))
        .join(' ');
      svg.append('path')
        .attr('d', d)
        .attr('class', 'traversal-glow')
        .attr('stroke', colors.primary)
        .attr('stroke-width', 4);
    }
  };

  /* =======================
     Cytoscape lifecycle
  ======================= */
  useEffect(() => {
    const cy = cyRef.current;
    if (!cyReady || !cy) return;

    const handler = () => drawRef.current && drawRef.current();
    cy.on('render', handler);
    cy.on('layoutstop', handler);

    // Apply initial highlights and render
    applyHighlights();
    handler();

    /* =======================
       Tooltip handlers
    ======================= */
    const onNodeOver = (evt) => {
      const node = evt.target;
      const label = node.data('label');
      const pos = node.renderedPosition();
      const degree = node.connectedEdges().length;
      const entry = nodeScores && nodeScores[label];
      const cd = node.data('constraintData');
      let content = `${label}  •  Degree: ${degree}`;
      if (entry && typeof entry.score === 'number') {
        content += `  •  Score: ${entry.score.toFixed(4)}  •  Rank: #${entry.rank}`;
      }
      if (cd?.domain) {
        content += `  •  Domain: [${cd.domain.join(', ')}]`;
      }
      setTooltip({ visible: true, content, x: pos.x, y: pos.y });
    };
    const onNodeOut = () => setTooltip(t => (t.visible ? { visible: false, content: '', x: 0, y: 0 } : t));
    const onEdgeOver = (evt) => {
      const edge = evt.target();
      const { source, target, weight, constraintData } = edge.data();
      const pos = edge.midpoint();
      let content = `${source} → ${target}  •  Weight: ${weight}`;
      if (constraintData?.type) {
        content += `  •  Constraint: ${constraintData.type}`;
      }
      setTooltip({ visible: true, content, x: pos.x, y: pos.y });
    };
    const onEdgeOut = () => setTooltip(t => (t.visible ? { visible: false, content: '', x: 0, y: 0 } : t));

    cy.on('mouseover', 'node', onNodeOver);
    cy.on('mouseout', 'node', onNodeOut);
    cy.on('mouseover', 'edge', onEdgeOver);
    cy.on('mouseout', 'edge', onEdgeOut);

    return () => {
      cy.off('render', handler);
      cy.off('layoutstop', handler);
      cy.off('mouseover', 'node', onNodeOver);
      cy.off('mouseout', 'node', onNodeOut);
      cy.off('mouseover', 'edge', onEdgeOver);
      cy.off('mouseout', 'edge', onEdgeOut);
    };
  }, [cyReady, applyHighlights, nodeScores]);

  /* =======================
     Floating controls
  ======================= */
  const zoomIn = () => cyRef.current && cyRef.current.zoom(cyRef.current.zoom() * 1.3);
  const zoomOut = () => cyRef.current && cyRef.current.zoom(cyRef.current.zoom() * 0.77);
  const resetView = () => cyRef.current && cyRef.current.fit(cyRef.current.elements(), 50);
  const toggleDrag = () => {
    const cy = cyRef.current;
    if (!cy) return;
    const next = !dragMode;
    cy.nodes().draggable(next);
    setDragMode(next);
  };

  /* =======================
      Imperative handle (fitGraph)
  ======================= */
  useImperativeHandle(ref, () => ({
    fitGraph: () => {
      const cy = cyRef.current;
      if (cy) cy.fit(undefined, 50);
    }
  }), []);

  // Re-run layout + auto-fit whenever the graph instance changes (new graph loaded),
  // so nodes never stay clumped in a corner from the previous layout.
  useEffect(() => {
    const cy = cyRef.current;
    if (!cyReady || !cy || !graph) return;
    const lay = cy.layout(cyLayout);
    lay.run();
    lay.one('layoutstop', () => cy.fit(undefined, 50));
  }, [graph, cyReady, cyLayout]);

  if (!graph) return null;

  return (
    <div ref={containerRef} className="canvas-card">
      {isPreview && (
        <div className="absolute top-3 left-3 z-10">
          <span className="inline-flex items-center gap-1 px-2 py-1 text-xs font-bold text-amber-700 bg-amber-100 border border-amber-300 rounded-full">
            <svg className="w-3 h-3" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
              <path strokeLinecap="round" strokeLinejoin="round" d="M15 12a3 3 0 11-6 0 3 3 0 016 0z" />
              <path strokeLinecap="round" strokeLinejoin="round" d="M2.458 12C3.732 7.943 7.523 5 12 5c4.478 0 8.268 2.943 9.542 7-1.274 4.057-5.064 7-9.542 7-4.477 0-8.268-2.943-9.542-7z" />
            </svg>
            PREVIEW
          </span>
        </div>
      )}
      <div className="relative w-full" style={{ minHeight: 500, height: 500 }}>
        <CytoscapeComponent
          elements={elements}
          stylesheet={stylesheet}
          layout={cyLayout}
          cy={(cy) => {
            // Patch: prevent null renderer crash in endBatch during RAF callbacks
            const origEndBatch = cy.endBatch.bind(cy);
            cy.endBatch = function() {
              // If renderer is null (race with RAF), just skip the notification
              if (this._private && !this._private.renderer) {
                this._private.batchCount = 0;
                this._private.batchNotifications = {};
                return this;
              }
              return origEndBatch();
            };
            // Patch: prevent null renderer crash in headless() during boundingBox calculation in layout fit
            const origHeadless = cy.headless.bind(cy);
            cy.headless = function() {
              if (this._private && !this._private.renderer) return true;
              return origHeadless();
            };
            cyRef.current = cy;
            setCyReady(true);
            if (onCyReady) onCyReady(cy);
          }}
          style={{ width: '100%', height: '100%' }}
        />

        <svg ref={overlayRef} className="absolute inset-0 w-full h-full pointer-events-none" style={{ pointerEvents: 'none' }} />

        {/* Tooltip */}
        {tooltip.visible && (
          <div
            className="absolute z-30 px-3 py-2 text-xs font-semibold text-white bg-gray-900/90 backdrop-blur rounded-lg shadow-lg pointer-events-none whitespace-nowrap"
            style={{
              left: tooltip.x,
              top: tooltip.y,
              transform: 'translate(-50%, calc(-100% - 12px))'
            }}
          >
            {tooltip.content}
          </div>
        )}

        <div className="absolute top-3 right-3 flex flex-col gap-2">
          <button onClick={zoomIn} className="btn-secondary w-9 h-9 flex items-center justify-center !p-0" title="Zoom in">
            <ZoomIn className="w-4 h-4" />
          </button>
          <button onClick={zoomOut} className="btn-secondary w-9 h-9 flex items-center justify-center !p-0" title="Zoom out">
            <ZoomOut className="w-4 h-4" />
          </button>
          <button onClick={resetView} className="btn-secondary w-9 h-9 flex items-center justify-center !p-0" title="Reset view">
            <Maximize className="w-4 h-4" />
          </button>
          <button
            onClick={toggleDrag}
            className={`w-9 h-9 flex items-center justify-center !p-0 rounded-lg transition-colors ${
              dragMode ? 'bg-primary-600 text-white' : 'bg-gray-200 text-gray-800'
            }`}
            title="Toggle drag mode"
          >
            <Hand className="w-4 h-4" />
          </button>
        </div>
      </div>
    </div>
  );
});

GraphCanvas.displayName = 'GraphCanvas';
export default GraphCanvas;
export { LAYOUTS, buildLayout, getDefaultLayout };
