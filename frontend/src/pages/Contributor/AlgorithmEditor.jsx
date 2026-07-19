import React, { useEffect, useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import Editor from '@monaco-editor/react';
import { toast } from 'react-hot-toast';
import { ArrowLeft, Plus, Trash2, Send, Play, Save } from 'lucide-react';
import { contributionAPI } from '../../services/api';
import { useAuthStore } from '../../store/authStore';

const CATEGORIES = [
  'Shortest Path',
  'Minimum Spanning Tree',
  'Traversal',
  'Centrality',
  'Clique',
  'Graph Coloring',
  'Community Detection',
  'Clustering',
  'Other',
];

const GRAPH_TYPES = ['DIRECTED', 'UNDIRECTED'];

const LANGUAGES = [
  { value: 'JAVA', label: 'Java', monaco: 'java' },
  { value: 'CPP', label: 'C++', monaco: 'cpp' },
  { value: 'PYTHON', label: 'Python', monaco: 'python' },
];

const EMPTY_TEST = { input: '', expectedOutput: '' };

const AlgorithmEditor = () => {
  const { id } = useParams();
  const isEdit = Boolean(id);
  const navigate = useNavigate();
  const user = useAuthStore((s) => s.user);

  const [form, setForm] = useState({
    name: '',
    description: '',
    category: CATEGORIES[0],
    timeComplexity: '',
    spaceComplexity: '',
    supportedGraphTypes: ['UNDIRECTED'],
  });
  const [language, setLanguage] = useState('JAVA');
  const [code, setCode] = useState('');
  const [testCases, setTestCases] = useState([{ ...EMPTY_TEST }]);
  const [loading, setLoading] = useState(false);
  const [initialLoading, setInitialLoading] = useState(isEdit);
  const [runLog, setRunLog] = useState('');
  const [running, setRunning] = useState(false);

  useEffect(() => {
    if (!isEdit) return;
    contributionAPI
      .getDetail(id)
      .then((res) => {
        const a = res.data;
        setForm({
          name: a.name || '',
          description: a.description || '',
          category: a.category || CATEGORIES[0],
          timeComplexity: a.timeComplexity || '',
          spaceComplexity: a.spaceComplexity || '',
          supportedGraphTypes: a.supportedGraphTypes || ['UNDIRECTED'],
        });
        setCode(a.processingLogic || '');
      })
      .catch(() => toast.error('Failed to load algorithm'))
      .finally(() => setInitialLoading(false));
  }, [id, isEdit]);

  const update = (field, value) => setForm((f) => ({ ...f, [field]: value }));

  const toggleGraphType = (gt) =>
    setForm((f) => ({
      ...f,
      supportedGraphTypes: f.supportedGraphTypes.includes(gt)
        ? f.supportedGraphTypes.filter((x) => x !== gt)
        : [...f.supportedGraphTypes, gt],
    }));

  const updateTest = (i, field, value) =>
    setTestCases((prev) => prev.map((t, idx) => (idx === i ? { ...t, [field]: value } : t)));

  const addTest = () => setTestCases((prev) => [...prev, { ...EMPTY_TEST }]);
  const removeTest = (i) => setTestCases((prev) => prev.filter((_, idx) => idx !== i));

  const buildPayload = (action) => ({
    name: form.name,
    description: form.description,
    category: form.category,
    timeComplexity: form.timeComplexity,
    spaceComplexity: form.spaceComplexity,
    supportedGraphTypes: form.supportedGraphTypes,
    processingLogic: code,
    submittedBy: user?.id,
  });

  const save = async (action) => {
    if (!form.name.trim()) {
      toast.error('Name is required');
      return;
    }
    setLoading(true);
    try {
      if (action === 'submit') {
        if (isEdit) {
          await contributionAPI.update(id, buildPayload(action));
        } else {
          await contributionAPI.submit(buildPayload(action));
        }
        toast.success('Algorithm sent to admin for review');
      } else {
        if (isEdit) {
          await contributionAPI.update(id, buildPayload(action));
        } else {
          await contributionAPI.saveDraft(buildPayload(action));
        }
        toast.success('Draft saved');
      }
      navigate('/contributor/algorithms');
    } catch (err) {
      toast.error(err?.response?.data?.message || 'Save failed');
    } finally {
      setLoading(false);
    }
  };

  const remove = async () => {
    if (!id) return;
    if (!window.confirm('Delete this algorithm? This cannot be undone.')) return;
    setLoading(true);
    try {
      await contributionAPI.delete(id);
      toast.success('Algorithm deleted');
      navigate('/contributor/algorithms');
    } catch (err) {
      toast.error(err?.response?.data?.message || 'Delete failed');
    } finally {
      setLoading(false);
    }
  };

  const runTests = async () => {
    if (!id) {
      toast.error('Save the algorithm before running tests');
      return;
    }
    setRunning(true);
    setRunLog('');
    try {
      const res = await contributionAPI.runTests(id, testCases);
      const data = res.data || {};
      setRunLog(
        (data.allPassed ? 'All tests passed.\n' : 'Some tests failed.\n') +
          JSON.stringify(data.results || data, null, 2)
      );
    } catch (err) {
      setRunLog('Run failed: ' + (err?.response?.data?.message || err.message));
    } finally {
      setRunning(false);
    }
  };

  if (initialLoading) return <p className="text-gray-400">Đang tải...</p>;

  const monacoLang = LANGUAGES.find((l) => l.value === language)?.monaco || 'java';

  return (
    <div className="space-y-6">
      <button
        onClick={() => navigate('/contributor/algorithms')}
        className="flex items-center gap-1 text-sm text-gray-500 hover:text-gray-700"
      >
        <ArrowLeft className="w-4 h-4" /> Back to Algorithms
      </button>

      <h1 className="text-2xl font-bold text-gray-900">
        {isEdit ? 'Edit Algorithm' : 'Submit New Algorithm'}
      </h1>

      {/* Form section */}
      <div className="card space-y-4">
        <h2 className="font-bold text-lg">Details</h2>
        <div className="grid md:grid-cols-2 gap-4">
          <div>
            <label className="text-sm font-medium text-gray-700">Algorithm Name</label>
            <input
              className="input-field mt-1 w-full"
              value={form.name}
              onChange={(e) => update('name', e.target.value)}
              placeholder="My Algorithm"
            />
          </div>
          <div>
            <label className="text-sm font-medium text-gray-700">Category</label>
            <select
              className="input-field mt-1 w-full"
              value={form.category}
              onChange={(e) => update('category', e.target.value)}
            >
              {CATEGORIES.map((c) => (
                <option key={c} value={c}>{c}</option>
              ))}
            </select>
          </div>
        </div>

        <div>
          <label className="text-sm font-medium text-gray-700">Description</label>
          <textarea
            className="input-field mt-1 w-full"
            rows={3}
            value={form.description}
            onChange={(e) => update('description', e.target.value)}
            placeholder="What does this algorithm do?"
          />
        </div>

        <div className="grid md:grid-cols-2 gap-4">
          <div>
            <label className="text-sm font-medium text-gray-700">Time Complexity</label>
            <input
              className="input-field mt-1 w-full"
              value={form.timeComplexity}
              onChange={(e) => update('timeComplexity', e.target.value)}
              placeholder="O(V²)"
            />
          </div>
          <div>
            <label className="text-sm font-medium text-gray-700">Space Complexity</label>
            <input
              className="input-field mt-1 w-full"
              value={form.spaceComplexity}
              onChange={(e) => update('spaceComplexity', e.target.value)}
              placeholder="O(V)"
            />
          </div>
        </div>

        <div>
          <label className="text-sm font-medium text-gray-700">Supported Graph Types</label>
          <div className="mt-2 flex gap-4">
            {GRAPH_TYPES.map((gt) => (
              <label key={gt} className="flex items-center gap-2 text-sm text-gray-700">
                <input
                  type="checkbox"
                  checked={form.supportedGraphTypes.includes(gt)}
                  onChange={() => toggleGraphType(gt)}
                />
                {gt}
              </label>
            ))}
          </div>
        </div>
      </div>

      {/* Code section */}
      <div className="card space-y-3">
        <div className="flex items-center justify-between">
          <h2 className="font-bold text-lg">Implementation</h2>
          <select
            className="input-field w-auto"
            value={language}
            onChange={(e) => setLanguage(e.target.value)}
          >
            {LANGUAGES.map((l) => (
              <option key={l.value} value={l.value}>{l.label}</option>
            ))}
          </select>
        </div>
        <div className="border rounded-lg overflow-hidden">
          <Editor
            height="320px"
            language={monacoLang}
            value={code}
            onChange={(v) => setCode(v || '')}
            theme="vs-dark"
            options={{ minimap: { enabled: false }, fontSize: 14, fontFamily: 'JetBrains Mono, monospace' }}
          />
        </div>
      </div>

      {/* Test cases section */}
      <div className="card space-y-3">
        <div className="flex items-center justify-between">
          <h2 className="font-bold text-lg">Test Cases</h2>
          <button onClick={addTest} className="flex items-center gap-1 text-sm text-primary-600 font-medium">
            <Plus className="w-4 h-4" /> Add Test Case
          </button>
        </div>
        {testCases.map((t, i) => (
          <div key={i} className="grid md:grid-cols-2 gap-3 border rounded-lg p-3">
            <div>
              <label className="text-xs font-medium text-gray-500">Input (JSON)</label>
              <textarea
                className="input-field mt-1 w-full font-mono text-xs"
                rows={3}
                value={t.input}
                onChange={(e) => updateTest(i, 'input', e.target.value)}
                placeholder='{"vertices": 3}'
              />
            </div>
            <div>
              <label className="text-xs font-medium text-gray-500">Expected Output (JSON)</label>
              <textarea
                className="input-field mt-1 w-full font-mono text-xs"
                rows={3}
                value={t.expectedOutput}
                onChange={(e) => updateTest(i, 'expectedOutput', e.target.value)}
                placeholder='{"path": [0, 1, 2]}'
              />
            </div>
            {testCases.length > 1 && (
              <button
                onClick={() => removeTest(i)}
                className="md:col-span-2 flex items-center gap-1 text-sm text-red-600 justify-end"
              >
                <Trash2 className="w-4 h-4" /> Remove
              </button>
            )}
          </div>
        ))}
        <button
          onClick={runTests}
          disabled={running}
          className="btn-secondary flex items-center gap-2"
        >
          <Play className="w-4 h-4" />
          {running ? 'Running...' : 'Run Tests'}
        </button>
        {runLog && (
          <pre className="mt-3 max-h-64 overflow-auto rounded-lg bg-gray-900 p-3 text-xs text-gray-100">
            {runLog}
          </pre>
        )}
        <p className="text-xs text-gray-400">
          Test execution runs the code in the Docker sandbox (Phase 2). The "Send to Admin" button
          is enabled once all test cases pass.
        </p>
      </div>

      {/* Submit section */}
      <div className="flex justify-end gap-3">
        {isEdit && (
          <button onClick={remove} disabled={loading} className="btn-danger">
            <Trash2 className="w-4 h-4" />
            Delete
          </button>
        )}
        <button onClick={() => save('draft')} disabled={loading} className="btn-secondary flex items-center gap-2">
          <Save className="w-4 h-4" />
          Save Draft
        </button>
        <button
          onClick={() => save('submit')}
          disabled={loading}
          className="btn-primary flex items-center gap-2"
        >
          <Send className="w-4 h-4" />
          Send to Admin
        </button>
      </div>
    </div>
  );
};

export default AlgorithmEditor;
