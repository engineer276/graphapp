import React, { useEffect, useState } from 'react';
import Editor from 'react-simple-code-editor';
import Prism from 'prismjs';
import { toast } from 'react-hot-toast';
import { CheckCircle, XCircle, MessageSquare, Eye } from 'lucide-react';
import GraphCanvas from '../../components/GraphCanvas';
import { sampleGraph, samplePath } from '../Contribute/sampleGraph';
import { adminAPI } from '../../services/api';

const TABS = ['Overview', 'Input Parameters', 'Processing Logic', 'Visualization', 'Test Results'];

const fmtDate = (iso) => (iso ? iso.slice(0, 10) : '—');

const AlgorithmApproval = () => {
  const [pending, setPending] = useState([]);
  const [loading, setLoading] = useState(true);
  const [selectedId, setSelectedId] = useState(null);
  const [tab, setTab] = useState('Overview');
  const [feedback, setFeedback] = useState('');
  const [rating, setRating] = useState(0);

  const load = () => {
    setLoading(true);
    setFeedback('');
    setRating(0);
    adminAPI
      .listApprovals({ status: 'PENDING', size: 50 })
      .then((res) => {
        const list = res.data.content || [];
        setPending(list);
        setSelectedId((prev) => prev ?? (list[0] && list[0].id) ?? null);
      })
      .catch(() => setPending([]))
      .finally(() => setLoading(false));
  };

  useEffect(load, []);

  const selected = pending.find((a) => a.id === selectedId) || pending[0] || null;
  const accent = (selected && selected.visualizationConfig && selected.visualizationConfig.nodeColor) || '#3b82f6';

  const review = async (action, okMsg, errMsg) => {
    if (!selected) return;
    try {
      await adminAPI.reviewApproval(selected.id, {
        action,
        feedback,
        qualityRating: rating || null,
      });
      toast.success(okMsg);
      load();
    } catch (err) {
      toast.error(errMsg + ': ' + (err.response?.data?.message || err.message));
    }
  };

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-gray-900">Algorithm Approvals</h1>

      <div className="grid lg:grid-cols-3 gap-6">
        {/* Left: pending list */}
        <div className="lg:col-span-1 card p-0 overflow-visible">
          <div className="p-4 border-b">
            <h3 className="font-bold">Pending ({pending.length})</h3>
          </div>
          {loading && <p className="p-4 text-sm text-gray-400">Đang tải...</p>}
          {!loading && pending.length === 0 && (
            <p className="p-4 text-sm text-gray-400">Không có thuật toán chờ duyệt.</p>
          )}
          <ul>
            {pending.map((a) => (
              <li key={a.id}>
                <button
                  onClick={() => { setSelectedId(a.id); setTab('Overview'); }}
                  className={`w-full text-left p-4 border-b last:border-0 hover:bg-gray-50 transition-colors ${
                    a.id === selectedId ? 'bg-primary-50' : ''
                  }`}
                >
                  <div className="font-medium text-gray-900">{a.name}</div>
                  <div className="text-xs text-gray-400">{a.category} • User #{a.submittedBy}</div>
                </button>
              </li>
            ))}
          </ul>
        </div>

        {/* Right: review panel */}
        {selected ? (
          <div className="lg:col-span-2 card">
            <div className="flex items-start justify-between mb-4">
              <div>
                <h3 className="text-xl font-bold">{selected.name}</h3>
                <p className="text-sm text-gray-500">by User #{selected.submittedBy} • {fmtDate(selected.createdAt)}</p>
              </div>
              <span className="px-2 py-1 rounded-full text-xs font-medium bg-amber-100 text-amber-700">
                {selected.category}
              </span>
            </div>

            {/* Tabs */}
            <div className="flex gap-1 border-b mb-4 overflow-x-auto">
              {TABS.map((t) => (
                <button
                  key={t}
                  onClick={() => setTab(t)}
                  className={`px-3 py-2 text-sm font-medium border-b-2 -mb-px transition-colors ${
                    tab === t
                      ? 'border-primary-600 text-primary-700'
                      : 'border-transparent text-gray-500 hover:text-gray-700'
                  }`}
                >
                  {t}
                </button>
              ))}
            </div>

            {/* Tab content */}
            {tab === 'Overview' && (
              <p className="text-sm text-gray-700">{selected.description}</p>
            )}

            {tab === 'Input Parameters' && (
              <div className="space-y-2">
                {(selected.inputParameters || []).map((p) => (
                  <div key={p.name} className="flex justify-between border rounded-lg p-3 text-sm">
                    <span className="font-medium">{p.name}</span>
                    <span className="text-gray-500">{p.type} • mặc định: {String(p.defaultValue)}</span>
                  </div>
                ))}
                {(selected.inputParameters || []).length === 0 && (
                  <p className="text-sm text-gray-400">Không có tham số.</p>
                )}
              </div>
            )}

            {tab === 'Processing Logic' && (
              <div className="border rounded-lg overflow-hidden">
                <Editor
                  value={selected.processingLogic || ''}
                  onValueChange={() => {}}
                  readOnly
                  highlight={(code) => Prism.highlight(code, Prism.languages.javascript, 'javascript')}
                  padding={12}
                  textareaClassName="font-mono text-sm"
                  style={{ fontFamily: '"JetBrains Mono", monospace', fontSize: 14, backgroundColor: '#f8fafc', minHeight: 200 }}
                />
              </div>
            )}

            {tab === 'Visualization' && (
              <div>
                <GraphCanvas
                  graph={sampleGraph}
                  highlightPath={samplePath}
                  highlightEdges={samplePath
                    .slice(0, -1)
                    .map((v, i) => [String(v), String(samplePath[i + 1])].sort().join('--'))}
                  accentColor={accent}
                  algorithmName={null}
                />
                <p className="text-xs text-gray-500 mt-2">Live Preview (Cytoscape.js + D3.js overlay).</p>
              </div>
            )}

            {tab === 'Test Results' && (
              <pre className="bg-gray-50 rounded-lg p-4 text-sm font-mono whitespace-pre-wrap">
                Không có kết quả kiểm thử (backend chỉ lưu định nghĩa thuật toán).
              </pre>
            )}

            <div className="mt-6 space-y-3">
              <div>
                <label className="text-sm font-medium text-gray-700">Feedback</label>
                <textarea
                  className="input-field mt-1 w-full"
                  rows={3}
                  value={feedback}
                  onChange={(e) => setFeedback(e.target.value)}
                  placeholder="Nhận xét duyệt..."
                />
              </div>
              <div>
                <label className="text-sm font-medium text-gray-700">Quality Rating</label>
                <select
                  className="input-field mt-1 w-auto"
                  value={rating}
                  onChange={(e) => setRating(Number(e.target.value))}
                >
                  <option value={0}>—</option>
                  <option value={1}>1</option>
                  <option value={2}>2</option>
                  <option value={3}>3</option>
                  <option value={4}>4</option>
                  <option value={5}>5</option>
                </select>
              </div>
            </div>

            {/* Action bar */}
            <div className="flex justify-end gap-3 mt-6 pt-4 border-t">
              <button
                onClick={() => review('REQUEST_CHANGES', 'Đã gửi yêu cầu thay đổi', 'Gửi thất bại')}
                className="btn-secondary flex items-center gap-2"
              >
                <MessageSquare className="w-4 h-4" /> Request Changes
              </button>
              <button
                onClick={() => review('REJECT', 'Đã từ chối thuật toán', 'Từ chối thất bại')}
                className="btn-secondary flex items-center gap-2 text-red-600"
              >
                <XCircle className="w-4 h-4" /> Reject
              </button>
              <button
                onClick={() => review('APPROVE', `Đã duyệt & xuất bản "${selected.name}"`, 'Duyệt thất bại')}
                className="btn-primary flex items-center gap-2"
              >
                <CheckCircle className="w-4 h-4" /> Approve & Publish
              </button>
            </div>
          </div>
        ) : (
          <div className="lg:col-span-2 card text-center text-gray-400">Chọn một thuật toán để duyệt.</div>
        )}
      </div>
    </div>
  );
};

export default AlgorithmApproval;
