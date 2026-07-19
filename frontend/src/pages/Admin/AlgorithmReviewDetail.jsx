import React, { useEffect, useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import Editor from 'react-simple-code-editor';
import Prism from 'prismjs';
import { toast } from 'react-hot-toast';
import { CheckCircle, XCircle, MessageSquare, ArrowLeft } from 'lucide-react';
import { adminAPI } from '../../services/api';

const TABS = ['Overview', 'Input Parameters', 'Processing Logic', 'Visualization', 'Test Results'];

const fmtDate = (iso) => (iso ? iso.slice(0, 10) : '—');

const AlgorithmReviewDetail = () => {
  const { id } = useParams();
  const navigate = useNavigate();
  const [algo, setAlgo] = useState(null);
  const [loading, setLoading] = useState(true);
  const [tab, setTab] = useState('Overview');
  const [feedback, setFeedback] = useState('');
  const [rating, setRating] = useState(0);

  useEffect(() => {
    setLoading(true);
    adminAPI
      .getApproval(id)
      .then((res) => setAlgo(res.data))
      .catch(() => setAlgo(null))
      .finally(() => setLoading(false));
  }, [id]);

  const review = async (action, okMsg, errMsg) => {
    if (!algo) return;
    try {
      await adminAPI.reviewApproval(algo.id, { action, feedback, qualityRating: rating || null });
      toast.success(okMsg);
      navigate('/admin/approvals');
    } catch (err) {
      toast.error(errMsg + ': ' + (err.response?.data?.message || err.message));
    }
  };

  if (loading) return <p className="text-gray-400">Đang tải...</p>;
  if (!algo) return <p className="text-gray-400">Không tìm thấy thuật toán.</p>;

  const accent = (algo.visualizationConfig && algo.visualizationConfig.nodeColor) || '#3b82f6';

  return (
    <div className="space-y-6">
      <button
        onClick={() => navigate('/admin/approvals')}
        className="flex items-center gap-1 text-sm text-gray-500 hover:text-gray-700"
      >
        <ArrowLeft className="w-4 h-4" /> Back to Approvals
      </button>

      <div className="flex items-start justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">{algo.name}</h1>
          <p className="text-sm text-gray-500">
            by User #{algo.submittedBy} • {fmtDate(algo.createdAt)} • {algo.category}
          </p>
        </div>
        <span className="px-2 py-1 rounded-full text-xs font-medium bg-amber-100 text-amber-700">
          {algo.status}
        </span>
      </div>

      <div className="card">
        <div className="grid grid-cols-2 md:grid-cols-4 gap-4 text-sm">
          <div>
            <span className="text-gray-400">Time</span>
            <p className="font-medium">{algo.timeComplexity || '—'}</p>
          </div>
          <div>
            <span className="text-gray-400">Space</span>
            <p className="font-medium">{algo.spaceComplexity || '—'}</p>
          </div>
          <div>
            <span className="text-gray-400">Graph Types</span>
            <p className="font-medium">{(algo.supportedGraphTypes || []).join(', ') || '—'}</p>
          </div>
          <div>
            <span className="text-gray-400">Submitted By</span>
            <p className="font-medium">User #{algo.submittedBy}</p>
          </div>
        </div>
      </div>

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

      {tab === 'Overview' && (
        <p className="text-sm text-gray-700">{algo.description}</p>
      )}

      {tab === 'Input Parameters' && (
        <div className="space-y-2">
          {(algo.inputParameters || []).map((p) => (
            <div key={p.name} className="flex justify-between border rounded-lg p-3 text-sm">
              <span className="font-medium">{p.name}</span>
              <span className="text-gray-500">{p.type} • mặc định: {String(p.defaultValue)}</span>
            </div>
          ))}
          {(algo.inputParameters || []).length === 0 && (
            <p className="text-sm text-gray-400">Không có tham số.</p>
          )}
        </div>
      )}

      {tab === 'Processing Logic' && (
        <div className="border rounded-lg overflow-hidden">
          <Editor
            value={algo.processingLogic || ''}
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
        <p className="text-sm text-gray-500">Live Preview chưa khả dụng ở trang chi tiết.</p>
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

      <div className="flex justify-end gap-3 pt-4 border-t">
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
          onClick={() => review('APPROVE', `Đã duyệt & xuất bản "${algo.name}"`, 'Duyệt thất bại')}
          className="btn-primary flex items-center gap-2"
        >
          <CheckCircle className="w-4 h-4" /> Approve & Publish
        </button>
      </div>
    </div>
  );
};

export default AlgorithmReviewDetail;
