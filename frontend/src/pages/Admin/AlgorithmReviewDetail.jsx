import React, { useEffect, useState } from 'react';
import { useParams, useNavigate, useLocation } from 'react-router-dom';
import MonacoEditor from '@monaco-editor/react';
import { toast } from 'react-hot-toast';
import { CheckCircle, XCircle, MessageSquare, ArrowLeft } from 'lucide-react';
import { adminAPI } from '../../services/api';
import JsonEditor from '../../components/JsonEditor';

const TABS = ['Overview', 'Processing Logic', 'Test Results'];

const fmtDate = (iso) => (iso ? iso.slice(0, 10) : '—');

const AlgorithmReviewDetail = () => {
  const { id } = useParams();
  const navigate = useNavigate();
  const { key } = useLocation();
  const [algo, setAlgo] = useState(null);
  const [loading, setLoading] = useState(true);
  const [tab, setTab] = useState('Overview');
  const [feedback, setFeedback] = useState('');
  const [rating, setRating] = useState(0);
  const [testResults, setTestResults] = useState(null);
  const [testing, setTesting] = useState(false);

  useEffect(() => {
    setLoading(true);
    adminAPI
      .getApproval(id)
      .then((res) => setAlgo(res.data))
      .catch(() => setAlgo(null))
      .finally(() => setLoading(false));
  }, [id, key]);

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

  const runTests = async () => {
    if (!algo) return;
    setTesting(true);
    setTestResults(null);
    try {
      const res = await adminAPI.runTests(algo.id);
      setTestResults(res.data);
      toast.success(`Tests completed: ${res.data.filter(r => r.passed).length}/${res.data.length} passed`);
    } catch (err) {
      toast.error('Failed to run tests: ' + (err.response?.data?.message || err.message));
    } finally {
      setTesting(false);
    }
  };

  if (loading) return <p className="text-ink-muted">Đang tải...</p>;
  if (!algo) return <p className="text-ink-muted">Không tìm thấy thuật toán.</p>;

  return (
    <div className="space-y-6">
      <button
        onClick={() => navigate('/admin/approvals')}
        className="flex items-center gap-1 text-sm text-ink-soft hover:text-ink"
      >
        <ArrowLeft className="w-4 h-4" /> Back to Approvals
      </button>

      <div className="flex items-start justify-between">
        <div>
          <h1 className="text-2xl font-bold text-ink">{algo.name}</h1>
          <p className="text-sm text-ink-muted">
            by User #{algo.submittedBy} • {fmtDate(algo.createdAt)} • {algo.category}
          </p>
        </div>
        <span className="badge badge-warning">
          {algo.status}
        </span>
      </div>

      <div className="card">
        <div className="grid grid-cols-2 md:grid-cols-4 gap-4 text-sm">
          <div>
            <span className="text-ink-muted">Time</span>
            <p className="font-medium">{algo.timeComplexity || '—'}</p>
          </div>
          <div>
            <span className="text-ink-muted">Space</span>
            <p className="font-medium">{algo.spaceComplexity || '—'}</p>
          </div>
          <div>
            <span className="text-ink-muted">Graph Types</span>
            <p className="font-medium">{(algo.supportedGraphTypes || []).join(', ') || '—'}</p>
          </div>
          <div>
            <span className="text-ink-muted">Submitted By</span>
            <p className="font-medium">User #{algo.submittedBy}</p>
          </div>
        </div>
      </div>

      <div className="flex gap-1 border-b border-edge mb-4 overflow-x-auto">
        {TABS.map((t) => (
          <button
            key={t}
            onClick={() => setTab(t)}
            className={`px-3 py-2 text-sm font-medium border-b-2 -mb-px transition-colors ${
              tab === t
                ? 'border-accent text-accent'
                : 'border-transparent text-ink-soft hover:text-ink'
            }`}
          >
            {t}
          </button>
        ))}
      </div>

      {tab === 'Overview' && (
        <p className="text-sm text-ink-soft">{algo.description}</p>
      )}

      {tab === 'Processing Logic' && (
        <div className="border border-edge rounded-lg overflow-hidden">
          <MonacoEditor
            height="320px"
            language={algo.language ? algo.language.toLowerCase() : 'java'}
            value={algo.processingLogic || ''}
            theme="vs-dark"
            options={{
              readOnly: true,
              minimap: { enabled: false },
              fontSize: 14,
              fontFamily: 'JetBrains Mono, monospace',
              scrollBeyondLastLine: false,
              wordWrap: 'on',
            }}
          />
        </div>
      )}

      {tab === 'Test Results' && (
        <div className="space-y-4">
          {/* Run Tests Button */}
          <div className="flex items-center gap-3">
            <button
              onClick={runTests}
              disabled={testing || !algo.testCases || algo.testCases.length === 0}
              className={`btn-primary flex items-center gap-2 ${testing ? 'opacity-50 cursor-not-allowed' : ''}`}
            >
              {testing ? 'Running...' : 'Run Tests'}
            </button>
            {testResults && (
              <span className="text-sm text-ink-muted">
                {testResults.filter(r => r.passed).length}/{testResults.length} passed
              </span>
            )}
          </div>

          {/* Test Case Definitions */}
          {(algo.testCases || []).length > 0 ? (
            <div className="space-y-3">
              <p className="text-sm font-medium text-ink-soft">Test Case Definitions:</p>
              {algo.testCases.map((tc, i) => (
                <div key={i} className="border border-edge rounded-lg p-3 space-y-2">
                  <p className="text-xs font-medium text-ink-muted">Test Case #{i + 1}</p>
                  <div>
                    <label className="text-xs text-ink-muted">Input</label>
                    <JsonEditor value={tc.input} readOnly />
                  </div>
                  <div>
                    <label className="text-xs text-ink-muted">Expected Output</label>
                    <JsonEditor value={tc.expectedOutput} readOnly />
                  </div>
                </div>
              ))}
            </div>
          ) : (
            <pre className="bg-night-elevated rounded-lg p-4 text-sm font-mono whitespace-pre-wrap">
              Không có kết quả kiểm thử (backend chỉ lưu định nghĩa thuật toán).
            </pre>
          )}

          {/* Test Execution Results Table */}
          {testResults && testResults.length > 0 && (
            <div className="border rounded-lg overflow-hidden">
              <table className="w-full text-sm">
                <thead className="bg-night-elevated">
                  <tr>
                    <th className="px-3 py-2 text-left text-xs font-medium text-ink-muted uppercase">#</th>
                    <th className="px-3 py-2 text-left text-xs font-medium text-ink-muted uppercase">Input</th>
                    <th className="px-3 py-2 text-left text-xs font-medium text-ink-muted uppercase">Expected</th>
                    <th className="px-3 py-2 text-left text-xs font-medium text-ink-muted uppercase">Actual</th>
                    <th className="px-3 py-2 text-left text-xs font-medium text-ink-muted uppercase">Result</th>
                    <th className="px-3 py-2 text-left text-xs font-medium text-ink-muted uppercase">Time</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-edge">
                  {testResults.map((r, i) => (
                    <tr key={i} className={r.passed ? '' : 'bg-danger/10'}>
                      <td className="px-3 py-2 font-mono text-xs">{i + 1}</td>
                      <td className="px-3 py-2 font-mono text-xs max-w-[200px] truncate">{r.input}</td>
                      <td className="px-3 py-2 font-mono text-xs max-w-[200px] truncate">{r.expectedOutput}</td>
                      <td className="px-3 py-2 font-mono text-xs max-w-[200px] truncate">{r.actualOutput}</td>
                      <td className="px-3 py-2">
                        {r.passed ? (
                          <span className="badge badge-success">
                            <CheckCircle className="w-3 h-3" /> Passed
                          </span>
                        ) : (
                          <span className="badge badge-danger">
                            <XCircle className="w-3 h-3" /> Failed
                          </span>
                        )}
                      </td>
                      <td className="px-3 py-2 font-mono text-xs text-ink-muted">{r.executionTimeMs}ms</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}

          {/* Error log for failed executions */}
          {testResults && testResults.some(r => !r.passed && r.log) && (
            <div className="border border-edge rounded-lg p-3 bg-night-elevated">
              <p className="text-xs font-medium text-ink-muted mb-1">Error Logs:</p>
              {testResults.filter(r => !r.passed && r.log).map((r, i) => (
                <pre key={i} className="text-xs font-mono text-red-600 whitespace-pre-wrap">
                  Test #{r.testCaseIndex + 1}: {r.log}
                </pre>
              ))}
            </div>
          )}
        </div>
      )}

      <div className="mt-6 space-y-3">
        <div>
          <label className="text-sm font-medium text-ink-soft">Feedback</label>
          <textarea
            className="input-field mt-1 w-full"
            rows={3}
            value={feedback}
            onChange={(e) => setFeedback(e.target.value)}
            placeholder="Nhận xét duyệt..."
          />
        </div>
        <div>
          <label className="text-sm font-medium text-ink-soft">Quality Rating</label>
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

      <div className="flex justify-end gap-3 pt-4 border-t border-edge">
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
