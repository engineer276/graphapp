import React from 'react';
import { useNavigate } from 'react-router-dom';
import { Plus, Upload, FileText, Zap, Network, BarChart3, Palette, Boxes } from 'lucide-react';

const HomePage = () => {
  const navigate = useNavigate();

  const features = [
    {
      icon: Network,
      title: 'Graph Generation',
      description: 'Create random or manual graphs with customizable parameters',
    },
    {
      icon: Zap,
      title: 'Multiple Algorithms',
      description: 'Run Dijkstra, Bellman-Ford, A*, MST, PageRank and more',
    },
    {
      icon: BarChart3,
      title: 'Performance Comparison',
      description: 'Compare algorithm execution times and results',
    },
    {
      icon: FileText,
      title: 'Import/Export',
      description: 'Import from JSON/CSV and export results',
    },
  ];

  return (
    <div className="space-y-12">
      {/* Hero Section */}
      <div className="text-center space-y-4">
        <h1 className="text-4xl md:text-5xl font-bold text-gray-900">
          Graph Algorithm Visualization
        </h1>
        <p className="text-xl text-gray-600 max-w-2xl mx-auto">
          Generate, visualize, and analyze graphs with powerful algorithms.
          Perfect for learning, teaching, and research.
        </p>
        
        <div className="flex justify-center gap-4 pt-4">
          <button
            onClick={() => navigate('/builder')}
            className="btn-primary flex items-center gap-2"
          >
            <Plus className="w-5 h-5" />
            Create New Graph
          </button>
          <button
            onClick={() => navigate('/graphs')}
            className="btn-secondary flex items-center gap-2"
          >
            <FileText className="w-5 h-5" />
            View My Graphs
          </button>
        </div>
      </div>

      {/* Features Grid */}
      <div className="grid md:grid-cols-2 lg:grid-cols-4 gap-6">
        {features.map((feature, idx) => (
          <div key={idx} className="card hover:shadow-lg transition-shadow">
            <feature.icon className="w-12 h-12 text-primary-600 mb-4" />
            <h3 className="text-lg font-semibold mb-2">{feature.title}</h3>
            <p className="text-gray-600 text-sm">{feature.description}</p>
          </div>
        ))}
      </div>

      {/* Supported Algorithms */}
      <div className="card">
        <h2 className="text-2xl font-bold mb-6">Supported Algorithms</h2>
        
        <div className="grid md:grid-cols-2 lg:grid-cols-3 gap-8">
          <div>
            <h3 className="font-semibold text-primary-600 mb-3">Shortest Path</h3>
            <ul className="space-y-2 text-sm text-gray-700">
              <li>• Dijkstra's Algorithm</li>
              <li>• Bellman-Ford Algorithm</li>
              <li>• A* Search Algorithm</li>
            </ul>
          </div>
          
          <div>
            <h3 className="font-semibold text-primary-600 mb-3">Spanning Tree</h3>
            <ul className="space-y-2 text-sm text-gray-700">
              <li>• Kruskal's Algorithm</li>
              <li>• Prim's Algorithm</li>
            </ul>
          </div>
          
          <div>
            <h3 className="font-semibold text-primary-600 mb-3">Analysis</h3>
            <ul className="space-y-2 text-sm text-gray-700">
              <li>• Maximum Clique (Bron-Kerbosch)</li>
              <li>• PageRank</li>
            </ul>
          </div>

          <div>
            <h3 className="font-semibold text-primary-600 mb-3 flex items-center gap-2">
              <Palette className="w-4 h-4" /> Graph Coloring
            </h3>
            <ul className="space-y-2 text-sm text-gray-700">
              <li>• Bounded-Degree Graph Coloring</li>
            </ul>
          </div>

          <div>
            <h3 className="font-semibold text-primary-600 mb-3 flex items-center gap-2">
              <Boxes className="w-4 h-4" /> Community Detection
            </h3>
            <ul className="space-y-2 text-sm text-gray-700">
              <li>• Louvain Community Detection</li>
            </ul>
          </div>
        </div>
      </div>

      {/* Quick Start */}
      <div className="card bg-gradient-to-r from-primary-50 to-blue-50">
        <h2 className="text-2xl font-bold mb-4">Quick Start Guide</h2>
        <div className="space-y-4">
          <div className="flex gap-4">
            <div className="flex-shrink-0 w-8 h-8 bg-primary-600 text-white rounded-full flex items-center justify-center font-bold">
              1
            </div>
            <div>
              <h4 className="font-semibold">Create or Import a Graph</h4>
              <p className="text-sm text-gray-600">
                Generate a random graph or import from JSON/CSV file
              </p>
            </div>
          </div>
          
          <div className="flex gap-4">
            <div className="flex-shrink-0 w-8 h-8 bg-primary-600 text-white rounded-full flex items-center justify-center font-bold">
              2
            </div>
            <div>
              <h4 className="font-semibold">Select an Algorithm</h4>
              <p className="text-sm text-gray-600">
                Choose from shortest path, MST, or analysis algorithms
              </p>
            </div>
          </div>
          
          <div className="flex gap-4">
            <div className="flex-shrink-0 w-8 h-8 bg-primary-600 text-white rounded-full flex items-center justify-center font-bold">
              3
            </div>
            <div>
              <h4 className="font-semibold">Visualize Results</h4>
              <p className="text-sm text-gray-600">
                See the algorithm in action with interactive visualization
              </p>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};

export default HomePage;