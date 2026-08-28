import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import GraphGeneratorForm from '../../components/GraphGeneratorForm';
import ManualGraphEditor from '../../components/ManualGraphEditor';
import { ArrowLeft, Shuffle, Pencil } from 'lucide-react';

const GraphBuilder = () => {
  const navigate = useNavigate();
  const [mode, setMode] = useState('generate');

  const handleGraphGenerated = (graph) => {
    navigate(`/user/graphs/${graph.id}`);
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center gap-4">
        <button
          onClick={() => navigate('/user/graphs')}
          className="p-2 hover:bg-night-elevated rounded-lg transition-colors"
        >
          <ArrowLeft className="w-5 h-5" />
        </button>
        <div>
          <h1 className="text-3xl font-bold">Create New Graph</h1>
          <p className="text-ink-soft">
            {mode === 'generate'
              ? 'Generate a random graph with custom parameters'
              : 'Build a graph interactively by adding nodes and edges'}
          </p>
        </div>
      </div>

      <div className="flex gap-2 max-w-lg">
        <button
          onClick={() => setMode('generate')}
          className={`flex items-center gap-2 px-4 py-2 rounded-lg text-sm font-medium transition-colors ${
            mode === 'generate'
              ? 'bg-accent text-white'
              : 'bg-night-surface text-ink-soft hover:bg-night-elevated'
          }`}
        >
          <Shuffle className="w-4 h-4" /> Auto Generate
        </button>
        <button
          onClick={() => setMode('manual')}
          className={`flex items-center gap-2 px-4 py-2 rounded-lg text-sm font-medium transition-colors ${
            mode === 'manual'
              ? 'bg-accent text-white'
              : 'bg-night-surface text-ink-soft hover:bg-night-elevated'
          }`}
        >
          <Pencil className="w-4 h-4" /> Manual Build
        </button>
      </div>

      <div className="max-w-lg">
        <div className="card">
          <h2 className="text-xl font-bold mb-4">
            {mode === 'generate' ? 'Graph Parameters' : 'Manual Graph Builder'}
          </h2>
          {mode === 'generate' ? (
            <GraphGeneratorForm onSuccess={handleGraphGenerated} />
          ) : (
            <ManualGraphEditor onSuccess={handleGraphGenerated} />
          )}
        </div>
      </div>
    </div>
  );
};

export default GraphBuilder;
