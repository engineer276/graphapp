import React from 'react';
import GraphCanvas from '../../components/GraphCanvas';
import { sampleGraph, samplePath } from './sampleGraph';

const ANIMATIONS = ['pulse', 'glow', 'none'];
const SPEEDS = [300, 500, 700, 1000];

const VisualizationScriptStep = ({ data, onChange }) => (
  <div className="grid lg:grid-cols-2 gap-6">
    <div className="card space-y-4">
      <h3 className="text-xl font-bold">Visualization Settings</h3>

      <div>
        <label className="block text-sm font-medium mb-1">Node State Color</label>
        <input
          type="color"
          className="w-full h-10 rounded cursor-pointer"
          value={data.nodeColor}
          onChange={(e) => onChange({ nodeColor: e.target.value })}
        />
      </div>

      <div>
        <label className="block text-sm font-medium mb-1">Edge State Color</label>
        <input
          type="color"
          className="w-full h-10 rounded cursor-pointer"
          value={data.edgeColor}
          onChange={(e) => onChange({ edgeColor: e.target.value })}
        />
      </div>

      <div className="grid grid-cols-2 gap-4">
        <div>
          <label className="block text-sm font-medium mb-1">Animation</label>
          <select
            className="input-field"
            value={data.animation}
            onChange={(e) => onChange({ animation: e.target.value })}
          >
            {ANIMATIONS.map((a) => <option key={a} value={a}>{a}</option>)}
          </select>
        </div>
        <div>
          <label className="block text-sm font-medium mb-1">Speed (ms)</label>
          <select
            className="input-field"
            value={data.speed}
            onChange={(e) => onChange({ speed: Number(e.target.value) })}
          >
            {SPEEDS.map((s) => <option key={s} value={s}>{s}</option>)}
          </select>
        </div>
      </div>
    </div>

    <div className="card">
      <h3 className="text-xl font-bold mb-4">Canvas Live Preview</h3>
      <GraphCanvas
        graph={sampleGraph}
        highlightPath={samplePath}
        highlightEdges={samplePath
          .slice(0, -1)
          .map((v, i) => [String(v), String(samplePath[i + 1])].sort().join('--'))}
        accentColor={data.nodeColor}
        algorithmName={null}
      />
      <p className="text-xs text-gray-500 mt-2">
        Preview sử dụng Cytoscape.js + D3.js overlay (glow/pulse).
      </p>
    </div>
  </div>
);

export default VisualizationScriptStep;
