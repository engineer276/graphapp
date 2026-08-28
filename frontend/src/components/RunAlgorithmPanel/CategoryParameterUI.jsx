import React, { useEffect } from 'react';
import { useGraphStore } from '../../store/graphStore';

const CategoryParameterUI = ({ inputParameters, vertices, values, onChange }) => {
  const { graphs, fetchGraphs } = useGraphStore();
  useEffect(() => { if (!graphs.length) fetchGraphs(); }, [graphs.length, fetchGraphs]); // ponytail: fetch once on mount

  if (!inputParameters || inputParameters.length === 0) return null;

  return (
    <div className="space-y-3">
      {inputParameters.map((param) => {
        const val = values[param.name];

        switch (param.type) {
          case 'graph':
            return (
              <div key={param.name}>
                <label className="block text-sm font-medium mb-1 text-ink-soft">{param.label}</label>
                <select
                  className="input-field"
                  value={val ?? ''}
                  onChange={(e) => onChange(param.name, e.target.value ? Number(e.target.value) : '')}
                >
                  <option value="">{param.name === 'cannotLinkGraphId' ? 'None (single graph mode)' : `Select ${param.label}`}</option>
                  {graphs.map((g) => (
                    <option key={g.id} value={g.id}>{g.name || `Graph #${g.id}`}</option>
                  ))}
                </select>
              </div>
            );

          case 'vertex':
            return (
              <div key={param.name}>
                <label className="block text-sm font-medium mb-1 text-ink-soft">{param.label}</label>
                <select
                  className="input-field"
                  value={val ?? ''}
                  onChange={(e) => onChange(param.name, e.target.value)}
                >
                  <option value="">Select {param.label}</option>
                  {vertices.map((v) => (
                    <option key={v.label} value={v.label}>{v.label}</option>
                  ))}
                </select>
              </div>
            );

          case 'number':
            return (
              <div key={param.name}>
                <label className="block text-sm font-medium mb-1 text-ink-soft">{param.label}</label>
                <input
                  type="number"
                  className="input-field"
                  value={val ?? ''}
                  placeholder={param.defaultValue ?? ''}
                  onChange={(e) => onChange(param.name, e.target.value)}
                />
              </div>
            );

          case 'select':
            return (
              <div key={param.name}>
                <label className="block text-sm font-medium mb-1 text-ink-soft">{param.label}</label>
                <select
                  className="input-field"
                  value={val ?? param.defaultValue ?? ''}
                  onChange={(e) => onChange(param.name, e.target.value)}
                >
                  {(param.options || []).map((opt) => (
                    <option key={opt.value} value={opt.value}>{opt.label}</option>
                  ))}
                </select>
              </div>
            );

          case 'text':
            return (
              <div key={param.name}>
                <label className="block text-sm font-medium mb-1 text-ink-soft">{param.label}</label>
                <input
                  type="text"
                  className="input-field"
                  value={val ?? ''}
                  placeholder={param.defaultValue ?? ''}
                  onChange={(e) => onChange(param.name, e.target.value)}
                />
              </div>
            );

          case 'boolean':
            return (
              <div key={param.name} className="flex items-center gap-2">
                <input
                  type="checkbox"
                  className="input-field"
                  checked={val === true}
                  onChange={(e) => onChange(param.name, e.target.checked)}
                />
                <label className="text-sm font-medium text-ink-soft">{param.label}</label>
              </div>
            );

          default:
            return null;
        }
      })}
    </div>
  );
};

export default CategoryParameterUI;
