import axios from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080/api';

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

export const graphAPI = {
  getAll: () => api.get('/graphs'),
  getById: (id) => api.get(`/graphs/${id}`),
  generate: (data) => api.post('/graphs/generate', data),
  createManual: (data) => api.post('/graphs/manual', data),
  update: (id, data) => api.put(`/graphs/${id}`, data),
  delete: (id) => api.delete(`/graphs/${id}`),
};

export const algorithmAPI = {
  dijkstra: (data) => api.post('/algorithms/shortest-path/dijkstra', data),
  bellmanFord: (data) => api.post('/algorithms/shortest-path/bellman-ford', data),
  aStar: (data) => api.post('/algorithms/shortest-path/astar', data),
  compareShortestPath: (data) => api.post('/algorithms/shortest-path/compare', data),
  kruskal: (data) => api.post('/algorithms/mst/kruskal', data),
  prim: (data) => api.post('/algorithms/mst/prim', data),
  compareMST: (data) => api.post('/algorithms/mst/compare', data),
  maxClique: (data) => api.post('/algorithms/clique/max', data),
  allMaximalCliques: (data) => api.post('/algorithms/clique/all-maximal', data),
  pageRank: (data) => api.post('/algorithms/pagerank', data),
  topImportant: (data) => api.post('/algorithms/pagerank/top', data),
  graphColoring: (data) => api.post('/algorithms/graph-coloring', data),
  louvainCommunity: (data) => api.post('/algorithms/louvain-community', data),
};

export const userAPI = {
  list: (params) => api.get('/admin/users', { params }),
  updateRole: (id, role) => api.patch(`/admin/users/${id}/role`, { role }),
  updateStatus: (id, status) => api.patch(`/admin/users/${id}/status`, { status }),
  delete: (id) => api.delete(`/admin/users/${id}`),
  deleteBulk: (ids) => api.delete('/admin/users/bulk', { data: { ids } }),
};

export const contributionAPI = {
  submit: (data) => api.post('/algorithms/contribute', data),
  saveDraft: (data) => api.post('/algorithms/contribute/draft', data),
  getDetail: (id) => api.get(`/algorithms/contribute/${id}`),
};

export const adminAPI = {
  getDashboard: () => api.get('/admin/dashboard'),
  listApprovals: (params) => api.get('/admin/approvals', { params }),
  getApproval: (id) => api.get(`/admin/approvals/${id}`),
  reviewApproval: (id, data) => api.post(`/admin/approvals/${id}/review`, data),
};

export const exportAPI = {
  toJSON: (id) => api.get(`/export/${id}/json`),
  toCSVMatrix: (id) => api.get(`/export/${id}/csv/matrix`),
  toCSVEdgeList: (id) => api.get(`/export/${id}/csv/edgelist`),
  import: (data) => api.post('/export/import', data),
};

export default api;
