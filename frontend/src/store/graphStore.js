import { create } from 'zustand';
import { graphAPI, algorithmAPI } from '../services/api';
import { toAlgorithmInput } from '../types/graphSchema';
import toast from 'react-hot-toast';

export const useGraphStore = create((set, get) => ({
  // State
  graphs: [],
  currentGraph: null,
  loading: false,
  algorithmResult: null,
  clusterResult: null,
  currentAlgorithmCategory: null,
  
  // Actions
  fetchGraphs: async () => {
    set({ loading: true });
    try {
      const response = await graphAPI.getAll();
      set({ graphs: response.data, loading: false });
    } catch (error) {
      console.error('Error fetching graphs:', error);
      toast.error('Failed to fetch graphs');
      set({ loading: false });
    }
  },
  
  fetchGraphById: async (id) => {
    set({ loading: true });
    try {
      const response = await graphAPI.getById(id);
      set({ currentGraph: response.data, loading: false });
      return response.data;
    } catch (error) {
      console.error('Error fetching graph:', error);
      toast.error('Failed to fetch graph');
      set({ loading: false });
      return null;
    }
  },
  
  generateGraph: async (data) => {
    set({ loading: true });
    try {
      const response = await graphAPI.generate(data);
      set({ 
        currentGraph: response.data,
        graphs: [...get().graphs, response.data],
        loading: false 
      });
      toast.success('Graph generated successfully!');
      return response.data;
    } catch (error) {
      console.error('Error generating graph:', error);
      const msg = error?.response?.data?.message || 'Failed to generate graph';
      toast.error(msg);
      set({ loading: false });
      return null;
    }
  },
  
  createManualGraph: async (data) => {
    set({ loading: true });
    try {
      const response = await graphAPI.createManual(data);
      set({ 
        currentGraph: response.data,
        graphs: [...get().graphs, response.data],
        loading: false 
      });
      toast.success('Graph created successfully!');
      return response.data;
    } catch (error) {
      console.error('Error creating graph:', error);
      const msg = error?.response?.data?.message || 'Failed to create graph';
      toast.error(msg);
      set({ loading: false });
      return null;
    }
  },
  
  deleteGraph: async (id) => {
    try {
      await graphAPI.delete(id);
      set({ 
        graphs: get().graphs.filter(g => g.id !== id),
        currentGraph: get().currentGraph?.id === id ? null : get().currentGraph
      });
      toast.success('Graph deleted successfully!');
    } catch (error) {
      console.error('Error deleting graph:', error);
      toast.error('Failed to delete graph');
    }
  },
  
  runAlgorithm: async (algorithm, params) => {
    const { currentGraph } = get();
    if (!currentGraph) {
      toast.error('No graph loaded');
      return null;
    }

    const algInput = toAlgorithmInput(currentGraph);
    const requestParams = { ...params, algorithmInput: algInput };

    set({ loading: true });
    try {
      let response;
      
      switch (algorithm.slug) {
        case 'dijkstra':
          response = await algorithmAPI.dijkstra(requestParams);
          break;
        case 'bellman-ford':
          response = await algorithmAPI.bellmanFord(requestParams);
          break;
        case 'a-star':
          response = await algorithmAPI.aStar(requestParams);
          break;
        case 'compare-shortest-path':
          response = await algorithmAPI.compareShortestPath(requestParams);
          break;
        case 'kruskal':
          response = await algorithmAPI.kruskal(requestParams);
          break;
        case 'prim':
          response = await algorithmAPI.prim(requestParams);
          break;
        case 'compare-mst':
          response = await algorithmAPI.compareMST(requestParams);
          break;
        case 'max-clique':
          response = await algorithmAPI.maxClique(requestParams);
          break;
        case 'pagerank':
          response = await algorithmAPI.pageRank(requestParams);
          break;
        case 'graph-coloring':
          response = await algorithmAPI.graphColoring(requestParams);
          break;
        case 'louvain-community':
          response = await algorithmAPI.louvainCommunity(requestParams);
          break;
        case 'bfs':
          response = await algorithmAPI.bfs(requestParams);
          break;
        case 'dfs':
          response = await algorithmAPI.dfs(requestParams);
          break;
        case 'cc++':
          response = await algorithmAPI.constrainedClustering(requestParams);
          break;
        default:
          // Contributed algorithm — use /execute endpoint
          response = await algorithmAPI.execute({
            algorithmId: algorithm.id,
            slug: algorithm.slug,
            graphId: params.graphId,
            sourceVertex: params.sourceVertex,
            targetVertex: params.targetVertex,
            parameters: params.parameters,
          });
          break;
      }
      // All 9 builtin algorithm slugs covered

      if (!response.data.success) {
        const errMsg = response.data.errorMessage || 'Unknown algorithm error';
        toast.error(errMsg);
        set({ algorithmResult: response.data, loading: false });
        return null;
      }

      set({ algorithmResult: response.data, loading: false, currentAlgorithmCategory: algorithm.category });
      toast.success('Algorithm executed successfully!');
      return response.data;
    } catch (error) {
      console.error('Error running algorithm:', error);
      const errMsg = error?.response?.data?.errorMessage
        || error?.response?.data?.message
        || error?.message
        || 'Failed to run algorithm';
      toast.error(errMsg);
      set({ loading: false });
      return null;
    }
  },
  
  clearAlgorithmResult: () => set({ algorithmResult: null, currentAlgorithmCategory: null }),

  compareAlgorithms: async (category, slugs, algorithmIds, params) => {
    const requestParams = {
      ...params,
      graphId: get().currentGraph?.id,
      category,
      slugs,
      algorithmIds,
      algorithmInput: toAlgorithmInput(get().currentGraph),
    };
    set({ loading: true });
    try {
      const r = await algorithmAPI.compare(requestParams);
      if (!r.data?.results?.length) {
        toast.error('No results returned');
        set({ loading: false });
        return null;
      }
      set({ algorithmResult: r.data, currentAlgorithmCategory: category, loading: false });
      return r.data;
    } catch (e) {
      const msg = e.response?.data?.message || e.message;
      toast.error(msg);
      set({ loading: false });
      return null;
    }
  },

  clusterGraph: async (graphId) => {
    try {
      const response = await graphAPI.cluster(graphId);
      set({ clusterResult: response.data });
      return response.data;
    } catch (error) {
      console.error('Error clustering graph:', error);
      toast.error('Failed to cluster graph');
      return null;
    }
  },
  clearClusters: () => set({ clusterResult: null }),

  setCurrentGraph: (graph) => set({ currentGraph: graph }),
}));