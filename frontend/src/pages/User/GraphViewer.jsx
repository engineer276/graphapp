import React, { useEffect, useMemo, useRef, useState } from 'react';
import { useParams } from 'react-router-dom';
import { useGraphStore } from '../../store/graphStore';
import GraphCanvas from '../../components/GraphCanvas';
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
  'Bounded-Degree Coloring': 'O(V + E)',
  'Louvain Community Detection': 'O(E log V)',
};

const edgeKey = (a, b) => [String(a), String(b)].sort().join('--');

const GraphViewer = () => {
  const { id } = useParams();

  const {
    currentGraph,
    fetchGraphById,
    algorithmResult,
    clearAlgorithmResult
  } = useGraphStore();

  const [currentStep, setCurrentStep] = useState(0);
  const [isPlaying, setIsPlaying] = useState(false);
  const [speed, setSpeed] = useState(1);
  const cyRef = useRef(null);

  useEffect(() => {
    fetchGraphById(+id);
    return () => clearAlgorithmResult();
  }, [id]);

  /* =======================
      Derive playback data
  ======================= */
  const { totalSteps, traversalOrder, kind, path, mst, steps, stepDescription } = useMemo(() => {
    if (!algorithmResult) {
      return { totalSteps: 0, traversalOrder: [], kind: 'none', path: [], mst: [], steps: [], stepDescription: '' };
    }

    // Prefer structured steps[] if the backend provided them.
    if (Array.isArray(algorithmResult.steps) && algorithmResult.steps.length) {
      return {
        totalSteps: algorithmResult.steps.length,
        traversalOrder: algorithmResult.steps.map(s => s.nodeId || s.description || '').filter(Boolean),
        kind: 'steps',
        path: [],
        mst: [],
        steps: algorithmResult.steps,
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
  }, [algorithmResult]);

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
    setIsPlaying(false);
    setCurrentStep(totalSteps > 0 ? totalSteps - 1 : 0);
  }, [totalSteps]);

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
     Build active highlight sets
  ======================= */
  const { highlightPath, highlightEdges, mstEdges } = useMemo(() => {
    if (kind === 'path') {
      const activePath = path.slice(0, currentStep + 1);
      const activeEdges = activePath
        .slice(0, -1)
        .map((v, i) => edgeKey(activePath[i], activePath[i + 1]));
      return { highlightPath: activePath, highlightEdges: activeEdges, mstEdges: [] };
    }

    if (kind === 'mst') {
      return { highlightPath: [], highlightEdges: [], mstEdges: mst.slice(0, currentStep + 1) };
    }

    return { highlightPath: [], highlightEdges: [], mstEdges: [] };
  }, [kind, path, mst, currentStep]);

  if (!currentGraph) return null;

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
          <ExportToolbar graphId={currentGraph.id} cy={cyRef.current} />
        </div>
      </div>

      {/* App layout */}
      <div className="grid lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2 space-y-6">
          <div className="relative">
            <GraphCanvas
              graph={currentGraph}
              highlightPath={highlightPath}
              highlightEdges={highlightEdges}
              mstEdges={mstEdges}
              steps={steps}
              currentStep={currentStep}
              algorithmName={algorithmResult?.algorithmName}
              layout={currentGraph.layoutStyle || 'cose'}
              onCyReady={(cy) => { cyRef.current = cy; }}
            />

            {algorithmResult && (
              <div className="absolute bottom-4 left-1/2 -translate-x-1/2 w-[min(92%,680px)] z-20">
                <PlaybackControlPanel
                  isPlaying={isPlaying}
                  currentStep={currentStep}
                  totalSteps={totalSteps}
                  onPlayPause={() => totalSteps > 0 && setIsPlaying(p => !p)}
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

          <ResultsViewer result={algorithmResult} />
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
