import React from 'react';
import { toast } from 'react-hot-toast';
import { FileJson, FileText, Image, FileImage } from 'lucide-react';
import { exportAPI } from '../services/api';
import cytoscape from 'cytoscape';
import cytoscapeSvg from 'cytoscape-svg';
cytoscape.use(cytoscapeSvg);

const downloadBlob = (blob, filename) => {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  URL.revokeObjectURL(url);
};

const ExportToolbar = ({ graphId, cy }) => {
  const exportJson = async () => {
    try {
      const res = await exportAPI.toJSON(graphId);
      const blob = new Blob([JSON.stringify(res.data, null, 2)], { type: 'application/json' });
      downloadBlob(blob, `graph-${graphId}.json`);
    } catch {
      toast.error('Export JSON failed');
    }
  };

  const exportCsv = async () => {
    try {
      const res = await exportAPI.toCSVEdgeList(graphId);
      const blob = new Blob([res.data], { type: 'text/csv' });
      downloadBlob(blob, `graph-${graphId}.csv`);
    } catch {
      toast.error('Export CSV failed');
    }
  };

  const exportPng = () => {
    if (!cy) {
      toast.error('Graph not ready');
      return;
    }
    const png = cy.png({ full: true, scale: 2, bg: '#ffffff' });
    const a = document.createElement('a');
    a.href = png;
    a.download = `graph-${graphId}.png`;
    a.click();
  };

  const exportSvg = () => {
    if (!cy) {
      toast.error('Graph not ready');
      return;
    }
    const svg = cy.svg({ full: true, scale: 2, bg: '#ffffff' });
    const blob = new Blob([svg], { type: 'image/svg+xml' });
    downloadBlob(blob, `graph-${graphId}.svg`);
  };

  return (
    <div className="flex items-center gap-2">
      <button onClick={exportJson} className="btn-secondary flex items-center gap-1.5" title="Export JSON">
        <FileJson className="w-4 h-4" /> JSON
      </button>
      <button onClick={exportCsv} className="btn-secondary flex items-center gap-1.5" title="Export CSV">
        <FileText className="w-4 h-4" /> CSV
      </button>
      <button onClick={exportPng} className="btn-secondary flex items-center gap-1.5" title="Export PNG">
        <Image className="w-4 h-4" /> PNG
      </button>
      <button onClick={exportSvg} className="btn-secondary flex items-center gap-1.5" title="Export SVG">
        <FileImage className="w-4 h-4" /> SVG
      </button>
    </div>
  );
};

export default ExportToolbar;
