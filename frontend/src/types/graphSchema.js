/**
 * Convert a Graph object (from the API) into the algorithm input format
 * expected by algorithm execution endpoints.
 *
 * @param {object} graph - The graph object from the store (currentGraph).
 * @returns {object} Algorithm input with vertices and edges.
 */
export function toAlgorithmInput(graph) {
  if (!graph) return { vertices: [], edges: [] };

  const vertices = (graph.vertices || []).map((v) => ({
    id: v.id,
    label: v.label,
    positionX: v.positionX,
    positionY: v.positionY,
  }));

  const edges = (graph.edges || []).map((e) => ({
    id: e.id,
    source: e.source?.label || e.source,
    target: e.target?.label || e.target,
    weight: e.weight,
  }));

  return {
    id: graph.id,
    name: graph.name,
    type: graph.type,
    weighted: graph.weighted,
    vertices,
    edges,
  };
}
