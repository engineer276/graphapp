import { create } from 'zustand';
import { graphAPI, algorithmAPI } from '../services/api';
import toast from 'react-hot-toast';

export const useGraphStore = create((set, get) => ({
  // State
  graphs: [],
  currentGraph: null,
  loading: false,
  algorithmResult: null,
  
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
      toast.error('Failed to generate graph');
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
      toast.error('Failed to create graph');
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
  
  runAlgorithm: async (algorithmType, params) => {
    set({ loading: true });
    try {
      let response;
      
      switch (algorithmType) {
        case 'dijkstra':
          response = await algorithmAPI.dijkstra(params);
          break;
        case 'bellman-ford':
          response = await algorithmAPI.bellmanFord(params);
          break;
        case 'astar':
          response = await algorithmAPI.aStar(params);
          break;
        case 'compare-shortest-path':
          response = await algorithmAPI.compareShortestPath(params);
          break;
        case 'kruskal':
          response = await algorithmAPI.kruskal(params);
          break;
        case 'prim':
          response = await algorithmAPI.prim(params);
          break;
        case 'compare-mst':
          response = await algorithmAPI.compareMST(params);
          break;
        case 'max-clique':
          response = await algorithmAPI.maxClique(params);
          break;
        case 'pagerank':
          response = await algorithmAPI.pageRank(params);
          break;
        case 'graph-coloring':
          response = await algorithmAPI.graphColoring(params);
          break;
        case 'louvain-community':
          response = await algorithmAPI.louvainCommunity(params);
          break;
        default:
          throw new Error('Unknown algorithm type');
      }
      
      set({ algorithmResult: response.data, loading: false });
      toast.success('Algorithm executed successfully!');
      return response.data;
    } catch (error) {
      console.error('Error running algorithm:', error);
      toast.error('Failed to run algorithm');
      set({ loading: false });
      return null;
    }
  },
  
  clearAlgorithmResult: () => set({ algorithmResult: null }),
  
  setCurrentGraph: (graph) => set({ currentGraph: graph }),
}));