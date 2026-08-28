import React, { useState, useEffect, useMemo } from 'react';
import { useNavigate } from 'react-router-dom';
import { useGraphStore } from '../../store/graphStore';
import useAlgorithmCompatibility from '../../hooks/useAlgorithmCompatibility';
import ResultsViewer from '../../components/ResultsViewer';
import { GitCompareArrows } from 'lucide-react';
import toast from 'react-hot-toast';

const CATEGORIES = [
  { key: 'SHORTEST_PATH', label: 'Shortest Path' },
  { key: 'MINIMUM_SPANNING_TREE', label: 'MST' },
  { key: 'TRAVERSAL', label: 'Traversal' },
  { key: 'MAX_CLIQUE', label: 'Max Clique' },
  { key: 'PAGE_RANK', label: 'PageRank' },
  { key: 'GRAPH_COLORING', label: 'Graph Coloring' },
  { key: 'COMMUNITY_DETECTION', label: 'Community Detection' },
  { key: 'CONSTRAINED_CLUSTERING', label: 'Constrained Clustering' },
  { key: 'CENTRALITY', label: 'Centrality' },
];

const PARAM_FIELDS = {
  SHORTEST_PATH: [
    { name: 'sourceVertex', label: 'Source Vertex', type: 'text', required: true },
    { name: 'targetVertex', label: 'Target Vertex', type: 'text', required: true },
  ],
  TRAVERSAL: [
    { name: 'sourceVertex', label: 'Source Vertex', type: 'text', required: true },
  ],
  GRAPH_COLORING: [
    { name: 'm', label: 'Number of Colors (optional)', type: 'number', required: false },
  ],
};

const AlgorithmCompare = () => {
  const navigate = useNavigate();
  const {
    currentGraph,
    compareAlgorithms,
    algorithmResult,
    clearAlgorithmResult,
    loading,
  } = useGraphStore();

  const {
    algorithms,
    loading: algoLoading,
  } = useAlgorithmCompatibility(currentGraph?.id);

  const [selectedCategory, setSelectedCategory] = useState('');
  const [selectedAlgorithms, setSelectedAlgorithms] = useState({});
  const [params, setParams] = useState({});

  useEffect(() => () => clearAlgorithmResult(), [clearAlgorithmResult]);

  const byCategory = useMemo(() => {
    const map = {};
    CATEGORIES.forEach((c) => { map[c.key] = []; });
    algorithms.forEach((algo) => {
      if (map[algo.category]) map[algo.category].push(algo);
    });
    return map;
  }, [algorithms]);

  const categoryCounts = useMemo(() => {
    const counts = {};
    CATEGORIES.forEach((c) => { counts[c.key] = byCategory[c.key]?.length || 0; });
    return counts;
  }, [byCategory]);

  const handleCategoryChange = (cat) => {
    setSelectedCategory(cat);
    setSelectedAlgorithms({});
    setParams({});
    clearAlgorithmResult();
  };

  const toggleAlgorithm = (slug) => {
    setSelectedAlgorithms((prev) => {
      const next = { ...prev };
      if (next[slug]) { delete next[slug]; } else { next[slug] = true; }
      return next;
    });
  };

  const selectedSlugs = Object.keys(selectedAlgorithms);

  const isGraphTypeCompatible = (algo) => {
    if (!algo.supportedGraphTypes?.length || !currentGraph?.type) return true;
    return algo.supportedGraphTypes.includes(currentGraph.type);
  };

  const canCompare = selectedSlugs.length >= 2 && !loading && !!currentGraph;

  const handleCompare = async () => {
    if (!canCompare) {
      if (selectedSlugs.length < 2) toast.error('Select at least 2 algorithms');
      return;
    }
    const algorithmIds = selectedSlugs
      .map((slug) => byCategory[selectedCategory]?.find((a) => a.slug === slug)?.id)
      .filter(Boolean);

    await compareAlgorithms(selectedCategory, selectedSlugs, algorithmIds, params);
  };

  if (algoLoading && algorithms.length === 0) {
    return (
      <div className="flex items-center justify-center h-64">
        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-accent"></div>
      </div>
    );
  }

  if (!currentGraph) {
    return (
      <div className="space-y-6">
        <div>
          <h1 className="text-3xl font-bold">Compare Algorithms</h1>
          <p className="text-ink-soft">Select a graph first to compare algorithms</p>
        </div>
          <div className="card p-6 text-center py-12">
          <GitCompareArrows className="w-16 h-16 text-ink-muted mx-auto mb-4" />
          <p className="text-ink-soft mb-4">No graph loaded yet.</p>
          <button
            type="button"
            onClick={() => navigate('/user/graphs')}
            className="btn-primary inline-flex items-center gap-2"
          >
            Go to My Graphs
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-3xl font-bold">Compare Algorithms</h1>
        <p className="text-ink-soft">
          Comparing on &ldquo;{currentGraph.name}&rdquo; ({currentGraph.vertexCount}V / {currentGraph.edgeCount}E)
        </p>
      </div>

      {/* Category selector */}
      <div className="card p-6">
        <label htmlFor="algo-category" className="label">
          Algorithm Category
        </label>
        <select
          id="algo-category"
          value={selectedCategory}
          onChange={(e) => handleCategoryChange(e.target.value)}
          className="input-field text-sm"
        >
          <option value="">-- Select category --</option>
          {CATEGORIES.map((cat) => {
            const count = categoryCounts[cat.key];
            const disabled = count < 2;
            return (
              <option key={cat.key} value={cat.key} disabled={disabled}>
                {cat.label} ({count}){disabled ? ' \u2014 Need >=2 algorithms' : ''}
              </option>
            );
          })}
        </select>
      </div>

      {/* Algorithm multi-select */}
      {selectedCategory && (
        <div className="card p-6">
          <h3 className="text-sm font-medium text-ink mb-3">
            Select algorithms to compare (pick at least 2)
          </h3>
          <div className="space-y-2">
            {(byCategory[selectedCategory] || []).map((algo) => {
              const compatible = isGraphTypeCompatible(algo);
              return (
                <label
                  key={algo.slug}
                  className={`flex items-center gap-3 rounded-lg border px-4 py-3 transition-colors cursor-pointer ${
                    selectedAlgorithms[algo.slug]
                      ? 'border-accent bg-accent/15'
                      : 'border-edge hover:bg-night-elevated'
                  } ${!compatible ? 'opacity-50' : ''}`}
                >
                  <input
                    type="checkbox"
                    checked={!!selectedAlgorithms[algo.slug]}
                    onChange={() => toggleAlgorithm(algo.slug)}
                    disabled={!compatible}
                    className="h-4 w-4 rounded border-edge text-accent focus:ring-accent"
                  />
                  <div className="flex-1 min-w-0">
                    <span className="font-medium text-ink">{algo.name}</span>
                    <span className="ml-2 text-xs text-ink-muted">
                      {algo.timeComplexity} / {algo.spaceComplexity}
                    </span>
                    {algo.source === 'CONTRIBUTED' && (
                      <span className="ml-2 badge badge-contributor">
                        Contributed
                      </span>
                    )}
                  </div>
                  {!compatible && (
                    <span className="text-xs text-warning shrink-0">Incompatible graph type</span>
                  )}
                </label>
              );
            })}
          </div>
        </div>
      )}

      {/* Parameter inputs */}
      {selectedCategory && PARAM_FIELDS[selectedCategory] && selectedSlugs.length > 0 && (
        <div className="card p-6">
          <h3 className="text-sm font-medium text-ink mb-3">Parameters</h3>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            {PARAM_FIELDS[selectedCategory].map((field) => (
              <div key={field.name}>
                <label htmlFor={`param-${field.name}`} className="block text-sm text-ink-soft mb-1">
                  {field.label}
                </label>
                <input
                  id={`param-${field.name}`}
                  type={field.type}
                  value={params[field.name] ?? ''}
                  onChange={(e) => setParams((prev) => ({
                    ...prev,
                    [field.name]: field.type === 'number'
                      ? (e.target.value === '' ? '' : Number(e.target.value))
                      : e.target.value,
                  }))}
                  placeholder={field.name}
                  className="input-field text-sm"
                />
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Compare button */}
      {selectedCategory && selectedSlugs.length >= 2 && (
        <div>
          <button
            type="button"
            onClick={handleCompare}
            disabled={!canCompare}
            className="btn-primary flex items-center gap-2 disabled:opacity-50 disabled:cursor-not-allowed"
          >
            <GitCompareArrows className="w-5 h-5" />
            {loading ? 'Comparing...' : 'Compare Algorithms'}
          </button>
        </div>
      )}

      {/* Results */}
      {algorithmResult && (
        <div className="space-y-4">
          {algorithmResult.recommendation && (
            <div className="bg-accent/10 border border-accent/30 rounded-xl p-4">
              <h4 className="font-semibold text-accent mb-1">Recommendation</h4>
              <p className="text-accent text-sm">{algorithmResult.recommendation}</p>
            </div>
          )}
          <ResultsViewer result={algorithmResult} />
        </div>
      )}
    </div>
  );
};

export default AlgorithmCompare;
