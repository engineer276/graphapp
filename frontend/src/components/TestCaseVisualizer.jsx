import { useState } from 'react';
import GraphCanvas from './GraphCanvas';

function tryParseGraph(input) {
  try {
    const data = typeof input === 'string' ? JSON.parse(input) : input;
    if (!data) return null;

    let vertices = data.vertices || [];
    let edges = data.edges || [];

    if (vertices.length === 0 && data.vertexCount) {
      vertices = Array.from({ length: data.vertexCount }, (_, i) => ({
        id: i,
        label: String(i),
      }));
    }
    if (vertices.length === 0 && data.vertex_ids) {
      vertices = data.vertex_ids.map((id) => ({ id, label: String(id) }));
    }

    if (edges.length === 0 && data.adjacencyList) {
      const adj = data.adjacencyList;
      for (const [src, targets] of Object.entries(adj)) {
        for (const t of targets) {
          const to = typeof t === 'object' ? t.node ?? t.to ?? t.v : t;
          const w = typeof t === 'object' ? t.weight ?? 1 : 1;
          edges.push({ source: src, target: to, weight: w });
        }
      }
    }

    if (vertices.length === 0 && edges.length === 0) return null;

    return { vertices, edges };
  } catch {
    return null;
  }
}

const TestCaseVisualizer = ({ input }) => {
  const [show, setShow] = useState(false);
  const graph = tryParseGraph(input);

  if (!graph) return null;

  return (
    <div className="mt-2">
      <button
        type="button"
        onClick={() => setShow((v) => !v)}
        className="text-xs text-ink-soft hover:text-ink"
      >
        {show ? 'Hide Preview' : 'Preview Graph'}
      </button>
      {show && (
        <div className="mt-2 border border-edge rounded-lg overflow-hidden" style={{ height: 250 }}>
          <GraphCanvas graph={graph} layout="circle" />
        </div>
      )}
    </div>
  );
};

export default TestCaseVisualizer;
