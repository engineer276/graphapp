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
import { VISUALIZATION_KIND_MAP } from '../../constants/visualizationPatterns';

const COMPLEXITY = {
  'Dijkstra': 'O((V + E) log V)',
  'Bellman-Ford': 'O(V · E)',
  'A*': 'O(E)',
  'Kruskal': 'O(E log E)',
  'Prim': 'O(E log V)',
  'PageRank': 'O(V + E) · iters',
  'Bounded-Degree Graph Coloring': 'O(V + E)',
  'Label Propagation Community Detection': 'O(V + E) · iters',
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
  const { totalSteps, traversalOrder, kind, path, steps } = useMemo(() => {
    if (!algorithmResult) {
      algorithmInputRef.current = null;
      return { totalSteps: 0, traversalOrder: [], kind: 'none', path: [], mst: [], steps: [], stepDescription: '' };
    }

    // Store algorithmInput metadata if present (for canvas future use)
    algorithmInputRef.current = algorithmResult.algorithmInput || null;

    const normalizeSteps = (rawSteps) => {
      if (!Array.isArray(rawSteps) || !rawSteps.length) return [];
      return rawSteps.map(step => {
        if (!step.data) return step;
        const data = { ...step.data };
        if (Array.isArray(data.nodeIndices) && currentGraph?.vertices) {
          data.nodeIds = data.nodeIndices
            .map(idx => { const v = currentGraph.vertices[idx]; return v ? String(v.label ?? v.id) : null; })
            .filter(Boolean);
        }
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
    };

    const normalizedSteps = normalizeSteps(algorithmResult.steps);

    // Derive kind from visualizationType — no guessing from steps/path presence
    const vizType = algorithmResult?.visualizationType || null;
    let derivedKind;
    if (!vizType) {
      console.warn('[GraphViewer] No visualizationType for algorithm:', algorithmResult?.algorithmName);
      derivedKind = 'none';
    } else {
      derivedKind = VISUALIZATION_KIND_MAP[vizType] || 'none';
    }

    const stepCount = normalizedSteps.length;
    const traversalOrder = normalizedSteps
      .filter(s => s.type !== 'ITERATION')
      .map(s => s.nodeId || s.toNodeId || s.fromNodeId || s.description || '')
      .filter(Boolean);

    // Shortest-path with a non-empty path gets one extra "reveal" step at the end
    const hasPath = algorithmResult.path && algorithmResult.path.length > 0;

    return {
      totalSteps: (derivedKind === 'path' && stepCount > 0 && hasPath)
        ? stepCount + 1  // +1 for the path reveal step
        : stepCount || (algorithmResult.path || []).length || 0,
      traversalOrder,
      kind: derivedKind,
      path: algorithmResult.path || [],   // keep path — never zero it
      mst: [],
      steps: normalizedSteps,
      stepDescription: ''
    };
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
    // Any step-by-step result auto-plays from step 0 (shortest-path/traversal/coloring/MST/community)
    setIsPlaying(totalSteps > 0);
    setCurrentStep(0);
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
    const isDirected = currentGraph?.type === 'DIRECTED';

    switch (kind) {
      case 'path': {
        // Shortest-path with exploration steps: accumulate visited during playback, show full path at end
        if (steps.length > 0 && currentStep < totalSteps - 1) {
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
            const k = edgeKey(String(a), String(b), isDirected);
            if (!seenEdges.has(k)) { seenEdges.add(k); visitedEdges.push(k); }
          };
          for (let i = 0; i <= currentStep && i < steps.length; i++) {
            const s = steps[i];
            if (!s) continue;
            pushNode(s.nodeId);
            pushNode(s.fromNodeId);
            pushNode(s.toNodeId);
            if (s.data && Array.isArray(s.data.nodeIds)) s.data.nodeIds.forEach(pushNode);
            if (s.fromNodeId != null && s.toNodeId != null) {
              pushEdge(s.fromNodeId, s.toNodeId);
            }
          }
          return { highlightPath: visitedNodes, highlightEdges: visitedEdges, mstEdges: [] };
        }
        // Final step or no steps — show the full shortest path
        const hlPath = (path || []).map(String);
        const hlEdges = hlPath.slice(0, -1).map((v, i) => edgeKey(hlPath[i], hlPath[i + 1], isDirected));
        return { highlightPath: hlPath, highlightEdges: hlEdges, mstEdges: [] };
      }

      case 'subgraph': {
        // FINAL_SUBGRAPH — Kruskal/Prim/Bron-Kerbosch: highlight tree/clique edges
        // Handles: array of edge strings ["A-B (1.50)"], array of {from,to} objects,
        // array of vertex strings ["A","B","C"] (clique → complete subgraph), and
        // legacy object-key results {mstEdges: [...]}/{edges: [...]}/{cliqueEdges: [...]}

        // Built-in Kruskal/Prim now emit ADD_EDGE steps — accumulate the tree edge-by-edge for playback
        if (steps.length > 0) {
          const seen = new Set();
          const nodes = new Set();
          const mst = [];
          for (let i = 0; i <= currentStep && i < steps.length; i++) {
            const s = steps[i];
            if (!s || s.fromNodeId == null || s.toNodeId == null) continue;
            const k = edgeKey(String(s.fromNodeId), String(s.toNodeId), isDirected);
            if (seen.has(k)) continue;
            seen.add(k);
            mst.push({ from: String(s.fromNodeId), to: String(s.toNodeId) });
            nodes.add(String(s.fromNodeId));
            nodes.add(String(s.toNodeId));
          }
          return { highlightPath: [...nodes], highlightEdges: [...seen], mstEdges: mst };
        }

        const raw = algorithmResult?.result;
        let mst;
        if (Array.isArray(raw)) {
          const edgePattern = /^(.+?)\s*-\s*(.+?)\s*\(/;
          const isEdgeString = raw.length > 0 && typeof raw[0] === 'string' && edgePattern.test(raw[0]);
          const isObjectEdge = raw.length > 0 && typeof raw[0] === 'object' && (raw[0].from != null || raw[0].source != null);
          if (isEdgeString) {
            // Built-in Kruskal/Prim: ["A-B (1.50)", "B-C (2.00)"]
            mst = raw.map(s => {
              const m = String(s).match(edgePattern);
              return m ? { from: m[1].trim(), to: m[2].trim() } : null;
            }).filter(Boolean);
          } else if (isObjectEdge) {
            // Contributor: [{from:"A",to:"B",weight:1}]
            mst = raw.map(e => ({ from: String(e.from || e.source), to: String(e.to || e.target) }));
          } else {
            // Built-in MaxClique: ["A","B","C"] — build complete subgraph
            const verts = raw.map(String);
            mst = [];
            for (let i = 0; i < verts.length; i++) {
              for (let j = i + 1; j < verts.length; j++) {
                mst.push({ from: verts[i], to: verts[j] });
              }
            }
          }
        } else {
          // Legacy object-key shape: {mstEdges:[...]}/{edges:[...]}/{cliqueEdges:[...]}
          const edgeList = raw?.mstEdges || raw?.edges || raw?.cliqueEdges || [];
          mst = edgeList.map(e => {
            if (typeof e === 'string') {
              const parsed = e.match(/^(.+?)-(.+?)\s*\((.+?)\)$/);
              return parsed ? { from: parsed[1].trim(), to: parsed[2].trim() } : null;
            }
            return { from: String(e.from || e.source), to: String(e.to || e.target) };
          }).filter(Boolean);
        }
        const mstE = mst.map(e => edgeKey(e.from, e.to, isDirected));
        const nodeSet = new Set();
        mst.forEach(e => { nodeSet.add(e.from); nodeSet.add(e.to); });
        return { highlightPath: [...nodeSet], highlightEdges: mstE, mstEdges: mst };
      }

      case 'heatmap':
        // VALUE_HEATMAP — PageRank: node styling handled by GraphCanvas nodeScores
        return { highlightPath: [], highlightEdges: [], mstEdges: [] };

      case 'steps': {
        // TRAVERSAL_TRAIL — BFS/DFS: accumulated visited walk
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
          const k = edgeKey(String(a), String(b), isDirected);
          if (!seenEdges.has(k)) { seenEdges.add(k); visitedEdges.push(k); }
        };
        for (let i = 0; i <= currentStep && i < steps.length; i++) {
          const s = steps[i];
          if (!s) continue;
          pushNode(s.nodeId);
          pushNode(s.fromNodeId);
          pushNode(s.toNodeId);
          if (s.data && Array.isArray(s.data.nodeIds)) s.data.nodeIds.forEach(pushNode);
          if (s.fromNodeId != null && s.toNodeId != null) {
            pushEdge(s.fromNodeId, s.toNodeId);
          }
        }
        return { highlightPath: visitedNodes, highlightEdges: visitedEdges, mstEdges: [] };
      }

      case 'coloring':
      case 'cluster':
        return { highlightPath: [], highlightEdges: [], mstEdges: [] };

      default:
        return { highlightPath: [], highlightEdges: [], mstEdges: [] };
    }
  }, [kind, path, steps, currentStep, currentGraph?.type, algorithmResult, totalSteps]);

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
        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-accent"></div>
      </div>
    );
  }

  if (!currentGraph) {
    return (
      <div className="card text-center py-12">
        <Network className="w-16 h-16 text-ink-muted mx-auto mb-4" />
          <h3 className="text-xl font-semibold text-ink mb-2">
            Graph Not Found
        </h3>
          <p className="text-ink-soft mb-6">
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
          <p className="text-ink-muted">
            {currentGraph.name || `Graph #${currentGraph.id}`}
          </p>
        </div>
        <div className="flex items-center gap-3">
          {algorithmResult && (
            <span className="px-3 py-1 bg-accent text-white rounded-full text-sm font-semibold">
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
                  ? 'bg-accent text-white hover:bg-accent/90'
                  : 'bg-night-elevated text-ink-soft hover:bg-night'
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
              visualizationType={algorithmResult?.visualizationType}
              layout={selectedLayout}
              nodeScores={nodeScores}
              nodeColors={nodeColors}
              nodeMetric={nodeMetric}
              metricMin={metricRange.min}
              metricMax={metricRange.max}
              clusterResult={clusterResult}
              onCyReady={(cy) => { cyRef.current = cy; }}
            />

            {algorithmResult && !algorithmResult.visualizationType && (
              <div className="mt-3 bg-warning/10 border border-warning/30 rounded-lg p-3 text-sm text-warning">
                Algorithm &quot;{algorithmResult.algorithmName}&quot; has no visualizationType configured. Contact admin to re-approve.
              </div>
            )}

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
                  className="bg-night-surface/95 backdrop-blur shadow-xl"
                />
              </div>
            )}
          </div>

          {algorithmResult ? (
            <ResultsViewer result={algorithmResult} />
          ) : (
            <div className="card text-center py-8 text-ink-muted">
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
