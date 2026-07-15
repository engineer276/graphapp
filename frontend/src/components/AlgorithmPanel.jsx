import React, { useState } from 'react';
import { useGraphStore } from '../store/graphStore';
import { Play, TrendingUp, Network, Users, BarChart3, Palette, Boxes } from 'lucide-react';

const AlgorithmPanel = ({ graphId, vertices }) => {
  const { runAlgorithm, loading } = useGraphStore();
  const [selectedAlgorithm, setSelectedAlgorithm] = useState('dijkstra');
  const [sourceVertex, setSourceVertex] = useState('');
  const [targetVertex, setTargetVertex] = useState('');

  const algorithms = [
    {
      category: 'Shortest Path',
      icon: TrendingUp,
      algorithms: [
        { id: 'dijkstra', name: 'Dijkstra', needsSource: true, needsTarget: true },
        { id: 'bellman-ford', name: 'Bellman-Ford', needsSource: true, needsTarget: true },
        { id: 'astar', name: 'A*', needsSource: true, needsTarget: true },
        { id: 'compare-shortest-path', name: 'Compare All', needsSource: true, needsTarget: true },
      ]
    },
    {
      category: 'Minimum Spanning Tree',
      icon: Network,
      algorithms: [
        { id: 'kruskal', name: 'Kruskal', needsSource: false, needsTarget: false },
        { id: 'prim', name: 'Prim', needsSource: false, needsTarget: false },
        { id: 'compare-mst', name: 'Compare MST', needsSource: false, needsTarget: false },
      ]
    },
    {
      category: 'Graph Analysis',
      icon: Users,
      algorithms: [
        { id: 'max-clique', name: 'Max Clique', needsSource: false, needsTarget: false },
        { id: 'pagerank', name: 'PageRank', needsSource: false, needsTarget: false },
      ]
    },
    {
      category: 'Graph Coloring',
      icon: Palette,
      algorithms: [
        { id: 'graph-coloring', name: 'Bounded-Degree Coloring', needsSource: false, needsTarget: false },
      ]
    },
    {
      category: 'Community Detection',
      icon: Boxes,
      algorithms: [
        { id: 'louvain-community', name: 'Louvain Community Detection', needsSource: false, needsTarget: false },
      ]
    },
  ];

  const getCurrentAlgorithm = () => {
    for (const category of algorithms) {
      const algo = category.algorithms.find(a => a.id === selectedAlgorithm);
      if (algo) return algo;
    }
    return null;
  };

  const handleRun = async () => {
    const algo = getCurrentAlgorithm();
    if (!algo) return;

    const params = { graphId };
    
    if (algo.needsSource && sourceVertex) {
      params.sourceVertex = sourceVertex;
    }
    if (algo.needsTarget && targetVertex) {
      params.targetVertex = targetVertex;
    }
    
    // Add PageRank parameters
    if (algo.id === 'pagerank') {
      params.parameters = {
        dampingFactor: 0.85,
        maxIterations: 100
      };
    }

    await runAlgorithm(selectedAlgorithm, params);
  };

  const currentAlgo = getCurrentAlgorithm();

  return (
    <div className="card">
      <h3 className="text-xl font-bold mb-4 flex items-center gap-2">
        <BarChart3 className="w-5 h-5" />
        Run Algorithm
      </h3>

      <div className="space-y-4">
        {algorithms.map((category) => (
          <div key={category.category}>
            <div className="flex items-center gap-2 mb-2">
              <category.icon className="w-4 h-4 text-primary-600" />
              <h4 className="font-semibold text-sm text-gray-700">
                {category.category}
              </h4>
            </div>
            <div className="grid grid-cols-2 gap-2 ml-6">
              {category.algorithms.map((algo) => (
                <button
                  key={algo.id}
                  onClick={() => setSelectedAlgorithm(algo.id)}
                  className={`px-3 py-2 rounded-lg text-sm font-medium transition-colors ${
                    selectedAlgorithm === algo.id
                      ? 'bg-primary-600 text-white'
                      : 'bg-gray-100 text-gray-700 hover:bg-gray-200'
                  }`}
                >
                  {algo.name}
                </button>
              ))}
            </div>
          </div>
        ))}

        {currentAlgo?.needsSource && (
          <div>
            <label className="block text-sm font-medium mb-1">Source Vertex</label>
            <select
              value={sourceVertex}
              onChange={(e) => setSourceVertex(e.target.value)}
              className="input-field"
            >
              <option value="">Select source</option>
              {vertices.map((v) => (
                <option key={v.label} value={v.label}>
                  {v.label}
                </option>
              ))}
            </select>
          </div>
        )}

        {currentAlgo?.needsTarget && (
          <div>
            <label className="block text-sm font-medium mb-1">Target Vertex</label>
            <select
              value={targetVertex}
              onChange={(e) => setTargetVertex(e.target.value)}
              className="input-field"
            >
              <option value="">Select target</option>
              {vertices.map((v) => (
                <option key={v.label} value={v.label}>
                  {v.label}
                </option>
              ))}
            </select>
          </div>
        )}

        <button
          onClick={handleRun}
          disabled={loading || (currentAlgo?.needsSource && !sourceVertex) || (currentAlgo?.needsTarget && !targetVertex)}
          className="btn-primary w-full flex items-center justify-center gap-2"
        >
          <Play className="w-4 h-4" />
          {loading ? 'Running...' : 'Run Algorithm'}
        </button>
      </div>
    </div>
  );
};

export default AlgorithmPanel;