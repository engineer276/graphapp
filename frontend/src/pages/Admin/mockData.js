export const stats = {
  totalUsers: 1284,
  pendingApprovals: 7,
  activeAlgorithms: 23,
  graphsGenerated: 5621
};

export const graphsSpark = [12, 18, 15, 22, 19, 28, 25, 33, 30, 41, 38, 52];

export const activities = [
  { user: 'Alice Nguyen', action: 'đã tạo thuật toán "Bounded-Degree Coloring"', time: '2 phút trước' },
  { user: 'Bob Tran', action: 'đã duyệt thuật toán "Approx Vertex Cover"', time: '15 phút trước' },
  { user: 'Carol Le', action: 'đã đăng ký tài khoản mới', time: '1 giờ trước' },
  { user: 'Dave Pham', action: 'gửi thuật toán "Louvain Community" chờ duyệt', time: '3 giờ trước' },
  { user: 'Eve Vo', action: 'đã xóa 3 đồ thị không sử dụng', time: '5 giờ trước' },
];

export const userGrowth = [
  { month: 'T1', users: 120 },
  { month: 'T2', users: 230 },
  { month: 'T3', users: 410 },
  { month: 'T4', users: 680 },
  { month: 'T5', users: 920 },
  { month: 'T6', users: 1284 },
];

export const users = [
  { id: 1, name: 'Alice Nguyen', email: 'alice@graphgen.io', role: 'Contributor', status: 'Active', date: '2024-11-02' },
  { id: 2, name: 'Bob Tran', email: 'bob@graphgen.io', role: 'Admin', status: 'Active', date: '2024-09-18' },
  { id: 3, name: 'Carol Le', email: 'carol@graphgen.io', role: 'Viewer', status: 'Active', date: '2024-10-21' },
  { id: 4, name: 'Dave Pham', email: 'dave@graphgen.io', role: 'Contributor', status: 'Suspended', date: '2024-08-05' },
  { id: 5, name: 'Eve Vo', email: 'eve@graphgen.io', role: 'Contributor', status: 'Active', date: '2024-11-28' },
  { id: 6, name: 'Frank Hoang', email: 'frank@graphgen.io', role: 'Viewer', status: 'Pending', date: '2024-12-01' },
  { id: 7, name: 'Grace Mai', email: 'grace@graphgen.io', role: 'Contributor', status: 'Active', date: '2024-07-14' },
];

export const approvals = [
  {
    id: 'alg-01',
    name: 'Bounded-Degree Graph Coloring',
    category: 'Graph Coloring',
    author: 'Alice Nguyen',
    submittedAt: '2024-12-03',
    description: 'Thuật toán tô màu đồ thị với bậc tối đa, đảm bảo hai đỉnh kề không cùng màu.',
    params: [
      { name: 'max_degree', type: 'number', defaultValue: '8' },
      { name: 'strategy', type: 'select', defaultValue: 'greedy' },
    ],
    code:
      'function run(graph, params) {\n' +
      '  const colors = {};\n' +
      '  for (const v of graph.vertices) {\n' +
      '    const used = new Set(graph.neighbors(v).map(n => colors[n]));\n' +
      '    colors[v] = firstUnused(used, params.max_degree);\n' +
      '  }\n' +
      '  return colors;\n' +
      '}',
    testResults: 'PASS — 12/12 test cases. Max colors used: 4.',
    accentColor: '#8b5cf6'
  },
  {
    id: 'alg-02',
    name: 'Louvain Community Detection',
    category: 'Community Detection',
    author: 'Dave Pham',
    submittedAt: '2024-12-02',
    description: 'Phát hiện cộng đồng bằng phương pháp tối ưu modularity (Louvain).',
    params: [
      { name: 'resolution', type: 'number', defaultValue: '1.0' },
      { name: 'max_levels', type: 'number', defaultValue: '10' },
    ],
    code:
      'function run(graph, params) {\n' +
      '  let levels = buildLevels(graph, params.resolution);\n' +
      '  return assignCommunities(levels, params.max_levels);\n' +
      '}',
    testResults: 'PASS — 9/10 test cases. 1 case timeout on large graph.',
    accentColor: '#10b981'
  },
  {
    id: 'alg-03',
    name: 'Approximate Vertex Cover',
    category: 'Graph Analysis',
    author: 'Bob Tran',
    submittedAt: '2024-11-30',
    description: 'Xấp xỉ tập phủ đỉnh với tỷ lệ 2-xấp xỉ qua ghép cặp cạnh.',
    params: [
      { name: 'strategy', type: 'select', defaultValue: 'greedy' },
    ],
    code:
      'function run(graph) {\n' +
      '  const cover = new Set();\n' +
      '  for (const e of graph.edges) {\n' +
      '    if (!cover.has(e.u) && !cover.has(e.v)) {\n' +
      '      cover.add(e.u); cover.add(e.v);\n' +
      '    }\n' +
      '  }\n' +
      '  return cover;\n' +
      '}',
    testResults: 'PASS — 20/20 test cases. Approx ratio 1.98.',
    accentColor: '#3b82f6'
  },
];
