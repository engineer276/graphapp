import React, { useState } from 'react';
import { useGraphStore } from '../store/graphStore';
import useAlgorithmCompatibility from '../hooks/useAlgorithmCompatibility';
import AlgorithmCategorySection from './RunAlgorithmPanel/AlgorithmCategorySection';
import CategoryParameterUI from './RunAlgorithmPanel/CategoryParameterUI';
import { graphAPI } from '../services/api';
import { Play, TrendingUp, Network, Users, BarChart3, Palette, Boxes, AlertCircle, Loader, RefreshCw, WifiOff } from 'lucide-react';
import toast from 'react-hot-toast';

const CATEGORY_ICONS = {
  SHORTEST_PATH: TrendingUp,
  MST: Network,
  MINIMUM_SPANNING_TREE: Network,
  TRAVERSAL: Users,
  CENTRALITY: BarChart3,
  CLIQUE: Users,
  GRAPH_COLORING: Palette,
  COMMUNITY_DETECTION: Boxes,
  CLUSTERING: Boxes,
  CONSTRAINED_CLUSTERING: Boxes,
  OTHER: BarChart3,
};

const CATEGORY_LABELS = {
  SHORTEST_PATH: 'Shortest Path',
  MST: 'Minimum Spanning Tree',
  MINIMUM_SPANNING_TREE: 'Minimum Spanning Tree',
  TRAVERSAL: 'Traversal',
  CENTRALITY: 'Centrality',
  CLIQUE: 'Clique',
  GRAPH_COLORING: 'Graph Coloring',
  COMMUNITY_DETECTION: 'Community Detection',
  CLUSTERING: 'Clustering',
  CONSTRAINED_CLUSTERING: 'Constrained Clustering',
  OTHER: 'Other',
};

const AlgorithmPanel = ({ graphId, vertices }) => {
  const { runAlgorithm, loading: storeLoading } = useGraphStore();
  const { algorithms, loading: compatLoading, error, isOffline, retry } = useAlgorithmCompatibility(graphId);
  const [selectedSlug, setSelectedSlug] = useState('');
  const [paramValues, setParamValues] = useState({});

  const grouped = algorithms.reduce((acc, algo) => {
    const cat = algo.category || 'OTHER';
    if (!acc[cat]) acc[cat] = [];
    acc[cat].push(algo);
    return acc;
  }, {});

  const getCurrentAlgorithm = () => {
    return algorithms.find(a => a.slug === selectedSlug) || null;
  };

  const currentAlgo = getCurrentAlgorithm();

  const handleRun = async () => {
    if (!currentAlgo) return;

    const params = { graphId };
    const inputParams = currentAlgo.inputParameters || [];
    let cannotLinkGraphId = null;

    inputParams.forEach((p) => {
      const val = paramValues[p.name];
      if (val === undefined || val === '') return;

      if (p.type === 'vertex') {
        if (p.name === 'source' || p.name === 'sourceVertex') params.sourceVertex = val;
        else if (p.name === 'target' || p.name === 'targetVertex') params.targetVertex = val;
      } else if (p.type === 'graph') {
        if (!params.parameters) params.parameters = {};
        params.parameters[p.name] = Number(val);
        cannotLinkGraphId = Number(val);
      } else if (p.type === 'number') {
        if (!params.parameters) params.parameters = {};
        params.parameters[p.name] = Number(val);
      } else if (p.type === 'boolean') {
        if (val === true) {
          if (!params.parameters) params.parameters = {};
          params.parameters[p.name] = true;
        }
      } else {
        if (!params.parameters) params.parameters = {};
        params.parameters[p.name] = val;
      }
    });

    if (cannotLinkGraphId) {
      // Always fetch H fresh — list entries may be stale or lack vertices
      let selectedGraph = null;
      try {
        const res = await graphAPI.getById(cannotLinkGraphId);
        selectedGraph = res.data;
      } catch {
        // skip validation — backend tolerates mismatched vertex labels
        await runAlgorithm(currentAlgo, params);
        return;
      }
      if (!selectedGraph) {
        await runAlgorithm(currentAlgo, params);
        return;
      }
      // Backend ConstrainedClusteringService silently drops H edges whose endpoints are
      // not in G — block that case explicitly instead of requiring identical label sets
      // (H may legitimately contain extra vertices, e.g. generated graphs of equal size).
      const currentSet = new Set((vertices || []).map(item => typeof item === 'string' ? item : item.label));
      const referenced = [...new Set(
        (selectedGraph.edges || [])
          .flatMap(e => [e.source ?? e.from, e.target ?? e.to])
          .filter(Boolean)
          .map(String)
      )];
      const missing = referenced.filter(l => !currentSet.has(l));
      if (missing.length > 0) {
        toast.error(`CANNOT-LINK graph (H) references vertices not in graph (G): ${missing.join(', ')}`);
        return;
      }
    }

    await runAlgorithm(currentAlgo, params);
  };

  const loading = storeLoading || compatLoading;

  return (
    <div className="card">
      <div className="flex items-center justify-between mb-4">
        <h3 className="text-xl font-bold flex items-center gap-2">
          <BarChart3 className="w-5 h-5" />
          Run Algorithm
        </h3>
        <button
          onClick={retry}
          disabled={compatLoading}
          className="text-gray-400 hover:text-primary-600 transition-colors disabled:opacity-40"
          title="Refresh algorithm list"
        >
          <RefreshCw className={`w-4 h-4 ${compatLoading ? 'animate-spin' : ''}`} />
        </button>
      </div>

      <div className="space-y-4">
        {isOffline && (
          <div className="p-4 bg-amber-50 text-amber-700 rounded-lg text-sm flex flex-col gap-2">
            <div className="flex items-center gap-2">
              <WifiOff className="w-4 h-4 flex-shrink-0" />
              <span>Backend is offline</span>
            </div>
            <p className="text-xs text-amber-600">Start the server to load algorithms.</p>
            <button
              onClick={retry}
              className="flex items-center gap-1 text-xs text-amber-700 underline hover:text-amber-800"
            >
              <RefreshCw className="w-3 h-3" />
              Retry
            </button>
          </div>
        )}

        {error && !isOffline && (
          <div className="p-3 bg-red-50 text-red-700 rounded-lg text-sm flex items-center gap-2">
            <AlertCircle className="w-4 h-4 flex-shrink-0" />
            <span>{error}</span>
            <button onClick={retry} className="ml-auto text-xs underline">Retry</button>
          </div>
        )}

        {compatLoading && algorithms.length === 0 && (
          <div className="flex items-center justify-center gap-2 py-4 text-gray-500">
            <Loader className="w-4 h-4 animate-spin" />
            Loading algorithms...
          </div>
        )}

        {!error && !isOffline && !compatLoading && algorithms.length === 0 && (
          <div className="text-center py-8 text-gray-400 text-sm">
            No algorithms available for this graph
          </div>
        )}

        {!error && !isOffline && !compatLoading && Object.entries(grouped).map(([category, algos]) => {
          const IconComponent = CATEGORY_ICONS[category] || BarChart3;
          const label = CATEGORY_LABELS[category] || category;
          return (
            <AlgorithmCategorySection
              key={category}
              category={label}
              icon={IconComponent}
              algorithms={algos}
              selectedSlug={selectedSlug}
              onSelect={(slug) => {
              setSelectedSlug(slug);
              const algo = algorithms.find(a => a.slug === slug);
              const defaults = {};
              (algo?.inputParameters || []).forEach((p) => {
                if (p.defaultValue !== undefined && p.defaultValue !== null && p.defaultValue !== '') {
                  defaults[p.name] = p.defaultValue;
                }
              });
              setParamValues(defaults);
            }}
            />
          );
        })}

        <CategoryParameterUI
          inputParameters={currentAlgo?.inputParameters || []}
          vertices={vertices}
          values={paramValues}
          onChange={(name, value) => setParamValues((prev) => ({ ...prev, [name]: value }))}
        />

        <button
          onClick={handleRun}
          disabled={loading}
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