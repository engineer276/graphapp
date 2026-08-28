import React, { useEffect, useState } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { useGraphStore } from '../../store/graphStore';
import { History, Network } from 'lucide-react';

const GraphHistory = () => {
  const navigate = useNavigate();
  const { key } = useLocation();
  const { graphs, loading, fetchGraphs } = useGraphStore();
  const [sorted, setSorted] = useState([]);

  useEffect(() => {
    fetchGraphs();
  }, [fetchGraphs, key]);

  useEffect(() => {
    const copy = [...graphs].sort(
      (a, b) => new Date(b.createdAt) - new Date(a.createdAt)
    );
    setSorted(copy);
  }, [graphs]);

  if (loading && graphs.length === 0) {
    return (
      <div className="flex items-center justify-center h-64">
        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-accent"></div>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-3xl font-bold">Graph History</h1>
        <p className="text-ink-soft">All graphs you have created, newest first</p>
      </div>

      {sorted.length === 0 ? (
        <div className="card text-center py-12">
          <Network className="w-16 h-16 text-ink-muted mx-auto mb-4" />
          <h3 className="text-xl font-semibold text-ink mb-2">No graphs yet</h3>
          <button
            onClick={() => navigate('/user/graphs/new')}
            className="btn-primary inline-flex items-center gap-2"
          >
            Create Graph
          </button>
        </div>
      ) : (
        <div className="card p-0 overflow-visible">
          <table className="w-full text-sm">
            <thead>
              <tr className="border-edge text-left text-ink-muted">
                <th className="p-4">Name</th>
                <th className="p-4">Type</th>
                <th className="p-4">Vertices</th>
                <th className="p-4">Edges</th>
                <th className="p-4">Created</th>
                <th className="p-4"></th>
              </tr>
            </thead>
            <tbody>
              {sorted.map((g) => (
                <tr
                  key={g.id}
                  onClick={() => navigate(`/user/graphs/${g.id}`)}
                  className="border-b last:border-0 hover:bg-night-elevated cursor-pointer"
                >
                  <td className="p-4 font-medium text-ink">{g.name}</td>
                  <td className="p-4 text-ink-muted">
                    {g.type === 'DIRECTED' ? 'Directed' : 'Undirected'}
                  </td>
                  <td className="p-4 text-ink-muted">{g.vertexCount}</td>
                  <td className="p-4 text-ink-muted">{g.edgeCount}</td>
                  <td className="p-4 text-ink-muted">
                    {new Date(g.createdAt).toLocaleDateString()}
                  </td>
                  <td className="p-4">
                  <History className="w-4 h-4 text-ink-muted" />
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
};

export default GraphHistory;
