import React from 'react';

const CATEGORIES = [
  'Shortest Path',
  'Minimum Spanning Tree',
  'Graph Analysis',
  'Graph Coloring',
  'Community Detection'
];
const GRAPH_TYPES = ['Directed', 'Undirected', 'Weighted', 'Unweighted'];

const BasicInfoStep = ({ data, onChange }) => (
  <div className="card space-y-4">
    <h3 className="text-xl font-bold">Basic Information</h3>

    <div>
      <label className="block text-sm font-medium mb-1">Tên thuật toán</label>
      <input
        className="input-field"
        value={data.name}
        onChange={(e) => onChange({ name: e.target.value })}
        placeholder="VD: Bounded-Degree Coloring"
      />
    </div>

    <div>
      <label className="block text-sm font-medium mb-1">Mô tả</label>
      <textarea
        className="input-field"
        rows={3}
        value={data.description}
        onChange={(e) => onChange({ description: e.target.value })}
        placeholder="Mô tả ngắn về thuật toán"
      />
    </div>

    <div className="grid md:grid-cols-2 gap-4">
      <div>
        <label className="block text-sm font-medium mb-1">Category</label>
        <select
          className="input-field"
          value={data.category}
          onChange={(e) => onChange({ category: e.target.value })}
        >
          {CATEGORIES.map((c) => <option key={c} value={c}>{c}</option>)}
        </select>
      </div>

      <div>
        <label className="block text-sm font-medium mb-1">Loại đồ thị hỗ trợ</label>
        <select
          className="input-field"
          value={data.graphType}
          onChange={(e) => onChange({ graphType: e.target.value })}
        >
          {GRAPH_TYPES.map((c) => <option key={c} value={c}>{c}</option>)}
        </select>
      </div>

      <div>
        <label className="block text-sm font-medium mb-1">Độ phức tạp thời gian</label>
        <input
          className="input-field"
          value={data.timeComplexity}
          onChange={(e) => onChange({ timeComplexity: e.target.value })}
          placeholder="VD: O((V+E) log V)"
        />
      </div>

      <div>
        <label className="block text-sm font-medium mb-1">Độ phức tạp không gian</label>
        <input
          className="input-field"
          value={data.spaceComplexity}
          onChange={(e) => onChange({ spaceComplexity: e.target.value })}
          placeholder="VD: O(V)"
        />
      </div>
    </div>
  </div>
);

export default BasicInfoStep;
