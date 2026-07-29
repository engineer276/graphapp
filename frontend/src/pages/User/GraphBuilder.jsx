import React, { useState, useCallback, useRef, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import GraphGeneratorForm from '../../components/GraphGeneratorForm';
import GraphCanvas from '../../components/GraphCanvas';
import { ArrowLeft, Eye } from 'lucide-react';
import { graphAPI } from '../../services/api';

const GraphBuilder = () => {
  const navigate = useNavigate();
  const [generatedGraph, setGeneratedGraph] = useState(null);
  const [previewData, setPreviewData] = useState(null);
  const [previewLoading, setPreviewLoading] = useState(false);
  const debounceRef = useRef(null);
  const previewAbortRef = useRef(null);

  const triggerPreview = useCallback((formData) => {
    if (debounceRef.current) clearTimeout(debounceRef.current);

    debounceRef.current = setTimeout(async () => {
      // Cancel any in-flight preview request
      if (previewAbortRef.current) {
        previewAbortRef.current.abort();
      }

      const controller = new AbortController();
      previewAbortRef.current = controller;

      // Don't preview if name is empty (no name needed for preview)
      setPreviewLoading(true);
      try {
        const payload = {
          name: formData.name || 'Preview',
          type: formData.type || 'UNDIRECTED',
          vertexCount: Number(formData.vertexCount) || 10,
          edgeCount: Number(formData.edgeCount) || 15,
          weighted: Boolean(formData.weighted),
          minWeight: formData.minWeight != null ? Number(formData.minWeight) : 1.0,
          maxWeight: formData.maxWeight != null ? Number(formData.maxWeight) : 10.0,
          connected: formData.connected !== false,
          modelType: formData.modelType || 'RANDOM',
        };
        const response = await graphAPI.preview(payload, { signal: controller.signal });
        setPreviewData(response.data);
      } catch (err) {
        if (err?.name !== 'CanceledError' && err?.code !== 'ERR_CANCELED') {
          console.error('Preview error:', err);
        }
      } finally {
        setPreviewLoading(false);
      }
    }, 300);
  }, []);

  // Cleanup debounce and abort on unmount
  useEffect(() => {
    return () => {
      if (debounceRef.current) clearTimeout(debounceRef.current);
      if (previewAbortRef.current) previewAbortRef.current.abort();
    };
  }, []);

  const handleFormDataChange = useCallback((formData) => {
    triggerPreview(formData);
  }, [triggerPreview]);

  const handleGraphGenerated = (graph) => {
    setGeneratedGraph(graph);
    setPreviewData(null);
    navigate(`/user/graphs/${graph.id}`);
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center gap-4">
        <button
          onClick={() => navigate('/user/graphs')}
          className="p-2 hover:bg-gray-100 rounded-lg transition-colors"
        >
          <ArrowLeft className="w-5 h-5" />
        </button>
        <div>
          <h1 className="text-3xl font-bold">Create New Graph</h1>
          <p className="text-gray-600">Generate a random graph with custom parameters</p>
        </div>
      </div>

      <div className="grid lg:grid-cols-3 gap-6">
        {/* Form Section */}
        <div className="lg:col-span-1">
          <div className="card sticky top-6">
            <h2 className="text-xl font-bold mb-4">Graph Parameters</h2>
            <GraphGeneratorForm
              onSuccess={handleGraphGenerated}
              onFormDataChange={handleFormDataChange}
            />
          </div>
        </div>

        {/* Visualization Section */}
        <div className="lg:col-span-2">
          {generatedGraph ? (
            <div className="space-y-4">
              <div className="flex items-center justify-between">
                <div>
                  <h2 className="text-xl font-bold">{generatedGraph.name}</h2>
                  <p className="text-sm text-gray-600">
                    {generatedGraph.vertexCount} vertices, {generatedGraph.edgeCount} edges
                    {' • '}
                    {generatedGraph.type === 'DIRECTED' ? 'Directed' : 'Undirected'}
                    {generatedGraph.weighted && ' • Weighted'}
                  </p>
                </div>
                <button
                  onClick={() => navigate(`/user/graphs/${generatedGraph.id}`)}
                  className="btn-primary"
                >
                  View Details
                </button>
              </div>

              <GraphCanvas graph={generatedGraph} />
            </div>
          ) : previewData ? (
            <div className="space-y-4">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <h2 className="text-xl font-bold">Preview</h2>
                  {previewLoading && (
                    <span className="inline-flex items-center gap-1 text-xs text-gray-500">
                      <span className="w-2 h-2 bg-primary-400 rounded-full animate-pulse" />
                      Updating...
                    </span>
                  )}
                </div>
                <span className="text-sm text-gray-500">
                  {previewData.vertexCount} vertices, {previewData.edgeCount} edges
                </span>
              </div>

              <GraphCanvas graph={previewData} isPreview />
            </div>
          ) : (
            <div className="card h-full flex items-center justify-center text-gray-500">
              <div className="text-center">
                <Eye className="w-12 h-12 mx-auto mb-3 text-gray-300" />
                <p className="text-lg mb-2">Live Preview</p>
                <p className="text-sm">Adjust parameters above to see a real-time preview</p>
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

export default GraphBuilder;
