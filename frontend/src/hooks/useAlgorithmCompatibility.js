import { useState, useEffect, useCallback } from 'react';
import { algorithmRegistryAPI } from '../services/api';

const useAlgorithmCompatibility = (graphId) => {
  const [algorithms, setAlgorithms] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const [isOffline, setIsOffline] = useState(false);

  const fetchAlgorithms = useCallback(async () => {
    if (!graphId) {
      setAlgorithms([]);
      setError(null);
      setIsOffline(false);
      return;
    }

    setLoading(true);
    setError(null);
    setIsOffline(false);
    try {
      const response = await algorithmRegistryAPI.getCompatibility(graphId);
      setAlgorithms(response.data || []);
    } catch (err) {
      console.error('Error fetching algorithm compatibility:', err);
      if (!err.response) {
        // Network error — backend is offline
        setIsOffline(true);
        setError('Backend is offline');
      } else {
        setIsOffline(false);
        setError(err.response?.data?.message || 'Failed to load algorithms');
      }
      setAlgorithms([]);
    } finally {
      setLoading(false);
    }
  }, [graphId]);

  useEffect(() => {
    fetchAlgorithms();
  }, [fetchAlgorithms]);

  return { algorithms, loading, error, isOffline, retry: fetchAlgorithms };
};

export default useAlgorithmCompatibility;
