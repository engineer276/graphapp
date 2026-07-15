import React from 'react';
import {
  CheckCircle, XCircle, Clock, TrendingUp, Route,
  Hash, Activity, GitBranch, Workflow, Palette, Boxes
} from 'lucide-react';
import {
  BarChart, Bar, XAxis, YAxis,
  CartesianGrid, Tooltip, ResponsiveContainer
} from 'recharts';

/* =======================
   Helpers – MST
======================= */
const parseMSTEdges = (resultData) => {
  if (!Array.isArray(resultData)) return [];
  return resultData
    .map((edgeStr, index) => {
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
        {edges.map((e, i) => {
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
  data.every(item => item && 'vertex' in item && 'color' in item);

const GraphColoringResult = ({ data, statistics }) => {
  if (!isColoringResult(data)) return null;
  const colorCount = statistics?.colorCount ?? new Set(data.map(d => d.color)).size;

  return (
    <div className="card">
      <h4 className="font-bold text-lg mb-4 flex items-center gap-2">
        <Palette className="w-5 h-5 text-purple-600" />
        Tô Màu Đồ Thị (Graph Coloring)
      </h4>

      <div className="grid grid-cols-1 md:grid-cols-3 gap-4 mb-4">
        <div className="card">⏱ {colorCount} màu sử dụng</div>
        <div className="card">Số đỉnh: {data.length}</div>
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
  data.every(item => item && 'vertex' in item && 'community' in item);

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

          {result.path && (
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
        </>
      ) : (
        <div className="card text-red-600">{result.errorMessage}</div>
      )}
    </div>
  );
};

export default ResultsViewer;
