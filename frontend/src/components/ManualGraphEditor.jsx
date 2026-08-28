import React, { useState, useCallback, useRef } from 'react';
import CytoscapeComponent from 'react-cytoscapejs';
import { Plus, Trash2, Save } from 'lucide-react';
import toast from 'react-hot-toast';
import { useGraphStore } from '../store/graphStore';

/**
 * Interactive manual graph editor.
 * New nodes are placed at centroid of their neighbors when edges connect them.
 * Submit sends vertices (with positions) + edges to backend via createManualGraph.
 */
const ManualGraphEditor = ({ onSuccess }) => {
  const { createManualGraph, loading } = useGraphStore();
  const cyRef = useRef(null);

  const [graphName, setGraphName] = useState('');
  const [graphType, setGraphType] = useState('UNDIRECTED');
  const [weighted, setWeighted] = useState(false);
  const [nodes, setNodes] = useState([]); // { id, label, x, y }
  const [edges, setEdges] = useState([]); // { source, target, weight }

  // Form state
  const [newNodeLabel, setNewNodeLabel] = useState('');
  const [edgeSource, setEdgeSource] = useState('');
  const [edgeTarget, setEdgeTarget] = useState('');
  const [edgeWeight, setEdgeWeight] = useState('1');

  // Compute centroid position for a node given its neighbor labels
  const getCentroid = useCallback((nodeLabel, neighborLabels, nodeList) => {
    const neighbors = nodeList.filter(n => neighborLabels.includes(n.label) && n.label !== nodeLabel);
    if (neighbors.length === 0) {
      return { x: 200 + Math.random() * 400, y: 150 + Math.random() * 300 };
    }
    const cx = neighbors.reduce((s, n) => s + n.x, 0) / neighbors.length;
    const cy = neighbors.reduce((s, n) => s + n.y, 0) / neighbors.length;
    return { x: cx + (Math.random() - 0.5) * 50, y: cy + (Math.random() - 0.5) * 50 };
  }, []);

  // Get neighbor labels for a node from edge list
  const getNeighborLabels = useCallback((nodeLabel, edgeList) => {
    const neighbors = new Set();
    edgeList.forEach(e => {
      if (e.source === nodeLabel) neighbors.add(e.target);
      if (e.target === nodeLabel) neighbors.add(e.source);
    });
    return [...neighbors];
  }, []);

  // Add node — random position for isolated nodes
  const handleAddNode = useCallback(() => {
    const label = newNodeLabel.trim();
    if (!label) { toast.error('Enter a node label'); return; }
    if (nodes.some(n => n.label === label)) { toast.error('Node already exists'); return; }

    const neighborLabels = getNeighborLabels(label, edges);
    const pos = getCentroid(label, neighborLabels, nodes);

    setNodes(prev => [...prev, { id: label, label, x: pos.x, y: pos.y }]);
    setNewNodeLabel('');
  }, [newNodeLabel, nodes, edges, getCentroid, getNeighborLabels]);

  // Add edge — repositions the newer node at centroid of all its neighbors
  const handleAddEdge = useCallback(() => {
    if (!edgeSource || !edgeTarget) { toast.error('Select source and target'); return; }
    if (edgeSource === edgeTarget) { toast.error('Source and target must differ'); return; }

    const srcExists = nodes.some(n => n.label === edgeSource);
    const tgtExists = nodes.some(n => n.label === edgeTarget);

    if (!srcExists || !tgtExists) {
      toast.error('Both nodes must exist. Add nodes first.');
      return;
    }

    // Check duplicate
    const isDup = edges.some(e => {
      if (graphType === 'DIRECTED') return e.source === edgeSource && e.target === edgeTarget;
      return (e.source === edgeSource && e.target === edgeTarget) ||
             (e.source === edgeTarget && e.target === edgeSource);
    });
    if (isDup) { toast.error('Edge already exists'); return; }

    const w = weighted ? parseFloat(edgeWeight) || 1 : 1;
    const newEdges = [...edges, { source: edgeSource, target: edgeTarget, weight: w }];

    // Reposition the later node at centroid of all its neighbors
    const srcIdx = nodes.findIndex(n => n.label === edgeSource);
    const tgtIdx = nodes.findIndex(n => n.label === edgeTarget);
    const laterIdx = Math.max(srcIdx, tgtIdx);
    const laterNode = nodes[laterIdx];

    const neighborLabels = getNeighborLabels(laterNode.label, newEdges);
    const centroid = getCentroid(laterNode.label, neighborLabels, nodes);

    setNodes(prev => prev.map((n, i) =>
      i === laterIdx ? { ...n, x: centroid.x, y: centroid.y } : n
    ));
    setEdges(newEdges);

    setEdgeSource('');
    setEdgeTarget('');
    setEdgeWeight('1');
  }, [edgeSource, edgeTarget, edgeWeight, nodes, edges, graphType, weighted, getCentroid, getNeighborLabels]);

  // Remove node and its edges
  const handleRemoveNode = useCallback((label) => {
    setNodes(prev => prev.filter(n => n.label !== label));
    setEdges(prev => prev.filter(e => e.source !== label && e.target !== label));
  }, []);

  // Remove edge
  const handleRemoveEdge = useCallback((idx) => {
    setEdges(prev => prev.filter((_, i) => i !== idx));
  }, []);

  // Submit to backend
  const handleSubmit = async () => {
    if (!graphName.trim()) { toast.error('Enter graph name'); return; }
    if (nodes.length === 0) { toast.error('Add at least one node'); return; }
    if (edges.length === 0) { toast.error('Add at least one edge'); return; }

    const payload = {
      name: graphName.trim(),
      type: graphType,
      weighted,
      vertices: nodes.map(n => ({
        label: n.label,
        positionX: n.x,
        positionY: n.y,
      })),
      edges: edges.map(e => ({
        source: e.source,
        target: e.target,
        weight: e.weight,
      })),
    };

    const result = await createManualGraph(payload);
    if (result && onSuccess) {
      onSuccess(result);
    }
  };

  // Cytoscape elements with preset positions
  const elements = [
    ...nodes.map(n => ({
      data: { id: n.label, label: n.label },
      position: { x: n.x, y: n.y },
    })),
    ...edges.map((e, i) => ({
      data: {
        id: `e-${i}-${e.source}-${e.target}`,
        source: e.source,
        target: e.target,
        weight: e.weight,
      },
    })),
  ];

  const stylesheet = [
    {
      selector: 'node',
      style: {
        'background-color': '#6366f1',
        'label': 'data(label)',
        'color': '#fff',
        'font-weight': 'bold',
        'font-size': '12px',
        'text-valign': 'center',
        'text-halign': 'center',
        'width': 36,
        'height': 36,
        'border-width': 2,
        'border-color': '#4338ca',
      },
    },
    {
      selector: 'edge',
      style: {
        'width': 2,
        'line-color': '#94a3b8',
        'curve-style': 'bezier',
        'label': 'data(weight)',
        'font-size': '11px',
        'color': '#475569',
        'text-background-color': '#f8fafc',
        'text-background-opacity': 0.8,
      },
    },
  ];

  return (
    <div className="space-y-4">
      {/* Graph config */}
      <div className="grid grid-cols-3 gap-3">
        <div>
          <label className="block text-sm font-medium mb-1 text-ink-soft">Graph Name *</label>
          <input
            type="text"
            value={graphName}
            onChange={(e) => setGraphName(e.target.value)}
            className="input-field"
            placeholder="My Graph"
          />
        </div>
        <div>
          <label className="block text-sm font-medium mb-1 text-ink-soft">Type</label>
          <select value={graphType} onChange={(e) => setGraphType(e.target.value)} className="input-field">
            <option value="UNDIRECTED">Undirected</option>
            <option value="DIRECTED">Directed</option>
          </select>
        </div>
        <div className="flex items-end">
            <label className="flex items-center gap-2 text-sm font-medium text-ink-soft">
            <input type="checkbox" checked={weighted} onChange={(e) => setWeighted(e.target.checked)} className="rounded" />
            Weighted
          </label>
        </div>
      </div>

      {/* Add node */}
      <div className="card">
        <h3 className="font-semibold mb-2">Add Node</h3>
        <div className="flex gap-2">
          <input
            type="text"
            value={newNodeLabel}
            onChange={(e) => setNewNodeLabel(e.target.value)}
            onKeyDown={(e) => e.key === 'Enter' && handleAddNode()}
            className="input-field flex-1"
            placeholder="Node label"
          />
          <button onClick={handleAddNode} className="btn-primary inline-flex items-center gap-1">
            <Plus className="w-4 h-4" /> Add
          </button>
        </div>
      </div>

      {/* Add edge */}
      <div className="card">
        <h3 className="font-semibold mb-2">Add Edge</h3>
        <div className="flex gap-2 items-end">
          <div className="flex-1">
            <label className="block text-xs text-ink-soft mb-1">Source</label>
            <select value={edgeSource} onChange={(e) => setEdgeSource(e.target.value)} className="input-field">
              <option value="">Select...</option>
              {nodes.map(n => <option key={n.label} value={n.label}>{n.label}</option>)}
            </select>
          </div>
          <div className="flex-1">
            <label className="block text-xs text-ink-soft mb-1">Target</label>
            <select value={edgeTarget} onChange={(e) => setEdgeTarget(e.target.value)} className="input-field">
              <option value="">Select...</option>
              {nodes.map(n => <option key={n.label} value={n.label}>{n.label}</option>)}
            </select>
          </div>
          {weighted && (
            <div className="w-20">
              <label className="block text-xs text-ink-soft mb-1">Weight</label>
              <input type="number" value={edgeWeight} onChange={(e) => setEdgeWeight(e.target.value)} className="input-field" step="0.1" />
            </div>
          )}
          <button onClick={handleAddEdge} className="btn-primary inline-flex items-center gap-1">
            <Plus className="w-4 h-4" /> Edge
          </button>
        </div>
      </div>

      {/* Canvas preview */}
      {nodes.length > 0 && (
        <div className="border border-edge rounded-lg overflow-hidden" style={{ minHeight: 350, height: 350 }}>
          <CytoscapeComponent
            elements={elements}
            stylesheet={stylesheet}
            layout={{ name: 'preset' }}
            cy={(cy) => { cyRef.current = cy; }}
            style={{ width: '100%', height: '100%' }}
          />
        </div>
      )}

      {/* Node list */}
      {nodes.length > 0 && (
        <div className="card">
          <h3 className="font-semibold mb-2">Nodes ({nodes.length})</h3>
          <div className="flex flex-wrap gap-2">
            {nodes.map(n => (
                <span key={n.label} className="inline-flex items-center gap-1 px-2 py-1 bg-accent/15 text-accent rounded text-sm">
                {n.label}
                  <button onClick={() => handleRemoveNode(n.label)} className="hover:text-danger">
                  <Trash2 className="w-3 h-3" />
                </button>
              </span>
            ))}
          </div>
        </div>
      )}

      {/* Edge list */}
      {edges.length > 0 && (
        <div className="card">
          <h3 className="font-semibold mb-2">Edges ({edges.length})</h3>
          <div className="space-y-1">
            {edges.map((e, i) => (
                <div key={i} className="flex items-center justify-between text-sm py-1 border-b border-edge last:border-0">
                <span>{e.source} — {e.target} {weighted ? `(${e.weight})` : ''}</span>
                  <button onClick={() => handleRemoveEdge(i)} className="text-danger hover:text-danger/90">
                  <Trash2 className="w-3 h-3" />
                </button>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Submit */}
      <button
        onClick={handleSubmit}
        disabled={loading || nodes.length === 0 || edges.length === 0}
        className="btn-primary w-full inline-flex items-center justify-center gap-2"
      >
        <Save className="w-4 h-4" />
        {loading ? 'Creating...' : 'Create Graph'}
      </button>
    </div>
  );
};

export default ManualGraphEditor;
