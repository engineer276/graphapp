import React from 'react';
import {
  Play, CheckCircle, XCircle, Clock, TrendingUp,
  Hash, Activity, GitBranch, Workflow, Palette, Boxes,
  ArrowRight, Route, Layers, ListOrdered, CornerDownRight, ArrowLeft, RefreshCw,
  BarChart3, Award
} from 'lucide-react';
import {
  BarChart, Bar, XAxis, YAxis,
  CartesianGrid, Tooltip, ResponsiveContainer
} from 'recharts';
import { pagerankColor, PAGERANK_LOW, PAGERANK_HIGH } from '../utils/pagerank';

/* =======================
   Helpers – MST
======================= */
const parseMSTEdges = (resultData) => {
  if (!Array.isArray(resultData)) return [];
  return resultData
    .map((edgeStr, index) => {
      if (typeof edgeStr !== 'string') return null; // ponytail: non-MST results (PageRank/coloring/louvain) are object arrays — skip, don't crash
      const match = edgeStr.match(/^(.+?)-(.+?)\s*\((.+?)\)$/);
      if (!match) return null;
      return {
        step: index + 1,
        from: match[1].trim(),
        to: match[2].trim(),
        weight: parseFloat(match[3])
      };
    })
    .filter(Boolean);
};

const MSTTree = ({ edges }) => {
  if (!edges.length) return null;
  const totalWeight = edges.reduce((s, e) => s + e.weight, 0);

  return (
    <div className="card">
      <h4 className="font-bold text-lg mb-4 flex items-center gap-2">
        <GitBranch className="w-5 h-5 text-green-600" />
        Cây Khung (MST)
      </h4>

      <div className="space-y-3">
        {edges.map(e => (
          <div key={e.step} className="bg-green-50 border-2 border-green-200 rounded-lg p-4">
            <div className="flex items-center gap-4">
              <div className="w-8 h-8 rounded-full bg-green-600 text-white flex items-center justify-center font-bold">
                {e.step}
              </div>
              <span className="font-bold text-green-700">{e.from}</span>
              <span className="text-green-600 font-semibold">
                ── {e.weight.toFixed(2)} ──▶
              </span>
              <span className="font-bold text-green-700">{e.to}</span>
            </div>
          </div>
        ))}
      </div>

      <div className="mt-4 bg-green-600 text-white rounded-lg p-4 flex justify-between">
        <span>Tổng trọng số</span>
        <span className="text-xl font-bold">{totalWeight.toFixed(2)}</span>
      </div>
    </div>
  );
};

const MSTSteps = ({ edges }) => {
  if (!edges.length) return null;
  const visited = new Set();

  return (
    <div className="card">
      <h4 className="font-bold text-lg mb-4 flex items-center gap-2">
        <Workflow className="w-5 h-5 text-blue-500" />
        Quá Trình Duyệt MST
      </h4>

      <div className="space-y-4">
        {edges.map((e) => {
          const newVertex = !visited.has(e.from) || !visited.has(e.to);
          visited.add(e.from);
          visited.add(e.to);

          return (
            <div key={e.step} className="border-2 border-blue-200 rounded-lg p-4">
              <div className="flex items-center gap-4">
                <div className="w-9 h-9 bg-blue-500 text-white rounded-full flex items-center justify-center font-bold">
                  {e.step}
                </div>
                <div>
                  <p className="font-semibold">
                    Thêm cạnh {e.from} → {e.to} ({e.weight.toFixed(2)})
                  </p>
                  <p className="text-xs text-gray-500">
                    Đỉnh đã duyệt: {visited.size}
                    {newVertex && <span className="text-green-600 ml-2">✓ mở rộng cây</span>}
                  </p>
                </div>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
};

/* =======================
   Graph Coloring
======================= */
const isColoringResult = (data) =>
  Array.isArray(data) && data.length > 0 &&
  data.every(item => item && typeof item === 'object' && 'vertex' in item && 'color' in item);

const GraphColoringResult = ({ data, statistics }) => {
  if (!isColoringResult(data) && statistics?.colorable !== false) return null;
  const colorCount = statistics?.colorCount ?? new Set(data.map(d => d.color)).size;
  const vertexCount = statistics?.vertexCount ?? data.length;

  return (
    <div className="card">
      <h4 className="font-bold text-lg mb-4 flex items-center gap-2">
        <Palette className="w-5 h-5 text-purple-600" />
        Tô Màu Đồ Thị (Graph Coloring)
      </h4>

      {statistics?.colorable === false && (
        <div className="mb-4 p-3 bg-red-50 text-red-700 rounded-lg text-sm">
          Không thể tô màu đồ thị với {statistics.m} màu — kết quả trống. Xem các bước quay lui bên dưới.
        </div>
      )}

      <div className="grid grid-cols-1 md:grid-cols-3 gap-4 mb-4">
        <div className="card">⏱ {colorCount} màu sử dụng</div>
        <div className="card">Số đỉnh: {vertexCount}</div>
        {statistics?.m != null && <div className="card">Giới hạn (m): {statistics.m}</div>}
        {statistics?.chromaticNumber != null && <div className="card">Số màu tối thiểu (χ): {statistics.chromaticNumber}</div>}
      </div>

      <div className="space-y-2">
        {data.map((item) => (
          <div key={item.vertex} className="flex items-center gap-3 bg-purple-50 border-2 border-purple-200 rounded-lg p-3">
            <span className="font-bold text-purple-700 w-16">{item.vertex}</span>
            <span className="text-purple-600 font-semibold">→ Màu</span>
            <span className="px-3 py-1 bg-purple-600 text-white rounded font-medium">
              {item.color}
            </span>
          </div>
        ))}
      </div>
    </div>
  );
};

/* =======================
   Community Detection
======================= */
const isCommunityResult = (data) =>
  Array.isArray(data) && data.length > 0 &&
  data.every(item => item && typeof item === 'object' && 'vertex' in item && 'community' in item);

const CommunityDetectionResult = ({ data, statistics }) => {
  if (!isCommunityResult(data)) return null;

  const groups = data.reduce((acc, item) => {
    const key = item.community;
    if (!acc[key]) acc[key] = [];
    acc[key].push(item.vertex);
    return acc;
  }, {});

  const communityCount = statistics?.communityCount ?? Object.keys(groups).length;

  return (
    <div className="card">
      <h4 className="font-bold text-lg mb-4 flex items-center gap-2">
        <Boxes className="w-5 h-5 text-indigo-600" />
        Phát Hiện Cộng Đồng (Louvain)
      </h4>

      <div className="grid grid-cols-1 md:grid-cols-3 gap-4 mb-4">
        <div className="card">Số cộng đồng: {communityCount}</div>
        <div className="card">Số đỉnh: {data.length}</div>
      </div>

      <div className="space-y-3">
        {Object.entries(groups)
          .sort(([a], [b]) => Number(a) - Number(b))
          .map(([community, members]) => (
            <div key={community} className="bg-indigo-50 border-2 border-indigo-200 rounded-lg p-4">
              <h5 className="font-bold text-indigo-700 mb-2">Cộng đồng {community}</h5>
              <div className="flex gap-2 flex-wrap">
                {members.map((m) => (
                  <span key={m} className="px-3 py-1 bg-indigo-100 text-indigo-700 rounded">
                    {m}
                  </span>
                ))}
              </div>
            </div>
          ))}
      </div>
    </div>
  );
};

/* =======================
   Traversal Steps (BFS/DFS)
======================= */
const isTraversalResult = (result) =>
  result.steps && Array.isArray(result.steps) && result.steps.length > 0 &&
  (result.algorithmName === 'BFS' || result.algorithmName === 'DFS');

const isColoringSteps = (result) =>
  result.steps && Array.isArray(result.steps) && result.steps.length > 0 &&
  (result.algorithmName === 'M-Coloring (Backtracking)' || result.algorithmName === 'Bounded-Degree Graph Coloring');

const isCommunitySteps = (result) =>
  result.steps && Array.isArray(result.steps) && result.steps.length > 0 &&
  result.algorithmName === 'Louvain Community Detection';

const isShortestPathSteps = (result) =>
  result.steps && Array.isArray(result.steps) && result.steps.length > 0 &&
  (result.algorithmName === 'Dijkstra' || result.algorithmName === 'Bellman-Ford' || result.algorithmName === 'A*');

const isCCppSteps = (result) =>
  result.steps && Array.isArray(result.steps) && result.steps.length > 0 &&
  result.algorithmName === 'CC++';

const TraversalStepsViewer = ({ result }) => {
  if (!isTraversalResult(result) && !isColoringSteps(result) && !isCommunitySteps(result) && !isShortestPathSteps(result) && !isCCppSteps(result)) return null;

  const { steps, algorithmName, statistics } = result;
  const visitedCount = statistics?.visitedCount ?? 0;
  const totalVertices = statistics?.vertices ?? 0;
  const startVertex = statistics?.startVertex ?? '';
  const traversalOrder = statistics?.traversalOrder ?? [];
  const isBFS = algorithmName === 'BFS';

  const frontierLabel = isBFS ? 'Hàng chờ' : isShortestPathSteps(result) ? 'Hàng đợi ưu tiên' : 'Stack';

  const getStepIcon = (type) => {
    switch (type) {
      case 'START': return <Play className="w-4 h-4" />;
      case 'VISIT': return <CornerDownRight className="w-4 h-4" />;
      case 'DISCOVER': return <Hash className="w-4 h-4" />;
      case 'BACKTRACK': return <ArrowLeft className="w-4 h-4" />;
      case 'ASSIGN_COLOR': return <Palette className="w-4 h-4" />;
      case 'ASSIGN_COMMUNITY': return <Boxes className="w-4 h-4" />;
      case 'ITERATION': return <RefreshCw className="w-4 h-4" />;
      case 'INIT': return <Layers className="w-4 h-4" />;
      case 'MERGE': return <GitBranch className="w-4 h-4" />;
      case 'ADD_EDGE': return <GitBranch className="w-4 h-4" />;
      case 'CONSTRAINT': return <Workflow className="w-4 h-4" />;
      case 'END': return <CheckCircle className="w-4 h-4" />;
      default: return <ArrowRight className="w-4 h-4" />;
    }
  };

  const getStepColor = (type) => {
    switch (type) {
      case 'START': return 'bg-emerald-500';
      case 'VISIT': return 'bg-blue-500';
      case 'DISCOVER': return 'bg-amber-500';
      case 'BACKTRACK': return 'bg-purple-500';
      case 'ASSIGN_COLOR': return 'bg-purple-500';
      case 'ASSIGN_COMMUNITY': return 'bg-indigo-500';
      case 'ITERATION': return 'bg-slate-500';
      case 'INIT': return 'bg-slate-500';
      case 'MERGE': return 'bg-teal-500';
      case 'ADD_EDGE': return 'bg-emerald-500';
      case 'CONSTRAINT': return 'bg-orange-500';
      case 'END': return 'bg-emerald-600';
      default: return 'bg-gray-400';
    }
  };

  const getStepBg = (type) => {
    switch (type) {
      case 'START': return 'bg-emerald-50 border-emerald-200';
      case 'VISIT': return 'bg-blue-50 border-blue-200';
      case 'DISCOVER': return 'bg-amber-50 border-amber-200';
      case 'BACKTRACK': return 'bg-purple-50 border-purple-200';
      case 'ASSIGN_COLOR': return 'bg-purple-50 border-purple-200';
      case 'ASSIGN_COMMUNITY': return 'bg-indigo-50 border-indigo-200';
      case 'ITERATION': return 'bg-slate-50 border-slate-200';
      case 'INIT': return 'bg-slate-50 border-slate-200';
      case 'MERGE': return 'bg-teal-50 border-teal-200';
      case 'ADD_EDGE': return 'bg-emerald-50 border-emerald-200';
      case 'CONSTRAINT': return 'bg-orange-50 border-orange-200';
      case 'END': return 'bg-emerald-50 border-emerald-200';
      default: return 'bg-gray-50 border-gray-200';
    }
  };

  const getStepLabel = (type) => {
    switch (type) {
      case 'START': return 'Bắt đầu';
      case 'VISIT': return 'Duyệt';
      case 'DISCOVER': return 'Phát hiện';
      case 'BACKTRACK': return 'Quay lui';
      case 'ASSIGN_COLOR': return 'Gán màu';
      case 'ASSIGN_COMMUNITY': return 'Gán cộng đồng';
      case 'ITERATION': return 'Vòng lặp';
      case 'INIT': return 'Khởi tạo';
      case 'MERGE': return 'Gộp cụm';
      case 'ADD_EDGE': return 'Thêm cạnh';
      case 'CONSTRAINT': return 'Kiểm tra ràng buộc';
      case 'END': return 'Hoàn thành';
      default: return type;
    }
  };

  const renderFrontier = (step) => {
    const frontier = step.data?.frontier || step.data?.stack;
    if (!frontier || !Array.isArray(frontier) || frontier.length === 0) return null;
    return (
      <div className="mt-2 flex items-center gap-1.5 text-xs text-gray-500">
        <Layers className="w-3.5 h-3.5 flex-shrink-0" />
        <span className="font-medium">{frontierLabel}:</span>
        <span className="font-mono">
          [{frontier.join(', ')}]
        </span>
      </div>
    );
  };

  return (
    <div className="card">
      <h4 className="font-bold text-lg mb-4 flex items-center gap-2">
        <ListOrdered className="w-5 h-5 text-indigo-600" />
        {isColoringSteps(result) ? 'Quá Trình Tô Màu' : isCommunitySteps(result) ? 'Quá Trình Phát Hiện Cộng Đồng' : `Quá Trình Duyệt ${algorithmName}`}{' '}
        <span className="text-sm font-normal text-gray-500">
          ({steps.length} bước)
        </span>
      </h4>

      <div className="relative">
        {/* Vertical timeline line */}
        <div className="absolute left-5 top-3 bottom-3 w-0.5 bg-gray-200" />

        <div className="space-y-3">
          {steps
            .filter(s => s.type !== 'INIT')
            .map((step, i) => {
              const stepNum = step.data?.stepNumber ?? i + 1;
              const label = getStepLabel(step.type);
              const color = getStepColor(step.type);
              const bg = getStepBg(step.type);

              return (
                <div key={i} className={`relative border-2 rounded-lg p-4 ${bg} ml-3`}>
                  {/* Timeline dot */}
                  <div className={`absolute -left-8 top-5 w-6 h-6 rounded-full ${color} text-white flex items-center justify-center shadow-sm`}>
                    {getStepIcon(step.type)}
                  </div>

                  <div className="flex items-start gap-3">
                    {/* Step number */}
                    <div className="flex-shrink-0 w-7 h-7 rounded-full bg-white border-2 border-gray-300 flex items-center justify-center text-xs font-bold text-gray-600">
                      {stepNum}
                    </div>

                    <div className="flex-1 min-w-0">
                      {/* Step type label */}
                      <span className={`inline-block text-xs font-semibold px-2 py-0.5 rounded mb-1 text-white ${color}`}>
                        {label}
                      </span>

                      {/* Main description */}
                      <p className="text-sm font-medium text-gray-800 mt-1">
                        {step.type === 'ITERATION' && Array.isArray(step.data?.updated) ? (
                          <>
                            <span className="text-slate-700 font-bold">Cập nhật:</span>
                            <span className="text-slate-600 ml-1">{step.data.updated.join(', ')}</span>
                          </>
                        ) : step.type === 'BACKTRACK' ? (
                          step.fromNodeId ? (
                            <>
                              <span className="text-purple-700 font-bold">{step.fromNodeId}</span>
                              <span className="text-purple-500 mx-1.5">← quay lui →</span>
                              <span className="text-purple-700 font-bold">{step.toNodeId}</span>
                            </>
                          ) : (
                            <span className="text-purple-700 font-bold">{step.nodeId}</span>
                          )
                        ) : step.fromNodeId && step.toNodeId ? (
                          <>
                            <span className="text-blue-700 font-bold">{step.fromNodeId}</span>
                            <span className="text-blue-500 mx-1.5">→</span>
                            <span className="text-blue-700 font-bold">{step.toNodeId}</span>
                          </>
                        ) : step.nodeId ? (
                          <span className="text-emerald-700 font-bold">{step.nodeId}</span>
                        ) : (
                          <span className="text-gray-500">Đang xử lý...</span>
                        )}
                      </p>

                      {/* Description text */}
                      {step.description && (
                        <p className="text-xs text-gray-400 mt-0.5 truncate max-w-full">
                          {step.description}
                        </p>
                      )}

                      {/* Frontier/stack state */}
                      {renderFrontier(step)}
                    </div>
                  </div>
                </div>
              );
            })}
        </div>
      </div>

      {/* Summary section */}
      <div className="mt-5 bg-indigo-50 border border-indigo-100 rounded-lg p-4">
        <h5 className="font-semibold text-sm text-indigo-800 mb-2 flex items-center gap-2">
          <Layers className="w-4 h-4" />
          {isColoringSteps(result) ? 'Thống kê tô màu' : isCommunitySteps(result) ? 'Thống kê cộng đồng' : isCCppSteps(result) ? 'Thống kê CC++' : `Thống kê duyệt ${algorithmName}`}
        </h5>
        <div className="grid grid-cols-2 md:grid-cols-4 gap-3 text-sm">
          {isColoringSteps(result) ? (
            <>
              <div className="bg-white rounded p-2 text-center">
                <div className="text-lg font-bold text-indigo-700">{statistics?.m ?? '-'}</div>
                <div className="text-xs text-gray-500">Giới hạn màu (m)</div>
              </div>
              <div className="bg-white rounded p-2 text-center">
                <div className="text-lg font-bold text-indigo-700">{statistics?.colorable === false ? 'Không' : 'Có'}</div>
                <div className="text-xs text-gray-500">Tô màu được</div>
              </div>
              <div className="bg-white rounded p-2 text-center">
                <div className="text-lg font-bold text-indigo-700">{statistics?.colorCount ?? 0}</div>
                <div className="text-xs text-gray-500">Màu sử dụng</div>
              </div>
              <div className="bg-white rounded p-2 text-center">
                <div className="text-lg font-bold text-indigo-700">{steps.length}</div>
                <div className="text-xs text-gray-500">Tổng bước</div>
              </div>
            </>
          ) : isCommunitySteps(result) ? (
            <>
              <div className="bg-white rounded p-2 text-center">
                <div className="text-lg font-bold text-indigo-700">{statistics?.communityCount ?? '-'}</div>
                <div className="text-xs text-gray-500">Số cộng đồng</div>
              </div>
              <div className="bg-white rounded p-2 text-center">
                <div className="text-lg font-bold text-indigo-700">{statistics?.vertexCount ?? 0}</div>
                <div className="text-xs text-gray-500">Tổng đỉnh</div>
              </div>
              <div className="bg-white rounded p-2 text-center">
                <div className="text-lg font-bold text-indigo-700">{steps.length}</div>
                <div className="text-xs text-gray-500">Tổng bước</div>
              </div>
            </>
          ) : isCCppSteps(result) ? (
            <>
              <div className="bg-white rounded p-2 text-center">
                <div className="text-lg font-bold text-indigo-700">{statistics?.clusterCount ?? '-'}</div>
                <div className="text-xs text-gray-500">Số cụm</div>
              </div>
              <div className="bg-white rounded p-2 text-center">
                <div className="text-lg font-bold text-indigo-700">{statistics?.vertexCount ?? 0}</div>
                <div className="text-xs text-gray-500">Tổng đỉnh</div>
              </div>
              <div className="bg-white rounded p-2 text-center">
                <div className="text-lg font-bold text-indigo-700">{steps.length}</div>
                <div className="text-xs text-gray-500">Tổng bước</div>
              </div>
            </>
          ) : (
            <>
              <div className="bg-white rounded p-2 text-center">
                <div className="text-lg font-bold text-indigo-700">{visitedCount}</div>
                <div className="text-xs text-gray-500">Đã duyệt</div>
              </div>
              <div className="bg-white rounded p-2 text-center">
                <div className="text-lg font-bold text-indigo-700">{totalVertices}</div>
                <div className="text-xs text-gray-500">Tổng đỉnh</div>
              </div>
              <div className="bg-white rounded p-2 text-center">
                <div className="text-lg font-bold text-indigo-700">{steps.length}</div>
                <div className="text-xs text-gray-500">Tổng bước</div>
              </div>
              <div className="bg-white rounded p-2 text-center">
                <div className="text-sm font-bold text-indigo-700 truncate" title={startVertex}>{startVertex}</div>
                <div className="text-xs text-gray-500">Bắt đầu</div>
              </div>
            </>
          )}
        </div>

        {!isColoringSteps(result) && traversalOrder.length > 1 && (
          <div className="mt-3 bg-white rounded p-3">
            <div className="text-xs text-gray-500 mb-1">Thứ tự duyệt:</div>
            <div className="flex gap-1.5 flex-wrap">
              {traversalOrder.map((v, i) => (
                <React.Fragment key={i}>
                  <span className="px-2 py-0.5 bg-indigo-100 text-indigo-700 rounded text-xs font-medium">
                    {v}
                  </span>
                  {i < traversalOrder.length - 1 && (
                    <span className="text-indigo-300 text-xs flex items-center">→</span>
                  )}
                </React.Fragment>
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  );
};

/* =======================
   Shortest Path Result (Dijkstra/Bellman-Ford/A*)
======================= */
const ShortestPathResult = ({ result }) => {
  if (!isShortestPathSteps(result) || !result.path || result.path.length === 0) return null;

  return (
    <div className="card">
      <h4 className="font-bold text-lg mb-4 flex items-center gap-2">
        <Route className="w-5 h-5 text-cyan-600" />
        Đường đi ngắn nhất
      </h4>

      <div className="flex items-center gap-1.5 flex-wrap">
        {result.path.map((v, i) => (
          <React.Fragment key={i}>
            <span className="px-3 py-1 bg-cyan-100 text-cyan-700 rounded font-medium text-sm">
              {v}
            </span>
            {i < result.path.length - 1 && (
              <ArrowRight className="w-4 h-4 text-cyan-400 flex-shrink-0" />
            )}
          </React.Fragment>
        ))}
      </div>

      {result.totalWeight != null && (
        <div className="mt-4 bg-cyan-600 text-white rounded-lg p-3 flex justify-between text-sm">
          <span>Tổng trọng số</span>
          <span className="font-bold">{result.totalWeight.toFixed(2)}</span>
        </div>
      )}
    </div>
  );
};

/* =======================
   PageRank
======================= */
const isPageRankResult = (data) =>
  Array.isArray(data) && data.length > 0 &&
  data.every(item => item && typeof item === 'object' && 'vertex' in item && 'score' in item && 'rank' in item);

const PageRankResult = ({ data, statistics }) => {
  if (!isPageRankResult(data)) return null;

  const highestScore = statistics?.highestScore ?? 0;
  const averageScore = statistics?.averageScore ?? 0;
  const dampingFactor = statistics?.dampingFactor ?? 0.85;
  const maxIterations = statistics?.maxIterations ?? 100;

  const scores = data.map(item => item.score);
  const minScore = Math.min(...scores);
  const maxScore = Math.max(...scores);
  const totalScore = scores.reduce((sum, s) => sum + s, 0);

  return (
    <div className="card">
      <h4 className="font-bold text-lg mb-4 flex items-center gap-2">
        <BarChart3 className="w-5 h-5 text-orange-600" />
        PageRank
      </h4>

      <div className="grid grid-cols-2 md:grid-cols-5 gap-3 mb-4">
        <div className="card">Số đỉnh: {data.length}</div>
        <div className="card">Điểm cao nhất: {highestScore.toFixed(4)}</div>
        <div className="card">Điểm trung bình: {averageScore.toFixed(4)}</div>
        <div className="card">Hệ số giảm dần: {dampingFactor.toFixed(2)}</div>
        <div className="card">Số lần lặp: {maxIterations}</div>
      </div>

      <div className="flex items-center gap-2 text-xs font-semibold text-orange-700 mb-3">
        <span>Thấp</span>
        <div
          className="w-32 h-2 rounded-full"
          style={{ background: `linear-gradient(to right, ${PAGERANK_LOW}, ${PAGERANK_HIGH})` }}
        />
        <span>Cao</span>
      </div>

      <div className="space-y-2">
        {data.map((item) => (
          <div key={item.vertex} className="flex items-center gap-3 bg-orange-50 border-2 border-orange-200 rounded-lg p-3">
            <div
              className="w-3.5 h-3.5 rounded shrink-0"
              style={{ backgroundColor: pagerankColor(item.score, minScore, maxScore) }}
              title={`${item.vertex}: ${item.score.toFixed(4)}`}
            />
            <div className="w-8 h-8 rounded-full bg-orange-600 text-white flex items-center justify-center font-bold text-sm">
              {item.rank}
            </div>
            <span className="font-bold text-orange-700 w-16">{item.vertex}</span>
            <div className="flex-1">
              <div className="w-full bg-orange-200 rounded-full h-2.5">
                <div
                  className="bg-orange-600 h-2.5 rounded-full"
                  style={{ width: `${Math.min(100, (item.score / highestScore) * 100)}%` }}
                />
              </div>
            </div>
            <span className="text-orange-700 font-semibold text-sm w-20 text-right">
              {item.score.toFixed(4)}
            </span>
            <span className="text-orange-600 text-xs font-semibold w-16 text-right shrink-0">
              {(totalScore > 0 ? (item.score / totalScore) * 100 : 0).toFixed(2)}%
            </span>
          </div>
        ))}
      </div>
    </div>
  );
};

/* =======================
   Max Clique
======================= */
const isMaxCliqueResult = (data, algorithmName) =>
  Array.isArray(data) && data.length > 0 &&
  data.every(item => typeof item === 'string') &&
  algorithmName === 'Bron-Kerbosch Max Clique';

const MaxCliqueResult = ({ data, statistics, algorithmName }) => {
  if (!isMaxCliqueResult(data, algorithmName)) return null;

  const maxCliqueSize = statistics?.maxCliqueSize ?? data.length;

  return (
    <div className="card">
      <h4 className="font-bold text-lg mb-4 flex items-center gap-2">
        <Award className="w-5 h-5 text-red-600" />
        Clique Lớn Nhất (Max Clique)
      </h4>

      <div className="grid grid-cols-1 md:grid-cols-3 gap-4 mb-4">
        <div className="card">Kích thước clique: {maxCliqueSize}</div>
        <div className="card">Số đỉnh: {data.length}</div>
      </div>

      <div className="flex gap-2 flex-wrap">
        {data.map((v) => (
          <span key={v} className="px-3 py-1 bg-red-100 text-red-700 rounded-lg font-medium border-2 border-red-200">
            {v}
          </span>
        ))}
      </div>
    </div>
  );
};

/* =======================
   All Maximal Cliques
======================= */
const isCliquesListResult = (data, algorithmName) =>
  Array.isArray(data) && data.length > 0 &&
  data.every(item => Array.isArray(item)) &&
  algorithmName === 'All Maximal Cliques';

const CliquesListResult = ({ data, statistics, algorithmName }) => {
  if (!isCliquesListResult(data, algorithmName)) return null;

  const totalCliques = statistics?.totalMaximalCliques ?? data.length;
  const largestSize = statistics?.largestCliqueSize ?? 0;

  return (
    <div className="card">
      <h4 className="font-bold text-lg mb-4 flex items-center gap-2">
        <Hash className="w-5 h-5 text-purple-600" />
        Tất Cả Clique Tối Đại ({totalCliques})
      </h4>

      <div className="grid grid-cols-1 md:grid-cols-3 gap-4 mb-4">
        <div className="card">Tổng clique: {totalCliques}</div>
        <div className="card">Clique lớn nhất: {largestSize} đỉnh</div>
      </div>

      <div className="space-y-3">
        {data.map((clique, i) => (
          <div key={i} className="bg-purple-50 border-2 border-purple-200 rounded-lg p-4">
            <h5 className="font-bold text-purple-700 mb-2">
              Clique {i + 1}
              <span className="text-sm font-normal text-purple-500 ml-2">
                ({clique.length} đỉnh)
              </span>
            </h5>
            <div className="flex gap-2 flex-wrap">
              {clique.sort().map((v) => (
                <span key={v} className="px-3 py-1 bg-purple-100 text-purple-700 rounded">
                  {v}
                </span>
              ))}
            </div>
          </div>
        ))}
      </div>
    </div>
  );
};

/* =======================
   Constrained Clustering (CC++)
======================= */
const isCCppResult = (data) =>
  Array.isArray(data) && data.length > 0 &&
  data.every(item => item && typeof item === 'object' && 'vertex' in item && 'cluster' in item);

const CCPP_COLORS = ['#e11d48', '#059669', '#d97706', '#0284c7', '#7c3aed', '#65a30d', '#ea580c', '#0d9488', '#c026d3', '#2563eb'];

const ConstrainedClusteringResult = ({ data, statistics }) => {
  if (!isCCppResult(data)) return null;

  const groups = data.reduce((acc, item) => {
    const key = item.cluster;
    if (!acc[key]) acc[key] = [];
    acc[key].push(item.vertex);
    return acc;
  }, {});
  const uniqueRoots = Object.keys(groups).sort();

  return (
    <div className="card">
      <h4 className="font-bold text-lg mb-4 flex items-center gap-2">
        <GitBranch className="w-5 h-5 text-teal-600" />
        Constrained Clustering (CC++)
      </h4>

      <div className="grid grid-cols-2 md:grid-cols-4 gap-3 mb-4">
        {statistics?.clusterCount != null && <div className="card">Số cụm: {statistics.clusterCount}</div>}
        {statistics?.vertexCount != null && <div className="card">Số đỉnh: {statistics.vertexCount}</div>}
        {statistics?.mustLinkCount != null && <div className="card">Must-link: {statistics.mustLinkCount}</div>}
        {statistics?.cannotLinkCount != null && <div className="card">Cannot-link: {statistics.cannotLinkCount}</div>}
      </div>

      <div className="space-y-3">
        {uniqueRoots.map((root, i) => (
          <div key={root} className="border-2 rounded-lg p-4" style={{ backgroundColor: `${CCPP_COLORS[i % CCPP_COLORS.length]}08`, borderColor: `${CCPP_COLORS[i % CCPP_COLORS.length]}30` }}>
            <h5 className="font-bold mb-2" style={{ color: CCPP_COLORS[i % CCPP_COLORS.length] }}>
              Cụm {root}
              <span className="text-sm font-normal opacity-60 ml-2">({groups[root].length} đỉnh)</span>
            </h5>
            <div className="flex gap-2 flex-wrap">
              {groups[root].map((v) => (
                <span key={v} className="px-3 py-1 rounded text-sm font-medium" style={{ backgroundColor: `${CCPP_COLORS[i % CCPP_COLORS.length]}15`, color: CCPP_COLORS[i % CCPP_COLORS.length] }}>
                  {v}
                </span>
              ))}
            </div>
          </div>
        ))}
      </div>
    </div>
  );
};

/* =======================
   Path Result (contributed algorithms)
======================= */
const isHandledBuiltin = (result) =>
  result.steps && Array.isArray(result.steps) && result.steps.length > 0;

const PathResult = ({ result }) => {
  if (!result.path || !Array.isArray(result.path) || result.path.length === 0) return null;
  if (isHandledBuiltin(result)) return null;

  let parsed = null;
  if (typeof result.result === 'string') {
    try { parsed = JSON.parse(result.result); } catch { /* not JSON */ } // ponytail: swallow parse error silently
  }

  const hasWeight = parsed && typeof parsed === 'object' && typeof parsed.totalWeight === 'number';
  const hasDistances = parsed && typeof parsed === 'object' && parsed.distances && typeof parsed.distances === 'object';

  return (
    <div className="card">
      <h4 className="font-bold text-lg mb-4 flex items-center gap-2">
        <Route className="w-5 h-5 text-cyan-600" />
        Đường đi
      </h4>

      <div className="flex items-center gap-1.5 flex-wrap">
        {result.path.map((v, i) => (
          <React.Fragment key={i}>
            <span className="px-3 py-1 bg-cyan-100 text-cyan-700 rounded font-medium text-sm">
              {v}
            </span>
            {i < result.path.length - 1 && (
              <ArrowRight className="w-4 h-4 text-cyan-400 flex-shrink-0" />
            )}
          </React.Fragment>
        ))}
      </div>

      {hasWeight && (
        <div className="mt-4 bg-cyan-600 text-white rounded-lg p-3 flex justify-between text-sm">
          <span>Tổng trọng số</span>
          <span className="font-bold">{parsed.totalWeight}</span>
        </div>
      )}

      {hasDistances && (
        <div className="mt-4">
          <h5 className="font-semibold text-sm mb-2">Khoảng cách từ đỉnh nguồn</h5>
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b border-gray-200">
                <th className="text-left py-1.5 px-2 font-medium text-gray-600">Đỉnh</th>
                <th className="text-right py-1.5 px-2 font-medium text-gray-600">Khoảng cách</th>
              </tr>
            </thead>
            <tbody>
              {Object.entries(parsed.distances).map(([vertex, dist]) => (
                <tr key={vertex} className="border-b border-gray-100">
                  <td className="py-1.5 px-2 font-medium">{vertex}</td>
                  <td className="py-1.5 px-2 text-right">{dist}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
};

/* =======================
   Main Component
======================= */
const ResultsViewer = ({ result }) => {
  if (!result) {
    return (
      <div className="card text-center py-12">
        <Activity className="w-16 h-16 text-gray-300 mx-auto mb-4" />
        <p className="text-gray-500 text-lg">Chưa có kết quả</p>
      </div>
    );
  }

  /* =======================
     MULTI-ALGORITHM
  ======================= */
  if (Array.isArray(result.results)) {
    const isEnriched = result.entries && result.entries.length > 0
      && result.entries[0].stepCount !== undefined;

    if (isEnriched) {
      const { entries, recommendation } = result;
      const betterIs = entries[0]?.betterIs;
      const qualityLabel = entries[0]?.qualityMetricLabel || 'Quality';

      const enrichedTimeData = entries.map(e => ({
        name: e.algorithmName,
        time: e.executionTimeMs,
      }));

      const enrichedQualityData = entries.map(e => ({
        name: e.algorithmName,
        value: e.qualityMetric ?? 0,
      }));

      return (
        <div className="space-y-6">
          <div className="bg-blue-600 text-white p-6 rounded-xl">
            <h3 className="text-2xl font-bold flex items-center gap-2">
              <Activity /> So Sánh Thuật Toán
            </h3>
            {recommendation && <p className="mt-2">{recommendation}</p>}
          </div>

          <div className="bg-white rounded-xl shadow-sm border border-gray-200 p-6">
            <h4 className="font-bold text-lg mb-4 flex items-center gap-2">
              <BarChart3 className="text-blue-500" /> Chi Tiết Thực Thi
            </h4>
            <div className="overflow-x-auto">
              <table className="w-full text-sm border-collapse">
                <thead>
                  <tr className="border-b border-gray-200">
                    <th className="text-left py-2 px-3 font-medium text-gray-600">Algorithm</th>
                    <th className="text-left py-2 px-3 font-medium text-gray-600">Status</th>
                    <th className="text-right py-2 px-3 font-medium text-gray-600">Time (ms)</th>
                    <th className="text-center py-2 px-3 font-medium text-gray-600">Time Big-O</th>
                    <th className="text-center py-2 px-3 font-medium text-gray-600">Space Big-O</th>
                    <th className="text-right py-2 px-3 font-medium text-gray-600">Steps</th>
                    <th className="text-right py-2 px-3 font-medium text-gray-600">
                      {qualityLabel}
                    </th>
                  </tr>
                </thead>
                <tbody>
                  {entries.map((e, i) => (
                    <tr key={i} className="border-b border-gray-100 hover:bg-gray-50">
                      <td className="py-2 px-3 font-medium">{e.algorithmName}</td>
                      <td className="py-2 px-3">
                        {e.status === 'SUCCESS' && <span className="px-2 py-0.5 bg-green-100 text-green-700 rounded text-xs font-medium">SUCCESS</span>}
                        {e.status === 'ERROR' && <span className="px-2 py-0.5 bg-red-100 text-red-700 rounded text-xs font-medium">ERROR</span>}
                        {e.status === 'TIMEOUT' && <span className="px-2 py-0.5 bg-amber-100 text-amber-700 rounded text-xs font-medium">TIMEOUT</span>}
                      </td>
                      <td className="py-2 px-3 text-right">{e.executionTimeMs}</td>
                      <td className="py-2 px-3 text-center text-gray-500">{e.timeComplexity}</td>
                      <td className="py-2 px-3 text-center text-gray-500">{e.spaceComplexity}</td>
                      <td className="py-2 px-3 text-right">{e.stepCount != null ? e.stepCount : '\u2014'}</td>
                      <td className="py-2 px-3 text-right">
                        {e.qualityMetric != null ? (
                          <>
                            {e.qualityMetric}
                            {e.betterIs === 'LOWER_IS_BETTER' && <span className="ml-1 text-green-600">&#9660;</span>}
                            {e.betterIs === 'HIGHER_IS_BETTER' && <span className="ml-1 text-green-600">&#9650;</span>}
                            {e.betterIs === 'DESCRIPTIVE' && <span className="ml-2 text-xs text-gray-400 italic">mô tả, không xếp hạng</span>}
                          </>
                        ) : (
                          <span className="text-gray-400">{'\u2014'}</span>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            <div className="bg-white rounded-xl shadow-sm border border-gray-200 p-6">
              <h4 className="font-bold mb-2 flex items-center gap-2">
                <Clock className="text-blue-500" /> Thời Gian (ms)
              </h4>
              <ResponsiveContainer width="100%" height={250}>
                <BarChart data={enrichedTimeData}>
                  <CartesianGrid strokeDasharray="3 3" />
                  <XAxis dataKey="name" />
                  <YAxis />
                  <Tooltip />
                  <Bar dataKey="time" fill="#3b82f6" />
                </BarChart>
              </ResponsiveContainer>
            </div>

            {betterIs !== 'DESCRIPTIVE' && (
              <div className="bg-white rounded-xl shadow-sm border border-gray-200 p-6">
                <h4 className="font-bold mb-2 flex items-center gap-2">
                  <Award className="text-green-500" /> {qualityLabel}
                </h4>
                <ResponsiveContainer width="100%" height={250}>
                  <BarChart data={enrichedQualityData}>
                    <CartesianGrid strokeDasharray="3 3" />
                    <XAxis dataKey="name" />
                    <YAxis />
                    <Tooltip />
                    <Bar dataKey="value" fill="#10b981" />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            )}
          </div>
        </div>
      );
    }

    // Legacy rendering for result.results (backward compat)
    const chartData = result.results.map(r => ({
      name: r.algorithmName,
      time: r.executionTimeMs,
      weight: r.totalWeight ?? 0
    }));

    return (
      <div className="space-y-6">
        <div className="bg-blue-600 text-white p-6 rounded-xl">
          <h3 className="text-2xl font-bold flex items-center gap-2">
            <Activity /> So Sánh Thuật Toán
          </h3>
          <p className="mt-2">{result.recommendation}</p>
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          <div className="card">
            <h4 className="font-bold mb-2 flex items-center gap-2">
              <Clock className="text-blue-500" /> Thời Gian
            </h4>
            <ResponsiveContainer width="100%" height={250}>
              <BarChart data={chartData}>
                <CartesianGrid strokeDasharray="3 3" />
                <XAxis dataKey="name" />
                <YAxis />
                <Tooltip />
                <Bar dataKey="time" fill="#3b82f6" />
              </BarChart>
            </ResponsiveContainer>
          </div>

          <div className="card">
            <h4 className="font-bold mb-2 flex items-center gap-2">
              <TrendingUp className="text-green-500" /> Trọng Số
            </h4>
            <ResponsiveContainer width="100%" height={250}>
              <BarChart data={chartData}>
                <CartesianGrid strokeDasharray="3 3" />
                <XAxis dataKey="name" />
                <YAxis />
                <Tooltip />
                <Bar dataKey="weight" fill="#10b981" />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        {result.results.map((r, i) => {
          const mstEdges = parseMSTEdges(r.result);
          return (
            <div key={i} className="border-2 rounded-xl p-5">
              <h4 className="font-bold flex items-center gap-2 mb-3">
                {r.success ? <CheckCircle className="text-green-500" /> : <XCircle className="text-red-500" />}
                {r.algorithmName}
              </h4>

              {r.success ? (
                <>
                  <div className="grid grid-cols-2 gap-3 mb-4">
                    <div className="card">⏱ {r.executionTimeMs} ms</div>
                    {r.totalWeight != null && <div className="card">Σ {r.totalWeight.toFixed(2)}</div>}
                  </div>

                  <MSTTree edges={mstEdges} />
                  <MSTSteps edges={mstEdges} />
                </>
              ) : (
                <p className="text-red-600">{r.errorMessage}</p>
              )}
            </div>
          );
        })}
      </div>
    );
  }

  /* =======================
     SINGLE RESULT
  ======================= */
  const mstEdges = parseMSTEdges(result.result);

  return (
    <div className="space-y-6">
      <div className={`p-6 rounded-xl text-white ${result.success ? 'bg-green-600' : 'bg-red-600'}`}>
        <h3 className="text-2xl font-bold">{result.algorithmName}</h3>
      </div>

      {result.success ? (
        <>
          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            <div className="card">⏱ {result.executionTimeMs} ms</div>
            {result.totalWeight != null && <div className="card">Σ {result.totalWeight.toFixed(2)}</div>}
            {result.path && <div className="card">Bước: {result.path.length}</div>}
          </div>

          <TraversalStepsViewer result={result} />

          <ShortestPathResult result={result} />

          <PathResult result={result} />

          {result.path && isHandledBuiltin(result) && !isTraversalResult(result) && !isShortestPathSteps(result) && (
            <div className="card">
              <h4 className="font-bold mb-2">Đường đi</h4>
              <div className="flex gap-2 flex-wrap">
                {result.path.map((n, i) => (
                  <span key={i} className="px-3 py-1 bg-blue-100 rounded">{n}</span>
                ))}
              </div>
            </div>
          )}

          <MSTTree edges={mstEdges} />
          <MSTSteps edges={mstEdges} />

          <GraphColoringResult data={result.result} statistics={result.statistics} />
          <CommunityDetectionResult data={result.result} statistics={result.statistics} />
          <PageRankResult data={result.result} statistics={result.statistics} />
          <MaxCliqueResult data={result.result} statistics={result.statistics} algorithmName={result.algorithmName} />
          <CliquesListResult data={result.result} statistics={result.statistics} algorithmName={result.algorithmName} />
          <ConstrainedClusteringResult data={result.result} statistics={result.statistics} />
        </>
      ) : (
        <div className="card text-red-600">{result.errorMessage}</div>
      )}
    </div>
  );
};

export default ResultsViewer;
