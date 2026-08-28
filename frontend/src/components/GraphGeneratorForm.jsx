import React, { useState } from 'react';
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
  });

  const applyTemplate = (tmpl) => {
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
        <label className="block text-sm font-medium mb-2 text-ink-soft">Template</label>
        <div className="grid grid-cols-4 gap-2">
          {TEMPLATES.map(tmpl => (
            <button
              key={tmpl.modelType}
              type="button"
              onClick={() => applyTemplate(tmpl)}
              className={`flex flex-col items-center gap-1 p-2 rounded-lg border text-xs transition-all ${
                formData.modelType === tmpl.modelType
                  ? 'border-accent bg-accent/10 text-accent shadow-sm'
                  : 'border-edge hover:border-accent/40 hover:bg-night-elevated text-ink-soft'
                }`}
            >
              <span className="text-lg">{tmpl.icon}</span>
              <span className="font-medium leading-tight text-center">{tmpl.label}</span>
            </button>
          ))}
        </div>
      </div>

      <div>
        <label className="block text-sm font-medium mb-1 text-ink-soft">Graph Name</label>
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
        <label className="block text-sm font-medium mb-1 text-ink-soft">Graph Type</label>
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
          <label className="block text-sm font-medium mb-1 text-ink-soft">
            Vertices
          </label>
          <input
            type="number"
            name="vertexCount"
            min="2"
            max="10000"
            step="1"
            value={formData.vertexCount}
            onChange={handleChange}
            className="input-field"
          />
        </div>

        <div>
          <label className="block text-sm font-medium mb-1 text-ink-soft">
            Edges
          </label>
          <input
            type="number"
            name="edgeCount"
            min="1"
            max="50000"
            step="1"
            value={formData.edgeCount}
            onChange={handleChange}
            className="input-field"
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
        <label htmlFor="weighted" className="text-sm font-medium text-ink-soft">
          Weighted Graph
        </label>
      </div>

      {formData.weighted && (
        <div className="grid grid-cols-2 gap-4">
          <div>
          <label className="block text-sm font-medium mb-1 text-ink-soft">Min Weight</label>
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
          <label className="block text-sm font-medium mb-1 text-ink-soft">Max Weight</label>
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
        <label htmlFor="connected" className="text-sm font-medium text-ink-soft">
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
