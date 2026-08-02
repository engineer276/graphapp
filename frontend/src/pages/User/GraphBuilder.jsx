import React from 'react';
import { useNavigate } from 'react-router-dom';
import GraphGeneratorForm from '../../components/GraphGeneratorForm';
import { ArrowLeft } from 'lucide-react';

const GraphBuilder = () => {
  const navigate = useNavigate();

  const handleGraphGenerated = (graph) => {
    navigate(`/user/graphs/${graph.id}`);
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center gap-4">
        <button
          onClick={() => navigate('/user/graphs')}
          className="p-2 hover:bg-gray-100 rounded-lg transition-colors"
        >
          <ArrowLeft className="w-5 h-5" />
        </button>
        <div>
          <h1 className="text-3xl font-bold">Create New Graph</h1>
          <p className="text-gray-600">Generate a random graph with custom parameters</p>
        </div>
      </div>

      <div className="max-w-lg">
        <div className="card">
          <h2 className="text-xl font-bold mb-4">Graph Parameters</h2>
          <GraphGeneratorForm
            onSuccess={handleGraphGenerated}
          />
        </div>
      </div>
    </div>
  );
};

export default GraphBuilder;
