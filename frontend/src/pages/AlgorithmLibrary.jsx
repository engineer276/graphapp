import React, { useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import NotificationBell from '../components/NotificationBell';
import { Toaster, toast } from 'react-hot-toast';
import {
  Network,
  LayoutDashboard,
  Share2,
  History,
  Settings,
  Search,
  HelpCircle,
  Menu,
  Route,
  Palette,
  Users,
  GitBranch,
  Layers,
  Activity,
  CheckCircle,
  ChevronDown,
} from 'lucide-react';

const FILTERS = [
  'All',
  'Graph Coloring',
  'Shortest Path',
  'Community Detection',
  'Clustering',
];

const ALGORITHMS = [
  {
    id: 'dijkstra',
    name: 'Dijkstra Shortest Path',
    icon: Route,
    category: 'Shortest Path',
    approved: true,
    contributor: 'CoreTeam',
    initials: 'CT',
    complexity: 'O(V + E log V)',
    description:
      'Finds the shortest paths between nodes in a graph, which may represent, for example, road networks.',
  },
  {
    id: 'bounded-coloring',
    name: 'Bounded-Degree Graph Coloring',
    icon: Palette,
    category: 'Graph Coloring',
    approved: true,
    contributor: 'A. Kora',
    initials: 'AK',
    complexity: 'O(V + E)',
    description:
      'Assigns labels to elements of a graph subject to certain constraints, optimized for bounded degree networks.',
  },
  {
    id: 'louvain',
    name: 'Louvain Community Detection',
    icon: Users,
    category: 'Community Detection',
    approved: true,
    contributor: 'J. Doe',
    initials: 'JD',
    complexity: 'O(N log N)',
    description:
      'A heuristic method to extract the community structure of large networks, maximizing a modularity score for each community.',
  },
  {
    id: 'bellman-ford',
    name: 'Bellman-Ford Relaxation',
    icon: Route,
    category: 'Shortest Path',
    approved: true,
    contributor: 'CoreTeam',
    initials: 'CT',
    complexity: 'O(VE)',
    description:
      'Computes shortest paths from a single source even with negative edge weights, reporting cycles that make a path undefined.',
  },
  {
    id: 'girvan-newman',
    name: 'Girvan-Newman Partitioning',
    icon: GitBranch,
    category: 'Community Detection',
    approved: false,
    contributor: 'M. Holt',
    initials: 'MH',
    complexity: 'O(E V)',
    description:
      'Repeatedly removes high-betweenness edges to split a network into progressively tighter community boundaries.',
  },
  {
    id: 'spectral-clustering',
    name: 'Spectral Clustering',
    icon: Layers,
    category: 'Clustering',
    approved: true,
    contributor: 'S. Varma',
    initials: 'SV',
    complexity: 'O(N²)',
    description:
      'Embeds the graph Laplacian into a low-dimensional space, then groups nodes with k-means on the resulting coordinates.',
  },
  {
    id: 'pagerank',
    name: 'PageRank Centrality',
    icon: Activity,
    category: 'Clustering',
    approved: true,
    contributor: 'CoreTeam',
    initials: 'CT',
    complexity: 'O(E · i)',
    description:
      'Ranks nodes by the weighted importance of the nodes that point to them, stable after a fixed number of power iterations.',
  },
  {
    id: 'prim-mst',
    name: "Prim's Minimum Spanning Tree",
    icon: Share2,
    category: 'Graph Coloring',
    approved: false,
    contributor: 'L. Feng',
    initials: 'LF',
    complexity: 'O(E log V)',
    description:
      'Grows a minimum-weight spanning tree one vertex at a time, always joining the cheapest connecting edge from the frontier.',
  },
];

function Logo() {
  return (
    <svg
      viewBox="0 0 32 32"
      className="h-8 w-8"
      aria-hidden="true"
      fill="none"
    >
      <g
        stroke="#4F9DFF"
        strokeWidth="1.6"
        strokeLinecap="round"
      >
        <line x1="16" y1="16" x2="6" y2="8" />
        <line x1="16" y1="16" x2="26" y2="9" />
        <line x1="16" y1="16" x2="9" y2="25" />
        <line x1="16" y1="16" x2="24" y2="24" />
      </g>
      <g fill="#4F9DFF">
        <circle cx="16" cy="16" r="3.4" />
      </g>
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
        'flex w-full items-center gap-3 rounded-lg px-4 py-3 text-left text-sm font-medium transition-colors duration-200',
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

function AlgorithmCard({ algo, selected, onSelect, onView }) {
  const Icon = algo.icon;
  return (
    <div
      className={[
        'relative flex flex-col gap-4 overflow-hidden rounded-card border p-6 transition-all duration-200',
        selected
          ? 'border-accent bg-night-elevated shadow-[inset_0_0_20px_rgba(79,157,255,0.12),0_0_15px_rgba(79,157,255,0.20)]'
          : 'border-edge bg-night-elevated hover:border-edge-DEFAULT',
      ].join(' ')}
    >
      {selected && (
        <div className="pointer-events-none absolute -right-10 -top-10 h-32 w-32 rounded-full bg-accent/10 blur-2xl" />
      )}

      <div className="flex items-start justify-between">
        <div className="flex h-12 w-12 items-center justify-center rounded-lg border border-accent/30 bg-night text-accent">
          <Icon className="h-6 w-6" />
        </div>
        <span
          className={[
            'flex items-center gap-1 rounded-md border px-2.5 py-1 font-mono text-[11px] font-medium uppercase tracking-wide',
            algo.approved
              ? 'border-accent-teal/50 bg-accent-teal/10 text-accent-teal'
              : 'border-warning/50 bg-warning/10 text-warning',
          ].join(' ')}
        >
          <CheckCircle className="h-[14px] w-[14px]" />
          {algo.approved ? 'Approved' : 'Pending'}
        </span>
      </div>

      <div>
        <h3 className="mb-1 text-lg font-semibold text-ink">{algo.name}</h3>
        <p className="line-clamp-2 text-sm text-ink-soft">{algo.description}</p>
      </div>

      <div className="mt-2 flex items-center gap-4">
        <div className="flex items-center gap-2">
          <span className="flex h-6 w-6 items-center justify-center rounded-full border border-edge bg-night-elevated font-mono text-xs text-ink">
            {algo.initials}
          </span>
          <span className="font-mono text-[11px] uppercase tracking-wide text-ink-muted">
            By {algo.contributor}
          </span>
        </div>
        <span className="rounded bg-night px-2 py-0.5 font-mono text-[11px] text-accent">
          {algo.complexity}
        </span>
      </div>

      <div className="mt-auto flex gap-3 border-t border-edge/30 pt-4">
        <button
          onClick={() => onView(algo)}
          className="flex-1 rounded-btn border border-edge bg-transparent px-3 py-2 font-mono text-[11px] font-medium uppercase tracking-wide text-ink-soft transition-colors hover:bg-night-elevated hover:text-ink"
        >
          View Details
        </button>
        <button
          onClick={() => onSelect(algo)}
          disabled={selected}
          className={[
            'flex-1 rounded-btn px-3 py-2 font-mono text-[11px] font-bold uppercase tracking-wide transition-all',
            selected
              ? 'cursor-default bg-accent/20 text-accent'
              : 'bg-accent text-night hover:brightness-110 hover:shadow-[0_0_12px_rgba(79,157,255,0.4)]',
          ].join(' ')}
        >
          {selected ? 'Selected' : 'Select'}
        </button>
      </div>
    </div>
  );
}

const AlgorithmLibrary = () => {
  const navigate = useNavigate();
  const [activeFilter, setActiveFilter] = useState('All');
  const [selectedId, setSelectedId] = useState('dijkstra');

  const visible = useMemo(
    () =>
      activeFilter === 'All'
        ? ALGORITHMS
        : ALGORITHMS.filter((a) => a.category === activeFilter),
    [activeFilter]
  );

  const handleSelect = (algo) => {
    setSelectedId(algo.id);
    toast.success(`${algo.name} selected for your workspace`);
  };

  const handleView = (algo) => {
    toast(`Opening details for ${algo.name}`);
  };

  return (
    <div className="relative flex min-h-screen bg-night font-sans text-ink">
      <Toaster position="top-right" />

      {/* Ambient dot grid */}
      <div className="dot-grid-dark pointer-events-none fixed inset-0 z-0 opacity-60" />

      {/* Sidebar */}
      <nav className="fixed left-0 top-0 z-40 hidden h-full w-64 flex-col gap-2 border-r border-edge p-4 md:flex">
        <div className="mb-4 flex items-center gap-3 px-4 py-6">
          <Logo />
          <div>
            <h1 className="text-base font-bold leading-none tracking-tight text-accent">
              GraphGen Studio
            </h1>
            <span className="mt-1 block font-mono text-[11px] uppercase tracking-wide text-ink-soft">
              Technical Workbench
            </span>
          </div>
        </div>

        <div className="flex flex-col gap-1">
          <NavItem icon={LayoutDashboard} label="Dashboard" onClick={() => navigate('/')} />
          <NavItem icon={Share2} label="Algorithm Library" active onClick={() => navigate('/library')} />
          <NavItem icon={Network} label="My Graphs" onClick={() => navigate('/my-graph')} />
          <NavItem icon={History} label="Export History" />
        </div>

        <div className="mt-auto">
          <NavItem icon={Settings} label="Settings" />
        </div>
      </nav>

      {/* Main column */}
      <main className="relative z-10 ml-0 flex min-h-screen flex-1 flex-col md:ml-64">
        {/* Top app bar */}
        <header className="fixed right-0 top-0 z-30 flex h-16 w-full items-center justify-between border-b border-edge bg-night/90 px-4 backdrop-blur-md md:left-64 md:px-10">
          <div className="flex flex-1 items-center gap-4">
            <button className="text-ink-soft transition-colors hover:text-accent md:hidden">
              <Menu className="h-5 w-5" />
            </button>
            <div className="relative hidden w-full max-w-md sm:block">
              <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-ink-muted" />
              <input
                type="text"
                placeholder="Search algorithms..."
                className="w-full rounded-full border border-edge bg-night-elevated py-1.5 pl-10 pr-4 text-sm text-ink placeholder:text-ink-muted focus:border-accent focus:outline-none focus:ring-1 focus:ring-accent/50"
              />
            </div>
          </div>
          <div className="flex items-center gap-2 md:gap-4">
            <div className="[&_button]:text-ink-soft [&_button]:hover:text-accent [&_button]:hover:bg-night-elevated">
              <NotificationBell />
            </div>
            <button className="rounded-full p-2 text-ink-soft transition-colors hover:bg-night-elevated hover:text-accent">
              <HelpCircle className="h-5 w-5" />
            </button>
            <span className="flex h-8 w-8 items-center justify-center rounded-full border border-edge bg-night-elevated font-mono text-xs text-ink">
              ME
            </span>
          </div>
        </header>

        {/* Page content */}
        <div className="mx-auto mt-16 w-full max-w-[1600px] flex-1 p-4 md:p-10">
          {/* Header */}
          <div className="mb-8 flex flex-col gap-4 md:flex-row md:items-end md:justify-between">
            <div>
              <h2 className="text-4xl font-bold tracking-tight text-ink">Algorithm Library</h2>
              <p className="mt-2 max-w-2xl text-lg text-ink-soft">
                Browse, analyze, and deploy specialized graph algorithms for your datasets.
              </p>
            </div>
            <div className="flex items-center gap-3">
              <span className="font-mono text-[11px] uppercase tracking-wider text-ink-muted">
                Sort By:
              </span>
              <button className="flex items-center gap-2 rounded-md border border-edge bg-night-elevated px-3 py-1.5 text-sm text-ink transition-colors hover:border-accent">
                Most Popular
                <ChevronDown className="h-4 w-4" />
              </button>
            </div>
          </div>

          {/* Filters */}
          <div className="mb-8 flex flex-wrap gap-3">
            {FILTERS.map((f) => {
              const active = f === activeFilter;
              return (
                <button
                  key={f}
                  onClick={() => setActiveFilter(f)}
                  className={[
                    'rounded-full border px-4 py-1.5 font-mono text-[11px] uppercase tracking-wide transition-colors',
                    active
                      ? 'border-accent bg-accent/15 text-accent'
                      : 'border-edge bg-transparent text-ink-soft hover:border-ink-soft hover:text-ink',
                  ].join(' ')}
                >
                  {f}
                </button>
              );
            })}
          </div>

          {/* Grid */}
          <div className="grid grid-cols-1 gap-6 md:grid-cols-2 xl:grid-cols-3">
            {visible.map((algo) => (
              <AlgorithmCard
                key={algo.id}
                algo={algo}
                selected={algo.id === selectedId}
                onSelect={handleSelect}
                onView={handleView}
              />
            ))}
          </div>

          {visible.length === 0 && (
            <div className="rounded-card border border-dashed border-edge bg-night-elevated py-16 text-center">
              <p className="text-ink-soft">No algorithms match this filter yet.</p>
            </div>
          )}
        </div>
      </main>
    </div>
  );
};

export default AlgorithmLibrary;
