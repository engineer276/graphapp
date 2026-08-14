import React, { useEffect, useMemo, useRef, useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { Network, ArrowLeft } from 'lucide-react';
import { useGraphStore } from '../../store/graphStore';
import GraphCanvas, { LAYOUTS } from '../../components/GraphCanvas';
import { extractNodeMetric } from '../../utils/pagerank';
import AlgorithmPanel from '../../components/AlgorithmPanel';
import ResultsViewer from '../../components/ResultsViewer';
import PlaybackControlPanel from '../../components/PlaybackControlPanel';
import ExportToolbar from '../../components/ExportToolbar';

const COMPLEXITY = {
  'Dijkstra': 'O((V + E) log V)',
  'Bellman-Ford': 'O(V · E)',
  'A*': 'O(E)',
  'Kruskal': 'O(E log E)',
  'Prim': 'O(E log V)',
  'PageRank': 'O(V + E) · iters',
  'Bounded-Degree Graph Coloring': 'O(V + E)',
  'Louvain Community Detection': 'O(E log V)',
  'CC++': 'O(n³)',
};

const edgeKey = (a, b, directed = false) => directed
  ? `${String(a)}-->${String(b)}`
  : [String(a), String(b)].sort().join('--');

// Vertex-color palette for Graph Coloring results (600-level hues, indigo excluded — node default)
const COLORING_PALETTE = ['#e11d48', '#059669', '#d97706', '#0284c7', '#7c3aed', '#65a30d', '#ea580c', '#0d9488', '#c026d3', '#2563eb'];

const CLUSTER_CATEGORIES = ['CONSTRAINT_PROGRAMMING', 'CONSTRAINED_CLUSTERING', 'CLUSTERING'];

const GraphViewer = () => {
  const { id } = useParams();
  const navigate = useNavigate();

  const {
    currentGraph,
    loading,
    fetchGraphById,
    algorithmResult,
    clearAlgorithmResult,
    clusterResult,
    clusterGraph,
    clearClusters,
    currentAlgorithmCategory,
  } = useGraphStore();

  const [currentStep, setCurrentStep] = useState(0);
  const [isPlaying, setIsPlaying] = useState(false);
  const [speed, setSpeed] = useState(1);
  const [selectedLayout, setSelectedLayout] = useState(currentGraph?.layoutStyle || 'cose');
  const cyRef = useRef(null);
  const canvasRef = useRef(null);

  useEffect(() => {
    if (currentGraph?.layoutStyle) {
      setSelectedLayout(currentGraph.layoutStyle);
    }
  }, [currentGraph?.id, currentGraph?.layoutStyle]);

  useEffect(() => {
    fetchGraphById(+id);
    return () => clearAlgorithmResult();
  }, [id, fetchGraphById, clearAlgorithmResult]);

  /* =======================
      Store algorithmInput for canvas future use
  ======================= */
  const algorithmInputRef = useRef(null);

  /* =======================
      Derive playback data
  ======================= */
  const { totalSteps, traversalOrder, kind, path, mst, steps } = useMemo(() => {
    if (!algorithmResult) {
      algorithmInputRef.current = null;
      return { totalSteps: 0, traversalOrder: [], kind: 'none', path: [], mst: [], steps: [], stepDescription: '' };
    }

    // Store algorithmInput metadata if present (for canvas future use)
    algorithmInputRef.current = algorithmResult.algorithmInput || null;

    // Prefer structured steps[] if the backend provided them.
    if (Array.isArray(algorithmResult.steps) && algorithmResult.steps.length) {
      // Normalize index-based steps to ID-based steps for GraphCanvas
      const normalizedSteps = algorithmResult.steps.map(step => {
        if (!step.data) return step;

        const data = { ...step.data };

        // Convert nodeIndices → nodeIds (resolve 0-based index → vertex label string)
        if (Array.isArray(data.nodeIndices) && currentGraph?.vertices) {
          data.nodeIds = data.nodeIndices
            .map(idx => {
              const v = currentGraph.vertices[idx];
              return v ? String(v.label ?? v.id) : null;
            })
            .filter(Boolean);
        }

        // Convert edgeIndices → edgeKeys (resolve [srcIdx, tgtIdx] → sorted "src--tgt" key)
        if (Array.isArray(data.edgeIndices) && currentGraph?.vertices) {
          data.edgeKeys = data.edgeIndices
            .map(pair => {
              const [srcIdx, tgtIdx] = pair;
              const src = currentGraph.vertices[srcIdx];
              const tgt = currentGraph.vertices[tgtIdx];
              if (!src || !tgt) return null;
              return edgeKey(String(src.label ?? src.id), String(tgt.label ?? tgt.id), currentGraph?.type === 'DIRECTED');
            })
            .filter(Boolean);
        }

        return { ...step, data };
      });

      return {
        totalSteps: normalizedSteps.length,
        traversalOrder: normalizedSteps
          .filter(s => s.type !== 'ITERATION')
          .map(s => s.nodeId || s.toNodeId || s.fromNodeId || s.description || '')
          .filter(Boolean),
        kind: 'steps',
        path: [],
        mst: [],
        steps: normalizedSteps,
        stepDescription: ''
      };
    }

    if (algorithmResult.path && algorithmResult.path.length) {
      return {
        totalSteps: algorithmResult.path.length,
        traversalOrder: algorithmResult.path,
        kind: 'path',
        path: algorithmResult.path,
        mst: [],
        steps: [],
        stepDescription: ''
      };
    }

    if (
      ['Kruskal', 'Prim'].includes(algorithmResult.algorithmName) &&
      Array.isArray(algorithmResult.result)
    ) {
      const parsed = algorithmResult.result
        .map((s, i) => {
          const m = s.match(/^(.+?)-(.+?)\s*\((.+?)\)$/);
          if (!m) return null;
          return { step: i, from: m[1].trim(), to: m[2].trim() };
        })
        .filter(Boolean);
      return {
        totalSteps: parsed.length,
        traversalOrder: parsed.map(e => `${e.from}-${e.to}`),
        kind: 'mst',
        path: [],
        mst: parsed,
        steps: [],
        stepDescription: ''
      };
    }

    return { totalSteps: 0, traversalOrder: [], kind: 'none', path: [], mst: [], steps: [], stepDescription: '' };
  }, [algorithmResult, currentGraph]);

  /* =======================
      Current step description (for structured steps)
  ======================= */
  const currentDescription = useMemo(() => {
    if (kind === 'steps' && steps[currentStep]) {
      return steps[currentStep].description || '';
    }
    return '';
  }, [kind, steps, currentStep]);

  /* =======================
      Reset playback on new result
  ======================= */
  useEffect(() => {
    // Coloring/community results auto-play when their steps assign colors (shape-based, works for contributed too)
    const isColoring = steps.some(s => s.type === 'ASSIGN_COLOR' || s.type === 'ASSIGN_COMMUNITY') && totalSteps > 0;
    setIsPlaying(isColoring);
    setCurrentStep(isColoring ? 0 : totalSteps > 0 ? totalSteps - 1 : 0);
  }, [totalSteps, algorithmResult, steps]);

  /* =======================
      Auto-advance playback (speed-aware)
  ======================= */
  const intervalRef = useRef(null);

  useEffect(() => {
    if (!isPlaying) {
      if (intervalRef.current) clearInterval(intervalRef.current);
      return;
    }

    const base = 700;
    intervalRef.current = setInterval(() => {
      setCurrentStep(prev => {
        if (prev >= totalSteps - 1) {
          setIsPlaying(false);
          return totalSteps - 1;
        }
        return prev + 1;
      });
    }, base / speed);

    return () => clearInterval(intervalRef.current);
  }, [isPlaying, totalSteps, speed]);

  /* =======================
      Fit graph when algorithm result updates
  ======================= */
  useEffect(() => {
    if (algorithmResult) {
      const t = setTimeout(() => canvasRef.current?.fitGraph(), 250);
      return () => clearTimeout(t);
    }
  }, [algorithmResult]);

  /* =======================
      Build active highlight sets
  ======================= */
  const { highlightPath, highlightEdges, mstEdges } = useMemo(() => {
    if (kind === 'path') {
      const activePath = path.slice(0, currentStep + 1);
      const activeEdges = activePath
        .slice(0, -1)
        .map((v, i) => edgeKey(activePath[i], activePath[i + 1], currentGraph?.type === 'DIRECTED'));
      return { highlightPath: activePath, highlightEdges: activeEdges, mstEdges: [] };
    }

    if (kind === 'mst') {
      return { highlightPath: [], highlightEdges: [], mstEdges: mst.slice(0, currentStep + 1) };
    }

    // Step-walk results (builtin + contributed): progressive path highlight.
    // BFS/DFS/coloring/Louvain excluded — GraphCanvas renders those with dedicated visuals.
    const walkExcluded = ['BFS', 'DFS', 'M-Coloring (Backtracking)', 'Bounded-Degree Graph Coloring', 'Louvain Community Detection'];
    if (kind === 'steps' && !walkExcluded.includes(algorithmResult?.algorithmName)) {
      const visitedNodes = [];
      const seenNodes = new Set();
      const visitedEdges = [];
      const seenEdges = new Set();
      const pushNode = (n) => {
        if (n == null) return;
        const s = String(n);
        if (!seenNodes.has(s)) { seenNodes.add(s); visitedNodes.push(s); }
      };
      const pushEdge = (a, b) => {
        if (a == null || b == null) return;
        const k = edgeKey(String(a), String(b), currentGraph?.type === 'DIRECTED');
        if (!seenEdges.has(k)) { seenEdges.add(k); visitedEdges.push(k); }
      };
      for (let i = 0; i <= currentStep && i < steps.length; i++) {
        const s = steps[i];
        if (!s) continue;
        pushNode(s.nodeId);
        pushNode(s.fromNodeId);
        pushNode(s.toNodeId);
        if (s.fromNodeId != null && s.toNodeId != null) {
          pushEdge(s.fromNodeId, s.toNodeId);
        }
      }
      return { highlightPath: visitedNodes, highlightEdges: visitedEdges, mstEdges: [] };
    }

    // Max Clique: static result (List<String> of vertex names) — highlight the clique vertices
    if (
      algorithmResult?.algorithmName === 'Bron-Kerbosch Max Clique' &&
      Array.isArray(algorithmResult.result)
    ) {
      const cliqueVertices = algorithmResult.result.map(String);
      const cliqueEdges = [];
      for (let i = 0; i < cliqueVertices.length; i++) {
        for (let j = i + 1; j < cliqueVertices.length; j++) {
          cliqueEdges.push(edgeKey(cliqueVertices[i], cliqueVertices[j], currentGraph?.type === 'DIRECTED'));
        }
      }
      return {
        highlightPath: cliqueVertices,
        highlightEdges: cliqueEdges,
        mstEdges: []
      };
    }

    return { highlightPath: [], highlightEdges: [], mstEdges: [] };
  }, [kind, path, mst, steps, currentStep, currentGraph?.type, algorithmResult]);

  /* =======================
      PageRank node scores (canvas coloring) — vertex labels are the ids
  ======================= */
  const nodeScores = useMemo(() => {
    if (
      algorithmResult?.algorithmName !== 'PageRank' ||
      !Array.isArray(algorithmResult.result)
    ) {
      return undefined;
    }
    const map = {};
    algorithmResult.result.forEach(item => {
      if (item && item.vertex != null && typeof item.score === 'number') {
        map[String(item.vertex)] = { score: item.score, rank: item.rank };
      }
    });
    return Object.keys(map).length ? map : undefined;
  }, [algorithmResult]);

  const nodeMetric = useMemo(() => {
    if (!algorithmResult) return null;
    return extractNodeMetric(algorithmResult.algorithmName, algorithmResult.result);
  }, [algorithmResult]);

  const metricRange = useMemo(() => {
    if (!nodeMetric) return { min: 0, max: 0 };
    const values = Object.values(nodeMetric).filter(v => typeof v === 'number');
    if (values.length === 0) return { min: 0, max: 0 };
    return { min: Math.min(...values), max: Math.max(...values) };
  }, [nodeMetric]);

  /* =======================
      Graph Coloring node colors (canvas fill) — progressive from steps,
      static from result when no steps (greedy path)
  ======================= */
  const nodeColors = useMemo(() => {
    if (!Array.isArray(algorithmResult?.result)) return undefined;

    // CC++ cluster coloring: result is Array<{vertex, cluster}> where cluster is a string root label
    if (algorithmResult?.algorithmName === 'CC++' && algorithmResult.result.length > 0
        && typeof algorithmResult.result[0]?.cluster === 'string') {
      const uniqueRoots = [...new Set(algorithmResult.result.map(r => r.cluster))].sort();
      if (uniqueRoots.length === 0) return undefined;
      const map = {};
      algorithmResult.result.forEach(item => {
        if (item?.vertex != null) {
          const idx = uniqueRoots.indexOf(item.cluster);
          map[String(item.vertex)] = COLORING_PALETTE[idx % COLORING_PALETTE.length];
        }
      });
      return Object.keys(map).length ? map : undefined;
    }

    const hasAssignSteps = steps.some(s => s.type === 'ASSIGN_COLOR' || s.type === 'ASSIGN_COMMUNITY');
    const hasColorData = algorithmResult.result.some(item => item?.vertex != null && (typeof item.color === 'number' || typeof item.community === 'number'));
    if (!hasAssignSteps && !hasColorData) return undefined;
    const map = {};
    if (hasAssignSteps && steps.length) {
      for (let i = 0; i <= currentStep; i++) {
        const s = steps[i];
        if (!s?.nodeId) continue;
        if (s.type === 'ASSIGN_COLOR') {
          const c = Number(s.data?.color);
          map[String(s.nodeId)] = COLORING_PALETTE[Number.isInteger(c) ? c % COLORING_PALETTE.length : 0];
        } else if (s.type === 'ASSIGN_COMMUNITY') {
          const c = Number(s.data?.community);
          map[String(s.nodeId)] = COLORING_PALETTE[Number.isInteger(c) ? c % COLORING_PALETTE.length : 0];
        } else if (s.type === 'BACKTRACK') {
          delete map[String(s.nodeId)];
        }
      }
      // Communities that kept their initial label never get an ASSIGN_COMMUNITY step —
      // reveal them from the final result so the last frame matches the static coloring.
      if (currentStep >= steps.length - 1) {
        algorithmResult.result.forEach(item => {
          if (item?.vertex != null && typeof item.community === 'number' && !map[String(item.vertex)]) {
            map[String(item.vertex)] = COLORING_PALETTE[item.community % COLORING_PALETTE.length];
          }
        });
      }
    } else {
      algorithmResult.result.forEach(item => {
        const key = typeof item.color === 'number' ? item.color : item.community;
        if (item?.vertex != null && typeof key === 'number') {
          map[String(item.vertex)] = COLORING_PALETTE[key % COLORING_PALETTE.length];
        }
      });
    }
    return Object.keys(map).length ? map : undefined;
  }, [algorithmResult, steps, currentStep]);

  if (loading) {
    return (
      <div className="flex items-center justify-center h-64">
        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-primary-600"></div>
      </div>
    );
  }

  if (!currentGraph) {
    return (
      <div className="card text-center py-12">
        <Network className="w-16 h-16 text-gray-400 mx-auto mb-4" />
        <h3 className="text-xl font-semibold text-gray-700 mb-2">
          Graph Not Found
        </h3>
        <p className="text-gray-600 mb-6">
          The graph could not be loaded. It may have been deleted or you may not have permission to view it.
        </p>
        <button
          onClick={() => navigate('/user/graphs')}
          className="btn-primary inline-flex items-center gap-2"
        >
          <ArrowLeft className="w-4 h-4" />
          Back to My Graphs
        </button>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="card flex items-center justify-between">
        <div>
          <h2 className="text-2xl font-bold">Graph Workspace</h2>
          <p className="text-sm text-gray-500">
            {currentGraph.name || `Graph #${currentGraph.id}`}
          </p>
        </div>
        <div className="flex items-center gap-3">
          {algorithmResult && (
            <span className="px-3 py-1 bg-primary-600 text-white rounded-full text-sm font-semibold">
              {algorithmResult.algorithmName}
            </span>
          )}
          <select
            value={selectedLayout}
            onChange={(e) => setSelectedLayout(e.target.value)}
            className="input-field text-sm py-1 px-2 w-32"
          >
            {LAYOUTS.map((l) => (
              <option key={l} value={l}>{l.charAt(0).toUpperCase() + l.slice(1)}</option>
            ))}
          </select>
          {CLUSTER_CATEGORIES.includes(currentAlgorithmCategory) && (
            <button
              onClick={() => {
                if (clusterResult) {
                  clearClusters();
                } else {
                  clusterGraph(currentGraph.id);
                }
              }}
              className={`px-3 py-1 rounded text-sm font-medium transition-colors ${
                clusterResult
                  ? 'bg-purple-500 text-white hover:bg-purple-600'
                  : 'bg-gray-700 text-gray-300 hover:bg-gray-600'
              }`}
            >
              {clusterResult ? 'Ungroup' : 'Cluster'}
            </button>
          )}
          <ExportToolbar graphId={currentGraph.id} cy={cyRef.current} />
        </div>
      </div>

      {/* App layout */}
      <div className="grid lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2 space-y-6">
          <div className="relative">
            <GraphCanvas
              ref={canvasRef}
              graph={currentGraph}
              highlightPath={highlightPath}
              highlightEdges={highlightEdges}
              mstEdges={mstEdges}
              steps={steps}
              currentStep={currentStep}
              algorithmName={algorithmResult?.algorithmName}
              layout={selectedLayout}
              nodeScores={nodeScores}
              nodeColors={nodeColors}
              nodeMetric={nodeMetric}
              metricMin={metricRange.min}
              metricMax={metricRange.max}
              clusterResult={clusterResult}
              onCyReady={(cy) => { cyRef.current = cy; }}
            />

            {algorithmResult && totalSteps > 0 && (
              <div className="absolute bottom-4 left-1/2 -translate-x-1/2 w-[min(92%,680px)] z-20">
                <PlaybackControlPanel
                  isPlaying={isPlaying}
                  currentStep={currentStep}
                  totalSteps={totalSteps}
                  onPlayPause={() => {
                    if (totalSteps <= 0) return;
                    if (currentStep >= totalSteps - 1) {
                      setCurrentStep(0);
                      setIsPlaying(true);
                    } else {
                      setIsPlaying(p => !p);
                    }
                  }}
                  onPrev={() => { setIsPlaying(false); setCurrentStep(s => Math.max(0, s - 1)); }}
                  onNext={() => { setIsPlaying(false); setCurrentStep(s => Math.min(totalSteps - 1, s + 1)); }}
                  onReset={() => { setIsPlaying(false); setCurrentStep(0); }}
                  onLast={() => { setIsPlaying(false); setCurrentStep(totalSteps - 1); }}
                  onSpeedChange={setSpeed}
                  speed={speed}
                  executionTimeMs={algorithmResult?.executionTimeMs}
                  complexity={COMPLEXITY[algorithmResult?.algorithmName] || null}
                  traversalOrder={traversalOrder}
                  stepDescription={currentDescription}
                  algorithmName={algorithmResult?.algorithmName}
                  className="bg-white/95 backdrop-blur shadow-xl"
                />
              </div>
            )}
          </div>

          {algorithmResult ? (
            <ResultsViewer result={algorithmResult} />
          ) : (
            <div className="card text-center py-8 text-gray-400">
              <p>No algorithm result yet</p>
            </div>
          )}
        </div>

        <div className="lg:col-span-1">
          <AlgorithmPanel
            graphId={currentGraph.id}
            vertices={currentGraph.vertices}
          />
        </div>
      </div>
    </div>
  );
};

export default GraphViewer;
