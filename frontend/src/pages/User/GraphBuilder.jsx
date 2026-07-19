import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import GraphGeneratorForm from '../../components/GraphGeneratorForm';
import GraphCanvas from '../../components/GraphCanvas';
import { ArrowLeft } from 'lucide-react';

const GraphBuilder = () => {
  const navigate = useNavigate();
  const [generatedGraph, setGeneratedGraph] = useState(null);

  const handleGraphGenerated = (graph) => {
    setGeneratedGraph(graph);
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

      <div className="grid lg:grid-cols-3 gap-6">
        {/* Form Section */}
        <div className="lg:col-span-1">
          <div className="card sticky top-6">
            <h2 className="text-xl font-bold mb-4">Graph Parameters</h2>
            <GraphGeneratorForm onSuccess={handleGraphGenerated} />
          </div>
        </div>

        {/* Visualization Section */}
        <div className="lg:col-span-2">
          {generatedGraph ? (
            <div className="space-y-4">
              <div className="flex items-center justify-between">
                <div>
                  <h2 className="text-xl font-bold">{generatedGraph.name}</h2>
                  <p className="text-sm text-gray-600">
                    {generatedGraph.vertexCount} vertices, {generatedGraph.edgeCount} edges
                    {' • '}
                    {generatedGraph.type === 'DIRECTED' ? 'Directed' : 'Undirected'}
                    {generatedGraph.weighted && ' • Weighted'}
                  </p>
                </div>
                <button
                  onClick={() => navigate(`/user/graphs/${generatedGraph.id}`)}
                  className="btn-primary"
                >
                  View Details
                </button>
              </div>

              <GraphCanvas graph={generatedGraph} />
            </div>
          ) : (
            <div className="card h-full flex items-center justify-center text-gray-500">
              <div className="text-center">
                <p className="text-lg mb-2">No graph generated yet</p>
                <p className="text-sm">Fill in the form and click "Generate Graph" to create one</p>
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

export default GraphBuilder;
