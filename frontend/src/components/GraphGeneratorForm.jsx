import React, { useState, useEffect, useRef } from 'react';
import { useGraphStore } from '../store/graphStore';

const TEMPLATES = [
  { label: 'Random', icon: '🔀', modelType: 'RANDOM', vertexCount: 10, edgeCount: 15, weighted: true, connected: true },
  { label: 'Complete', icon: '⬡', modelType: 'COMPLETE', vertexCount: 8, edgeCount: 28, weighted: true, connected: true },
  { label: 'Grid', icon: '⊞', modelType: 'GRID', vertexCount: 16, edgeCount: 24, weighted: false, connected: true },
  { label: 'Tree', icon: '🌳', modelType: 'TREE', vertexCount: 15, edgeCount: 14, weighted: false, connected: true },
  { label: 'Barabási', icon: '⚡', modelType: 'BARABASI_ALBERT', vertexCount: 20, edgeCount: 36, weighted: true, connected: true },
  { label: 'Watts-Strogatz', icon: '🔄', modelType: 'WATTS_STROGATZ', vertexCount: 20, edgeCount: 40, weighted: false, connected: true },
  { label: 'Bipartite', icon: '⟷', modelType: 'BIPARTITE', vertexCount: 12, edgeCount: 18, weighted: true, connected: true },
];

const GraphGeneratorForm = ({ onSuccess, onFormDataChange }) => {
  const { generateGraph, loading } = useGraphStore();
  const isInternalUpdate = useRef(false);
  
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
  });

  // Notify parent of form data changes for preview
  useEffect(() => {
    if (onFormDataChange && !isInternalUpdate.current) {
      onFormDataChange(formData);
    }
    isInternalUpdate.current = false;
  }, [formData, onFormDataChange]);

  const applyTemplate = (tmpl) => {
    isInternalUpdate.current = true;
    setFormData(prev => ({
      ...prev,
      modelType: tmpl.modelType,
      vertexCount: tmpl.vertexCount,
      edgeCount: tmpl.edgeCount,
      weighted: tmpl.weighted,
      connected: tmpl.connected,
    }));
  };

  const handleChange = (e) => {
    const { name, value, type, checked } = e.target;
    setFormData(prev => ({
      ...prev,
      [name]: type === 'checkbox' ? checked : 
              type === 'number' ? parseFloat(value) : value
    }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    // Ensure numeric fields are sent as actual numbers, not strings from the DOM
    const payload = {
      ...formData,
      vertexCount: Number(formData.vertexCount),
      edgeCount: Number(formData.edgeCount),
      minWeight: Number(formData.minWeight),
      maxWeight: Number(formData.maxWeight),
    };
    const result = await generateGraph(payload);
    if (result && onSuccess) {
      onSuccess(result);
    }
  };

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      {/* Template Selector */}
      <div>
        <label className="block text-sm font-medium mb-2">Template</label>
        <div className="grid grid-cols-4 gap-2">
          {TEMPLATES.map(tmpl => (
            <button
              key={tmpl.modelType}
              type="button"
              onClick={() => applyTemplate(tmpl)}
              className={`flex flex-col items-center gap-1 p-2 rounded-lg border text-xs transition-all ${
                formData.modelType === tmpl.modelType
                  ? 'border-primary-500 bg-primary-50 text-primary-700 shadow-sm'
                  : 'border-gray-200 hover:border-gray-300 hover:bg-gray-50 text-gray-600'
              }`}
            >
              <span className="text-lg">{tmpl.icon}</span>
              <span className="font-medium leading-tight text-center">{tmpl.label}</span>
            </button>
          ))}
        </div>
      </div>

      <div>
        <label className="block text-sm font-medium mb-1">Graph Name</label>
        <input
          type="text"
          name="name"
          value={formData.name}
          onChange={handleChange}
          className="input-field"
          required
          placeholder="My Graph"
        />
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
            Edges ({formData.edgeCount})
          </label>
          <input
            type="range"
            name="edgeCount"
            min="1"
            max="100"
            value={formData.edgeCount}
            onChange={handleChange}
            className="w-full"
          />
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
