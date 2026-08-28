import React, { useState } from 'react';
import { X, Upload, FileJson, FileSpreadsheet } from 'lucide-react';
import { exportAPI } from '../services/api';
import toast from 'react-hot-toast';

const ImportGraphModal = ({ isOpen, onClose, onSuccess }) => {
  const [graphName, setGraphName] = useState('');
  const [format, setFormat] = useState('JSON');
  const [fileContent, setFileContent] = useState('');
  const [loading, setLoading] = useState(false);

  const handleFileUpload = (e) => {
    const file = e.target.files[0];
    if (!file) return;

    const reader = new FileReader();
    reader.onload = (event) => {
      setFileContent(event.target.result);
      if (!graphName) {
        setGraphName(file.name.replace(/\.[^/.]+$/, ''));
      }
    };
    reader.readAsText(file);
  };

  const handleImport = async () => {
    if (!graphName || !fileContent) {
      toast.error('Please provide graph name and file content');
      return;
    }

    setLoading(true);
    try {
      const response = await exportAPI.import({
        name: graphName,
        format: format,
        data: fileContent,
      });

      toast.success('Graph imported successfully!');
      onSuccess(response.data);
      handleClose();
    } catch (error) {
      console.error('Import error:', error);
      toast.error(error.response?.data?.message || 'Failed to import graph');
    } finally {
      setLoading(false);
    }
  };

  const handleClose = () => {
    setGraphName('');
    setFormat('JSON');
    setFileContent('');
    onClose();
  };

  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50">
      <div className="bg-night-surface border border-edge rounded-lg shadow-xl max-w-2xl w-full mx-4 max-h-[90vh] overflow-y-auto">
        <div className="flex items-center justify-between p-6 border-b border-edge">
          <h2 className="text-2xl font-bold">Import Graph</h2>
          <button onClick={handleClose} className="p-2 hover:bg-night-elevated rounded-lg">
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="p-6 space-y-4">
          {/* Graph Name */}
          <div>
            <label className="block text-sm font-medium mb-1 text-ink-soft">Graph Name *</label>
            <input
              type="text"
              value={graphName}
              onChange={(e) => setGraphName(e.target.value)}
              className="input-field"
              placeholder="My Imported Graph"
              required
            />
          </div>

          {/* Format Selection */}
          <div>
            <label className="block text-sm font-medium mb-2">Import Format *</label>
            <div className="grid grid-cols-3 gap-2">
              <button
                onClick={() => setFormat('JSON')}
                className={`p-3 border rounded-lg flex flex-col items-center gap-2 transition-colors ${
                  format === 'JSON'
                    ? 'border-accent bg-accent/10 text-accent'
                    : 'border-edge hover:border-accent/40'
                }`}
              >
                <FileJson className="w-6 h-6" />
                <span className="text-sm font-medium">JSON</span>
              </button>
              <button
                onClick={() => setFormat('CSV_ADJACENCY_MATRIX')}
                className={`p-3 border rounded-lg flex flex-col items-center gap-2 transition-colors ${
                  format === 'CSV_ADJACENCY_MATRIX'
                    ? 'border-accent bg-accent/10 text-accent'
                    : 'border-edge hover:border-accent/40'
                }`}
              >
                <FileSpreadsheet className="w-6 h-6" />
                <span className="text-sm font-medium">CSV Matrix</span>
              </button>
              <button
                onClick={() => setFormat('CSV_EDGE_LIST')}
                className={`p-3 border rounded-lg flex flex-col items-center gap-2 transition-colors ${
                  format === 'CSV_EDGE_LIST'
                    ? 'border-accent bg-accent/10 text-accent'
                    : 'border-edge hover:border-accent/40'
                }`}
              >
                <FileSpreadsheet className="w-6 h-6" />
                <span className="text-sm font-medium">CSV Edges</span>
              </button>
            </div>
          </div>

          {/* File Upload */}
          <div>
            <label className="block text-sm font-medium mb-1">Upload File *</label>
              <div className="border-2 border-dashed border-edge rounded-lg p-6 text-center hover:border-accent/40 transition-colors">
              <input
                type="file"
                accept={format === 'JSON' ? '.json' : '.csv'}
                onChange={handleFileUpload}
                className="hidden"
                id="file-upload"
              />
              <label htmlFor="file-upload" className="cursor-pointer">
                <Upload className="w-12 h-12 text-ink-muted mx-auto mb-2" />
                <p className="text-sm text-ink-soft">
                  Click to upload or drag and drop
                </p>
                <p className="text-xs text-ink-soft mt-1">
                  {format === 'JSON' ? 'JSON files only' : 'CSV files only'}
                </p>
              </label>
            </div>
          </div>

          {/* Preview */}
          {fileContent && (
            <div>
              <label className="block text-sm font-medium mb-1">File Preview</label>
              <textarea
                value={fileContent}
                onChange={(e) => setFileContent(e.target.value)}
                className="input-field font-mono text-xs"
                rows="8"
                placeholder="File content will appear here..."
              />
            </div>
          )}

          {/* Format Examples */}
          <div className="bg-accent/10 border border-accent/30 rounded-lg p-4">
            <h4 className="font-semibold text-sm mb-2">Format Examples:</h4>
            <div className="text-xs space-y-2">
              {format === 'JSON' && (
                <pre className="bg-night p-2 rounded overflow-x-auto text-xs">
{`{
  "name": "Sample Graph",
  "type": "UNDIRECTED",
  "weighted": true,
  "vertices": [
    {"label": "A", "positionX": 100, "positionY": 100},
    {"label": "B", "positionX": 250, "positionY": 100},
    {"label": "C", "positionX": 400, "positionY": 100}
  ],
  "edges": [
    {"source": "A", "target": "B", "weight": 5.0},
    {"source": "B", "target": "C", "weight": 3.0}
  ]
}`}
                </pre>
              )}
              {format === 'CSV_ADJACENCY_MATRIX' && (
                <pre className="bg-night p-2 rounded overflow-x-auto">
{`,A,B,C
A,0,5.0,0
B,5.0,0,3.0
C,0,3.0,0`}
                </pre>
              )}
              {format === 'CSV_EDGE_LIST' && (
                <pre className="bg-night p-2 rounded overflow-x-auto">
{`source,target,weight
A,B,5.0
B,C,3.0`}
                </pre>
              )}
            </div>
          </div>
        </div>

        <div className="flex gap-2 p-6 border-t border-edge bg-night-elevated">
          <button onClick={handleClose} className="btn-secondary flex-1">
            Cancel
          </button>
          <button
            onClick={handleImport}
            disabled={!graphName || !fileContent || loading}
            className="btn-primary flex-1"
          >
            {loading ? 'Importing...' : 'Import Graph'}
          </button>
        </div>
      </div>
    </div>
  );
};

export default ImportGraphModal;