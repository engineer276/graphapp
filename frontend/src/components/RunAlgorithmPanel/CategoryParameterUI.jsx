import React from 'react';

const CategoryParameterUI = ({ inputParameters, vertices, values, onChange }) => {
  if (!inputParameters || inputParameters.length === 0) return null;

  return (
    <div className="space-y-3">
      {inputParameters.map((param) => {
        const val = values[param.name];

        switch (param.type) {
          case 'vertex':
            return (
              <div key={param.name}>
                <label className="block text-sm font-medium mb-1">{param.label}</label>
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
                <label className="block text-sm font-medium mb-1">{param.label}</label>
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
                <label className="block text-sm font-medium mb-1">{param.label}</label>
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
                <label className="block text-sm font-medium mb-1">{param.label}</label>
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
                <label className="text-sm font-medium">{param.label}</label>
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
