import React from 'react';
import { Plus, Trash2 } from 'lucide-react';

const TYPES = ['number', 'text', 'select', 'boolean'];

const DefineInputStep = ({ data, onChange }) => {
  const updateItem = (i, patch) =>
    onChange(data.map((it, idx) => (idx === i ? { ...it, ...patch } : it)));
  const addItem = () =>
    onChange([...data, { name: '', type: 'number', defaultValue: '', description: '' }]);
  const removeItem = (i) => onChange(data.filter((_, idx) => idx !== i));

  return (
    <div className="grid lg:grid-cols-2 gap-6">
      <div className="card space-y-4">
        <h3 className="text-xl font-bold">Define Input Parameters</h3>

        {data.map((it, i) => (
          <div key={i} className="border rounded-lg p-3 space-y-2">
            <div className="flex justify-between items-center">
              <span className="font-semibold text-sm">Parameter #{i + 1}</span>
              <button onClick={() => removeItem(i)} className="text-red-500" title="Xóa">
                <Trash2 className="w-4 h-4" />
              </button>
            </div>
            <input
              className="input-field"
              placeholder="Tên (vd: num_nodes)"
              value={it.name}
              onChange={(e) => updateItem(i, { name: e.target.value })}
            />
            <div className="grid grid-cols-2 gap-2">
              <select
                className="input-field"
                value={it.type}
                onChange={(e) => updateItem(i, { type: e.target.value })}
              >
                {TYPES.map((t) => <option key={t} value={t}>{t}</option>)}
              </select>
              <input
                className="input-field"
                placeholder="Giá trị mặc định"
                value={it.defaultValue}
                onChange={(e) => updateItem(i, { defaultValue: e.target.value })}
              />
            </div>
            <input
              className="input-field"
              placeholder="Mô tả"
              value={it.description}
              onChange={(e) => updateItem(i, { description: e.target.value })}
            />
          </div>
        ))}

        <button onClick={addItem} className="btn-secondary flex items-center gap-2">
          <Plus className="w-4 h-4" /> Add Parameter
        </button>
      </div>

      {/* Live Preview */}
      <div className="card">
        <h3 className="text-xl font-bold mb-4">Live Preview</h3>
        <p className="text-sm text-gray-500 mb-3">Form được sinh ra từ các tham số trên:</p>
        <div className="space-y-3">
          {data.map((it, i) => (
            <div key={i}>
              <label className="block text-sm font-medium mb-1">{it.name || `param_${i + 1}`}</label>
              {it.type === 'select' ? (
                <select className="input-field" disabled>
                  <option>{it.defaultValue || 'option'}</option>
                </select>
              ) : it.type === 'boolean' ? (
                <input type="checkbox" defaultChecked={it.defaultValue === 'true'} disabled />
              ) : (
                <input
                  type={it.type === 'number' ? 'number' : 'text'}
                  className="input-field"
                  placeholder={it.defaultValue}
                  disabled
                />
              )}
            </div>
          ))}
          {data.length === 0 && <p className="text-gray-400 text-sm">Chưa có tham số nào.</p>}
        </div>
      </div>
    </div>
  );
};

export default DefineInputStep;
