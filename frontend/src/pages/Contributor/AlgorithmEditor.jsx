import React, { useEffect, useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import Editor from '@monaco-editor/react';
import { toast } from 'react-hot-toast';
import { ArrowLeft, Plus, Trash2, Send, Play, Save, CheckCircle2, XCircle, AlertCircle } from 'lucide-react';
import { contributionAPI } from '../../services/api';
import { useAuthStore } from '../../store/authStore';
import JsonEditor from '../../components/JsonEditor';
import TestCaseVisualizer from '../../components/TestCaseVisualizer';
import { TEMPLATES, EXAMPLE_TEST_CASES, CATEGORY_TEMPLATE_KEY } from '../../data/algorithmTemplates';
import { VISUALIZATION_TYPES } from '../../constants/visualizationPatterns';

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

// Backend stores categories enum-style (e.g. 'SHORTEST_PATH'); form options are human-readable.
const CATEGORY_REVERSE_MAP = Object.fromEntries(
  CATEGORIES.map(c => [c.toUpperCase().replace(/ /g, '_'), c])
);

const GRAPH_TYPES = ['DIRECTED', 'UNDIRECTED'];

const VISUALIZATION_OPTIONS = [
  { value: VISUALIZATION_TYPES.FINAL_PATH, label: 'Final path (shortest path highlight)' },
  { value: VISUALIZATION_TYPES.FINAL_SUBGRAPH, label: 'Final subgraph (MST / clique highlight)' },
  { value: VISUALIZATION_TYPES.TRAVERSAL_TRAIL, label: 'Traversal trail (step-by-step walk)' },
  { value: VISUALIZATION_TYPES.VALUE_HEATMAP, label: 'Value heatmap (node scores)' },
  { value: VISUALIZATION_TYPES.COLORING_ASSIGNMENT, label: 'Coloring assignment (progressive colors)' },
  { value: VISUALIZATION_TYPES.COMMUNITY_CLUSTER, label: 'Community cluster (grouped coloring)' },
];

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
    visualizationType: '',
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
  const [testResults, setTestResults] = useState(null);
  const [allTestsPassed, setAllTestsPassed] = useState(false);

  useEffect(() => {
    if (!isEdit) return;
    contributionAPI
      .getDetail(id)
      .then((res) => {
        const a = res.data;
        setForm({
          name: a.name || '',
          description: a.description || '',
          category: CATEGORY_REVERSE_MAP[a.category] || a.category || CATEGORIES[0],
          visualizationType: a.visualizationType || '',
          timeComplexity: a.timeComplexity || '',
          spaceComplexity: a.spaceComplexity || '',
          supportedGraphTypes: a.supportedGraphTypes || ['UNDIRECTED'],
        });
        setCode(a.processingLogic || '');
        setLanguage(a.language || 'JAVA');
        setTestCases(a.testCases && a.testCases.length > 0 ? a.testCases : [{ ...EMPTY_TEST }]);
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

  const loadExample = () => {
    const templateKey = CATEGORY_TEMPLATE_KEY[form.category];
    const template = templateKey ? TEMPLATES[templateKey]?.[language] : null;
    const exampleTest = EXAMPLE_TEST_CASES[form.category];
    if (!template || !exampleTest) {
      toast.error('No example template for this category');
      return;
    }
    setCode(template);
    setTestCases([{ input: exampleTest.input, expectedOutput: exampleTest.expectedOutput }]);
    setTestResults(null);
    setAllTestsPassed(false);
    toast.success(`Example loaded for ${form.category} (${language})`);
  };

  const buildPayload = () => ({
    name: form.name,
    description: form.description,
    category: form.category,
    visualizationType: form.visualizationType || null,
    timeComplexity: form.timeComplexity,
    spaceComplexity: form.spaceComplexity,
    supportedGraphTypes: form.supportedGraphTypes,
    processingLogic: code,
    language,
    testCases,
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
          await contributionAPI.update(id, buildPayload());
        } else {
          await contributionAPI.submit(buildPayload());
        }
        toast.success('Algorithm sent to admin for review');
      } else {
        if (isEdit) {
          await contributionAPI.update(id, buildPayload());
        } else {
          await contributionAPI.saveDraft(buildPayload());
        }
        toast.success('Draft saved');
      }
      navigate('/user/algorithms');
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
      navigate('/user/algorithms');
    } catch (err) {
      toast.error(err?.response?.data?.message || 'Delete failed');
    } finally {
      setLoading(false);
    }
  };

  const runTests = async () => {
    for (let i = 0; i < testCases.length; i++) {
      try {
        if (testCases[i].input) JSON.parse(testCases[i].input);
        if (testCases[i].expectedOutput) JSON.parse(testCases[i].expectedOutput);
      } catch {
        toast.error(`Test Case #${i + 1}: Input hoặc Expected Output không phải JSON hợp lệ`);
        setRunning(false);
        return;
      }
    }
    setRunning(true);
    setRunLog('');
    setTestResults(null);
    setAllTestsPassed(false);
    try {
      let algorithmId = id;
      if (!algorithmId) {
        const saveRes = await contributionAPI.saveDraft(buildPayload());
        algorithmId = saveRes.data.id;
      }
      if (!algorithmId) {
        throw new Error('Failed to obtain algorithm ID. Save a draft first.');
      }
      const body = {
        testCases,
        sourceCode: code,
        language,
      };
      const res = await contributionAPI.runTests(algorithmId, body);
      const data = res.data || {};
      const results = data.results || [];
      const passed = data.allPassed === true;
      setTestResults(results);
      setAllTestsPassed(passed);
      let log = data.message ? data.message + '\n' : '';
      results.forEach((r, i) => {
        log += `Test ${i + 1}: ${r.passed ? 'PASS' : 'FAIL'}\n`;
        if (!r.passed) {
          log += `  Expected: ${r.expectedOutput}\n`;
          log += `  Actual:   ${r.actualOutput}\n`;
          if (r.log) log += `  Log: ${r.log}\n`;
        }
      });
      if (results.length === 0) log += 'No test results returned.';
      setRunLog(log);
    } catch (err) {
      const status = err?.response?.status;
      const serverMsg = err?.response?.data?.message || err?.response?.data?.error;
      const msg = serverMsg || err.message;
      let errorDetail = 'Run failed';
      if (status) errorDetail += ` (HTTP ${status})`;
      errorDetail += ': ' + msg;
      if (status === 500) {
        errorDetail += '\n\n⚠️ The sandbox execution engine encountered an error. Check:';
        errorDetail += '\n  • Docker is running on the host';
        errorDetail += '\n  • Sandbox images are built: docker compose --profile sandbox build';
        errorDetail += '\n  • Backend logs for details: docker logs graph-backend';
      } else if (!status) {
        errorDetail += '\n\nCould not reach the backend. Ensure both frontend and backend are running.';
      }
      setRunLog(errorDetail);
      toast.error(msg, { duration: 6000 });
    } finally {
      setRunning(false);
    }
  };

  if (initialLoading) return <p className="text-ink-muted">Đang tải...</p>;

  const monacoLang = LANGUAGES.find((l) => l.value === language)?.monaco || 'java';

  return (
    <div className="space-y-6">
      <button
        onClick={() => navigate('/user/algorithms')}
        className="flex items-center gap-1 text-sm text-ink-soft hover:text-ink"
      >
        <ArrowLeft className="w-4 h-4" /> Back to Algorithms
      </button>

        <h1 className="text-2xl font-bold text-ink">
        {isEdit ? 'Edit Algorithm' : 'Submit New Algorithm'}
      </h1>

      {/* Form section */}
      <div className="card space-y-4">
        <h2 className="font-bold text-lg">Details</h2>
        <div className="grid md:grid-cols-2 gap-4">
          <div>
            <label className="text-sm font-medium text-ink-soft">Algorithm Name</label>
            <input
              className="input-field mt-1 w-full"
              value={form.name}
              onChange={(e) => update('name', e.target.value)}
              placeholder="My Algorithm"
            />
          </div>
          <div>
            <label className="text-sm font-medium text-ink-soft">Category</label>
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
            <label className="text-sm font-medium text-ink-soft">Visualization Type</label>
          <select
            className="input-field mt-1 w-full"
            value={form.visualizationType}
            onChange={(e) => update('visualizationType', e.target.value)}
          >
            <option value="">Not specified</option>
            {VISUALIZATION_OPTIONS.map((opt) => (
              <option key={opt.value} value={opt.value}>{opt.label}</option>
            ))}
          </select>
            <p className="text-xs text-ink-soft mt-1">
            Determines how the result is rendered. Must match your algorithm&apos;s output shape — admin validates at approval.
          </p>
        </div>

        <div>
            <label className="text-sm font-medium text-ink-soft">Description</label>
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
            <label className="text-sm font-medium text-ink-soft">Time Complexity</label>
            <input
              className="input-field mt-1 w-full"
              value={form.timeComplexity}
              onChange={(e) => update('timeComplexity', e.target.value)}
              placeholder="O(V²)"
            />
          </div>
          <div>
            <label className="text-sm font-medium text-ink-soft">Space Complexity</label>
            <input
              className="input-field mt-1 w-full"
              value={form.spaceComplexity}
              onChange={(e) => update('spaceComplexity', e.target.value)}
              placeholder="O(V)"
            />
          </div>
        </div>

        <div>
          <label className="text-sm font-medium text-ink-soft">Supported Graph Types</label>
          <div className="mt-2 flex gap-4">
            {GRAPH_TYPES.map((gt) => (
              <label key={gt} className="flex items-center gap-2 text-sm text-ink-soft">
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
          <div className="flex items-center gap-2">
            <button
              onClick={loadExample}
              className="flex items-center gap-1 text-sm text-accent font-medium"
              title="Fill the code editor and test cases with a verified example for this category and language"
            >
              <Send className="w-4 h-4" /> Load Example
            </button>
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
        </div>
          <div className="border border-edge rounded-lg overflow-hidden">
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
          <button onClick={addTest} className="flex items-center gap-1 text-sm text-accent font-medium">
            <Plus className="w-4 h-4" /> Add Test Case
          </button>
        </div>
        {testCases.map((t, i) => {
          const result = testResults ? testResults[i] : null;
          return (
          <div
            key={i}
            className={`space-y-3 border border-edge rounded-lg p-3 transition-colors ${
              result
                ? result.passed
                  ? 'border-success/40 bg-success/10'
                  : 'border-danger/40 bg-danger/10'
                : ''
            }`}
          >
            <div className="flex items-center justify-between">
              <span className="text-sm font-semibold text-ink-soft">Test Case #{i + 1}</span>
              {result && (
                <span className={`flex items-center gap-1 text-xs font-semibold px-2 py-0.5 rounded-full ${
                  result.passed
                    ? 'text-success bg-success/15'
                    : 'text-danger bg-danger/15'
                }`}>
                  {result.passed
                    ? <><CheckCircle2 className="w-3.5 h-3.5" /> PASS</>
                    : <><XCircle className="w-3.5 h-3.5" /> FAIL</>
                  }
                </span>
              )}
            </div>
            <div className="grid md:grid-cols-2 gap-3">
              <div>
                <label className="text-xs font-medium text-ink-soft">Input</label>
                <JsonEditor
                  value={t.input}
                  onChange={(v) => updateTest(i, 'input', v || '')}
                />
                <p className="text-xs text-ink-muted mt-1">
                  Input is passed to stdin. Python: <code className="text-ink-soft">sys.stdin.read()</code>. Java: <code className="text-ink-soft">Scanner(System.in)</code>.
                </p>
                <TestCaseVisualizer input={t.input} />
              </div>
              <div>
                <label className="text-xs font-medium text-ink-soft">Expected Output</label>
                <JsonEditor
                  value={t.expectedOutput}
                  onChange={(v) => updateTest(i, 'expectedOutput', v || '')}
                />
                {result && !result.passed && (
                  <div className="mt-2 space-y-1">
                    {!result.actualOutput && result.log && (
                      <>
                        <div className="text-xs text-warning font-medium">Error Log (sandbox stderr):</div>
                        <pre className="rounded border border-warning/40 bg-warning/10 p-2 text-xs overflow-auto max-h-48 whitespace-pre-wrap">
                          {result.log}
                        </pre>
                        <div className="text-xs text-danger font-medium">Actual Output: <span className="font-normal text-ink-muted">empty</span></div>
                      </>
                    )}
                    {!result.actualOutput && !result.log && (
                        <div className="text-xs text-ink-muted italic">
                        No output received. The Docker sandbox may not be running.
                        Check: docker info, then build images with
                          <code className="text-ink-soft"> docker compose --profile sandbox build</code>
                      </div>
                    )}
                    {result.actualOutput && (
                      <>
                        <div className="text-xs text-danger font-medium">Actual Output:</div>
                          <pre className="rounded border border-danger/40 bg-danger/10 p-2 text-xs overflow-auto max-h-20">
                          {result.actualOutput}
                        </pre>
                        {result.log && (
                          <>
                        <div className="text-xs text-warning font-medium">Error Log (stderr):</div>
                          <pre className="rounded border border-warning/40 bg-warning/10 p-2 text-xs overflow-auto max-h-32">
                              {result.log}
                            </pre>
                          </>
                        )}
                      </>
                    )}
                  </div>
                )}
                {result && result.passed && (
                  <div className="mt-2">
                        <div className="text-xs text-success font-medium">✓ Output matches expected</div>
                  </div>
                )}
              </div>
            </div>
            {testCases.length > 1 && (
              <button
                onClick={() => removeTest(i)}
                className="flex items-center gap-1 text-sm text-danger"
              >
                <Trash2 className="w-4 h-4" /> Remove
              </button>
            )}
          </div>
          );
        })}

        {testResults && (
          <div className={`flex items-center gap-2 p-3 rounded-lg text-sm font-medium ${
            allTestsPassed
              ? 'bg-success/15 text-success'
              : 'bg-danger/15 text-danger'
          }`}>
            {allTestsPassed
              ? <><CheckCircle2 className="w-5 h-5" /> All tests passed! You can submit the algorithm for review.</>
              : <><AlertCircle className="w-5 h-5" /> Some tests failed. Fix the issues before submitting.</>
            }
          </div>
        )}

        <button
          onClick={runTests}
          disabled={running}
          className="btn-secondary flex items-center gap-2"
        >
          <Play className="w-4 h-4" />
          {running ? 'Running...' : 'Run Tests'}
        </button>
        {runLog && (
          <details className="mt-2">
            <summary className="text-xs text-ink-soft cursor-pointer hover:text-ink">Show run log</summary>
              <pre className="mt-2 max-h-48 overflow-auto rounded-lg border border-edge bg-night p-3 text-xs text-ink">
              {runLog}
            </pre>
          </details>
        )}
        <p className="text-xs text-ink-muted">
          Test execution runs the code in the Docker sandbox. The &quot;Send to Admin&quot; button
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
          disabled={loading || (testResults !== null && !allTestsPassed)}
          title={testResults !== null && !allTestsPassed ? 'Fix failing tests before submitting' : ''}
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
