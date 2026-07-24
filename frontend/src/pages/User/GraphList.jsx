import React, { useEffect, useState } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { useGraphStore } from '../../store/graphStore';
import { Eye, Trash2, Plus, Network, Upload, FileJson, FileSpreadsheet } from 'lucide-react';
import ImportGraphModal from '../../components/ImportGraphModal';
import { exportAPI } from '../../services/api';
import toast from 'react-hot-toast';

const GraphList = () => {
  const navigate = useNavigate();
  const { key } = useLocation();
  const { graphs, loading, fetchGraphs, deleteGraph } = useGraphStore();
  const [showImportModal, setShowImportModal] = useState(false);

  useEffect(() => {
    fetchGraphs();
  }, [fetchGraphs, key]);

  const handleDelete = async (id, name) => {
    if (window.confirm(`Are you sure you want to delete "${name}"?`)) {
      await deleteGraph(id);
    }
  };

  const handleImportSuccess = (graph) => {
    setShowImportModal(false);
    fetchGraphs();
    navigate(`/user/graphs/${graph.id}`);
  };

  const download = async (id, kind, filename) => {
    try {
      const res = await (kind === 'json' ? exportAPI.toJSON(id) : exportAPI.toCSVEdgeList(id));
      const blob = new Blob([res.data], { type: 'text/plain' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = filename;
      a.click();
      URL.revokeObjectURL(url);
    } catch {
      toast.error('Export failed');
    }
  };

  if (loading && graphs.length === 0) {
    return (
      <div className="flex items-center justify-center h-64">
        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-primary-600"></div>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-3xl font-bold">My Graphs</h1>
          <p className="text-gray-600">Manage and view your created graphs</p>
        </div>
        <div className="flex gap-2">
          <button
            onClick={() => setShowImportModal(true)}
            className="btn-secondary flex items-center gap-2"
          >
            <Upload className="w-5 h-5" />
            Import
          </button>
          <button
            onClick={() => navigate('/user/graphs/new')}
            className="btn-primary flex items-center gap-2"
          >
            <Plus className="w-5 h-5" />
            Create New
          </button>
        </div>
      </div>

      <ImportGraphModal
        isOpen={showImportModal}
        onClose={() => setShowImportModal(false)}
        onSuccess={handleImportSuccess}
      />

      {graphs.length === 0 ? (
        <div className="card text-center py-12">
          <Network className="w-16 h-16 text-gray-400 mx-auto mb-4" />
          <h3 className="text-xl font-semibold text-gray-700 mb-2">
            No graphs yet
          </h3>
          <p className="text-gray-600 mb-6">
            Create your first graph to get started
          </p>
          <button
            onClick={() => navigate('/user/graphs/new')}
            className="btn-primary inline-flex items-center gap-2"
          >
            <Plus className="w-5 h-5" />
            Create Graph
          </button>
        </div>
      ) : (
        <div className="grid md:grid-cols-2 lg:grid-cols-3 gap-6">
          {graphs.map((graph) => (
            <div key={graph.id} className="card hover:shadow-lg transition-shadow">
              <div className="flex items-start justify-between mb-4">
                <div className="flex-1">
                  <h3 className="text-lg font-semibold mb-1">{graph.name}</h3>
                  <div className="text-sm text-gray-600 space-y-1">
                    <p>{graph.vertexCount} vertices • {graph.edgeCount} edges</p>
                    <p>
                      {graph.type === 'DIRECTED' ? 'Directed' : 'Undirected'}
                      {graph.weighted && ' • Weighted'}
                    </p>
                  </div>
                </div>
              </div>

              <div className="bg-gray-50 rounded-lg h-32 mb-4 flex items-center justify-center">
                <Network className="w-12 h-12 text-gray-400" />
              </div>

              <div className="text-xs text-gray-500 mb-4">
                Created: {new Date(graph.createdAt).toLocaleDateString()}
              </div>

              <div className="flex gap-2">
                <button
                  onClick={() => navigate(`/user/graphs/${graph.id}`)}
                  className="flex-1 btn-primary flex items-center justify-center gap-2"
                >
                  <Eye className="w-4 h-4" />
                  View
                </button>
                <button
                  onClick={() => download(graph.id, 'json', `graph_${graph.id}.json`)}
                  className="px-3 py-2 bg-gray-100 text-gray-700 rounded-lg hover:bg-gray-200 transition-colors"
                  title="Export JSON"
                >
                  <FileJson className="w-4 h-4" />
                </button>
                <button
                  onClick={() => download(graph.id, 'csv', `graph_${graph.id}_edges.csv`)}
                  className="px-3 py-2 bg-gray-100 text-gray-700 rounded-lg hover:bg-gray-200 transition-colors"
                  title="Export CSV"
                >
                  <FileSpreadsheet className="w-4 h-4" />
                </button>
                <button
                  onClick={() => handleDelete(graph.id, graph.name)}
                  className="px-3 py-2 bg-red-100 text-red-700 rounded-lg hover:bg-red-200 transition-colors"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};

export default GraphList;
