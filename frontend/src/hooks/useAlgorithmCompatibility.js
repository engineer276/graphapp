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
      const response = await algorithmRegistryAPI.getAvailable();
      setAlgorithms(response.data || []);
    } catch (err) {
      console.error('Error fetching algorithms from API:', err);
      setAlgorithms([]);
      if (!err.response) {
        setIsOffline(true);
        setError('Backend is offline. Please start the server.');
      } else {
        setIsOffline(false);
        setError(err.response?.data?.message || 'Failed to load algorithms');
      }
    } finally {
      setLoading(false);
    }
  }, [graphId]);

  useEffect(() => {
    fetchAlgorithms();
  }, [fetchAlgorithms]);

  // Auto-refresh when user returns to the tab (admin may have approved/rejected)
  useEffect(() => {
    const onVisibilityChange = () => {
      if (document.visibilityState === 'visible') {
        fetchAlgorithms();
      }
    };
    document.addEventListener('visibilitychange', onVisibilityChange);
    return () => document.removeEventListener('visibilitychange', onVisibilityChange);
  }, [fetchAlgorithms]);

  return { algorithms, loading, error, isOffline, retry: fetchAlgorithms };
};

export default useAlgorithmCompatibility;
