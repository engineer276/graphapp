import React, { useState, useMemo, useEffect } from 'react';
import toast from 'react-hot-toast';
import { useGraphStore } from '../store/graphStore';

const GraphGeneratorForm = ({ onSuccess }) => {
  const { generateGraph, loading } = useGraphStore();
  
  const [formData, setFormData] = useState({
    name: '',
    type: 'UNDIRECTED',
    vertexCount: 10,
    edgeCount: 15,
    weighted: true,
    minWeight: 1.0,
    maxWeight: 10.0,
    connected: true,
    modelType: 'RANDOM',
    layoutStyle: 'cose',
  });

  const [errors, setErrors] = useState({});

  const MODEL_TYPES = [
    'RANDOM',
    'COMPLETE',
    'GRID',
    'TREE',
    'BARABASI_ALBERT',
    'WATTS_STROGATZ',
    'BIPARTITE',
  ];

  const LAYOUT_STYLES = [
    { value: 'cose', label: 'Force-directed (cose)' },
    { value: 'breadthfirst', label: 'Breadth-first' },
    { value: 'circle', label: 'Circle' },
    { value: 'grid', label: 'Grid' },
    { value: 'concentric', label: 'Concentric' },
    { value: 'dagre', label: 'Layered (dagre)' },
  ];

  const computedEdges = useMemo(() => {
    const n = formData.vertexCount;
    const isDirected = formData.type === 'DIRECTED';
    if (formData.modelType === 'COMPLETE') {
      return isDirected ? n * (n - 1) : (n * (n - 1)) / 2;
    }
    if (formData.modelType === 'TREE') {
      return n - 1;
    }
    return null;
  }, [formData.vertexCount, formData.type, formData.modelType]);

  const maxEdges = useMemo(() => {
    const n = formData.vertexCount;
    const isDirected = formData.type === 'DIRECTED';
    return isDirected ? n * (n - 1) : (n * (n - 1)) / 2;
  }, [formData.vertexCount, formData.type]);

  useEffect(() => {
    if (computedEdges !== null && formData.edgeCount !== computedEdges) {
      setFormData(prev => ({ ...prev, edgeCount: computedEdges }));
    }
  }, [computedEdges, formData.edgeCount]);

  useEffect(() => {
    if (formData.connected && computedEdges === null && formData.edgeCount < formData.vertexCount - 1) {
      setFormData(prev => ({ ...prev, edgeCount: prev.vertexCount - 1 }));
    }
  }, [formData.connected, computedEdges, formData.edgeCount, formData.vertexCount]);

  const handleChange = (e) => {
    const { name, value, type, checked } = e.target;
    setFormData(prev => ({
      ...prev,
      [name]: type === 'checkbox' ? checked : 
              type === 'number' ? parseFloat(value) : value
    }));
  };

  const validate = () => {
    const newErrors = {};
    if (!formData.name.trim()) {
      newErrors.name = 'Graph name is required';
    } else if (formData.name.length > 100) {
      newErrors.name = 'Graph name must be 100 characters or less';
    }
    if (formData.vertexCount < 2) {
      newErrors.vertexCount = 'At least 2 vertices required';
    }
    if (formData.edgeCount < 1) {
      newErrors.edgeCount = 'At least 1 edge required';
    }
    setErrors(newErrors);
    return Object.keys(newErrors).length === 0;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!validate()) return;
    const n = formData.vertexCount;
    const isDirected = formData.type === 'DIRECTED';
    const limit = isDirected ? n * (n - 1) : (n * (n - 1)) / 2;

    if (formData.edgeCount > limit) {
      toast.error(`Maximum edges for ${n} vertices is ${limit}`);
      return;
    }
    if (formData.connected && formData.edgeCount < n - 1) {
      toast.error(`Connected graph requires at least ${n - 1} edges for ${n} vertices`);
      return;
    }

    const result = await generateGraph(formData);
    if (result && onSuccess) {
      onSuccess(result);
    }
  };

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      <div>
        <label className="block text-sm font-medium mb-1">Graph Name</label>
        <input
          type="text"
          name="name"
          value={formData.name}
          onChange={handleChange}
          className={`input-field ${errors.name ? 'border-red-500' : ''}`}
          required
          placeholder="My Graph"
        />
        {errors.name && <p className="text-red-500 text-xs mt-1">{errors.name}</p>}
      </div>

      <div>
        <label className="block text-sm font-medium mb-1">Graph Type</label>
        <select
          name="type"
          value={formData.type}
          onChange={handleChange}
          className="input-field"
        >
          <option value="UNDIRECTED">Undirected</option>
          <option value="DIRECTED">Directed</option>
        </select>
      </div>

      <div>
        <label className="block text-sm font-medium mb-1">Model Type</label>
        <select
          name="modelType"
          value={formData.modelType}
          onChange={handleChange}
          className="input-field"
        >
          {MODEL_TYPES.map((m) => (
            <option key={m} value={m}>{m}</option>
          ))}
        </select>
      </div>

      <div>
        <label className="block text-sm font-medium mb-1">Layout Style</label>
        <select
          name="layoutStyle"
          value={formData.layoutStyle}
          onChange={handleChange}
          className="input-field"
        >
          {LAYOUT_STYLES.map((l) => (
            <option key={l.value} value={l.value}>{l.label}</option>
          ))}
        </select>
      </div>

      <div className="grid grid-cols-2 gap-4">
        <div>
          <label className="block text-sm font-medium mb-1">
            Vertices ({formData.vertexCount})
          </label>
          <input
            type="range"
            name="vertexCount"
            min="2"
            max="50"
            value={formData.vertexCount}
            onChange={handleChange}
            className="w-full"
          />
        </div>

        <div>
          <label className="block text-sm font-medium mb-1">
            Edges {computedEdges !== null ? `(${computedEdges})` : `(${formData.edgeCount})`}
          </label>
          {computedEdges !== null ? (
            <p className="text-sm text-gray-500 py-2">Edges ({computedEdges}) — determined by model</p>
          ) : (
            <input
              type="range"
              name="edgeCount"
              min={formData.connected ? formData.vertexCount - 1 : 1}
              max={maxEdges}
              value={formData.edgeCount}
              onChange={handleChange}
              className="w-full"
            />
          )}
        </div>
      </div>

      <div className="flex items-center gap-2">
        <input
          type="checkbox"
          name="weighted"
          checked={formData.weighted}
          onChange={handleChange}
          id="weighted"
          className="rounded"
        />
        <label htmlFor="weighted" className="text-sm font-medium">
          Weighted Graph
        </label>
      </div>

      {!formData.weighted && (
        <p className="text-sm text-gray-500">
          All edges will have weight=1 (for algorithm compatibility)
        </p>
      )}

      {formData.weighted && (
        <div className="grid grid-cols-2 gap-4">
          <div>
            <label className="block text-sm font-medium mb-1">Min Weight</label>
            <input
              type="number"
              name="minWeight"
              value={formData.minWeight}
              onChange={handleChange}
              className="input-field"
              step="0.1"
            />
          </div>
          <div>
            <label className="block text-sm font-medium mb-1">Max Weight</label>
            <input
              type="number"
              name="maxWeight"
              value={formData.maxWeight}
              onChange={handleChange}
              className="input-field"
              step="0.1"
            />
          </div>
        </div>
      )}

      <div className="flex items-center gap-2">
        <input
          type="checkbox"
          name="connected"
          checked={formData.connected}
          onChange={handleChange}
          id="connected"
          className="rounded"
        />
        <label htmlFor="connected" className="text-sm font-medium">
          Ensure Connected Graph
        </label>
      </div>

      <button
        type="submit"
        disabled={loading}
        className="btn-primary w-full"
      >
        {loading ? 'Generating...' : 'Generate Graph'}
      </button>
    </form>
  );
};

export default GraphGeneratorForm;