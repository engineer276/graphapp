export const sampleGraph = {
  id: 'preview',
  name: 'Preview Graph',
  vertices: [
    { label: 'A' },
    { label: 'B' },
    { label: 'C' },
    { label: 'D' },
    { label: 'E' },
    { label: 'F' },
  ],
  edges: [
    { source: 'A', target: 'B', weight: 4 },
    { source: 'A', target: 'C', weight: 2 },
    { source: 'B', target: 'D', weight: 5 },
    { source: 'C', target: 'D', weight: 1 },
    { source: 'C', target: 'E', weight: 8 },
    { source: 'D', target: 'F', weight: 3 },
    { source: 'E', target: 'F', weight: 6 },
  ],
};

export const samplePath = ['A', 'C', 'D', 'F'];
