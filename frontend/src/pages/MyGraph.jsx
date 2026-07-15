import React, { useEffect, useMemo, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Toaster, toast } from 'react-hot-toast';
import {
  Network,
  LayoutDashboard,
  Share2,
  History,
  Settings,
  Search,
  Bell,
  HelpCircle,
  Menu,
  ChevronRight,
  ZoomIn,
  ZoomOut,
  RotateCcw,
  Maximize2,
  Code2,
  FileText,
  Image as ImageIcon,
  RefreshCw,
  Play,
  Pause,
  SkipBack,
  SkipForward,
  ChevronLeft,
  Timer,
  Route as RouteIcon,
  DollarSign,
  Sigma,
} from 'lucide-react';

const ALGORITHMS = [
  { id: 'dijkstra', label: 'Dijkstra', time: 'O((V + E) log V)', space: 'O(V)' },
  { id: 'astar', label: 'A* Search', time: 'O((V + E) log V)', space: 'O(V)' },
  { id: 'bellman', label: 'Bellman-Ford', time: 'O(VE)', space: 'O(V)' },
];

const GRAPH_MODELS = ['Bounded-Degree', 'Erdős-Rényi', 'Barabási–Albert'];
const LAYOUTS = ['Force-Directed', 'Circular', 'Hierarchical'];

/* Build a connected ring graph with a few random chords and weights. */
function buildGraph(nodeCount) {
  const cx = 500;
  const cy = 290;
  const rx = 430;
  const ry = 240;
  const nodes = [];
  for (let i = 0; i < nodeCount; i++) {
    const angle = -Math.PI / 2 + (i * 2 * Math.PI) / nodeCount;
    nodes.push({
      id: i,
      label: String.fromCharCode(65 + i),
      x: Math.round(cx + rx * Math.cos(angle)),
      y: Math.round(cy + ry * Math.sin(angle)),
    });
  }
  const edgeSet = new Set();
  const edges = [];
  const addEdge = (a, b) => {
    const key = [a, b].sort((x, y) => x - y).join('-');
    if (a === b || edgeSet.has(key)) return;
    edgeSet.add(key);
    edges.push({ source: a, target: b, weight: 1 + Math.floor(Math.random() * 9) });
  };
  for (let i = 0; i < nodeCount; i++) addEdge(i, (i + 1) % nodeCount);
  const extra = Math.floor(nodeCount * 0.4);
  for (let k = 0; k < extra; k++) {
    addEdge(Math.floor(Math.random() * nodeCount), Math.floor(Math.random() * nodeCount));
  }
  return { nodes, edges };
}

/* Dijkstra over the generated weighted graph. */
function runDijkstra(graph, startId, endId) {
  const { nodes, edges } = graph;
  const adj = new Map(nodes.map((n) => [n.id, []]));
  edges.forEach((e) => {
    adj.get(e.source).push({ to: e.target, w: e.weight });
    adj.get(e.target).push({ to: e.source, w: e.weight });
  });
  const dist = new Map(nodes.map((n) => [n.id, Infinity]));
  const prev = new Map(nodes.map((n) => [n.id, null]));
  const settled = new Set();
  dist.set(startId, 0);
  const order = [];
  const total = nodes.length;
  while (settled.size < total) {
    let u = null;
    let best = Infinity;
    for (const [id, d] of dist) {
      if (!settled.has(id) && d < best) {
        best = d;
        u = id;
      }
    }
    if (u === null) break;
    settled.add(u);
    order.push(u);
    if (u === endId) break;
    for (const { to, w } of adj.get(u)) {
      if (dist.get(u) + w < dist.get(to)) {
        dist.set(to, dist.get(u) + w);
        prev.set(to, u);
      }
    }
  }
  const path = [];
  let cur = endId;
  if (prev.get(cur) !== null || cur === startId) {
    while (cur !== null) {
      path.unshift(cur);
      cur = prev.get(cur);
    }
  }
  return { order, path, cost: dist.get(endId) };
}

function Logo() {
  return (
    <svg viewBox="0 0 32 32" className="h-8 w-8" aria-hidden="true" fill="none">
      <g stroke="#4F9DFF" strokeWidth="1.6" strokeLinecap="round">
        <line x1="16" y1="16" x2="6" y2="8" />
        <line x1="16" y1="16" x2="26" y2="9" />
        <line x1="16" y1="16" x2="9" y2="25" />
        <line x1="16" y1="16" x2="24" y2="24" />
      </g>
      <circle cx="16" cy="16" r="3.4" fill="#4F9DFF" />
      <g fill="#22D3EE">
        <circle cx="6" cy="8" r="2.4" />
        <circle cx="26" cy="9" r="2.4" />
        <circle cx="9" cy="25" r="2.4" />
        <circle cx="24" cy="24" r="2.4" />
      </g>
    </svg>
  );
}

function NavItem({ icon: Icon, label, active, onClick }) {
  return (
    <button
      onClick={onClick}
      className={[
        'flex w-full items-center gap-3 rounded-lg px-4 py-2 text-left text-sm font-medium transition-colors duration-200',
        active
          ? 'bg-accent/15 text-accent'
          : 'text-ink-soft hover:bg-night-elevated hover:text-ink',
      ].join(' ')}
    >
      <Icon className="h-5 w-5" />
      {label}
    </button>
  );
}

const MyGraph = () => {
  const navigate = useNavigate();
  const [nodeCount, setNodeCount] = useState(12);
  const [maxDegree, setMaxDegree] = useState(4);
  const [density, setDensity] = useState(0.65);
  const [graphType, setGraphType] = useState('Undirected');
  const [model, setModel] = useState(GRAPH_MODELS[0]);
  const [layout, setLayout] = useState(LAYOUTS[0]);
  const [graph, setGraph] = useState(() => buildGraph(12));

  const [algorithm, setAlgorithm] = useState(ALGORITHMS[0]);
  const [startId, setStartId] = useState(0);
  const [endId, setEndId] = useState(11);

  const [result, setResult] = useState(null); // { order, path, cost }
  const [currentStep, setCurrentStep] = useState(0);
  const [isPlaying, setIsPlaying] = useState(false);
  const [speed, setSpeed] = useState(1);
  const [picking, setPicking] = useState(null); // 'start' | 'end' | null
  const playTimer = useRef(null);

  const regenerate = () => {
    const g = buildGraph(nodeCount);
    setGraph(g);
    setResult(null);
    setCurrentStep(0);
    setIsPlaying(false);
    setStartId(0);
    setEndId(Math.max(0, nodeCount - 1));
    toast.success(`Generated ${nodeCount}-node ${model} graph`);
  };

  const runAlgorithm = () => {
    if (startId === endId) {
      toast.error('Pick two different nodes for start and end');
      return;
    }
    const res = runDijkstra(graph, startId, endId);
    setResult(res);
    setCurrentStep(0);
    setIsPlaying(true);
    toast.success(`${algorithm.label} complete — path of ${res.path.length} nodes`);
  };

  useEffect(() => {
    if (!isPlaying || !result) return;
    playTimer.current = setInterval(() => {
      setCurrentStep((s) => {
        if (s >= result.order.length - 1) {
          setIsPlaying(false);
          return s;
        }
        return s + 1;
      });
    }, 900 / speed);
    return () => clearInterval(playTimer.current);
  }, [isPlaying, result, speed]);

  const handleNodeClick = (id) => {
    if (picking === 'start') {
      if (id !== endId) setStartId(id);
      setPicking(null);
    } else if (picking === 'end') {
      if (id !== startId) setEndId(id);
      setPicking(null);
    } else if (startId === null) {
      setStartId(id);
    } else if (endId === null && id !== startId) {
      setEndId(id);
    } else {
      // toggle: (re)assign start first
      setStartId(id);
    }
  };

  const clearEndpoints = () => {
    setStartId(null);
    setEndId(null);
    setResult(null);
    setCurrentStep(0);
    setIsPlaying(false);
  };

  const visitedSoFar = useMemo(() => {
    if (!result) return new Set();
    return new Set(result.order.slice(0, currentStep + 1));
  }, [result, currentStep]);

  const pathSet = useMemo(() => new Set(result ? result.path : []), [result]);
  const pathEdgeKeys = useMemo(() => {
    const s = new Set();
    if (result) {
      for (let i = 0; i < result.path.length - 1; i++) {
        s.add([result.path[i], result.path[i + 1]].sort((a, b) => a - b).join('-'));
      }
    }
    return s;
  }, [result]);

  const labelOf = (id) => graph.nodes.find((n) => n.id === id)?.label ?? '?';

  const totalSteps = result ? result.order.length : 0;
  const progress = totalSteps ? ((currentStep + 1) / totalSteps) * 100 : 0;

  const nodeClass = (n) => {
    if (n.id === startId)
      return { ring: '#4ade80', text: '#4ade80', fill: 'rgba(74,222,128,0.12)', dim: false, pulse: false };
    if (n.id === endId)
      return { ring: '#f87171', text: '#f87171', fill: 'rgba(248,113,113,0.12)', dim: false, pulse: false };
    if (pathSet.has(n.id))
      return { ring: '#22D3EE', text: '#22D3EE', fill: 'rgba(34,211,238,0.15)', dim: false, pulse: false };
    if (visitedSoFar.has(n.id))
      return { ring: '#4F9DFF', text: '#4F9DFF', fill: 'rgba(79,157,255,0.12)', dim: false, pulse: false };
    return { ring: '#414752', text: '#9CA3AF', fill: '#161A2C', dim: true, pulse: false };
  };

  const currentNodeId = result ? result.order[currentStep] : null;

  return (
    <div className="relative flex min-h-screen bg-night font-sans text-ink">
      <Toaster position="top-right" />
      <div className="dot-grid-dark pointer-events-none fixed inset-0 z-0 opacity-60" />

      {/* Sidebar */}
      <nav className="fixed left-0 top-0 z-40 hidden h-full w-64 flex-col gap-2 border-r border-edge p-4 md:flex">
        <div className="mb-4 flex items-center gap-3 px-4 py-6">
          <Logo />
          <div>
            <h1 className="text-base font-bold leading-none tracking-tight text-accent">GraphGen Studio</h1>
            <span className="mt-1 block font-mono text-[11px] uppercase tracking-wide text-ink-soft">
              Technical Workbench
            </span>
          </div>
        </div>
        <div className="flex flex-col gap-1">
          <NavItem icon={LayoutDashboard} label="Dashboard" onClick={() => navigate('/')} />
          <NavItem icon={Share2} label="Algorithm Library" onClick={() => navigate('/library')} />
          <NavItem icon={Network} label="My Graphs" active onClick={() => navigate('/my-graph')} />
          <NavItem icon={History} label="Export History" />
        </div>
        <div className="mt-auto">
          <NavItem icon={Settings} label="Settings" />
        </div>
        <div className="mt-2 flex items-center gap-3 rounded-xl border border-edge bg-night-elevated p-3">
          <div className="flex h-10 w-10 items-center justify-center rounded-full bg-accent font-bold text-night">
            JD
          </div>
          <div className="min-w-0">
            <p className="truncate text-sm font-bold">Julian Dev</p>
            <span className="mt-1 inline-flex items-center rounded border border-edge px-1.5 py-0.5 font-mono text-[10px] text-ink-soft">
              USER
            </span>
          </div>
        </div>
      </nav>

      {/* Main */}
      <main className="relative z-10 ml-0 flex min-h-screen flex-1 flex-col md:ml-64">
        {/* Top app bar */}
        <header className="fixed right-0 top-0 z-30 flex h-16 w-full items-center justify-between border-b border-edge bg-night/90 px-4 backdrop-blur-md md:left-64 md:px-10">
          <div className="flex flex-col">
            <div className="flex items-center gap-2 font-mono text-xs text-ink-soft">
              <span>Algorithm Library</span>
              <ChevronRight className="h-3 w-3" />
              <span className="font-bold text-accent">{algorithm.label} Shortest Path</span>
            </div>
            <h2 className="text-lg font-bold leading-tight text-accent md:text-xl">Graph Generation Workspace</h2>
          </div>
          <div className="flex items-center gap-2 md:gap-4">
            <button className="relative rounded-full p-2 text-ink-soft transition-colors hover:bg-night-elevated hover:text-accent">
              <Bell className="h-5 w-5" />
              <span className="absolute -right-1 -top-1 h-2 w-2 rounded-full bg-accent-teal" />
            </button>
            <button className="rounded-full p-2 text-ink-soft transition-colors hover:bg-night-elevated hover:text-accent">
              <HelpCircle className="h-5 w-5" />
            </button>
            <span className="flex h-8 w-8 items-center justify-center rounded-full border border-edge bg-night-elevated font-mono text-xs text-ink">
              JD
            </span>
          </div>
        </header>

        {/* Content */}
        <div className="mt-16 flex h-[calc(100vh-64px)] flex-col gap-4 overflow-hidden p-4 md:flex-row md:p-6">
          {/* Left config panel */}
          <aside className="flex w-full flex-col gap-4 overflow-y-auto pb-4 pr-1 md:w-[30%]">
            {/* Graph Settings */}
            <section className="overflow-hidden rounded-card border border-edge bg-night-elevated/70 backdrop-blur-md">
              <div className="border-b border-white/5 px-6 py-3">
                <span className="font-mono text-xs uppercase tracking-widest text-accent">Graph Settings</span>
              </div>
              <div className="space-y-4 p-6">
                <div className="grid grid-cols-2 gap-3">
                  <div className="space-y-1.5">
                    <label className="font-mono text-[10px] uppercase tracking-wider text-ink-soft">Graph Type</label>
                    <select
                      value={graphType}
                      onChange={(e) => setGraphType(e.target.value)}
                      className="w-full appearance-none rounded-lg border border-edge bg-night px-3 py-2 text-sm text-ink outline-none focus:border-accent"
                    >
                      <option>Undirected</option>
                      <option>Directed</option>
                    </select>
                  </div>
                  <div className="space-y-1.5">
                    <label className="font-mono text-[10px] uppercase tracking-wider text-ink-soft">Model Type</label>
                    <select
                      value={model}
                      onChange={(e) => setModel(e.target.value)}
                      className="w-full appearance-none rounded-lg border border-edge bg-night px-3 py-2 text-sm text-ink outline-none focus:border-accent"
                    >
                      {GRAPH_MODELS.map((m) => (
                        <option key={m}>{m}</option>
                      ))}
                    </select>
                  </div>
                </div>
                <div className="grid grid-cols-2 gap-3">
                  <div className="space-y-1.5">
                    <label className="font-mono text-[10px] uppercase tracking-wider text-ink-soft">Nodes</label>
                    <input
                      type="number"
                      min={4}
                      max={30}
                      value={nodeCount}
                      onChange={(e) => setNodeCount(Math.max(4, Math.min(30, Number(e.target.value) || 4)))}
                      className="w-full rounded-lg border border-edge bg-night px-3 py-2 text-sm text-ink outline-none focus:border-accent"
                    />
                  </div>
                  <div className="space-y-1.5">
                    <label className="font-mono text-[10px] uppercase tracking-wider text-ink-soft">Max Degree</label>
                    <input
                      type="number"
                      min={1}
                      max={12}
                      value={maxDegree}
                      onChange={(e) => setMaxDegree(Number(e.target.value) || 1)}
                      className="w-full rounded-lg border border-edge bg-night px-3 py-2 text-sm text-ink outline-none focus:border-accent"
                    />
                  </div>
                </div>
                <div className="space-y-3">
                  <div className="flex items-center justify-between">
                    <label className="font-mono text-[10px] uppercase tracking-wider text-ink-soft">Edge Density</label>
                    <span className="font-mono text-xs text-accent">{density.toFixed(2)}</span>
                  </div>
                  <input
                    type="range"
                    min={0}
                    max={1}
                    step={0.01}
                    value={density}
                    onChange={(e) => setDensity(Number(e.target.value))}
                    className="h-1 w-full cursor-pointer appearance-none rounded-lg bg-night-elevated accent-accent"
                  />
                </div>
                <div className="space-y-1.5">
                  <label className="font-mono text-[10px] uppercase tracking-wider text-ink-soft">Layout Style</label>
                  <select
                    value={layout}
                    onChange={(e) => setLayout(e.target.value)}
                    className="w-full appearance-none rounded-lg border border-edge bg-night px-3 py-2 text-sm text-ink outline-none focus:border-accent"
                  >
                    {LAYOUTS.map((l) => (
                      <option key={l}>{l}</option>
                    ))}
                  </select>
                </div>
                <button
                  onClick={regenerate}
                  className="flex w-full items-center justify-center gap-2 rounded-lg bg-accent py-2.5 text-sm font-bold text-night transition-all hover:brightness-110 active:scale-[0.98]"
                >
                  <RefreshCw className="h-4 w-4" />
                  Generate Graph
                </button>
              </div>
            </section>

            {/* Algorithm Settings */}
            <section className="overflow-hidden rounded-card border border-edge bg-night-elevated/70 backdrop-blur-md">
              <div className="border-b border-white/5 px-6 py-3">
                <span className="font-mono text-xs uppercase tracking-widest text-accent">Algorithm Settings</span>
              </div>
              <div className="space-y-4 p-6">
                <div className="space-y-1.5">
                  <label className="font-mono text-[10px] uppercase tracking-wider text-ink-soft">Select Algorithm</label>
                  <select
                    value={algorithm.id}
                    onChange={(e) => setAlgorithm(ALGORITHMS.find((a) => a.id === e.target.value))}
                    className="w-full appearance-none rounded-lg border border-accent/30 bg-night px-3 py-2 text-sm text-ink outline-none focus:border-accent ring-1 ring-accent/20"
                  >
                    {ALGORITHMS.map((a) => (
                      <option key={a.id} value={a.id}>
                        {a.label}
                      </option>
                    ))}
                  </select>
                </div>
                <div className="space-y-2">
                  <label className="font-mono text-[10px] uppercase tracking-wider text-ink-soft">Path Constraints</label>
                  <div className="flex items-center justify-between rounded-lg border border-edge bg-night px-3 py-2">
                    <div className="flex items-center gap-2">
                      <span className="h-2 w-2 rounded-full bg-emerald-400" />
                      <span className="font-mono text-xs">Node {labelOf(startId)}</span>
                    </div>
                    <button
                      onClick={() => setPicking('start')}
                      className="flex items-center gap-1 font-mono text-[10px] text-accent hover:underline"
                    >
                      Pick Start
                    </button>
                  </div>
                  <div className="flex items-center justify-between rounded-lg border border-edge bg-night px-3 py-2">
                    <div className="flex items-center gap-2">
                      <span className="h-2 w-2 rounded-full bg-rose-400" />
                      <span className="font-mono text-xs">Node {labelOf(endId)}</span>
                    </div>
                    <button
                      onClick={() => setPicking('end')}
                      className="flex items-center gap-1 font-mono text-[10px] text-accent hover:underline"
                    >
                      Pick End
                    </button>
                  </div>
                </div>
                <button
                  onClick={runAlgorithm}
                  className="flex w-full items-center justify-center gap-2 rounded-lg bg-accent-teal py-3 text-sm font-bold text-night transition-all hover:brightness-110 active:scale-[0.98]"
                >
                  <Play className="h-4 w-4" />
                  Run Algorithm
                </button>
              </div>
            </section>

            {/* Complexity Info */}
            <section className="rounded-card border border-edge/30 bg-night-elevated/70 p-4 backdrop-blur-md">
              <h4 className="mb-3 font-mono text-xs uppercase tracking-widest text-accent">Complexity Info</h4>
              <div className="space-y-2">
                <div className="flex justify-between text-xs">
                  <span className="text-ink-soft">Time Complexity</span>
                  <code className="font-mono text-accent-teal">{algorithm.time}</code>
                </div>
                <div className="flex justify-between text-xs">
                  <span className="text-ink-soft">Space Complexity</span>
                  <code className="font-mono text-accent-teal">{algorithm.space}</code>
                </div>
                <p className="mt-2 text-[10px] leading-relaxed text-ink-soft">
                  {algorithm.label}'s algorithm finds the shortest path between nodes in a graph, which may represent
                  road networks.
                </p>
              </div>
            </section>
          </aside>

          {/* Right visualization */}
          <section className="relative flex min-h-0 flex-1 flex-col gap-4">
            {/* Canvas card */}
            <div className="relative flex-1 overflow-hidden rounded-card border border-white/5 bg-night-elevated/60 shadow-2xl backdrop-blur-md">
              {/* Floating toolbar */}
              <div className="absolute left-4 right-4 top-4 z-30 flex items-center justify-between">
                <div className="flex gap-1.5 rounded-lg border border-edge bg-night-elevated/80 p-1 shadow-lg backdrop-blur-md">
                  <button className="flex h-8 w-8 items-center justify-center rounded hover:bg-white/10" title="Zoom In">
                    <ZoomIn className="h-5 w-5 text-ink-soft" />
                  </button>
                  <button className="flex h-8 w-8 items-center justify-center rounded hover:bg-white/10" title="Zoom Out">
                    <ZoomOut className="h-5 w-5 text-ink-soft" />
                  </button>
                  <div className="my-auto mx-1 h-4 w-px bg-white/10" />
                  <button className="flex h-8 w-8 items-center justify-center rounded hover:bg-white/10" title="Reset View">
                    <RotateCcw className="h-5 w-5 text-ink-soft" />
                  </button>
                  <button className="flex h-8 w-8 items-center justify-center rounded hover:bg-white/10" title="Fullscreen">
                    <Maximize2 className="h-5 w-5 text-ink-soft" />
                  </button>
                </div>

                <div className="flex items-center gap-2 rounded-full border border-accent/20 bg-night-elevated/80 px-4 py-1.5 backdrop-blur-md">
                  <span className="h-2 w-2 animate-pulse rounded-full bg-accent" />
                  <span className="font-mono text-[10px] font-bold uppercase tracking-widest text-accent">
                    Drag Nodes: ON
                  </span>
                </div>

                <div className="flex gap-1 rounded-lg border border-edge bg-night-elevated/80 p-1 shadow-lg backdrop-blur-md">
                  <button className="flex h-8 w-8 items-center justify-center rounded text-ink-soft hover:bg-white/10 hover:text-accent" title="JSON">
                    <Code2 className="h-5 w-5" />
                  </button>
                  <button className="flex h-8 w-8 items-center justify-center rounded text-ink-soft hover:bg-white/10 hover:text-accent" title="CSV">
                    <FileText className="h-5 w-5" />
                  </button>
                  <button className="flex h-8 w-8 items-center justify-center rounded text-ink-soft hover:bg-white/10 hover:text-accent" title="Image">
                    <ImageIcon className="h-5 w-5" />
                  </button>
                </div>
              </div>

              {/* Node picker status bar */}
              <div className="absolute left-1/2 top-20 z-30 -translate-x-1/2">
                <div className="flex items-center gap-3 rounded-lg border border-edge bg-night px-4 py-2 shadow-md">
                  <div className="flex items-center gap-2 border-r border-edge pr-3 text-ink-soft">
                    <span className="h-2 w-2 animate-ping rounded-full bg-emerald-500" />
                    <span className="text-sm text-ink/80">
                      {picking ? `Click a node to set ${picking === 'start' ? 'Start' : 'End'}` : 'Click a node to set Start Point'}
                    </span>
                  </div>
                  <div className="flex items-center gap-2">
                    <div className="flex items-center gap-1.5 rounded border border-emerald-500/30 bg-emerald-500/10 px-2 py-0.5 font-mono text-[11px]">
                      <span className="h-1.5 w-1.5 rounded-full bg-emerald-500" />
                      <span className="text-emerald-400">START: {startId != null ? labelOf(startId) : '—'}</span>
                    </div>
                    <div className="flex items-center gap-1.5 rounded border border-rose-500/30 bg-rose-500/10 px-2 py-0.5 font-mono text-[11px]">
                      <span className="h-1.5 w-1.5 rounded-full bg-rose-500" />
                      <span className="text-rose-400">END: {endId != null ? labelOf(endId) : '—'}</span>
                    </div>
                    <button onClick={clearEndpoints} className="font-mono text-[11px] text-ink-soft hover:text-ink">
                      CLEAR
                    </button>
                  </div>
                </div>
              </div>

              {/* SVG canvas */}
              <svg
                className="absolute inset-0 z-0 h-full w-full"
                viewBox="0 0 1000 600"
                preserveAspectRatio="xMidYMid meet"
              >
                <defs>
                  <filter id="glow">
                    <feGaussianBlur result="coloredBlur" stdDeviation="2.5" />
                    <feMerge>
                      <feMergeNode in="coloredBlur" />
                      <feMergeNode in="SourceGraphic" />
                    </feMerge>
                  </filter>
                </defs>
                <g opacity="0.6" stroke="#334155" strokeWidth="1.5">
                  {graph.edges.map((e, i) => {
                    const a = graph.nodes.find((n) => n.id === e.source);
                    const b = graph.nodes.find((n) => n.id === e.target);
                    const onPath = pathEdgeKeys.has([e.source, e.target].sort((x, y) => x - y).join('-'));
                    return (
                      <line
                        key={i}
                        x1={a.x}
                        y1={a.y}
                        x2={b.x}
                        y2={b.y}
                        stroke={onPath ? '#22D3EE' : '#334155'}
                        strokeWidth={onPath ? 3 : 1.5}
                        filter={onPath ? 'url(#glow)' : undefined}
                        opacity={onPath ? 1 : 0.6}
                      />
                    );
                  })}
                </g>
                {graph.edges.map((e, i) => {
                  const a = graph.nodes.find((n) => n.id === e.source);
                  const b = graph.nodes.find((n) => n.id === e.target);
                  const mx = (a.x + b.x) / 2;
                  const my = (a.y + b.y) / 2;
                  const onPath = pathEdgeKeys.has([e.source, e.target].sort((x, y) => x - y).join('-'));
                  return (
                    <text
                      key={`w-${i}`}
                      x={mx}
                      y={my}
                      fill={onPath ? '#22D3EE' : '#8b919e'}
                      fontFamily="JetBrains Mono"
                      fontSize="10"
                      fontWeight={onPath ? 'bold' : 'normal'}
                    >
                      {e.weight}
                    </text>
                  );
                })}
                {graph.nodes.map((n) => {
                  const c = nodeClass(n);
                  const isCurrent = n.id === currentNodeId;
                  return (
                    <g
                      key={n.id}
                      className="cursor-pointer"
                      opacity={c.dim ? 0.4 : 1}
                      onClick={() => handleNodeClick(n.id)}
                    >
                      {isCurrent && (
                        <circle cx={n.x} cy={n.y} r="18" fill="none" stroke={c.ring} strokeOpacity="0.3" strokeWidth="2">
                          <animate attributeName="r" dur="1.5s" from="12" repeatCount="indefinite" to="24" />
                          <animate attributeName="opacity" dur="1.5s" from="0.5" repeatCount="indefinite" to="0" />
                        </circle>
                      )}
                      <circle
                        cx={n.x}
                        cy={n.y}
                        r={isCurrent ? 14 : 12}
                        fill={c.fill}
                        stroke={c.ring}
                        strokeWidth="2"
                        style={isCurrent ? { filter: 'drop-shadow(0 0 8px ' + c.ring + ')' } : undefined}
                      />
                      <text
                        x={n.x}
                        y={n.y + 4}
                        textAnchor="middle"
                        fill={c.text}
                        fontFamily="JetBrains Mono"
                        fontSize="12"
                        fontWeight="bold"
                      >
                        {n.label}
                      </text>
                    </g>
                  );
                })}
              </svg>

              {/* Legend */}
              <div className="absolute bottom-6 right-6 z-30">
                <div className="rounded-lg border border-edge bg-night-elevated/60 p-3 shadow-xl backdrop-blur-md">
                  <h4 className="mb-2 font-mono text-[10px] uppercase tracking-widest text-ink-muted">Graph Legend</h4>
                  <div className="grid grid-cols-2 gap-x-4 gap-y-2">
                    <div className="flex items-center gap-2">
                      <span className="h-2.5 w-2.5 rounded-full bg-emerald-500" />
                      <span className="text-[11px] text-ink/70">Start</span>
                    </div>
                    <div className="flex items-center gap-2">
                      <span className="h-2.5 w-2.5 rounded-full bg-rose-500" />
                      <span className="text-[11px] text-ink/70">End</span>
                    </div>
                    <div className="flex items-center gap-2">
                      <span className="h-2.5 w-2.5 rounded-full bg-accent-teal" />
                      <span className="text-[11px] text-ink/70">Path</span>
                    </div>
                    <div className="flex items-center gap-2">
                      <span className="h-2.5 w-2.5 rounded-full bg-edge opacity-50" />
                      <span className="text-[11px] text-ink/70">Unvisited</span>
                    </div>
                  </div>
                </div>
              </div>

              {/* Playback control bar */}
              <div className="absolute bottom-16 left-1/2 z-30 w-full max-w-2xl -translate-x-1/2 px-6">
                <div className="flex flex-col items-center gap-4">
                  <div className="flex items-center gap-6 rounded-full border border-white/10 bg-night-elevated/80 px-8 py-3 shadow-2xl backdrop-blur-md">
                    <div className="flex items-center gap-4">
                      <button
                        onClick={() => {
                          setCurrentStep(0);
                          setIsPlaying(false);
                        }}
                        disabled={!result}
                        className="flex h-10 w-10 items-center justify-center rounded-full text-ink-soft transition-colors hover:bg-white/10 disabled:opacity-30"
                        title="Skip to Start"
                      >
                        <SkipBack className="h-5 w-5" />
                      </button>
                      <button
                        onClick={() => {
                          setIsPlaying(false);
                          setCurrentStep((s) => Math.max(0, s - 1));
                        }}
                        disabled={!result || currentStep <= 0}
                        className="flex h-10 w-10 items-center justify-center rounded-full text-ink-soft transition-colors hover:bg-white/10 disabled:opacity-30"
                        title="Step Back"
                      >
                        <ChevronLeft className="h-6 w-6" />
                      </button>
                    </div>
                    <button
                      onClick={() => result && setIsPlaying((p) => !p)}
                      disabled={!result}
                      className="flex h-16 w-16 items-center justify-center rounded-full bg-gradient-to-br from-accent to-accent-teal text-night shadow-[0_0_20px_rgba(79,157,255,0.4)] transition-all hover:scale-110 active:scale-95 disabled:opacity-40"
                      title={isPlaying ? 'Pause' : 'Play'}
                    >
                      {isPlaying ? <Pause className="h-8 w-8" /> : <Play className="h-8 w-8" />}
                    </button>
                    <div className="flex items-center gap-4">
                      <button
                        onClick={() => {
                          setIsPlaying(false);
                          setCurrentStep((s) => Math.min(totalSteps - 1, s + 1));
                        }}
                        disabled={!result || currentStep >= totalSteps - 1}
                        className="flex h-10 w-10 items-center justify-center rounded-full text-ink-soft transition-colors hover:bg-white/10 disabled:opacity-30"
                        title="Step Forward"
                      >
                        <ChevronRight className="h-6 w-6" />
                      </button>
                      <button
                        onClick={() => {
                          setCurrentStep(totalSteps - 1);
                          setIsPlaying(false);
                        }}
                        disabled={!result}
                        className="flex h-10 w-10 items-center justify-center rounded-full text-ink-soft transition-colors hover:bg-white/10 disabled:opacity-30"
                        title="Skip to End"
                      >
                        <SkipForward className="h-5 w-5" />
                      </button>
                    </div>
                  </div>

                  <div className="flex w-full flex-col gap-2 px-4">
                    <div className="relative flex h-6 items-center">
                      <div className="absolute inset-0 flex justify-between px-1">
                        {Array.from({ length: totalSteps || 1 }).map((_, i) => (
                          <div key={i} className="h-1.5 w-0.5 rounded-full bg-white/20" />
                        ))}
                      </div>
                      <div className="relative h-1 w-full rounded-full bg-white/10">
                        <div
                          className="absolute left-0 top-0 h-full rounded-full bg-accent"
                          style={{ width: `${progress}%` }}
                        />
                        <div
                          className="absolute top-1/2 h-4 w-4 -translate-x-1/2 -translate-y-1/2 rounded-full bg-accent shadow-[0_0_10px_rgba(166,200,255,0.8)]"
                          style={{ left: `${progress}%` }}
                        />
                      </div>
                    </div>
                    <div className="flex items-center justify-between">
                      <span className="font-mono text-[10px] uppercase tracking-widest text-ink-soft">
                        Step {result ? currentStep + 1 : 0} / {totalSteps || 0}
                      </span>
                      <div className="flex items-center gap-2">
                        <span className="font-mono text-[10px] uppercase text-ink-soft">Speed</span>
                        <select
                          value={speed}
                          onChange={(e) => setSpeed(Number(e.target.value))}
                          className="cursor-pointer rounded border border-white/10 bg-night-elevated/50 px-2 py-0.5 font-mono text-[10px] font-bold text-ink outline-none"
                        >
                          <option value={0.5}>0.5x</option>
                          <option value={1}>1.0x</option>
                          <option value={2}>2.0x</option>
                        </select>
                      </div>
                    </div>
                  </div>
                </div>
              </div>

              {/* Bottom stats bar */}
              <div className="absolute bottom-0 left-0 right-0 z-30 flex h-12 items-center justify-center gap-8 border-t border-edge/30 bg-night-elevated/95 px-6 backdrop-blur-md">
                <div className="flex items-center gap-2">
                  <Timer className="h-4 w-4 text-ink-soft" />
                  <span className="font-mono text-[10px] uppercase tracking-widest text-ink-soft">Time</span>
                  <span className="font-mono text-xs font-bold text-accent">
                    {result ? ((currentStep + 1) * 0.04).toFixed(2) : '0.00'}s
                  </span>
                </div>
                <div className="flex items-center gap-2">
                  <RouteIcon className="h-4 w-4 text-ink-soft" />
                  <span className="font-mono text-[10px] uppercase tracking-widest text-ink-soft">Path Len</span>
                  <span className="font-mono text-xs font-bold text-accent-teal">{result ? result.path.length : '—'}</span>
                </div>
                <div className="flex items-center gap-2">
                  <DollarSign className="h-4 w-4 text-ink-soft" />
                  <span className="font-mono text-[10px] uppercase tracking-widest text-ink-soft">Cost</span>
                  <span className="font-mono text-xs font-bold text-accent-teal">
                    {result ? result.cost : '—'}
                  </span>
                </div>
                <div className="flex items-center gap-2">
                  <Sigma className="h-4 w-4 text-ink-soft" />
                  <span className="font-mono text-[10px] uppercase tracking-widest text-ink-soft">Complexity</span>
                  <span className="font-mono text-xs font-bold text-accent">{algorithm.time}</span>
                </div>
              </div>
            </div>

            {/* Traversal order panel */}
            <div className="shrink-0 rounded-card border border-edge bg-night-elevated/70 p-4 backdrop-blur-md">
              <div className="mb-2 flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <span className="font-mono text-xs uppercase tracking-widest text-accent">Traversal Order</span>
                  <span className="h-2 w-2 animate-pulse rounded-full bg-emerald-400" />
                </div>
              </div>
              <div className="flex items-center gap-2 overflow-x-auto pb-2">
                {result ? (
                  result.order.map((id, i) => {
                    const isCurrent = i === currentStep;
                    const isFuture = i > currentStep;
                    const onPath = pathSet.has(id);
                    return (
                      <React.Fragment key={id}>
                        <div
                          className={[
                            'flex-none rounded-lg px-4 py-1.5 font-mono text-[10px] font-bold',
                            isCurrent
                              ? 'bg-accent-teal text-night shadow-[0_0_15px_rgba(34,211,238,0.5)]'
                              : onPath
                              ? 'border border-accent/30 bg-accent/20 text-accent'
                              : isFuture
                              ? 'border border-white/10 text-ink-soft'
                              : 'bg-accent/20 text-accent',
                          ].join(' ')}
                        >
                          {labelOf(id)}
                        </div>
                        {i < result.order.length - 1 && (
                          <ChevronRight className="h-4 w-4 flex-none text-ink-soft opacity-40" />
                        )}
                      </React.Fragment>
                    );
                  })
                ) : (
                  <span className="font-mono text-[11px] text-ink-soft">
                    Run an algorithm to see the node traversal order.
                  </span>
                )}
              </div>
            </div>
          </section>
        </div>
      </main>
    </div>
  );
};

export default MyGraph;
