import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import CytoscapeComponent from 'react-cytoscapejs';
import * as d3 from 'd3';
import { ZoomIn, ZoomOut, Maximize, Hand } from 'lucide-react';

/* =======================
   Algorithm Colors
======================= */
const ALGORITHM_COLORS = {
  Dijkstra: { primary: '#3b82f6', light: '#93c5fd', dark: '#1e40af' },
  'Bellman-Ford': { primary: '#10b981', light: '#6ee7b7', dark: '#047857' },
  'A*': { primary: '#8b5cf6', light: '#c4b5fd', dark: '#6d28d9' },
  Kruskal: { primary: '#f59e0b', light: '#fde68a', dark: '#d97706' },
  Prim: { primary: '#ef4444', light: '#fca5a5', dark: '#dc2626' },
  default: { primary: '#2563eb', light: '#93c5fd', dark: '#1e3a8a' }
};

const edgeKey = (a, b) => [String(a), String(b)].sort().join('--');

const LAYOUTS = ['cose', 'breadthfirst', 'circle', 'concentric', 'grid', 'dagre'];

const buildLayout = (name) => {
  const base = { animate: true, animationDuration: 600, padding: 40 };
  switch (name) {
    case 'breadthfirst':
      return { ...base, name: 'breadthfirst', directed: true, spacingFactor: 1.2 };
    case 'circle':
      return { ...base, name: 'circle' };
    case 'concentric':
      return { ...base, name: 'concentric', minNodeSpacing: 40, spacingFactor: 1.4 };
    case 'grid':
      return { ...base, name: 'grid', avoidOverlap: true };
    case 'dagre':
      return { ...base, name: 'dagre', rankDir: 'TB', spacingFactor: 1.2 };
    case 'cose':
    default:
      return { ...base, name: 'cose', nodeRepulsion: 8000, idealEdgeLength: 120 };
  }
};

const GraphCanvas = ({
  graph,
  highlightPath = [],
  highlightEdges = [],
  mstEdges = [],
  steps = [],
  currentStep = -1,
  algorithmName,
  accentColor,
  layout = 'cose',
  onCyReady
}) => {
  const containerRef = useRef();
  const cyRef = useRef(null);
  const overlayRef = useRef();
  const drawRef = useRef(null);
  const [cyReady, setCyReady] = useState(false);
  const [dragMode, setDragMode] = useState(true);

  const colors = accentColor
    ? { primary: accentColor, light: accentColor, dark: accentColor }
    : (ALGORITHM_COLORS[algorithmName] || ALGORITHM_COLORS.default);

  const elements = useMemo(() => {
    if (!graph) return [];
    const nodes = graph.vertices.map(v => {
      const id = String(v.label ?? v.id);
      return { data: { id, label: id } };
    });
    const edges = graph.edges.map(e => {
      const s = String(e.source ?? e.from);
      const t = String(e.target ?? e.to);
      return { data: { id: edgeKey(s, t), source: s, target: t, weight: e.weight ?? 1 } };
    });
    return [...nodes, ...edges];
  }, [graph]);

  const stylesheet = [
    {
      selector: 'node',
      style: {
        'background-color': '#60a5fa',
        'label': 'data(label)',
        'color': '#fff',
        'font-weight': 'bold',
        'font-size': '11px',
        'text-valign': 'center',
        'text-halign': 'center',
        'width': 36,
        'height': 36,
        'border-width': 2,
        'border-color': '#fff'
      }
    },
    {
      selector: 'edge',
      style: {
        'width': 2,
        'line-color': '#999',
        'opacity': 0.6,
        'curve-style': 'bezier',
        'label': 'data(weight)',
        'font-size': '10px',
        'color': '#666'
      }
    }
  ];

  const cyLayout = useMemo(() => buildLayout(LAYOUTS.includes(layout) ? layout : 'cose'), [layout]);

  /* =======================
      Highlight application
  ======================= */
  const applyHighlights = useCallback(() => {
    const cy = cyRef.current;
    if (!cy || cy.elements().length === 0) return;

    const hlNodes = new Set(highlightPath.map(String));
    const hlEdgeKeys = new Set([
      ...highlightEdges.map(String),
      ...mstEdges.map(e => edgeKey(e.from, e.to))
    ]);

    // Generic step highlighting (AlgorithmStep[])
    if (currentStep >= 0 && currentStep < steps.length) {
      const step = steps[currentStep];
      const nodeId = step.nodeId ? String(step.nodeId) : null;
      const fromId = step.fromNodeId ? String(step.fromNodeId) : null;
      const toId = step.toNodeId ? String(step.toNodeId) : null;
      if (nodeId) hlNodes.add(nodeId);
      if (fromId && toId) hlEdgeKeys.add(edgeKey(fromId, toId));
      if (step.data && Array.isArray(step.data.edgeKeys)) {
        step.data.edgeKeys.forEach(k => hlEdgeKeys.add(String(k)));
      }
      if (step.data && Array.isArray(step.data.nodeIds)) {
        step.data.nodeIds.forEach(n => hlNodes.add(String(n)));
      }
    }

    cy.nodes().forEach(n => {
      if (hlNodes.has(n.id())) {
        n.style({
          'background-color': colors.primary,
          'border-color': colors.dark,
          'border-width': 4
        });
      } else {
        n.style({
          'background-color': '#60a5fa',
          'border-color': '#fff',
          'border-width': 2
        });
      }
    });

    cy.edges().forEach(e => {
      if (hlEdgeKeys.has(e.id())) {
        e.style({ 'line-color': colors.primary, 'width': 5, 'opacity': 1 });
      } else {
        e.style({ 'line-color': '#999', 'width': 2, 'opacity': 0.6 });
      }
    });
  }, [highlightPath, highlightEdges, mstEdges, steps, currentStep, colors]);

  /* =======================
      D3 overlay (glow)
  ======================= */
  drawRef.current = () => {
    const cy = cyRef.current;
    const svg = d3.select(overlayRef.current);
    svg.selectAll('*').remove();
    if (!cy || cy.elements().length === 0) return;

    const hlEdgeKeys = new Set([
      ...highlightEdges.map(String),
      ...mstEdges.map(e => edgeKey(e.from, e.to))
    ]);

    if (currentStep >= 0 && currentStep < steps.length) {
      const step = steps[currentStep];
      const fromId = step.fromNodeId ? String(step.fromNodeId) : null;
      const toId = step.toNodeId ? String(step.toNodeId) : null;
      if (fromId && toId) hlEdgeKeys.add(edgeKey(fromId, toId));
      if (step.data && Array.isArray(step.data.edgeKeys)) {
        step.data.edgeKeys.forEach(k => hlEdgeKeys.add(String(k)));
      }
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
        .attr('stroke-width', 5);
    });

    const pts = highlightPath
      .map(id => cy.getElementById(id))
      .filter(n => n && n.length)
      .map(n => n.renderedPosition());

    if (currentStep >= 0 && currentStep < steps.length && steps[currentStep].nodeId) {
      const n = cy.getElementById(String(steps[currentStep].nodeId));
      if (n && n.length) pts.push(n.renderedPosition());
    }

    if (pts.length > 1) {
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
    cy.on('render pan zoom', handler);
    cy.on('layoutstop', handler);
    applyHighlights();
    handler();

    return () => {
      cy.off('render pan zoom', handler);
      cy.off('layoutstop', handler);
    };
  }, [cyReady, applyHighlights]);

  /* =======================
     Floating controls
  ======================= */
  const zoomIn = () => cyRef.current && cyRef.current.zoom(cyRef.current.zoom() * 1.3);
  const zoomOut = () => cyRef.current && cyRef.current.zoom(cyRef.current.zoom() * 0.77);
  const resetView = () => cyRef.current && cyRef.current.fit(cyRef.current.elements(), 40);
  const toggleDrag = () => {
    const cy = cyRef.current;
    if (!cy) return;
    const next = !dragMode;
    cy.nodes().draggable(next);
    setDragMode(next);
  };

  if (!graph) return null;

  return (
    <div ref={containerRef} className="canvas-card">
      <div className="relative w-full h-[600px]">
        <CytoscapeComponent
          key={graph.id}
          elements={elements}
          stylesheet={stylesheet}
          layout={cyLayout}
          cy={(cy) => {
            cyRef.current = cy;
            setCyReady(true);
            if (onCyReady) onCyReady(cy);
          }}
          style={{ width: '100%', height: '100%' }}
        />

        <svg ref={overlayRef} className="absolute inset-0 w-full h-full pointer-events-none" />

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
};

export default GraphCanvas;
export { LAYOUTS, buildLayout };
