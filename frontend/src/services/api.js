import axios from 'axios';
import { useAuthStore } from '../store/authStore';
import { jwtDecode } from 'jwt-decode';

const API_BASE_URL = import.meta.env.VITE_API_URL || '/api';

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

api.interceptors.request.use((config) => {
  const token = useAuthStore.getState().token;
  if (token) {
    try {
      const { exp } = jwtDecode(token);
      if (exp * 1000 < Date.now()) {
        useAuthStore.getState().logout();
        if (window.location.pathname !== '/login') window.location.assign('/login');
        return Promise.reject(new Error('Token expired'));
      }
    } catch {
      // malformed token — let the request proceed; the 403 path will catch it
    }
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    // 401, or a 403 with no body, means the session is no longer valid.
    // A body-less 403 is Spring Security's filter-chain rejection for
    // unauthenticated requests (no custom message); app-level 403s go through
    // @ExceptionHandler and carry a message, so they are left alone.
    if (
      error?.response?.status === 401 ||
      (error?.response?.status === 403 && !error?.response?.data)
    ) {
      useAuthStore.getState().logout();
      if (window.location.pathname !== '/login') {
        window.location.assign('/login');
      }
    }
    return Promise.reject(error);
  },
);

export const graphAPI = {
  getAll: () => api.get('/user/graphs'),
  getById: (id) => api.get(`/user/graphs/${id}`),
  generate: (data) => api.post('/user/graphs/generate', data),
  preview: (data, config) => api.post('/user/graphs/preview', data, config),
  createManual: (data) => api.post('/user/graphs/manual', data),
  update: (id, data) => api.put(`/user/graphs/${id}`, data),
  delete: (id) => api.delete(`/user/graphs/${id}`),
  cluster: (id) => api.post(`/user/graphs/${id}/cluster`),
};

export const algorithmAPI = {
  dijkstra: (data) => api.post('/user/algorithms/shortest-path/dijkstra', data),
  bellmanFord: (data) => api.post('/user/algorithms/shortest-path/bellman-ford', data),
  aStar: (data) => api.post('/user/algorithms/shortest-path/astar', data),
  compareShortestPath: (data) => api.post('/user/algorithms/shortest-path/compare', data),
  kruskal: (data) => api.post('/user/algorithms/mst/kruskal', data),
  prim: (data) => api.post('/user/algorithms/mst/prim', data),
  compareMST: (data) => api.post('/user/algorithms/mst/compare', data),
  maxClique: (data) => api.post('/user/algorithms/clique/max', data),
  allMaximalCliques: (data) => api.post('/user/algorithms/clique/all-maximal', data),
  pageRank: (data) => api.post('/user/algorithms/pagerank', data),
  topImportant: (data) => api.post('/user/algorithms/pagerank/top', data),
  graphColoring: (data) => api.post('/user/algorithms/graph-coloring', data),
  constrainedClustering: (data) => api.post('/user/algorithms/constrained-clustering', data),
  louvainCommunity: (data) => api.post('/user/algorithms/louvain-community', data),
  bfs: (data) => api.post('/user/algorithms/traversal/bfs', data),
  dfs: (data) => api.post('/user/algorithms/traversal/dfs', data),
  execute: (data) => api.post('/user/algorithms/execute', data),
  compare: (data) => api.post('/user/algorithms/compare', data),
};

export const userAPI = {
  list: (params) => api.get('/admin/users', { params }),
  getById: (id) => api.get(`/admin/users/${id}`),
  updateRole: (id, role) => api.patch(`/admin/users/${id}/role`, { role }),
  updateStatus: (id, status) => api.patch(`/admin/users/${id}/status`, { status }),
  delete: (id) => api.delete(`/admin/users/${id}`),
  deleteBulk: (ids) => api.delete('/admin/users/bulk', { data: { ids } }),
  listRoleRequests: () => api.get('/admin/role-requests'),
  getRoleRequestCv: (id) => api.get(`/admin/role-requests/${id}/cv`, { responseType: 'blob' }),
  approveRoleRequest: (id) => api.post(`/admin/role-requests/${id}/approve`),
  rejectRoleRequest: (id, reviewNote) => api.post(`/admin/role-requests/${id}/reject`, { reviewNote }),
};

export const algorithmRegistryAPI = {
  getCompatibility: (graphId) => api.get(`/user/algorithms/compatibility/${graphId}`),
  getAvailable: () => api.get('/user/algorithms/available'),
};

export const contributionAPI = {
  listMine: () => api.get('/contributor/algorithms'),
  submit: (data) => api.post('/contributor/algorithms', data),
  saveDraft: (data) => api.post('/contributor/algorithms/draft', data),
  getDetail: (id) => api.get(`/contributor/algorithms/${id}`),
  update: (id, data) => api.put(`/contributor/algorithms/${id}`, data),
  delete: (id) => api.delete(`/contributor/algorithms/${id}`),
  runTests: (id, body) => api.post(`/contributor/algorithms/${id}/run-tests`, body),
};

export const adminAPI = {
  getDashboard: () => api.get('/admin/dashboard'),
  getSubmissions: () => api.get('/admin/stats/algorithm-submissions'),
  listApprovals: (params) => api.get('/admin/approvals', { params }),
  getApproval: (id) => api.get(`/admin/approvals/${id}`),
  reviewApproval: (id, data) => api.post(`/admin/approvals/${id}/review`, data),
  runTests: (id) => api.post(`/admin/approvals/${id}/run-tests`),
};

export const profileAPI = {
  update: (data) => api.put('/auth/profile', data),
  requestUpgrade: (data) => api.post('/user/request-upgrade', data),
  getMyRoleRequest: () => api.get('/user/role-request'),
};

export const exportAPI = {
  toJSON: (id) => api.get(`/user/graphs/${id}/export/json`),
  toCSVMatrix: (id) => api.get(`/user/graphs/${id}/export/csv/matrix`),
  toCSVEdgeList: (id) => api.get(`/user/graphs/${id}/export/csv/edgelist`),
  import: (data) => api.post('/user/graphs/import', data),
};

export default api;
